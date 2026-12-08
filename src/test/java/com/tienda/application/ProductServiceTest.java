package com.tienda.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tienda.application.command.ProductCommand;
import com.tienda.application.service.AuditService;
import com.tienda.application.service.ProductService;
import com.tienda.domain.exception.NotFoundException;
import com.tienda.domain.model.Product;
import com.tienda.domain.model.ProductFilter;
import com.tienda.domain.model.Role;
import com.tienda.domain.port.InventoryRepository;
import com.tienda.domain.port.ProductRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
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
class ProductServiceTest {

    private static final AuthenticatedUser ADMIN = new AuthenticatedUser(1L, "Admin", Role.ADMIN);

    @Mock
    private ProductRepository productRepository;
    @Mock
    private InventoryRepository inventoryRepository;
    @Mock
    private AuditService auditService;

    private ProductService service;

    private final ProductCommand command =
            new ProductCommand("Mouse", null, "Accesorios", new BigDecimal("50.00"), true);

    @BeforeEach
    void setUp() {
        service = new ProductService(productRepository, inventoryRepository, auditService);
        when(productRepository.save(any(Product.class))).thenAnswer(call -> {
            Product p = call.getArgument(0);
            return new Product(p.id() == null ? 7L : p.id(), p.name(), p.description(), p.category(), p.price(), p.active());
        });
    }

    @Test
    @DisplayName("Crear un producto lo deja con 0 existencias y registra auditoría")
    void createStartsWithoutStock() {
        Product created = service.create(command, ADMIN);

        assertThat(created.id()).isEqualTo(7L);
        verify(inventoryRepository).save(7L, 0);
        verify(auditService).record("Admin", "CREATE", "PRODUCT", 7L);
    }

    @Test
    @DisplayName("Una descripción vacía se guarda como texto vacío")
    void nullDescription() {
        assertThat(service.create(command, ADMIN).description()).isEmpty();
    }

    @Test
    @DisplayName("Actualizar conserva el id y registra auditoría")
    void update() {
        when(productRepository.findById(3L)).thenReturn(Optional.of(new Product(3L, "Viejo", "", "X", BigDecimal.ONE, true)));

        Product updated = service.update(3L, command, ADMIN);

        assertThat(updated.id()).isEqualTo(3L);
        assertThat(updated.name()).isEqualTo("Mouse");
        verify(auditService).record("Admin", "UPDATE", "PRODUCT", 3L);
    }

    @Test
    @DisplayName("Actualizar un producto que no existe da NotFound")
    void updateUnknown() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(99L, command, ADMIN)).isInstanceOf(NotFoundException.class);
        verify(productRepository, never()).save(any());
    }

    @Test
    @DisplayName("Eliminar borra el producto y deja auditoría")
    void delete() {
        when(productRepository.findById(3L)).thenReturn(Optional.of(new Product(3L, "Viejo", "", "X", BigDecimal.ONE, true)));

        service.delete(3L, ADMIN);

        verify(productRepository).deleteById(3L);
        verify(auditService).record("Admin", "DELETE", "PRODUCT", 3L);
    }

    @Test
    @DisplayName("Eliminar un producto que no existe da NotFound")
    void deleteUnknown() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(99L, ADMIN)).isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("La búsqueda delega los filtros al repositorio")
    void search() {
        ProductFilter filter = new ProductFilter("mou", "Acc", null, null, true);
        when(productRepository.search(filter)).thenReturn(List.of());

        assertThat(service.search(filter)).isEmpty();
        verify(productRepository).search(filter);
    }
}
