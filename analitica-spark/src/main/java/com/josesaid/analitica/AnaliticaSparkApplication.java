package com.josesaid.analitica;

import org.apache.spark.sql.Dataset;
import org.apache.spark.sql.Row;
import org.apache.spark.sql.SparkSession;
import org.apache.spark.sql.streaming.StreamingQuery;
import org.apache.spark.sql.streaming.Trigger;
import org.apache.spark.sql.types.DataTypes;
import org.apache.spark.sql.types.StructType;

import static org.apache.spark.sql.functions.col;
import static org.apache.spark.sql.functions.explode;
import static org.apache.spark.sql.functions.from_json;
import static org.apache.spark.sql.functions.sum;

/**
 * Microservicio simulado: Analítica. Consume payment.processed con Spark Structured Streaming
 * y muestra unidades, subtotal, IVA y total por producto.
 */
public class AnaliticaSparkApplication {

    public static void main(String[] args) throws Exception {
        String bootstrap = System.getenv().getOrDefault("KAFKA_BOOTSTRAP", "localhost:9092");

        SparkSession spark = SparkSession.builder()
                .appName("analitica-ventas")
                .master("local[*]")
                .getOrCreate();
        spark.sparkContext().setLogLevel(
                System.getenv().getOrDefault("SPARK_RUNTIME_LOG_LEVEL", "WARN"));

        // Debe coincidir con el record PagoProcesado y LineaPagada de simulacion-kafka
        StructType esquemaLinea = new StructType()
                .add("producto", DataTypes.StringType)
                .add("cantidad", DataTypes.IntegerType)
                .add("subtotal", DataTypes.DoubleType)
                .add("iva", DataTypes.DoubleType)
                .add("total", DataTypes.DoubleType);

        StructType esquema = new StructType()
                .add("pagoId", DataTypes.StringType)
                .add("ordenId", DataTypes.StringType)
                .add("ventaId", DataTypes.StringType)
                .add("lineas", DataTypes.createArrayType(esquemaLinea))
                .add("subtotal", DataTypes.DoubleType)
                .add("iva", DataTypes.DoubleType)
                .add("total", DataTypes.DoubleType);

        Dataset<Row> pagos = spark.readStream()
                .format("kafka")
                .option("kafka.bootstrap.servers", bootstrap)
                .option("subscribe", "payment.processed")
                .option("startingOffsets", "earliest")
                .load()
                .select(from_json(col("value").cast("string"), esquema).as("p"))
                .select("p.*");

        // Una fila por línea de compra, agrupada por producto
        Dataset<Row> lineas = pagos
                .select(explode(col("lineas")).as("l"))
                .select("l.*");

        Dataset<Row> resumen = lineas.groupBy("producto").agg(
                sum("cantidad").as("unidades"),
                sum("subtotal").as("subtotal"),
                sum("iva").as("iva_recaudado"),
                sum("total").as("cltotal_vendido"));

        StreamingQuery consulta = resumen.writeStream()
                .outputMode("complete")
                .format("console")
                .option("truncate", false)
                .option("checkpointLocation", "/tmp/analitica-checkpoint")
                // Procesa lo que haya en el topic y termina
                .trigger(Trigger.AvailableNow())
                .start();

        consulta.awaitTermination();
        spark.stop();
    }
}
