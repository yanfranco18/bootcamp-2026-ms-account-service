package bootcamp.micro.account_service.service.impl;

import bootcamp.micro.account_service.client.CreditClient;
import bootcamp.micro.account_service.client.CustomerClient;
import bootcamp.micro.account_service.client.dto.CustomerExternalResponse;
import bootcamp.micro.account_service.controller.dto.AccountRequest;
import bootcamp.micro.account_service.controller.dto.AccountResponse;
import bootcamp.micro.account_service.exception.AccountException;
import bootcamp.micro.account_service.exception.CustomerException;
import bootcamp.micro.account_service.mapper.AccountMapper;
import bootcamp.micro.account_service.repository.AccountRepository;
import bootcamp.micro.account_service.repository.entity.Account;
import bootcamp.micro.account_service.service.AccountService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class AccountServiceImpl implements AccountService {

    private final AccountRepository repository;
    private final AccountMapper mapper;
    private final CustomerClient customerClient;
    private final CreditClient creditClient;

    // Monto mínimo arbitrario para el perfil VIP (puedes ajustarlo o sacarlo de un config)
    private static final BigDecimal MIN_BALANCE_VIP = new BigDecimal("500.00");

    @Override
    public Mono<AccountResponse> create(AccountRequest request) {
        log.info("Procesando apertura de cuenta. Monto inicial: {}", request.initialBalance());

        //Las cuentas bancarias tienen un monto mínimo de apertura que puede ser cero (0).
        if (request.initialBalance().compareTo(BigDecimal.ZERO) <= 0) {
            return Mono.error(new CustomerException(
                    "Regla de Negocio: Las cuentas deben abrirse con un monto mayor a cero.",
                    HttpStatus.BAD_REQUEST));
        }

        log.info("Validando perfil de cliente para creación de cuenta: {}", request.customerId());

        return customerClient.getCustomerById(request.customerId())
                .switchIfEmpty(Mono.error(new CustomerException("El cliente no existe", HttpStatus.NOT_FOUND)))
                .flatMap(customer -> validateRulesByCustomerType(customer, request)
                        // Aquí todo sigue siendo AccountRequest
                        .flatMap(this::validateUniqueAccountNumber)
                        // AQUÍ transformamos a Account (Entidad) justo antes de persistir
                        .map(validatedReq -> applyBusinessRules(customer, validatedReq))
                )
                .doOnNext(entity -> entity.setCreatedAt(LocalDateTime.now()))
                .flatMap(repository::save)
                .map(mapper::toResponse);
    }

    private Mono<AccountRequest> validateUniqueAccountNumber(AccountRequest request) {
        return repository.findByAccountNumber(request.accountNumber())
                .flatMap(existing -> Mono.<AccountRequest>error(
                        new CustomerException("El número de cuenta ya está en uso", HttpStatus.BAD_REQUEST)))
                .switchIfEmpty(Mono.just(request));
    }

    @Override
    public Flux<AccountResponse> findByCustomerId(String customerId) {
        log.info("Buscando todas las cuentas del cliente: {}", customerId);
        return repository.findByCustomerId(customerId)
                .map(mapper::toResponse);
    }

    @Override
    public Mono<AccountResponse> findById(String id) {
        return repository.findById(id)
                .map(mapper::toResponse)
                .switchIfEmpty(Mono.error(new CustomerException("Cuenta no encontrada", HttpStatus.NOT_FOUND)));
    }

    @Override
    public Mono<Void> updateState(String id, BigDecimal balance, Integer transactionCount) {
        log.info("Actualizando estado de cuenta ID: {}. Nuevo saldo: {}, Nuevo contador: {}", id, balance, transactionCount);

        return repository.findById(id)
                .switchIfEmpty(Mono.error(new AccountException("La cuenta con ID " + id + " no existe", HttpStatus.NOT_FOUND)))
                .flatMap(account -> {
                    account.setBalance(balance);
                    account.setTransactionCount(transactionCount);
                    return repository.save(account);
                })
                .doOnSuccess(v -> log.info("Estado de cuenta actualizado exitosamente para ID: {}", id))
                .then();
    }

    /**
     * Actualiza el saldo disponible de una cuenta bancaria.
     * Este método es invocado por el Transaction Service para reflejar depósitos o retiros.
     * * @param id Identificador único de la cuenta.
     * @param newBalance El nuevo saldo calculado tras la operación.
     * @return Mono<Void>
     */
    @Override
    public Mono<Void> updateBalance(String id, BigDecimal newBalance) {
        log.info("Sincronizando saldo de la cuenta {}. Nuevo saldo: {}", id, newBalance);

        return repository.findById(id)
                .switchIfEmpty(Mono.error(new AccountException("Cuenta no encontrada", HttpStatus.NOT_FOUND)))
                .flatMap(account -> {
                    account.setBalance(newBalance);
                    return repository.save(account);
                })
                .doOnSuccess(v -> log.info("Saldo actualizado exitosamente en BD para cuenta {}", id))
                .then();
    }

    private Mono<AccountRequest> validateRulesByCustomerType(CustomerExternalResponse customer,
                                                             AccountRequest request) {
        String type = request.type().toUpperCase();
        String profile = customer.type().toUpperCase();
        // Si es null, lo tratamos como "STANDARD" para que no rompa las comparaciones .equals()
        String subProfile = (customer.profile() != null) ? customer.profile().toUpperCase() : "STANDARD";

        log.info("Validando reglas: Tipo={}, Perfil={}, SubPerfil={}", type, profile, subProfile);

        // --- VALIDACIÓN DE NUEVOS PERFILES (VIP / PYME) ---
        if (subProfile.equals("VIP")) {
            if (!type.equals("SAVINGS")) {
                return Mono.error(new CustomerException("El perfil VIP solo permite cuentas de Ahorro", HttpStatus.BAD_REQUEST));
            }
            if (request.initialBalance().compareTo(MIN_BALANCE_VIP) < 0) {
                return Mono.error(new CustomerException("El perfil VIP requiere un monto mínimo de " + MIN_BALANCE_VIP, HttpStatus.BAD_REQUEST));
            }
            return checkCreditCardRequirement(customer.id(), request);
        }

        if (subProfile.equals("PYME")) {
            if (!type.equals("CURRENT")) {
                return Mono.error(new CustomerException("El perfil PYME solo permite cuentas Corrientes", HttpStatus.BAD_REQUEST));
            }
            return checkCreditCardRequirement(customer.id(), request);
        }

        // REGLAS PARA CLIENTE PERSONAL
        // Un cliente personal solo puede tener un máximo de una cuenta de ahorro, una
        // cuenta corriente o cuentas a plazo fijo.
        if (profile.equals("PERSONAL")) {
            return repository.findByCustomerId(customer.id())
                    .filter(acc -> acc.getType().equalsIgnoreCase(type))
                    .hasElements()
                    .flatMap(exists -> exists
                            ? Mono.error(new CustomerException("Cliente Personal ya posee una cuenta de tipo " + type,
                            HttpStatus.BAD_REQUEST))
                            : Mono.just(request));
        }

        // REGLAS PARA CLIENTE EMPRESARIAL (BUSINESS)
        // Un cliente empresarial no puede tener una cuenta de ahorro o de plazo fijo
        // pero sí múltiples cuentas corrientes.
        if (profile.equals("BUSINESS")) {
            // No puede tener ahorro ni plazo fijo
            if (type.equals("SAVINGS") || type.equals("FIXED_TERM")) {
                log.error("Validación fallida: Empresa intentando abrir cuenta de {}", type);
                return Mono.error(
                        new CustomerException("Un cliente empresarial no puede tener cuentas de Ahorro o Plazo Fijo",
                                HttpStatus.BAD_REQUEST));
            }
            // Puede tener múltiples cuentas corrientes (No hay restricción de conteo aquí)
            return Mono.just(request);
        }
        return Mono.just(request);
    }

    /**
     * Nuevo método para aplicar reglas de negocio sobre la entidad Account
     * sin afectar las validaciones existentes.
     */
    private Account applyBusinessRules(CustomerExternalResponse customer, AccountRequest request) {
        // 1. Convertimos el request a entidad y asignamos saldo
        Account entity = mapper.toEntity(request);
        entity.setBalance(request.initialBalance());

        String type = request.type().toUpperCase();
        //Si customer.profile() es null, usamos "STANDARD" para evitar el NPE
        String subProfile = (customer.profile() != null)
                ? customer.profile().toUpperCase()
                : "STANDARD";

        // --- LÓGICA DE COMISIÓN DE MANTENIMIENTO ---
        if (subProfile.equals("PYME") && type.equals("CURRENT")) {
            entity.setMaintenanceFee(BigDecimal.ZERO);
        }
        else if (subProfile.equals("VIP") && type.equals("SAVINGS")) {
            entity.setMaintenanceFee(BigDecimal.ZERO);
        }
        else if (type.equals("CURRENT")) {
            entity.setMaintenanceFee(new BigDecimal("10.00"));
        }
        else {
            entity.setMaintenanceFee(BigDecimal.ZERO);
        }

        // --- LÓGICA DE TRANSACCIONES COBRO MANTENIMIENTO---
        entity.setTransactionCount(0); // Inicia siempre en cero

        switch (type) {
            case "SAVINGS":
                entity.setMaxFreeTransactions(5);
                entity.setTransactionFeeAmount(new BigDecimal("2.50"));
                break;

            case "CURRENT":
                entity.setMaxFreeTransactions(10);
                entity.setTransactionFeeAmount(new BigDecimal("1.50"));
                break;

            case "FIXED_TERM":
                entity.setMaxFreeTransactions(1);
                entity.setTransactionFeeAmount(new BigDecimal("5.00"));
                break;

            default:
                log.warn("Tipo de cuenta desconocido: {}, aplicando valores por defecto (0)", type);
                entity.setMaxFreeTransactions(0);
                entity.setTransactionFeeAmount(BigDecimal.ZERO);
                break;
        }

        return entity;
    }

    private Mono<AccountRequest> checkCreditCardRequirement(String customerId, AccountRequest request) {
        return creditClient.getCreditsByCustomerId(customerId)
                .filter(credit -> credit.type().equalsIgnoreCase("CREDIT_CARD"))
                .hasElements()
                .flatMap(hasCard -> hasCard
                        ? Mono.just(request)
                        : Mono.error(new CustomerException("El perfil requiere contar con una tarjeta de crédito", HttpStatus.BAD_REQUEST)));
    }

    @Override
    public Mono<AccountResponse> findByAccountNumber(String accountNumber) {
        log.info("Buscando cuenta por número: {}", accountNumber);

        return repository.findByAccountNumber(accountNumber)
                .map(mapper::toResponse)
                .switchIfEmpty(Mono.error(new CustomerException(
                        "La cuenta número " + accountNumber + " no existe.",
                        HttpStatus.NOT_FOUND)));
    }
}