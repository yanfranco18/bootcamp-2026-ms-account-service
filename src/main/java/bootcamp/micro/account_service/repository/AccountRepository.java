package bootcamp.micro.account_service.repository;

import bootcamp.micro.account_service.repository.entity.Account;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Repository
public interface AccountRepository extends ReactiveMongoRepository<Account, String> {

    // Para validar que no se repita el número de cuenta al crear
    Mono<Account> findByAccountNumber(String accountNumber);

    // Para listar todas las cuentas de un cliente específico
    Flux<Account> findByCustomerId(String customerId);
}