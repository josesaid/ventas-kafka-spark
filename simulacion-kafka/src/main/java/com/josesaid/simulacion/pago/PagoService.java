package com.josesaid.simulacion.pago;

import com.josesaid.simulacion.common.Eventos;
import com.josesaid.simulacion.common.Topicos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

/**
 * Microservicio simulado: Pagos. Consume order.created, calcula el IVA por línea y publica payment.processed.
 */
@Component
public class PagoService {

    private static final Logger log = LoggerFactory.getLogger(PagoService.class);

    private final KafkaTemplate<String, Object> kafka;

    public PagoService(KafkaTemplate<String, Object> kafka) {
        this.kafka = kafka;
    }

    @KafkaListener(topics = Topicos.ORDEN_CREADA, groupId = "pago")
    public void alCrearOrden(Eventos.OrdenCreada orden) {
        List<Eventos.LineaPagada> lineasPagadas = orden.lineas().stream()
                .map(l -> {
                    BigDecimal subtotal = l.precioUnitario()
                            .multiply(BigDecimal.valueOf(l.cantidad()))
                            .setScale(2, RoundingMode.HALF_UP);
                    return new Eventos.LineaPagada(
                            l.producto(), l.cantidad(), subtotal,
                            CalculadoraIva.iva(subtotal), CalculadoraIva.total(subtotal));
                })
                .toList();

        BigDecimal subtotal = orden.subtotal();
        BigDecimal iva = CalculadoraIva.iva(subtotal);
        BigDecimal total = CalculadoraIva.total(subtotal);
        String pagoId = "PAG-" + UUID.randomUUID().toString().substring(0, 8);

        var evento = new Eventos.PagoProcesado(
                pagoId, orden.ordenId(), orden.ventaId(), lineasPagadas, subtotal, iva, total);
        kafka.send(Topicos.PAGO_PROCESADO, pagoId, evento);
        log.info("[PAGO] Pago {} de orden {}: subtotal ${} + IVA ${} = total ${}",
                pagoId, orden.ordenId(), subtotal, iva, total);
    }
}
