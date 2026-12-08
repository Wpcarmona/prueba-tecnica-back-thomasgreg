package com.tienda.domain.model;

import java.math.BigDecimal;

public record ProductFilter(String name, String category, BigDecimal minPrice, BigDecimal maxPrice, boolean onlyActive) {

    public static ProductFilter none() {
        return new ProductFilter(null, null, null, null, false);
    }
}
