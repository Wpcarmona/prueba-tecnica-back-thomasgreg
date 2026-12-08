package com.tienda.domain.model;

import java.math.BigDecimal;

public record Product(Long id, String name, String description, String category, BigDecimal price, boolean active) {
}
