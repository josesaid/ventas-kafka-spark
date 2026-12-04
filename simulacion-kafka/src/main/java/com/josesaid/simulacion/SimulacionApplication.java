package com.josesaid.simulacion;

import com.josesaid.simulacion.common.Eventos;
import com.josesaid.simulacion.common.MonitorFlujo;
import com.josesaid.simulacion.ventas.VentasService;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;

@SpringBootApplication
public class SimulacionApplication {

    public static void main(String[] args) throws InterruptedException {
        ConfigurableApplicationContext ctx = SpringApplication.run(SimulacionApplication.class, args);

        // Said compra 2 playeras azules a $50 y un pantalón Levi's 502 azul a $600 (antes de IVA)
        List<Eventos.Linea> compra = List.of(
                new Eventos.Linea("PLY-AZUL-M", "Playera azul", 2, new BigDecimal("50.00")),
                new Eventos.Linea("LEV-502-AZUL", "Pantalón Levi's 502 azul", 1, new BigDecimal("600.00")));

        VentasService ventas = ctx.getBean(VentasService.class);
        ventas.comprar("Said Olano", compra);

        // Esperamos a que el flujo llegue a la entrega programada y cerramos
        MonitorFlujo monitor = ctx.getBean(MonitorFlujo.class);
        boolean completo = monitor.esperarFin(Duration.ofSeconds(60));
        System.out.println(completo ? "Flujo completado" : "Tiempo agotado esperando el flujo");

        ctx.close();
    }
}
