package com.tienda.presentation.controller;

import com.tienda.application.AuthenticatedUser;
import com.tienda.application.service.OrderService;
import com.tienda.domain.model.Order;
import com.tienda.presentation.dto.OrderRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public List<Order> findAll(@AuthenticationPrincipal AuthenticatedUser actor) {
        return orderService.findAll(actor);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Order create(@Valid @RequestBody OrderRequest request, @AuthenticationPrincipal AuthenticatedUser actor) {
        return orderService.create(actor, request.toLines());
    }

    @PostMapping("/random")
    @ResponseStatus(HttpStatus.CREATED)
    public Order createRandom(@AuthenticationPrincipal AuthenticatedUser actor) {
        return orderService.createRandom(actor);
    }
}
