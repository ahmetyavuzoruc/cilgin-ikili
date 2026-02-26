package org.cilginIkili.web;

import org.cilginIkili.integration.BolAuthService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class AuthTestController {

    private final BolAuthService auth;

    public AuthTestController(BolAuthService auth) {
        this.auth = auth;
    }

    @GetMapping("/api/v1/test-token")
    public Map<String, Object> testToken() {
        String token = auth.getAccessToken();

        String preview = token.length() <= 10 ? token : token.substring(0, 10) + "...";

        return Map.of(
                "ok", true,
                "tokenPreview", preview,
                "expiresAt", auth.getExpiresAt()
        );
    }
}
