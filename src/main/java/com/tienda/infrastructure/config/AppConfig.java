package com.tienda.infrastructure.config;

import com.tienda.domain.service.DiscountCalculator;
import java.time.Clock;
import java.util.Random;
import java.util.random.RandomGenerator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AppConfig {

    // Reloj y azar como beans para poder reemplazarlos en las pruebas
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

    @Bean
    public RandomGenerator randomGenerator() {
        return new Random();
    }

    @Bean
    public DiscountCalculator discountCalculator() {
        return new DiscountCalculator();
    }
}
