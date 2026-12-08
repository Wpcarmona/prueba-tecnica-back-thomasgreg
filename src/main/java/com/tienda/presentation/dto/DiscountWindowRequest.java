package com.tienda.presentation.dto;

import com.tienda.domain.model.DiscountWindow;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public record DiscountWindowRequest(
        @NotNull(message = "La fecha inicial es obligatoria") LocalDateTime startsAt,
        @NotNull(message = "La fecha final es obligatoria") LocalDateTime endsAt) {

    public DiscountWindow toDomain() {
        return new DiscountWindow(startsAt, endsAt);
    }
}
