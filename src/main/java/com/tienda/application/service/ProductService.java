package com.tienda.application.service;

import com.tienda.application.AuthenticatedUser;
import com.tienda.application.command.ProductCommand;
import com.tienda.domain.exception.NotFoundException;
import com.tienda.domain.model.Product;
import com.tienda.domain.model.ProductFilter;
import com.tienda.domain.port.InventoryRepository;
import com.tienda.domain.port.ProductRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final InventoryRepository inventoryRepository;
    private final AuditService auditService;

    public ProductService(ProductRepository productRepository, InventoryRepository inventoryRepository,
                          AuditService auditService) {
        this.productRepository = productRepository;
        this.inventoryRepository = inventoryRepository;
        this.auditService = auditService;
    }

    public List<Product> search(ProductFilter filter) {
        return productRepository.search(filter);
    }

    @Transactional
    public Product create(ProductCommand command, AuthenticatedUser actor) {
        Product created = productRepository.save(toProduct(null, command));
        // Todo producto nuevo arranca con 0 existencias
        inventoryRepository.save(created.id(), 0);
        auditService.record(actor.name(), "CREATE", "PRODUCT", created.id());
        return created;
    }

    @Transactional
    public Product update(Long id, ProductCommand command, AuthenticatedUser actor) {
        if (productRepository.findById(id).isEmpty()) {
            throw new NotFoundException("Producto no encontrado");
        }
        Product updated = productRepository.save(toProduct(id, command));
        auditService.record(actor.name(), "UPDATE", "PRODUCT", id);
        return updated;
    }

    @Transactional
    public void delete(Long id, AuthenticatedUser actor) {
        if (productRepository.findById(id).isEmpty()) {
            throw new NotFoundException("Producto no encontrado");
        }
        productRepository.deleteById(id);
        auditService.record(actor.name(), "DELETE", "PRODUCT", id);
    }

    private Product toProduct(Long id, ProductCommand command) {
        String description = command.description() == null ? "" : command.description();
        return new Product(id, command.name(), description, command.category(), command.price(), command.active());
    }
}
