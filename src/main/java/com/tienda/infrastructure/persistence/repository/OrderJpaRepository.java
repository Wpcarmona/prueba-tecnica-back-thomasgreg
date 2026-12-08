package com.tienda.infrastructure.persistence.repository;

import com.tienda.infrastructure.persistence.entity.OrderEntity;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface OrderJpaRepository extends JpaRepository<OrderEntity, Long> {

    interface TopSellingRow {
        Long getProductId();

        String getProductName();

        Long getUnitsSold();
    }

    interface FrequentCustomerRow {
        Long getCustomerId();

        String getCustomerName();

        Long getOrdersCount();
    }

    List<OrderEntity> findAllByOrderByCreatedAtDesc();

    List<OrderEntity> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    long countByCustomerId(Long customerId);

    @Query("""
            select i.productId as productId, i.productName as productName, sum(i.quantity) as unitsSold
            from OrderEntity o join o.items i
            group by i.productId, i.productName
            order by sum(i.quantity) desc
            """)
    List<TopSellingRow> topSelling(Pageable pageable);

    @Query("""
            select o.customerId as customerId, o.customerName as customerName, count(o) as ordersCount
            from OrderEntity o
            group by o.customerId, o.customerName
            order by count(o) desc
            """)
    List<FrequentCustomerRow> frequentCustomers(Pageable pageable);
}
