package com.josesaid.simulacion.pago;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Cálculo de IVA de México (16%) sobre precio antes de impuestos.
 */
public final class CalculadoraIva {

    public static final BigDecimal TASA = new BigDecimal("0.16");

    private CalculadoraIva() {
    }

    public static BigDecimal iva(BigDecimal subtotal) {
        return subtotal.multiply(TASA).setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal total(BigDecimal subtotal) {
        return subtotal.add(iva(subtotal));
    }
}
