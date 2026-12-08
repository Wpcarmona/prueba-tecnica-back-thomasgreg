package com.tienda.infrastructure.persistence.adapter;

import com.tienda.domain.model.DiscountWindow;
import com.tienda.domain.port.SettingsRepository;
import com.tienda.infrastructure.persistence.entity.DiscountWindowEntity;
import com.tienda.infrastructure.persistence.repository.DiscountWindowJpaRepository;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class SettingsPersistenceAdapter implements SettingsRepository {

    private final DiscountWindowJpaRepository jpa;

    public SettingsPersistenceAdapter(DiscountWindowJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<DiscountWindow> findDiscountWindow() {
        return jpa.findById(DiscountWindowEntity.SINGLE_ID)
                .map(entity -> new DiscountWindow(entity.getStartsAt(), entity.getEndsAt()));
    }

    @Override
    public DiscountWindow saveDiscountWindow(DiscountWindow window) {
        DiscountWindowEntity entity = new DiscountWindowEntity();
        entity.setStartsAt(window.startsAt());
        entity.setEndsAt(window.endsAt());
        jpa.save(entity);
        return window;
    }
}
