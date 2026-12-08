package com.tienda.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tienda.application.command.OrderLine;
import com.tienda.application.service.AuditService;
import com.tienda.application.service.OrderService;
import com.tienda.domain.exception.BusinessRuleException;
import com.tienda.domain.exception.NotFoundException;
import com.tienda.domain.model.DiscountWindow;
import com.tienda.domain.model.InventoryItem;
import com.tienda.domain.model.Order;
import com.tienda.domain.model.Product;
import com.tienda.domain.model.Role;
import com.tienda.domain.port.InventoryRepository;
import com.tienda.domain.port.OrderRepository;
import com.tienda.domain.port.ProductRepository;
import com.tienda.domain.port.SettingsRepository;
import com.tienda.domain.service.DiscountCalculator;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OrderServiceTest {

    // "Hoy" en las pruebas: 8 de diciembre de 2026 a las 15:00
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-08T15:00:00Z"), ZoneOffset.UTC);
    private static final AuthenticatedUser CUSTOMER = new AuthenticatedUser(10L, "Cliente", Role.CUSTOMER);
    private static final AuthenticatedUser ADMIN = new AuthenticatedUser(1L, "Admin", Role.ADMIN);

    private static final DiscountWindow INSIDE =
            new DiscountWindow(LocalDateTime.of(2026, 12, 1, 0, 0), LocalDateTime.of(2026, 12, 31, 23, 59));
    private static final DiscountWindow OUTSIDE =
            new DiscountWindow(LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2026, 1, 31, 23, 59));

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private ProductRepository productRepository;
    @Mock
    private InventoryRepository inventoryRepository;
    @Mock
    private SettingsRepository settingsRepository;
    @Mock
    private AuditService auditService;

    private OrderService service;

    @BeforeEach
    void setUp() {
        service = new OrderService(orderRepository, productRepository, inventoryRepository, settingsRepository,
                new DiscountCalculator(), auditService, CLOCK, new Random(7), 3);

        // Producto 1: $100 con 10 en stock. Producto 2: $50 con 5 en stock.
        givenProduct(1L, "Teclado", "100.00", true, 10);
        givenProduct(2L, "Mouse", "50.00", true, 5);

        when(productRepository.findAllActive()).thenReturn(List.of(
                new Product(1L, "Teclado", "", "General", new BigDecimal("100.00"), true),
                new Product(2L, "Mouse", "", "General", new BigDecimal("50.00"), true)));

        when(settingsRepository.findDiscountWindow()).thenReturn(Optional.of(OUTSIDE));
        when(orderRepository.countByCustomerId(CUSTOMER.id())).thenReturn(0L);
        when(orderRepository.save(any(Order.class))).thenAnswer(call -> {
            Order o = call.getArgument(0);
            return new Order(99L, o.customerId(), o.customerName(), o.createdAt(), o.random(), o.items(),
                    o.subtotal(), o.discounts(), o.total());
        });
    }

    private void givenProduct(Long id, String name, String price, boolean active, int stock) {
        when(productRepository.findById(id))
                .thenReturn(Optional.of(new Product(id, name, "", "General", new BigDecimal(price), active)));
        when(inventoryRepository.findByProductId(id)).thenReturn(Optional.of(new InventoryItem(id, name, stock)));
    }

    @Test
    @DisplayName("Un pedido fuera del rango de fechas no tiene descuento")
    void noDiscountOutsideWindow() {
        Order order = service.create(CUSTOMER, List.of(new OrderLine(1L, 2)));

        assertThat(order.subtotal()).isEqualByComparingTo("200.00");
        assertThat(order.discounts()).isEmpty();
        assertThat(order.total()).isEqualByComparingTo("200.00");
        assertThat(order.random()).isFalse();
    }

    @Test
    @DisplayName("Dentro del rango de fechas el pedido recibe 10%")
    void tenPercentInsideWindow() {
        when(settingsRepository.findDiscountWindow()).thenReturn(Optional.of(INSIDE));

        Order order = service.create(CUSTOMER, List.of(new OrderLine(1L, 2)));

        assertThat(order.discounts()).hasSize(1);
        assertThat(order.discounts().get(0).percent()).isEqualTo(10);
        assertThat(order.total()).isEqualByComparingTo("180.00");
    }

    @Test
    @DisplayName("Si no hay rango configurado no se aplica descuento")
    void noWindowConfigured() {
        when(settingsRepository.findDiscountWindow()).thenReturn(Optional.empty());

        Order order = service.create(CUSTOMER, List.of(new OrderLine(1L, 1)));

        assertThat(order.discounts()).isEmpty();
    }

    @Test
    @DisplayName("Un cliente con 3 pedidos previos recibe 5% adicional")
    void frequentCustomerDiscount() {
        when(orderRepository.countByCustomerId(CUSTOMER.id())).thenReturn(3L);

        Order order = service.create(CUSTOMER, List.of(new OrderLine(1L, 2)));

        assertThat(order.discounts()).extracting("percent").containsExactly(5);
        assertThat(order.total()).isEqualByComparingTo("190.00");
    }

    @Test
    @DisplayName("Con 2 pedidos previos todavía no es cliente frecuente")
    void notYetFrequent() {
        when(orderRepository.countByCustomerId(CUSTOMER.id())).thenReturn(2L);

        Order order = service.create(CUSTOMER, List.of(new OrderLine(1L, 1)));

        assertThat(order.discounts()).isEmpty();
    }

    @Test
    @DisplayName("Rango + cliente frecuente: 10% + 5%")
    void windowAndFrequent() {
        when(settingsRepository.findDiscountWindow()).thenReturn(Optional.of(INSIDE));
        when(orderRepository.countByCustomerId(CUSTOMER.id())).thenReturn(5L);

        Order order = service.create(CUSTOMER, List.of(new OrderLine(1L, 2)));

        assertThat(order.discounts()).extracting("percent").containsExactly(10, 5);
        assertThat(order.total()).isEqualByComparingTo("170.00");
    }

    @Test
    @DisplayName("El pedido aleatorio dentro del rango recibe 50%")
    void randomOrderHalfPrice() {
        when(settingsRepository.findDiscountWindow()).thenReturn(Optional.of(INSIDE));

        Order order = service.createRandom(CUSTOMER);

        assertThat(order.random()).isTrue();
        assertThat(order.discounts()).extracting("percent").containsExactly(50);
        assertThat(order.total()).isEqualByComparingTo(order.subtotal().divide(new BigDecimal(2)));
    }

    @Test
    @DisplayName("El pedido aleatorio fuera del rango no tiene descuento")
    void randomOrderOutsideWindow() {
        Order order = service.createRandom(CUSTOMER);

        assertThat(order.random()).isTrue();
        assertThat(order.discounts()).isEmpty();
    }

    @Test
    @DisplayName("El pedido aleatorio respeta las existencias y trae al menos un producto")
    void randomOrderRespectsStock() {
        when(productRepository.findAllActive()).thenReturn(List.of(
                new Product(1L, "Teclado", "", "General", new BigDecimal("100.00"), true),
                new Product(2L, "Mouse", "", "General", new BigDecimal("50.00"), true)));

        Order order = service.createRandom(CUSTOMER);

        assertThat(order.items()).isNotEmpty().hasSizeLessThanOrEqualTo(2);
        assertThat(order.items()).allSatisfy(item -> {
            assertThat(item.quantity()).isBetween(1, 3);
            assertThat(item.quantity()).isLessThanOrEqualTo(item.productId() == 1L ? 10 : 5);
        });
    }

    @Test
    @DisplayName("El pedido aleatorio ignora productos sin existencias")
    void randomOrderSkipsOutOfStock() {
        givenProduct(2L, "Mouse", "50.00", true, 0);
        when(productRepository.findAllActive()).thenReturn(List.of(
                new Product(1L, "Teclado", "", "General", new BigDecimal("100.00"), true),
                new Product(2L, "Mouse", "", "General", new BigDecimal("50.00"), true)));

        Order order = service.createRandom(CUSTOMER);

        assertThat(order.items()).extracting("productId").containsOnly(1L);
    }

    @Test
    @DisplayName("El pedido aleatorio falla si no hay nada con existencias")
    void randomOrderWithoutStock() {
        when(productRepository.findAllActive()).thenReturn(List.of());

        assertThatThrownBy(() -> service.createRandom(CUSTOMER)).isInstanceOf(BusinessRuleException.class);
        verify(orderRepository, never()).save(any());
    }

    @Test
    @DisplayName("Al crear el pedido se descuentan las existencias")
    void stockIsDiscounted() {
        service.create(CUSTOMER, List.of(new OrderLine(1L, 3), new OrderLine(2L, 5)));

        verify(inventoryRepository).save(1L, 7);
        verify(inventoryRepository).save(2L, 0);
    }

    @Test
    @DisplayName("Si no alcanza el stock se rechaza el pedido y no se guarda nada")
    void insufficientStock() {
        assertThatThrownBy(() -> service.create(CUSTOMER, List.of(new OrderLine(2L, 6))))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Mouse");

        verify(orderRepository, never()).save(any());
        verify(inventoryRepository, never()).save(anyLong(), org.mockito.ArgumentMatchers.anyInt());
    }

    @Test
    @DisplayName("No se pueden pedir productos inactivos")
    void inactiveProduct() {
        givenProduct(3L, "Antiguo", "10.00", false, 5);

        assertThatThrownBy(() -> service.create(CUSTOMER, List.of(new OrderLine(3L, 1))))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Antiguo");
    }

    @Test
    @DisplayName("Un producto que no existe devuelve NotFound")
    void unknownProduct() {
        when(productRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(CUSTOMER, List.of(new OrderLine(404L, 1))))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("Un pedido sin productos se rechaza")
    void emptyOrder() {
        assertThatThrownBy(() -> service.create(CUSTOMER, List.of())).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    @DisplayName("Una cantidad en cero o negativa se rechaza")
    void invalidQuantity() {
        assertThatThrownBy(() -> service.create(CUSTOMER, List.of(new OrderLine(1L, 0))))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    @DisplayName("Las líneas repetidas del mismo producto se suman")
    void duplicatedLinesAreMerged() {
        Order order = service.create(CUSTOMER, List.of(new OrderLine(1L, 2), new OrderLine(1L, 3)));

        assertThat(order.items()).hasSize(1);
        assertThat(order.items().get(0).quantity()).isEqualTo(5);
        assertThat(order.subtotal()).isEqualByComparingTo("500.00");
    }

    @Test
    @DisplayName("El pedido guarda el nombre del cliente y deja rastro en la auditoría")
    void auditAndCustomerName() {
        service.create(CUSTOMER, List.of(new OrderLine(1L, 1)));

        verify(auditService).record("Cliente", "CREATE", "ORDER", 99L);
    }

    @Test
    @DisplayName("El administrador ve todos los pedidos")
    void adminSeesAll() {
        service.findAll(ADMIN);

        verify(orderRepository).findAll();
        verify(orderRepository, never()).findByCustomerId(anyLong());
    }

    @Test
    @DisplayName("El cliente solo ve sus pedidos")
    void customerSeesOwn() {
        service.findAll(CUSTOMER);

        verify(orderRepository).findByCustomerId(10L);
        verify(orderRepository, never()).findAll();
    }
}
