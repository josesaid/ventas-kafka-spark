package com.josesaid.simulacion.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Observa el final del flujo: cuando se programa una entrega, el flujo se considera completo.
 */
@Component
public class MonitorFlujo {

    private static final Logger log = LoggerFactory.getLogger(MonitorFlujo.class);

    private final CountDownLatch fin = new CountDownLatch(1);

    @KafkaListener(topics = Topicos.ENTREGA_PROGRAMADA, groupId = "monitor-flujo")
    public void alProgramarEntrega(Eventos.EntregaProgramada entrega) {
        log.info("[MONITOR] Flujo completo. Entrega {} de la venta {} en estado {}",
                entrega.entregaId(), entrega.ventaId(), entrega.estado());
        fin.countDown();
    }

    public boolean esperarFin(Duration tiempoMaximo) throws InterruptedException {
        return fin.await(tiempoMaximo.toMillis(), TimeUnit.MILLISECONDS);
    }
}
