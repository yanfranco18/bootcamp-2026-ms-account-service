package bootcamp.micro.account_service.client;

import bootcamp.micro.account_service.client.dto.CustomerExternalResponse;
import reactor.core.publisher.Mono;

public interface CustomerClient {
    Mono<CustomerExternalResponse> getCustomerById(String id);
}
