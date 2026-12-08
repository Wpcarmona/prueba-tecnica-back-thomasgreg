package com.tienda.application.service;

import com.tienda.application.AuthenticatedUser;
import com.tienda.application.command.OrderLine;
import com.tienda.domain.exception.BusinessRuleException;
import com.tienda.domain.exception.NotFoundException;
import com.tienda.domain.model.AppliedDiscount;
import com.tienda.domain.model.DiscountWindow;
import com.tienda.domain.model.Order;
import com.tienda.domain.model.OrderItem;
import com.tienda.domain.model.Product;
import com.tienda.domain.port.InventoryRepository;
import com.tienda.domain.port.OrderRepository;
import com.tienda.domain.port.ProductRepository;
import com.tienda.domain.port.SettingsRepository;
import com.tienda.domain.service.DiscountCalculator;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private static final int MAX_RANDOM_PRODUCTS = 3;
    private static final int MAX_RANDOM_QUANTITY = 3;

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final InventoryRepository inventoryRepository;
    private final SettingsRepository settingsRepository;
    private final DiscountCalculator discountCalculator;
    private final AuditService auditService;
    private final Clock clock;
    private final RandomGenerator random;
    private final int frequentCustomerMinOrders;

    public OrderService(OrderRepository orderRepository, ProductRepository productRepository,
                        InventoryRepository inventoryRepository, SettingsRepository settingsRepository,
                        DiscountCalculator discountCalculator, AuditService auditService,
                        Clock clock, RandomGenerator random,
                        @Value("${store.frequent-customer-min-orders}") int frequentCustomerMinOrders) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.inventoryRepository = inventoryRepository;
        this.settingsRepository = settingsRepository;
        this.discountCalculator = discountCalculator;
        this.auditService = auditService;
        this.clock = clock;
        this.random = random;
        this.frequentCustomerMinOrders = frequentCustomerMinOrders;
    }

    // El administrador ve todos los pedidos, el cliente solo los suyos
    public List<Order> findAll(AuthenticatedUser actor) {
        return actor.isAdmin() ? orderRepository.findAll() : orderRepository.findByCustomerId(actor.id());
    }

    @Transactional
    public Order create(AuthenticatedUser actor, List<OrderLine> lines) {
        return place(actor, lines, false);
    }

    @Transactional
    public Order createRandom(AuthenticatedUser actor) {
        return place(actor, randomLines(), true);
    }

    private Order place(AuthenticatedUser actor, List<OrderLine> lines, boolean randomOrder) {
        if (lines == null || lines.isEmpty()) {
            throw new BusinessRuleException("El pedido debe tener al menos un producto");
        }

        List<OrderItem> items = mergeLines(lines).stream().map(this::toItem).toList();
        BigDecimal subtotal = items.stream().map(OrderItem::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);

        LocalDateTime now = LocalDateTime.now(clock);
        boolean insideWindow = settingsRepository.findDiscountWindow().map(window -> window.contains(now)).orElse(false);
        boolean frequentCustomer = orderRepository.countByCustomerId(actor.id()) >= frequentCustomerMinOrders;

        List<AppliedDiscount> discounts = discountCalculator.calculate(randomOrder, frequentCustomer, insideWindow);
        BigDecimal total = discountCalculator.apply(subtotal, discounts);

        items.forEach(this::discountStock);

        Order saved = orderRepository.save(new Order(null, actor.id(), actor.name(), now, randomOrder,
                items, subtotal, discounts, total));
        auditService.record(actor.name(), randomOrder ? "CREATE_RANDOM" : "CREATE", "ORDER", saved.id());
        return saved;
    }

    // Si el mismo producto viene en varias líneas, se suman las cantidades
    private List<OrderLine> mergeLines(List<OrderLine> lines) {
        Map<Long, Integer> quantities = new LinkedHashMap<>();
        for (OrderLine line : lines) {
            if (line.quantity() <= 0) {
                throw new BusinessRuleException("La cantidad debe ser mayor a 0");
            }
            quantities.merge(line.productId(), line.quantity(), Integer::sum);
        }
        return quantities.entrySet().stream().map(e -> new OrderLine(e.getKey(), e.getValue())).toList();
    }

    private OrderItem toItem(OrderLine line) {
        Product product = productRepository.findById(line.productId())
                .orElseThrow(() -> new NotFoundException("Producto " + line.productId() + " no encontrado"));

        if (!product.active()) {
            throw new BusinessRuleException("El producto \"" + product.name() + "\" no está disponible");
        }
        if (stockOf(product.id()) < line.quantity()) {
            throw new BusinessRuleException("No hay existencias suficientes de \"" + product.name() + "\"");
        }
        return new OrderItem(product.id(), product.name(), line.quantity(), product.price());
    }

    private void discountStock(OrderItem item) {
        inventoryRepository.save(item.productId(), stockOf(item.productId()) - item.quantity());
    }

    private int stockOf(Long productId) {
        return inventoryRepository.findByProductId(productId).map(item -> item.quantity()).orElse(0);
    }

    // Pedido aleatorio: de 1 a 3 productos activos con existencias, de 1 a 3 unidades cada uno
    private List<OrderLine> randomLines() {
        List<Product> candidates = new ArrayList<>(productRepository.findAllActive().stream()
                .filter(product -> stockOf(product.id()) > 0)
                .toList());

        if (candidates.isEmpty()) {
            throw new BusinessRuleException("No hay productos con existencias para un pedido aleatorio");
        }

        Collections.shuffle(candidates, random);
        int howMany = 1 + random.nextInt(Math.min(MAX_RANDOM_PRODUCTS, candidates.size()));

        return candidates.stream()
                .limit(howMany)
                .map(product -> {
                    int maxQuantity = Math.min(MAX_RANDOM_QUANTITY, stockOf(product.id()));
                    return new OrderLine(product.id(), 1 + random.nextInt(maxQuantity));
                })
                .toList();
    }
}
