package com.tienda.application.service;

import com.tienda.domain.model.FrequentCustomer;
import com.tienda.domain.model.Product;
import com.tienda.domain.model.ProductFilter;
import com.tienda.domain.model.TopSellingProduct;
import com.tienda.domain.port.OrderRepository;
import com.tienda.domain.port.ProductRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ReportService {

    private static final int TOP_SIZE = 5;

    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;

    public ReportService(ProductRepository productRepository, OrderRepository orderRepository) {
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
    }

    public List<Product> activeProducts() {
        return productRepository.search(new ProductFilter(null, null, null, null, true));
    }

    public List<TopSellingProduct> topSellingProducts() {
        return orderRepository.topSellingProducts(TOP_SIZE);
    }

    public List<FrequentCustomer> frequentCustomers() {
        return orderRepository.frequentCustomers(TOP_SIZE);
    }
}
