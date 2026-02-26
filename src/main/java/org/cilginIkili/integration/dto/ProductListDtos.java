package org.cilginIkili.integration.dto;

import java.util.List;

public class ProductListDtos {

    public record ProductListRequest(
            String countryCode,   // "NL"
            String searchTerm,    // "kabel clip"
            String sort,          // "POPULARITY"
            Integer page          // 1.. (size 50)
    ) {}

    public record ProductListResponse(List<Product> products) {}

    public record Product(String title, List<ProductEan> eans) {}

    public record ProductEan(String ean) {}
}
