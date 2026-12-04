package com.josesaid.simulacion.entrega;

import com.josesaid.simulacion.common.Eventos;
import com.josesaid.simulacion.common.Topicos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Microservicio simulado: Entregas. Consume payment.processed y publica delivery.scheduled.
 */
@Component
public class EntregaService {

    private static final Logger log = LoggerFactory.getLogger(EntregaService.class);

    private final KafkaTemplate<String, Object> kafka;

    public EntregaService(KafkaTemplate<String, Object> kafka) {
        this.kafka = kafka;
    }

    @KafkaListener(topics = Topicos.PAGO_PROCESADO, groupId = "entrega")
    public void alPagar(Eventos.PagoProcesado pago) {
        String entregaId = "ENT-" + UUID.randomUUID().toString().substring(0, 8);

        var evento = new Eventos.EntregaProgramada(entregaId, pago.ordenId(), pago.ventaId(), "PROGRAMADA");
        kafka.send(Topicos.ENTREGA_PROGRAMADA, entregaId, evento);
        log.info("[ENTREGA] Entrega {} programada para la orden {}", entregaId, pago.ordenId());
    }
}
