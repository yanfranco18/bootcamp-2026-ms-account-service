package bootcamp.micro.account_service.client.impl;

import bootcamp.micro.account_service.client.CreditClient;
import bootcamp.micro.account_service.client.dto.CreditExternalResponse;
import bootcamp.micro.account_service.exception.CustomerException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
@Slf4j
@RequiredArgsConstructor
public class CreditClientImpl implements CreditClient {
    private final WebClient creditWebClient;

    @Override
    public Mono<CreditExternalResponse> getCreditById(String id) {
        return creditWebClient.get()
                .uri("/{id}", id)
                .retrieve()
                // Manejo de error si el crédito no existe en el otro micro
                .onStatus(status -> status.equals(HttpStatus.NOT_FOUND),
                        response -> Mono.error(new CustomerException("El crédito no existe en el sistema", HttpStatus.NOT_FOUND)))
                .bodyToMono(CreditExternalResponse.class)
                .doOnError(e -> log.error("Error al consultar Credit-Service: {}", e.getMessage()));
    }

    @Override
    public Flux<CreditExternalResponse> getCreditsByCustomerId(String customerId) {
        log.info("Consultando créditos para el cliente: {}", customerId);

        return creditWebClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/customer/{customerId}") // Asumiendo que tu Credit-Service tiene este endpoint
                        .build(customerId))
                .retrieve()
                // Si el cliente no tiene ningún crédito, el micro suele devolver 404 o lista vacía
                .onStatus(status -> status.equals(HttpStatus.NOT_FOUND),
                        response -> Mono.empty())
                .bodyToFlux(CreditExternalResponse.class)
                .doOnError(e -> log.error("Error al consultar lista de créditos: {}", e.getMessage()));
    }
}
