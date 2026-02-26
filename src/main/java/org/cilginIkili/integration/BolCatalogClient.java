package org.cilginIkili.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.cilginIkili.integration.dto.BolProductDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Component
public class BolCatalogClient {

    private final WebClient webClient;
    private final BolAuthService auth;
    private final ObjectMapper om = new ObjectMapper();

    @Value("${bol.api.base-url:https://api.bol.com}")
    private String baseUrl;

    public BolCatalogClient(WebClient.Builder builder, BolAuthService auth) {
        this.webClient = builder.build();
        this.auth = auth;
    }

    public List<BolProductDto> fetchTopProductsForCategory(String categoryCode, int limit) {

        String searchTerm = toSearchTerm(categoryCode);

        // products/list sayfa başına ~50 gibi düşün
        int pageSize = 50;
        int pages = Math.max(1, (int) Math.ceil(limit / (double) pageSize));

        List<BolProductDto> out = new ArrayList<>();

        for (int page = 1; page <= pages && out.size() < limit; page++) {
            String raw = rawProductList(searchTerm, page);

            if (raw == null || raw.isBlank()) break;

            try {
                JsonNode root = om.readTree(raw);

                // Burada JSON yapısı değişebilir; iki olası yolu deniyoruz:
                // 1) root.products (array)
                // 2) root.products.products (array)
                JsonNode products = root.path("products");
                if (products.isObject()) products = products.path("products");

                if (!products.isArray() || products.size() == 0) break;

                for (JsonNode p : products) {
                    if (out.size() >= limit) break;

                    String title = textOrNull(p, "title");
                    String ean = extractFirstEan(p);
                    if (ean == null) continue;

                    RatingInfo ri = fetchRating(ean);
                    BigDecimal price = fetchBestPrice(ean);

                    out.add(new BolProductDto(
                            ean,
                            title == null ? "" : title,
                            null,                 // brand: şimdilik boş
                            price,                // ✅ price geldi
                            ri.avg(),             // ✅ rating geldi
                            ri.count()            // ✅ reviewCount geldi
                    ));

                }

            } catch (Exception e) {
                throw new RuntimeException("Failed to parse products/list response: " + e.getMessage(), e);
            }
        }

        return out;
    }

    private String rawProductList(String searchTerm, int page) {
        var body = java.util.Map.of(
                "countryCode", "NL",
                "searchTerm", searchTerm,
                "sort", "POPULARITY",
                "page", page
        );

        return webClient.post()
                .uri(baseUrl + "/retailer/products/list")
                .contentType(MediaType.APPLICATION_JSON)
                .headers(h -> {
                    h.setBearerAuth(auth.getAccessToken());
                    h.add("Accept", "application/vnd.retailer.v10+json");
                })
                .bodyValue(body)
                .retrieve()
                .bodyToMono(String.class)
                .block();
    }

    private String toSearchTerm(String categoryCode) {
        return switch (categoryCode) {
            case "kabel_organisers" -> "kabel organiser";
            case "kabelclips" -> "kabel clip";
            case "kabelboxen" -> "kabel box";
            case "kabel_management_mix" -> "kabel clip"; // şimdilik
            default -> categoryCode;
        };
    }

    private String extractFirstEan(JsonNode productNode) {
        // olası yapılar:
        // - ean: "..."
        // - eans: ["..."]
        // - eans: [{ "ean": "..." }]
        if (productNode.hasNonNull("ean")) return productNode.get("ean").asText();

        JsonNode eans = productNode.path("eans");
        if (eans.isArray() && eans.size() > 0) {
            JsonNode first = eans.get(0);
            if (first.isTextual()) return first.asText();
            if (first.isObject() && first.hasNonNull("ean")) return first.get("ean").asText();
        }
        return null;
    }

    private String textOrNull(JsonNode node, String field) {
        JsonNode v = node.get(field);
        return (v != null && v.isTextual()) ? v.asText() : null;
    }

    private RatingInfo fetchRating(String ean) {
        String raw = webClient.get()
                .uri(baseUrl + "/retailer/products/{ean}/ratings", ean)
                .headers(h -> {
                    h.setBearerAuth(auth.getAccessToken());
                    h.add("Accept", "application/vnd.retailer.v10+json");
                })
                .retrieve()
                .bodyToMono(String.class)
                .block();

        try {
            JsonNode root = om.readTree(raw);
            JsonNode ratings = root.path("ratings");

            long total = 0;
            long weighted = 0;

            for (JsonNode r : ratings) {
                int star = r.path("rating").asInt();
                int count = r.path("count").asInt();
                total += count;
                weighted += (long) star * count;
            }

            double avg = total == 0 ? 0.0 : (double) weighted / (double) total;
            return new RatingInfo(avg, (int) total);

        } catch (Exception e) {
            return new RatingInfo(null, null);
        }
    }

    private BigDecimal fetchBestPrice(String ean) {
        String raw = webClient.get()
                .uri(baseUrl + "/retailer/products/{ean}/offers?country-code=NL&best-offer-only=true&condition=NEW", ean)
                .headers(h -> {
                    h.setBearerAuth(auth.getAccessToken());
                    h.add("Accept", "application/vnd.retailer.v10+json");
                })
                .retrieve()
                .bodyToMono(String.class)
                .block();

        try {
            JsonNode root = om.readTree(raw);
            return findFirstPrice(root);
        } catch (Exception e) {
            return null;
        }
    }


    private BigDecimal findFirstPrice(JsonNode node) {
        if (node == null) return null;

        if (node.isObject()) {
            var it = node.fields();
            while (it.hasNext()) {
                var f = it.next();
                String key = f.getKey().toLowerCase();
                JsonNode val = f.getValue();

                // Bazı response'larda "price" objedir (örn. {"amount": 12.99, "currency":"EUR"})
                if (key.contains("price")) {
                    if (val.isNumber()) return val.decimalValue();
                    if (val.isObject()) {
                        JsonNode amount = val.get("amount");
                        if (amount != null && amount.isNumber()) return amount.decimalValue();
                    }
                }

                BigDecimal nested = findFirstPrice(val);
                if (nested != null) return nested;
            }
        } else if (node.isArray()) {
            for (JsonNode item : node) {
                BigDecimal nested = findFirstPrice(item);
                if (nested != null) return nested;
            }
        }

        return null;
    }


    private record RatingInfo(Double avg, Integer count) {}

}
