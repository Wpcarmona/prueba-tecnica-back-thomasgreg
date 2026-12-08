package com.tienda.infrastructure.persistence.repository;

import com.tienda.infrastructure.persistence.entity.InventoryEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InventoryJpaRepository extends JpaRepository<InventoryEntity, Long> {

    // Inventario junto con el nombre del producto
    interface Row {
        Long getProductId();

        String getProductName();

        Integer getQuantity();
    }

    String ROW_QUERY = """
            select i.productId as productId, p.name as productName, i.quantity as quantity
            from InventoryEntity i, ProductEntity p
            where p.id = i.productId
            """;

    @Query(ROW_QUERY + " order by p.name")
    List<Row> findAllRows();

    @Query(ROW_QUERY + " and i.productId = :productId")
    Optional<Row> findRowByProductId(@Param("productId") Long productId);
}
