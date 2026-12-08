package com.tienda.infrastructure.persistence.adapter;

import com.tienda.domain.model.AppliedDiscount;
import com.tienda.domain.model.FrequentCustomer;
import com.tienda.domain.model.Order;
import com.tienda.domain.model.OrderItem;
import com.tienda.domain.model.TopSellingProduct;
import com.tienda.domain.port.OrderRepository;
import com.tienda.infrastructure.persistence.entity.DiscountEmbeddable;
import com.tienda.infrastructure.persistence.entity.OrderEntity;
import com.tienda.infrastructure.persistence.entity.OrderItemEntity;
import com.tienda.infrastructure.persistence.repository.OrderJpaRepository;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

@Repository
public class OrderPersistenceAdapter implements OrderRepository {

    private final OrderJpaRepository jpa;

    public OrderPersistenceAdapter(OrderJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Order save(Order order) {
        return toDomain(jpa.save(toEntity(order)));
    }

    @Override
    public List<Order> findAll() {
        return jpa.findAllByOrderByCreatedAtDesc().stream().map(this::toDomain).toList();
    }

    @Override
    public List<Order> findByCustomerId(Long customerId) {
        return jpa.findByCustomerIdOrderByCreatedAtDesc(customerId).stream().map(this::toDomain).toList();
    }

    @Override
    public long countByCustomerId(Long customerId) {
        return jpa.countByCustomerId(customerId);
    }

    @Override
    public List<TopSellingProduct> topSellingProducts(int limit) {
        return jpa.topSelling(PageRequest.of(0, limit)).stream()
                .map(row -> new TopSellingProduct(row.getProductId(), row.getProductName(), row.getUnitsSold()))
                .toList();
    }

    @Override
    public List<FrequentCustomer> frequentCustomers(int limit) {
        return jpa.frequentCustomers(PageRequest.of(0, limit)).stream()
                .map(row -> new FrequentCustomer(row.getCustomerId(), row.getCustomerName(), row.getOrdersCount()))
                .toList();
    }

    private OrderEntity toEntity(Order order) {
        OrderEntity entity = new OrderEntity();
        entity.setCustomerId(order.customerId());
        entity.setCustomerName(order.customerName());
        entity.setCreatedAt(order.createdAt());
        entity.setRandom(order.random());
        entity.setSubtotal(order.subtotal());
        entity.setTotal(order.total());

        for (OrderItem item : order.items()) {
            OrderItemEntity itemEntity = new OrderItemEntity();
            itemEntity.setProductId(item.productId());
            itemEntity.setProductName(item.productName());
            itemEntity.setQuantity(item.quantity());
            itemEntity.setUnitPrice(item.unitPrice());
            entity.getItems().add(itemEntity);
        }
        for (AppliedDiscount discount : order.discounts()) {
            entity.getDiscounts().add(new DiscountEmbeddable(discount.reason(), discount.percent()));
        }
        return entity;
    }

    private Order toDomain(OrderEntity entity) {
        List<OrderItem> items = entity.getItems().stream()
                .map(i -> new OrderItem(i.getProductId(), i.getProductName(), i.getQuantity(), i.getUnitPrice()))
                .toList();
        List<AppliedDiscount> discounts = entity.getDiscounts().stream()
                .map(d -> new AppliedDiscount(d.getReason(), d.getPercent()))
                .toList();

        return new Order(entity.getId(), entity.getCustomerId(), entity.getCustomerName(), entity.getCreatedAt(),
                entity.isRandom(), items, entity.getSubtotal(), discounts, entity.getTotal());
    }
}
