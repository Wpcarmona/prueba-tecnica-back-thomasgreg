package com.tienda.presentation.controller;

import com.tienda.application.AuthenticatedUser;
import com.tienda.application.service.SettingsService;
import com.tienda.domain.model.DiscountWindow;
import com.tienda.presentation.dto.DiscountWindowRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/settings")
public class SettingsController {

    private final SettingsService settingsService;

    public SettingsController(SettingsService settingsService) {
        this.settingsService = settingsService;
    }

    @GetMapping("/discount-window")
    public DiscountWindow getDiscountWindow() {
        return settingsService.getDiscountWindow();
    }

    @PutMapping("/discount-window")
    public DiscountWindow saveDiscountWindow(@Valid @RequestBody DiscountWindowRequest request,
                                             @AuthenticationPrincipal AuthenticatedUser actor) {
        return settingsService.saveDiscountWindow(request.toDomain(), actor);
    }
}
