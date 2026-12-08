package com.tienda.infrastructure.config;

import com.tienda.domain.model.DiscountWindow;
import com.tienda.domain.model.Product;
import com.tienda.domain.model.Role;
import com.tienda.domain.model.User;
import com.tienda.domain.port.InventoryRepository;
import com.tienda.domain.port.PasswordHasher;
import com.tienda.domain.port.ProductRepository;
import com.tienda.domain.port.SettingsRepository;
import com.tienda.domain.port.UserRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// Datos de ejemplo para poder probar la app apenas arranca. Solo corre si la base está vacía.
@Component
public class DataSeeder implements ApplicationRunner {

    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final InventoryRepository inventoryRepository;
    private final SettingsRepository settingsRepository;
    private final PasswordHasher passwordHasher;
    private final Clock clock;

    public DataSeeder(UserRepository userRepository, ProductRepository productRepository,
                      InventoryRepository inventoryRepository, SettingsRepository settingsRepository,
                      PasswordHasher passwordHasher, Clock clock) {
        this.userRepository = userRepository;
        this.productRepository = productRepository;
        this.inventoryRepository = inventoryRepository;
        this.settingsRepository = settingsRepository;
        this.passwordHasher = passwordHasher;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!userRepository.findAll().isEmpty()) {
            return;
        }

        userRepository.save(new User(null, "Administrador", "admin@tienda.com",
                passwordHasher.hash("Admin123*"), Role.ADMIN, true));
        userRepository.save(new User(null, "Cliente Demo", "cliente@tienda.com",
                passwordHasher.hash("Cliente123*"), Role.CUSTOMER, true));

        createProduct("Portátil 14\"", "Intel i5, 16 GB de RAM, 512 GB SSD", "Computadores", "2800000", 15);
        createProduct("Mouse inalámbrico", "Ergonómico, 1600 DPI", "Accesorios", "65000", 80);
        createProduct("Teclado mecánico", "Switches rojos, retroiluminado", "Accesorios", "180000", 40);
        createProduct("Monitor 24\"", "Full HD, panel IPS", "Monitores", "620000", 25);
        createProduct("Audífonos Bluetooth", "Cancelación de ruido", "Audio", "250000", 30);
        createProduct("Webcam HD", "1080p con micrófono", "Accesorios", "120000", 35);
        createProduct("Disco SSD 1 TB", "NVMe, lectura 3500 MB/s", "Almacenamiento", "310000", 50);
        createProduct("Impresora láser", "Monocromática, WiFi", "Impresión", "540000", 10);

        // Rango de descuento de ejemplo: desde hoy durante una semana
        LocalDate today = LocalDate.now(clock);
        settingsRepository.saveDiscountWindow(
                new DiscountWindow(today.atStartOfDay(), today.plusDays(7).atTime(23, 59)));
    }

    private void createProduct(String name, String description, String category, String price, int stock) {
        Product product = productRepository.save(
                new Product(null, name, description, category, new BigDecimal(price), true));
        inventoryRepository.save(product.id(), stock);
    }
}
