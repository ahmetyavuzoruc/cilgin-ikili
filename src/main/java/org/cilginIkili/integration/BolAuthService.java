package org.cilginIkili.integration;

import org.cilginIkili.integration.dto.BolTokenResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Instant;
import java.util.Objects;

@Service
public class BolAuthService {

    private final WebClient webClient;

    @Value("${bol.auth.client-id}")
    private String clientId;

    @Value("${bol.auth.client-secret}")
    private String clientSecret;

    @Value("${bol.auth.token-url:https://login.bol.com/token}")
    private String tokenUrl;

    private volatile String cachedToken;
    private volatile Instant expiresAt;

    public BolAuthService(WebClient.Builder builder) {
        this.webClient = builder.build();
    }

    public String getAccessToken() {
        if (cachedToken != null && expiresAt != null) {
            if (Instant.now().isBefore(expiresAt.minusSeconds(60))) {
                return cachedToken;
            }
        }

        BolTokenResponse res = webClient.post()
                .uri(tokenUrl)
                .headers(h -> h.setBasicAuth(clientId, clientSecret))
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .bodyValue("grant_type=client_credentials")
                .retrieve()
                .bodyToMono(BolTokenResponse.class)
                .block();

        Objects.requireNonNull(res, "Token response is null");
        cachedToken = res.accessToken();
        expiresAt = Instant.now().plusSeconds(res.expiresIn());

        return cachedToken;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }
}
