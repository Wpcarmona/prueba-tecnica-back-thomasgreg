package com.tienda.infrastructure.persistence.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "discount_window")
@Getter
@Setter
@NoArgsConstructor
public class DiscountWindowEntity {

    // Siempre hay una sola fila, con este id
    public static final int SINGLE_ID = 1;

    @Id
    private Integer id = SINGLE_ID;

    private LocalDateTime startsAt;
    private LocalDateTime endsAt;
}
