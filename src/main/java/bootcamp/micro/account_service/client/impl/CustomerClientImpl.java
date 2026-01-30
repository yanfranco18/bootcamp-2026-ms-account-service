package bootcamp.micro.account_service.client.impl;

import bootcamp.micro.account_service.client.CustomerClient;
import bootcamp.micro.account_service.client.dto.CustomerExternalResponse;
import bootcamp.micro.account_service.exception.CustomerException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerClientImpl implements CustomerClient {

    private final WebClient customerWebClient;

    @Override
    public Mono<CustomerExternalResponse> getCustomerById(String id) {
        log.info("Consultando cliente externo con ID: {}", id);

        return customerWebClient.get()
                .uri("/{id}", id)
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, response -> {
                    log.error("Cliente no encontrado en el microservicio Customer: {}", id);
                    return Mono.error(new CustomerException("El cliente proporcionado no existe", HttpStatus.NOT_FOUND));
                })
                .onStatus(HttpStatusCode::is5xxServerError, response -> {
                    log.error("Error de servidor en microservicio Customer");
                    return Mono.error(new CustomerException("Servicio de clientes no disponible", HttpStatus.SERVICE_UNAVAILABLE));
                })
                .bodyToMono(CustomerExternalResponse.class);
    }
}
