package bootcamp.micro.account_service.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {

    @Value("${application.services.customer-url}")
    private String customerUrl;

    @Bean
    public WebClient customerWebClient(WebClient.Builder builder) {
        return builder.baseUrl(customerUrl).build();
    }

    @Bean
    public WebClient creditWebClient(WebClient.Builder builder, @Value("${application.services.credit-url}") String url) {
        return builder.baseUrl(url).build();
    }
}