package bootcamp.micro.account_service.client;

import bootcamp.micro.account_service.client.dto.CreditExternalResponse;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface CreditClient {
    Mono<CreditExternalResponse> getCreditById(String id);
    Flux<CreditExternalResponse> getCreditsByCustomerId(String customerId);
}