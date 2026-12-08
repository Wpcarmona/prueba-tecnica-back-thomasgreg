package com.tienda.domain.model;

import java.time.LocalDateTime;

public record DiscountWindow(LocalDateTime startsAt, LocalDateTime endsAt) {

    // Los extremos cuentan como dentro del rango
    public boolean contains(LocalDateTime moment) {
        return !moment.isBefore(startsAt) && !moment.isAfter(endsAt);
    }
}
