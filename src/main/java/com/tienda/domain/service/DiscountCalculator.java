package com.tienda.domain.service;

import com.tienda.domain.model.AppliedDiscount;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Reglas de descuento. Es lógica pura: no toca base de datos ni Spring,
 * así que se puede probar con datos simples.
 *
 * - Dentro del rango de fechas: 10% a cualquier pedido.
 * - Pedido aleatorio dentro del rango: 50% (reemplaza al 10%).
 * - Cliente frecuente: 5% adicional.
 */
public class DiscountCalculator {

    public static final int WINDOW_PERCENT = 10;
    public static final int RANDOM_PERCENT = 50;
    public static final int FREQUENT_PERCENT = 5;

    public List<AppliedDiscount> calculate(boolean randomOrder, boolean frequentCustomer, boolean insideWindow) {
        List<AppliedDiscount> discounts = new ArrayList<>();

        if (insideWindow) {
            discounts.add(randomOrder
                    ? new AppliedDiscount("Pedido aleatorio", RANDOM_PERCENT)
                    : new AppliedDiscount("Promoción por fechas", WINDOW_PERCENT));
        }
        if (frequentCustomer) {
            discounts.add(new AppliedDiscount("Cliente frecuente", FREQUENT_PERCENT));
        }
        return discounts;
    }

    // Los porcentajes se suman y se restan del subtotal
    public BigDecimal apply(BigDecimal subtotal, List<AppliedDiscount> discounts) {
        int percent = discounts.stream().mapToInt(AppliedDiscount::percent).sum();
        BigDecimal payable = BigDecimal.valueOf(100 - Math.min(percent, 100));
        return subtotal.multiply(payable).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }
}
