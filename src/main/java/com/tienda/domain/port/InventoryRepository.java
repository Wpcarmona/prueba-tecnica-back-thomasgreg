package com.tienda.domain.port;

import com.tienda.domain.model.InventoryItem;
import java.util.List;
import java.util.Optional;

public interface InventoryRepository {
    List<InventoryItem> findAll();

    Optional<InventoryItem> findByProductId(Long productId);

    // Crea o actualiza las existencias de un producto
    InventoryItem save(Long productId, int quantity);
}
