package org.cilginIkili.integration.dto;

import java.math.BigDecimal;

public record BolProductDto(
        String ean,
        String title,
        String brand,
        BigDecimal price,
        Double rating,
        Integer reviewCount
) {}
