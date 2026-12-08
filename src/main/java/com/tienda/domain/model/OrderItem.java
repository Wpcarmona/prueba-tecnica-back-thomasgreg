package com.tienda.domain.model;

import java.math.BigDecimal;

public record OrderItem(Long productId, String productName, int quantity, BigDecimal unitPrice) {

    public BigDecimal lineTotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}
