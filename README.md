# ventas-kafka-spark

Simulación de una venta de principio a fin. Los "microservicios" (ventas, inventario, orden, pago, entrega) son clases independientes dentro de una sola aplicación Spring Boot, y se comunican únicamente por Kafka. La analítica corre en Apache Spark, en su propio contenedor.

## Estructura del proyecto

```
ventas-kafka-spark/
├── pom.xml                       # Maven agregador (módulos)
├── docker-compose.yml            # Kafka + simulación + Spark
├── docs/index.html               # Documentación visual de la aplicación
├── simulacion-kafka/             # Spring Boot 3.4.1, Java 21, spring-kafka
│   ├── Dockerfile
│   └── src/main/
│       ├── resources/application.yml
│       └── java/com/josesaid/simulacion/
│           ├── SimulacionApplication.java   # main: dispara la compra y espera el fin del flujo
│           ├── common/                      # eventos, nombres de topics, monitor del flujo
│           ├── ventas/VentasService.java
│           ├── inventario/InventarioService.java
│           ├── orden/OrdenService.java
│           ├── pago/PagoService.java        # + CalculadoraIva.java
│           └── entrega/EntregaService.java
└── analitica-spark/              # Spark 4.0.0, Java 21, uber-jar con maven-shade
    ├── Dockerfile                # incluye los --add-opens que Spark necesita en Java 21
    └── src/main/java/com/josesaid/analitica/AnaliticaSparkApplication.java
```

## Compra de ejemplo

Said Olano compra en una sola venta:

| SKU           | Producto                    | Cantidad | Precio unitario (antes de IVA) | Subtotal |
|---------------|-----------------------------|----------|--------------------------------|----------|
| `PLY-AZUL-M`  | Playera azul                | 2        | $50.00                         | $100.00  |
| `LEV-502-AZUL`| Pantalón Levi's 502 azul    | 1        | $600.00                        | $600.00  |

### Cálculo de IVA (16%)

| Concepto | Subtotal | IVA 16% | Total |
|----------|----------|---------|-------|
| Playeras (2 × $50) | $100.00 | $16.00 | $116.00 |
| Pantalón Levi's 502 | $600.00 | $96.00 | $696.00 |
| **Venta completa** | **$700.00** | **$112.00** | **$812.00** |

## Flujo de la venta

| Paso | Microservicio     | Consume              | Publica               | Qué hace |
|------|-------------------|----------------------|-----------------------|----------|
| 1    | ventas            | —                    | `sale.created`        | Registra la compra con sus líneas |
| 2    | inventario        | `sale.created`       | `inventory.reserved`  | Reserva todas las líneas si hay stock; si no, rechaza la venta |
| 3    | orden             | `inventory.reserved` | `order.created`       | Crea la orden con el subtotal |
| 4    | pago              | `order.created`      | `payment.processed`   | Calcula IVA 16% por línea y el total |
| 5    | entrega           | `payment.processed`  | `delivery.scheduled`  | Programa la entrega |
| 6    | monitor           | `delivery.scheduled` | —                     | Da por terminado el flujo |
| 6'   | analítica (Spark) | `payment.processed`  | consola               | Resumen por producto |

Stock inicial: 10 playeras azules y 5 pantalones Levi's 502 azules.

## Tecnologías

- **Java 21** y **Maven** en todo el proyecto.
- **Spring Boot 3.4.1** con **spring-kafka** (JSON serializado con Jackson).
- **Apache Kafka 3.8** en modo KRaft, sin Zookeeper.
- **Apache Spark 4.0** con Structured Streaming (`AvailableNow`) y el conector `spark-sql-kafka`.
- **Docker** y **Docker Compose**.

## Ejecutar

Requisitos: Docker con Compose.

```bash
./start.sh   # construye, levanta Kafka, corre la simulación y luego la analítica
./stop.sh    # detiene y elimina contenedores, red y volúmenes
```

Por defecto `start.sh` corre con `--verbose=no`: solo muestra los pasos, el flujo de la venta (`[VENTAS]`, `[PAGO]`…) y la tabla de Spark. Si un paso falla, se imprime su log completo. Para ver todo el log (build de Docker, Spring y Kafka en INFO, arranque de Spark), usa:

```bash
./start.sh --verbose=yes
```

`start.sh` siempre arranca desde cero (hace `down -v` primero), para que la analítica no cuente pagos de corridas anteriores. Al terminar, Kafka sigue corriendo hasta que ejecutes `stop.sh`.

También puedes usar Compose directamente:

```bash
docker compose up --build
```

Orden de arranque:

1. `kafka` levanta y pasa su healthcheck.
2. `simulacion` crea los topics, ejecuta la compra y termina cuando llega `delivery.scheduled` (o tras 60 segundos).
3. `analitica` arranca solo después de que `simulacion` termina, lee `payment.processed` desde el inicio y muestra el resumen por producto.

Para detener y limpiar: `docker compose down`.

## Decisiones de diseño

- **Un solo proyecto, varios microservicios simulados:** cada paquete tiene su responsabilidad y no comparte estado con los demás, salvo el stock del inventario en memoria.
- **Sin REST, sin base de datos:** la simulación solo necesita el flujo de eventos. H2 no se usa porque no hay persistencia.
- **Venta por líneas:** una venta puede tener varios productos. Inventario reserva todo o no reserva nada.
- **`auto-offset-reset: earliest`:** así ningún consumidor pierde mensajes publicados antes de que se suscriba.
- **Spark separado:** es un contenedor distinto que se ejecuta al final, por lo que la analítica procesa eventos ya publicados.

## Limitaciones conocidas

- Los precios se asumen antes de IVA.
- Sin reintentos, dead-letter topics ni manejo de errores de negocio más allá de rechazar por falta de stock.
- El stock vive en memoria, así que se reinicia en cada ejecución.
