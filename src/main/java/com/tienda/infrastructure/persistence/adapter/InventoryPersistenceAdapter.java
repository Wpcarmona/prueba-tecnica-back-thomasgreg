package com.tienda.infrastructure.persistence.adapter;

import com.tienda.domain.model.InventoryItem;
import com.tienda.domain.port.InventoryRepository;
import com.tienda.infrastructure.persistence.entity.InventoryEntity;
import com.tienda.infrastructure.persistence.repository.InventoryJpaRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class InventoryPersistenceAdapter implements InventoryRepository {

    private final InventoryJpaRepository jpa;

    public InventoryPersistenceAdapter(InventoryJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public List<InventoryItem> findAll() {
        return jpa.findAllRows().stream().map(this::toDomain).toList();
    }

    @Override
    public Optional<InventoryItem> findByProductId(Long productId) {
        return jpa.findRowByProductId(productId).map(this::toDomain);
    }

    @Override
    public InventoryItem save(Long productId, int quantity) {
        jpa.saveAndFlush(new InventoryEntity(productId, quantity));
        return findByProductId(productId).orElseThrow();
    }

    private InventoryItem toDomain(InventoryJpaRepository.Row row) {
        return new InventoryItem(row.getProductId(), row.getProductName(), row.getQuantity());
    }
}
