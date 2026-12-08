package com.tienda.application.command;

import java.math.BigDecimal;

public record ProductCommand(String name, String description, String category, BigDecimal price, boolean active) {
}
