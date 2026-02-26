package org.cilginIkili.web;

import org.cilginIkili.integration.BolRetailerClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class BolApiTestController {

    private final BolRetailerClient client;

    public BolApiTestController(BolRetailerClient client) {
        this.client = client;
    }

    @GetMapping("/api/v1/test-orders")
    public Map<String, Object> testOrders() {
        String raw = client.getOrdersRaw();
        return Map.of("ok", true, "raw", raw);
    }
}
