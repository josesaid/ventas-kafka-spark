package com.josesaid.simulacion.ventas;

import com.josesaid.simulacion.common.Eventos;
import com.josesaid.simulacion.common.Topicos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Microservicio simulado: Ventas. Es el punto de entrada, publica sale.created.
 */
@Component
public class VentasService {

    private static final Logger log = LoggerFactory.getLogger(VentasService.class);

    private final KafkaTemplate<String, Object> kafka;

    public VentasService(KafkaTemplate<String, Object> kafka) {
        this.kafka = kafka;
    }

    public String comprar(String cliente, List<Eventos.Linea> lineas) {
        String ventaId = "VTA-" + UUID.randomUUID().toString().substring(0, 8);
        var evento = new Eventos.VentaCreada(ventaId, cliente, lineas);

        kafka.send(Topicos.VENTA_CREADA, ventaId, evento);
        log.info("[VENTAS] {} registra la venta {} con {} producto(s)", cliente, ventaId, lineas.size());
        lineas.forEach(l -> log.info("[VENTAS]   {} x{} a ${} (antes de IVA)",
                l.producto(), l.cantidad(), l.precioUnitario()));
        return ventaId;
    }
}
