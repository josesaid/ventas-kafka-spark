package com.josesaid.simulacion.common;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class ConfiguracionTopicos {

    @Bean
    NewTopic topicVentaCreada() {
        return TopicBuilder.name(Topicos.VENTA_CREADA).partitions(1).replicas(1).build();
    }

    @Bean
    NewTopic topicInventarioReservado() {
        return TopicBuilder.name(Topicos.INVENTARIO_RESERVADO).partitions(1).replicas(1).build();
    }

    @Bean
    NewTopic topicOrdenCreada() {
        return TopicBuilder.name(Topicos.ORDEN_CREADA).partitions(1).replicas(1).build();
    }

    @Bean
    NewTopic topicPagoProcesado() {
        return TopicBuilder.name(Topicos.PAGO_PROCESADO).partitions(1).replicas(1).build();
    }

    @Bean
    NewTopic topicEntregaProgramada() {
        return TopicBuilder.name(Topicos.ENTREGA_PROGRAMADA).partitions(1).replicas(1).build();
    }
}
