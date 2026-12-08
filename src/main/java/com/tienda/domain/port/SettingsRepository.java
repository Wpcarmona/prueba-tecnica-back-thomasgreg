package com.tienda.domain.port;

import com.tienda.domain.model.DiscountWindow;
import java.util.Optional;

public interface SettingsRepository {
    Optional<DiscountWindow> findDiscountWindow();

    DiscountWindow saveDiscountWindow(DiscountWindow window);
}
