package com.tienda.application.service;

import com.tienda.application.AuthenticatedUser;
import com.tienda.domain.exception.BusinessRuleException;
import com.tienda.domain.exception.NotFoundException;
import com.tienda.domain.model.InventoryItem;
import com.tienda.domain.port.InventoryRepository;
import com.tienda.domain.port.ProductRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventoryService {

    private final InventoryRepository inventoryRepository;
    private final ProductRepository productRepository;
    private final AuditService auditService;

    public InventoryService(InventoryRepository inventoryRepository, ProductRepository productRepository,
                            AuditService auditService) {
        this.inventoryRepository = inventoryRepository;
        this.productRepository = productRepository;
        this.auditService = auditService;
    }

    public List<InventoryItem> findAll() {
        return inventoryRepository.findAll();
    }

    @Transactional
    public InventoryItem updateQuantity(Long productId, int quantity, AuthenticatedUser actor) {
        if (quantity < 0) {
            throw new BusinessRuleException("Las existencias no pueden ser negativas");
        }
        if (productRepository.findById(productId).isEmpty()) {
            throw new NotFoundException("Producto no encontrado");
        }
        InventoryItem updated = inventoryRepository.save(productId, quantity);
        auditService.record(actor.name(), "UPDATE", "INVENTORY", productId);
        return updated;
    }
}
