package com.tienda.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.tienda.domain.model.AppliedDiscount;
import com.tienda.domain.service.DiscountCalculator;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DiscountCalculatorTest {

    private final DiscountCalculator calculator = new DiscountCalculator();

    @Test
    @DisplayName("Sin condiciones no hay descuentos")
    void noDiscounts() {
        assertThat(calculator.calculate(false, false, false)).isEmpty();
    }

    @Test
    @DisplayName("Dentro del rango de fechas el pedido normal tiene 10%")
    void windowDiscount() {
        List<AppliedDiscount> discounts = calculator.calculate(false, false, true);

        assertThat(discounts).containsExactly(new AppliedDiscount("Promoción por fechas", 10));
    }

    @Test
    @DisplayName("Pedido aleatorio dentro del rango tiene 50% y no se suma al 10%")
    void randomOrderInsideWindow() {
        List<AppliedDiscount> discounts = calculator.calculate(true, false, true);

        assertThat(discounts).containsExactly(new AppliedDiscount("Pedido aleatorio", 50));
    }

    @Test
    @DisplayName("Pedido aleatorio fuera del rango no tiene descuento")
    void randomOrderOutsideWindow() {
        assertThat(calculator.calculate(true, false, false)).isEmpty();
    }

    @Test
    @DisplayName("Cliente frecuente suma 5% adicional, incluso fuera del rango")
    void frequentCustomer() {
        assertThat(calculator.calculate(false, true, false))
                .containsExactly(new AppliedDiscount("Cliente frecuente", 5));
        assertThat(calculator.calculate(false, true, true))
                .extracting(AppliedDiscount::percent)
                .containsExactly(10, 5);
    }

    @Test
    @DisplayName("Aleatorio + cliente frecuente dentro del rango suma 55%")
    void randomAndFrequent() {
        List<AppliedDiscount> discounts = calculator.calculate(true, true, true);

        assertThat(discounts.stream().mapToInt(AppliedDiscount::percent).sum()).isEqualTo(55);
    }

    @Test
    @DisplayName("El total resta los porcentajes sumados del subtotal")
    void applyDiscounts() {
        List<AppliedDiscount> discounts = List.of(new AppliedDiscount("a", 10), new AppliedDiscount("b", 5));

        assertThat(calculator.apply(new BigDecimal("200.00"), discounts)).isEqualByComparingTo("170.00");
    }

    @Test
    @DisplayName("Sin descuentos el total es igual al subtotal")
    void applyNoDiscounts() {
        assertThat(calculator.apply(new BigDecimal("199.99"), List.of())).isEqualByComparingTo("199.99");
    }

    @Test
    @DisplayName("El resultado se redondea a 2 decimales")
    void rounding() {
        // 33.33 * 0.90 = 29.997
        assertThat(calculator.apply(new BigDecimal("33.33"), List.of(new AppliedDiscount("a", 10))))
                .isEqualByComparingTo("30.00");
    }

    @Test
    @DisplayName("El descuento nunca supera el 100%")
    void neverNegative() {
        List<AppliedDiscount> discounts = List.of(new AppliedDiscount("a", 80), new AppliedDiscount("b", 50));

        assertThat(calculator.apply(new BigDecimal("100"), discounts)).isEqualByComparingTo("0");
    }
}
