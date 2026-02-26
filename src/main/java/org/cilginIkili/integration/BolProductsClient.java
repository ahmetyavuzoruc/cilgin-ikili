package org.cilginIkili.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.cilginIkili.integration.dto.ProductListDtos.ProductListRequest;
import org.cilginIkili.integration.dto.ProductListDtos.ProductListResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.math.BigDecimal;

@Component
public class BolProductsClient {

    private final WebClient webClient;
    private final BolAuthService auth;
    private final ObjectMapper om = new ObjectMapper();

    @Value("${bol.api.base-url}")
    private String baseUrl;

    public BolProductsClient(WebClient.Builder builder, BolAuthService auth) {
        this.webClient = builder.build();
        this.auth = auth;
    }

    public ProductListResponse getProductList(String countryCode, String searchTerm, int page, String sort) {
        var body = new ProductListRequest(countryCode, searchTerm, sort, page);

        return webClient.post()
                .uri(baseUrl + "/retailer/products/list")
                .contentType(MediaType.APPLICATION_JSON)
                .headers(h -> {
                    h.setBearerAuth(auth.getAccessToken());
                    h.add("Accept", "application/vnd.retailer.v10+json");
                })
                .bodyValue(body)
                .retrieve()
                .bodyToMono(ProductListResponse.class)
                .block();
    }

    /** ratings: { "ratings": [ { "rating":4, "count":30 }, ... ] } */
    public RatingInfo getRatingInfo(String ean) {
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
            return new RatingInfo(0.0, 0);
        }
    }

    /** Offers endpoint büyük JSON dönebilir; şimdilik “best offer price”ı basitçe çıkarıyoruz */
    public BigDecimal getBestOfferPriceNL(String ean) {
        String raw = webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path(baseUrl + "/retailer/products/{ean}/offers")
                        .queryParam("country-code", "NL")
                        .queryParam("best-offer-only", true)
                        .queryParam("condition", "NEW")
                        .build(ean))
                .headers(h -> {
                    h.setBearerAuth(auth.getAccessToken());
                    h.add("Accept", "application/vnd.retailer.v10+json");
                })
                .retrieve()
                .bodyToMono(String.class)
                .block();

        try {
            JsonNode root = om.readTree(raw);

            // Bu alan isimleri response’a göre değişebilir.
            // O yüzden “price” geçen ilk sayısal alanı yakalamaya çalışıyoruz (basit yaklaşım).
            BigDecimal price = findFirstPrice(root);
            return price;

        } catch (Exception e) {
            return null;
        }
    }

    private BigDecimal findFirstPrice(JsonNode node) {
        if (node == null) return null;

        if (node.isObject()) {
            var fields = node.fields();
            while (fields.hasNext()) {
                var f = fields.next();
                String key = f.getKey().toLowerCase();
                JsonNode val = f.getValue();

                if ((key.contains("price") || key.contains("unitprice")) && val.isNumber()) {
                    return val.decimalValue();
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

    public record RatingInfo(double avgRating, int reviewCount) {}
}
