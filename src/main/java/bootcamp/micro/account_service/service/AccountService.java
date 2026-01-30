package bootcamp.micro.account_service.service;

import bootcamp.micro.account_service.controller.dto.AccountRequest;
import bootcamp.micro.account_service.controller.dto.AccountResponse;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;

public interface AccountService {
    Mono<AccountResponse> create(AccountRequest request);
    Flux<AccountResponse> findByCustomerId(String customerId);
    Mono<AccountResponse> findById(String id);
    // Método para sincronizar el saldo desde transacciones
    Mono<Void> updateBalance(String id, BigDecimal newBalance);
    // Método para sincronizar el saldo y comisiones desde transacciones
    Mono<Void> updateState(String id, BigDecimal balance, Integer transactionCount);

    Mono<AccountResponse> findByAccountNumber(String accountNumber);
}
