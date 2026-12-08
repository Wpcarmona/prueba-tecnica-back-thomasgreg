package com.tienda.domain.port;

import com.tienda.domain.model.FrequentCustomer;
import com.tienda.domain.model.Order;
import com.tienda.domain.model.TopSellingProduct;
import java.util.List;

public interface OrderRepository {
    Order save(Order order);

    List<Order> findAll();

    List<Order> findByCustomerId(Long customerId);

    long countByCustomerId(Long customerId);

    List<TopSellingProduct> topSellingProducts(int limit);

    List<FrequentCustomer> frequentCustomers(int limit);
}
