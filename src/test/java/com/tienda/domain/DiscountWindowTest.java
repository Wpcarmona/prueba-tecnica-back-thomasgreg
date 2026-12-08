package com.tienda.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.tienda.domain.model.DiscountWindow;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class DiscountWindowTest {

    private final DiscountWindow window = new DiscountWindow(
            LocalDateTime.of(2026, 12, 1, 0, 0), LocalDateTime.of(2026, 12, 31, 23, 59));

    @Test
    void containsAMomentInTheMiddle() {
        assertThat(window.contains(LocalDateTime.of(2026, 12, 15, 12, 0))).isTrue();
    }

    @Test
    void includesBothEdges() {
        assertThat(window.contains(window.startsAt())).isTrue();
        assertThat(window.contains(window.endsAt())).isTrue();
    }

    @Test
    void excludesMomentsOutside() {
        assertThat(window.contains(LocalDateTime.of(2026, 11, 30, 23, 59))).isFalse();
        assertThat(window.contains(LocalDateTime.of(2027, 1, 1, 0, 0))).isFalse();
    }
}
