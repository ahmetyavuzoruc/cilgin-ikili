package org.cilginIkili.integration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

@Component
public class BolRetailerClient {

    private final WebClient webClient;
    private final BolAuthService auth;

    @Value("${bol.api.base-url}")
    private String baseUrl;

    public BolRetailerClient(WebClient.Builder builder, BolAuthService auth) {
        this.webClient = builder.build();
        this.auth = auth;
    }

    public String getOrdersRaw() {
        // Basit test: orders endpoint
        return webClient.get()
                .uri(baseUrl + "/orders")
                .headers(h -> {
                    h.setBearerAuth(auth.getAccessToken());
                    h.add("Accept", "application/vnd.retailer.v10+json");
                })
                .retrieve()
                .bodyToMono(String.class)
                .block();
    }
}
