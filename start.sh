#!/usr/bin/env bash
# Inicia la simulación de ventas: Kafka -> simulacion (Spring Boot) -> analitica (Spark).
#
# Uso: ./start.sh [--verbose=no|yes]
#   --verbose=no   (por defecto) solo muestra los pasos, el flujo de la venta y el resumen de Spark
#   --verbose=yes  muestra todo el log: build de Docker, Spring/Kafka en INFO y arranque de Spark
set -euo pipefail

cd "$(dirname "$0")"

VERBOSE=no
for arg in "$@"; do
  case "$arg" in
    --verbose=yes|--verbose=no) VERBOSE="${arg#--verbose=}" ;;
    --verbose) VERBOSE=yes ;;
    -h|--help) sed -n '2,6p' "$0" | sed 's/^# \{0,1\}//'; exit 0 ;;
    *) echo "Opción no reconocida: $arg (usa --verbose=no|yes)" >&2; exit 1 ;;
  esac
done

if ! docker info > /dev/null 2>&1; then
  echo "Error: Docker no está corriendo. Inícialo y vuelve a intentar." >&2
  exit 1
fi

if [ "$VERBOSE" = "no" ]; then
  # Spring y el cliente Kafka en WARN (los logs [VENTAS], [PAGO]... siguen en INFO); Spark solo errores
  export APP_ROOT_LOG_LEVEL=WARN APP_LOG_STARTUP_INFO=false
  export SPARK_LOG_LEVEL=error SPARK_RUNTIME_LOG_LEVEL=ERROR
  # Oculta las líneas "Container ... Creating/Created" de docker compose
  export COMPOSE_PROGRESS=quiet
  LOG_BUILD="$(mktemp -t ventas-build.XXXXXX)"
  trap 'rm -f "$LOG_BUILD"' EXIT
fi

# Ejecuta un comando ocultando su salida en modo silencioso; si falla, la muestra.
silencioso() {
  if [ "$VERBOSE" = "yes" ]; then
    "$@"
  elif ! "$@" > "$LOG_BUILD" 2>&1; then
    cat "$LOG_BUILD" >&2
    return 1
  fi
}

# Arranque limpio: la analítica lee payment.processed desde el inicio,
# así que un Kafka con datos de una corrida anterior duplicaría el resumen.
echo "==> Limpiando ejecuciones anteriores..."
docker compose down -v --remove-orphans > /dev/null 2>&1 || true

echo "==> Construyendo imágenes..."
silencioso docker compose build

echo "==> Levantando Kafka y esperando su healthcheck..."
silencioso docker compose up -d --wait kafka

echo "==> Ejecutando la simulación de la venta..."
docker compose run --rm --no-deps simulacion

echo "==> Ejecutando la analítica en Spark..."
if [ "$VERBOSE" = "yes" ]; then
  docker compose run --rm --no-deps analitica
else
  # Avisos de la JVM ("WARNING: ...") que no pasan por log4j
  docker compose run --rm --no-deps analitica 2> >(grep -v '^WARNING:' >&2)
fi

echo
echo "==> Listo. Kafka sigue corriendo; usa ./stop.sh para detener todo."
