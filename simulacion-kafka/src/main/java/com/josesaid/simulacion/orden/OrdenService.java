package com.josesaid.simulacion.orden;

import com.josesaid.simulacion.common.Eventos;
import com.josesaid.simulacion.common.Topicos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

/**
 * Microservicio simulado: Órdenes. Consume inventory.reserved y publica order.created.
 */
@Component
public class OrdenService {

    private static final Logger log = LoggerFactory.getLogger(OrdenService.class);

    private final KafkaTemplate<String, Object> kafka;

    public OrdenService(KafkaTemplate<String, Object> kafka) {
        this.kafka = kafka;
    }

    @KafkaListener(topics = Topicos.INVENTARIO_RESERVADO, groupId = "orden")
    public void alReservar(Eventos.InventarioReservado reserva) {
        String ordenId = "ORD-" + UUID.randomUUID().toString().substring(0, 8);
        BigDecimal subtotal = reserva.lineas().stream()
                .map(l -> l.precioUnitario().multiply(BigDecimal.valueOf(l.cantidad())))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        var evento = new Eventos.OrdenCreada(ordenId, reserva.ventaId(), reserva.lineas(), subtotal);
        kafka.send(Topicos.ORDEN_CREADA, ordenId, evento);
        log.info("[ORDEN] Orden {} para la venta {} por subtotal ${}", ordenId, reserva.ventaId(), subtotal);
    }
}
