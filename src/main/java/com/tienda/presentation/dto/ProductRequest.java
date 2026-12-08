package com.tienda.presentation.dto;

import com.tienda.application.command.ProductCommand;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record ProductRequest(
        @NotBlank(message = "El nombre es obligatorio") String name,
        String description,
        @NotBlank(message = "La categoría es obligatoria") String category,
        @NotNull(message = "El precio es obligatorio")
        @DecimalMin(value = "0.01", message = "El precio debe ser mayor a 0") BigDecimal price,
        boolean active) {

    public ProductCommand toCommand() {
        return new ProductCommand(name, description, category, price, active);
    }
}
