package com.josesaid.simulacion.inventario;

import com.josesaid.simulacion.common.Eventos;
import com.josesaid.simulacion.common.Topicos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Microservicio simulado: Inventario. Consume sale.created y publica inventory.reserved.
 * Reserva la venta completa solo si hay stock para todas sus líneas.
 */
@Component
public class InventarioService {

    private static final Logger log = LoggerFactory.getLogger(InventarioService.class);

    private final KafkaTemplate<String, Object> kafka;
    private final Map<String, Integer> stock = new ConcurrentHashMap<>(
            Map.of("PLY-AZUL-M", 10, "LEV-502-AZUL", 5));

    public InventarioService(KafkaTemplate<String, Object> kafka) {
        this.kafka = kafka;
    }

    @KafkaListener(topics = Topicos.VENTA_CREADA, groupId = "inventario")
    public void alVender(Eventos.VentaCreada venta) {
        for (Eventos.Linea linea : venta.lineas()) {
            int disponible = stock.getOrDefault(linea.sku(), 0);
            if (disponible < linea.cantidad()) {
                log.warn("[INVENTARIO] Sin stock para {} (disponible {}, pedido {}). Venta {} rechazada",
                        linea.sku(), disponible, linea.cantidad(), venta.ventaId());
                return;
            }
        }

        venta.lineas().forEach(l -> stock.merge(l.sku(), -l.cantidad(), Integer::sum));
        var evento = new Eventos.InventarioReservado(venta.ventaId(), venta.cliente(), venta.lineas());
        kafka.send(Topicos.INVENTARIO_RESERVADO, venta.ventaId(), evento);
        log.info("[INVENTARIO] Venta {} reservada ({} producto(s))", venta.ventaId(), venta.lineas().size());
    }
}
