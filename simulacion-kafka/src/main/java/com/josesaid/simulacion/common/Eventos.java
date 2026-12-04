package com.josesaid.simulacion.common;

import java.math.BigDecimal;
import java.util.List;

/**
 * Contratos de los mensajes que viajan por Kafka entre los microservicios simulados.
 */
public final class Eventos {

    /** Una línea de la compra: un producto, su cantidad y su precio unitario antes de IVA. */
    public record Linea(
            String sku,
            String producto,
            int cantidad,
            BigDecimal precioUnitario) {
    }

    /** Ventas publica al registrar la compra. */
    public record VentaCreada(
            String ventaId,
            String cliente,
            List<Linea> lineas) {
    }

    /** Inventario publica al reservar todas las líneas. */
    public record InventarioReservado(
            String ventaId,
            String cliente,
            List<Linea> lineas) {
    }

    /** Órdenes publica al crear la orden con el subtotal de todas las líneas. */
    public record OrdenCreada(
            String ordenId,
            String ventaId,
            List<Linea> lineas,
            BigDecimal subtotal) {
    }

    /** Una línea ya cobrada, con su IVA y total. */
    public record LineaPagada(
            String producto,
            int cantidad,
            BigDecimal subtotal,
            BigDecimal iva,
            BigDecimal total) {
    }

    /** Pagos publica al procesar el pago, con IVA calculado por línea y en total. */
    public record PagoProcesado(
            String pagoId,
            String ordenId,
            String ventaId,
            List<LineaPagada> lineas,
            BigDecimal subtotal,
            BigDecimal iva,
            BigDecimal total) {
    }

    /** Entregas publica al programar la entrega. */
    public record EntregaProgramada(
            String entregaId,
            String ordenId,
            String ventaId,
            String estado) {
    }

    private Eventos() {
    }
}
