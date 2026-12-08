package com.tienda.presentation.dto;

import com.tienda.application.command.OrderLine;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record OrderRequest(
        @NotEmpty(message = "El pedido debe tener al menos un producto") @Valid List<Line> items) {

    public record Line(
            @NotNull(message = "El producto es obligatorio") Long productId,
            @Min(value = 1, message = "La cantidad debe ser mayor a 0") int quantity) {
    }

    public List<OrderLine> toLines() {
        return items.stream().map(line -> new OrderLine(line.productId(), line.quantity())).toList();
    }
}
