package com.tienda.domain.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record Order(
        Long id,
        Long customerId,
        String customerName,
        LocalDateTime createdAt,
        boolean random,
        List<OrderItem> items,
        BigDecimal subtotal,
        List<AppliedDiscount> discounts,
        BigDecimal total) {
}
