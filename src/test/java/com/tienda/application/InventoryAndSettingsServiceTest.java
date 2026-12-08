package com.tienda.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tienda.application.service.AuditService;
import com.tienda.application.service.InventoryService;
import com.tienda.application.service.ReportService;
import com.tienda.application.service.SettingsService;
import com.tienda.domain.exception.BusinessRuleException;
import com.tienda.domain.exception.NotFoundException;
import com.tienda.domain.model.DiscountWindow;
import com.tienda.domain.model.InventoryItem;
import com.tienda.domain.model.Product;
import com.tienda.domain.model.ProductFilter;
import com.tienda.domain.model.Role;
import com.tienda.domain.port.InventoryRepository;
import com.tienda.domain.port.OrderRepository;
import com.tienda.domain.port.ProductRepository;
import com.tienda.domain.port.SettingsRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class InventoryAndSettingsServiceTest {

    private static final AuthenticatedUser ADMIN = new AuthenticatedUser(1L, "Admin", Role.ADMIN);
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-08T15:00:00Z"), ZoneOffset.UTC);

    @Mock
    private InventoryRepository inventoryRepository;
    @Mock
    private ProductRepository productRepository;
    @Mock
    private SettingsRepository settingsRepository;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private AuditService auditService;

    // ---- Inventario ----

    @Test
    @DisplayName("Actualiza las existencias de un producto y registra auditoría")
    void updateQuantity() {
        InventoryService service = new InventoryService(inventoryRepository, productRepository, auditService);
        when(productRepository.findById(1L))
                .thenReturn(Optional.of(new Product(1L, "Mouse", "", "X", BigDecimal.TEN, true)));
        when(inventoryRepository.save(1L, 25)).thenReturn(new InventoryItem(1L, "Mouse", 25));

        InventoryItem updated = service.updateQuantity(1L, 25, ADMIN);

        assertThat(updated.quantity()).isEqualTo(25);
        verify(auditService).record("Admin", "UPDATE", "INVENTORY", 1L);
    }

    @Test
    @DisplayName("Las existencias no pueden ser negativas")
    void negativeQuantity() {
        InventoryService service = new InventoryService(inventoryRepository, productRepository, auditService);

        assertThatThrownBy(() -> service.updateQuantity(1L, -1, ADMIN)).isInstanceOf(BusinessRuleException.class);
        verify(inventoryRepository, never()).save(any(), org.mockito.ArgumentMatchers.anyInt());
    }

    @Test
    @DisplayName("No se actualiza el inventario de un producto que no existe")
    void unknownProduct() {
        InventoryService service = new InventoryService(inventoryRepository, productRepository, auditService);
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateQuantity(99L, 5, ADMIN)).isInstanceOf(NotFoundException.class);
    }

    // ---- Rango de descuento ----

    @Test
    @DisplayName("Guarda un rango de descuento válido")
    void saveWindow() {
        SettingsService service = new SettingsService(settingsRepository, auditService, CLOCK);
        DiscountWindow window = new DiscountWindow(LocalDateTime.of(2026, 12, 1, 0, 0), LocalDateTime.of(2026, 12, 31, 0, 0));
        when(settingsRepository.saveDiscountWindow(window)).thenReturn(window);

        assertThat(service.saveDiscountWindow(window, ADMIN)).isEqualTo(window);
        verify(auditService).record("Admin", "UPDATE", "DISCOUNT_WINDOW", null);
    }

    @Test
    @DisplayName("La fecha final debe ser posterior a la inicial")
    void invalidWindow() {
        SettingsService service = new SettingsService(settingsRepository, auditService, CLOCK);
        DiscountWindow reversed = new DiscountWindow(LocalDateTime.of(2026, 12, 31, 0, 0), LocalDateTime.of(2026, 12, 1, 0, 0));

        assertThatThrownBy(() -> service.saveDiscountWindow(reversed, ADMIN)).isInstanceOf(BusinessRuleException.class);
        verify(settingsRepository, never()).saveDiscountWindow(any());
    }

    @Test
    @DisplayName("Sin configuración previa devuelve un rango vacío en la fecha actual")
    void defaultWindow() {
        SettingsService service = new SettingsService(settingsRepository, auditService, CLOCK);
        when(settingsRepository.findDiscountWindow()).thenReturn(Optional.empty());

        DiscountWindow window = service.getDiscountWindow();

        assertThat(window.startsAt()).isEqualTo(LocalDateTime.of(2026, 12, 8, 15, 0)).isEqualTo(window.endsAt());
    }

    // ---- Reportes ----

    @Test
    @DisplayName("El reporte de productos activos filtra solo activos")
    void activeProductsReport() {
        ReportService service = new ReportService(productRepository, orderRepository);

        service.activeProducts();

        verify(productRepository).search(new ProductFilter(null, null, null, null, true));
    }

    @Test
    @DisplayName("Los rankings piden el top 5 al repositorio de pedidos")
    void topFive() {
        ReportService service = new ReportService(productRepository, orderRepository);
        when(orderRepository.topSellingProducts(5)).thenReturn(List.of());
        when(orderRepository.frequentCustomers(5)).thenReturn(List.of());

        service.topSellingProducts();
        service.frequentCustomers();

        verify(orderRepository).topSellingProducts(5);
        verify(orderRepository).frequentCustomers(5);
    }
}
