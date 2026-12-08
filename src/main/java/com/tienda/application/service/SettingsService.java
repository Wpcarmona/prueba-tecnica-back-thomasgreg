package com.tienda.application.service;

import com.tienda.application.AuthenticatedUser;
import com.tienda.domain.exception.BusinessRuleException;
import com.tienda.domain.model.DiscountWindow;
import com.tienda.domain.port.SettingsRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SettingsService {

    private final SettingsRepository settingsRepository;
    private final AuditService auditService;
    private final Clock clock;

    public SettingsService(SettingsRepository settingsRepository, AuditService auditService, Clock clock) {
        this.settingsRepository = settingsRepository;
        this.auditService = auditService;
        this.clock = clock;
    }

    // Si nunca se configuró, se devuelve un rango vacío (no aplica descuento)
    public DiscountWindow getDiscountWindow() {
        return settingsRepository.findDiscountWindow().orElseGet(() -> {
            LocalDateTime now = LocalDateTime.now(clock);
            return new DiscountWindow(now, now);
        });
    }

    @Transactional
    public DiscountWindow saveDiscountWindow(DiscountWindow window, AuthenticatedUser actor) {
        if (!window.endsAt().isAfter(window.startsAt())) {
            throw new BusinessRuleException("La fecha final debe ser posterior a la inicial");
        }
        DiscountWindow saved = settingsRepository.saveDiscountWindow(window);
        auditService.record(actor.name(), "UPDATE", "DISCOUNT_WINDOW", null);
        return saved;
    }
}
