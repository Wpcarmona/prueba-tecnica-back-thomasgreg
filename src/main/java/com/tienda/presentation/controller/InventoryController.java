package com.tienda.presentation.controller;

import com.tienda.application.AuthenticatedUser;
import com.tienda.application.service.InventoryService;
import com.tienda.domain.model.InventoryItem;
import com.tienda.presentation.dto.InventoryRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping
    public List<InventoryItem> findAll() {
        return inventoryService.findAll();
    }

    @PutMapping("/{productId}")
    public InventoryItem updateQuantity(@PathVariable Long productId, @Valid @RequestBody InventoryRequest request,
                                        @AuthenticationPrincipal AuthenticatedUser actor) {
        return inventoryService.updateQuantity(productId, request.quantity(), actor);
    }
}
