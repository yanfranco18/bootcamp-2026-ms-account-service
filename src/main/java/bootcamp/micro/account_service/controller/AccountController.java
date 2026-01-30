package bootcamp.micro.account_service.controller;

import bootcamp.micro.account_service.controller.dto.AccountRequest;
import bootcamp.micro.account_service.controller.dto.AccountResponse;
import bootcamp.micro.account_service.service.AccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import java.math.BigDecimal;

@Slf4j
@RestController
@RequestMapping("/api/v1/accounts")
@RequiredArgsConstructor
@Tag(name = "Account Controller", description = "API para la gestión de cuentas bancarias (Ahorro, Corriente, Plazo Fijo)")
public class AccountController {

    private final AccountService service;

    @Operation(
            summary = "Aperturar una nueva cuenta",
            description = "Crea una cuenta bancaria asociada a un cliente. Verifica condiciones como saldo mínimo y límites de movimientos."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Cuenta creada exitosamente"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos o cliente no cumple requisitos")
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<AccountResponse> create(@Valid @RequestBody AccountRequest request) {
        log.info("Request recibida para crear cuenta tipo {} para cliente {}", request.type(), request.customerId());
        return service.create(request);
    }

    @Operation(summary = "Listar cuentas por cliente", description = "Obtiene todas las cuentas bancarias pertenecientes a un ID de cliente.")
    @GetMapping("/customer/{customerId}")
    public Flux<AccountResponse> getByCustomerId(
            @Parameter(description = "Identificador único del cliente", example = "696f7f340dfc0fcf9a97ea4f")
            @PathVariable String customerId) {
        log.info("Request recibida para listar cuentas del cliente {}", customerId);
        return service.findByCustomerId(customerId);
    }

    @Operation(summary = "Obtener cuenta por ID", description = "Recupera los detalles de una cuenta bancaria específica.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Cuenta encontrada"),
            @ApiResponse(responseCode = "404", description = "La cuenta solicitada no existe")
    })
    @GetMapping("/{id}")
    public Mono<AccountResponse> getById(@PathVariable String id) {
        return service.findById(id);
    }

    @Operation(
            summary = "Actualizar saldo disponible",
            description = "Modifica el balance actual de la cuenta. Uso exclusivo para el Transaction Service tras depósitos o retiros."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Saldo actualizado con éxito"),
            @ApiResponse(responseCode = "404", description = "Cuenta no encontrada para actualizar")
    })
    @PatchMapping("/{id}/balance")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> updateBalance(
            @PathVariable String id,
            @Parameter(description = "Monto final del saldo tras la operación", example = "2500.00")
            @RequestParam BigDecimal amount) {
        log.info("Recibida solicitud PATCH para actualizar saldo de cuenta: {}", id);
        return service.updateBalance(id, amount);
    }

    @Operation(
            summary = "Actualizar estado completo (Saldo y Transacciones)",
            description = "Modifica simultáneamente el balance y el contador de transacciones. Utilizado por el Transaction Service para aplicar comisiones."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Estado de cuenta actualizado con éxito"),
            @ApiResponse(responseCode = "404", description = "Cuenta no encontrada para actualizar")
    })
    @PatchMapping("/{id}/state")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> updateState(
            @PathVariable String id,
            @Parameter(description = "Nuevo saldo calculado tras la transacción", example = "1500.50")
            @RequestParam BigDecimal balance,
            @Parameter(description = "Nuevo contador acumulado de transacciones", example = "6")
            @RequestParam Integer count) {

        log.info("Recibida solicitud PATCH para actualizar estado (balance y contador) de cuenta: {}", id);
        return service.updateState(id, balance, count);
    }

    @Operation(summary = "Buscar cuenta por número de cuenta bancaria")
    @GetMapping("/number/{accountNumber}")
    public Mono<AccountResponse> getByAccountNumber(@PathVariable String accountNumber) {
        log.info("Petición recibida para buscar cuenta nro: {}", accountNumber);
        return service.findByAccountNumber(accountNumber);
    }
}