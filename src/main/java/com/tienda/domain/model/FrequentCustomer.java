package com.tienda.domain.model;

public record FrequentCustomer(Long customerId, String customerName, long ordersCount) {
}
