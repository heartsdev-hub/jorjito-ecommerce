# Monitoreo y observabilidad

## Arquitectura

En desarrollo, la API funcional continúa en el puerto `8989`. Los endpoints de Actuator se sirven en el puerto interno `8990` mediante `MANAGEMENT_SERVER_PORT`, y Prometheus los consulta desde Docker usando `host.docker.internal:8990`.

```text
Spring Boot :8990/actuator/prometheus
            |
            v
Prometheus :9090
            |
            v
Grafana :3000
```

El puerto de administración no se publica como un servicio independiente en `docker-compose.yaml`; la exposición pública debe limitarse al puerto funcional de la API mediante el firewall o el proxy de despliegue.

## Actuator y Micrometer

El perfil `dev` expone `health`, `info`, `metrics` y `prometheus`. Micrometer publica las métricas JVM, proceso, sistema, HTTP, HikariCP y caché cuando el componente correspondiente está instrumentado.

La configuración de desarrollo habilita histogramas de duración para `http.server.requests`, necesarios para calcular p95 y p99:

```yaml
management:
  metrics:
    distribution:
      percentiles-histogram:
        http.server.requests: true
```

No se agregan métricas sintéticas de comandos Redis. Para Redis se muestran las métricas de caché de Spring (`cache_gets_total`) cuando el binder las publica.

## Prometheus

La configuración está en [`prometheus.yml`](../../prometheus.yml). Prometheus consulta:

```text
http://host.docker.internal:8990/actuator/prometheus
```

El intervalo de consulta es de cinco segundos. El job se llama `spring-boot`.

## Grafana

Grafana se aprovisiona automáticamente desde archivos versionados:

- [`grafana/provisioning/datasources/prometheus.yml`](../../grafana/provisioning/datasources/prometheus.yml): fuente Prometheus.
- [`grafana/provisioning/dashboards/dashboards.yml`](../../grafana/provisioning/dashboards/dashboards.yml): proveedor de dashboards.
- [`grafana/dashboards/`](../../grafana/dashboards/): dashboards JSON.

Dashboards creados:

1. `CiberMax - Monitoreo General`.
2. `CiberMax - Categorías`.
3. `CiberMax - Clases`.
4. `CiberMax - Subclases`.
5. `CiberMax - Comparación de Módulos`.

Todos tienen actualización automática cada cinco segundos. Los dashboards funcionales permiten filtrar por endpoint, método HTTP y estado cuando las etiquetas estén presentes en la serie de Prometheus.

## Consultas PromQL principales

### RPS

```promql
sum(rate(http_server_requests_seconds_count[5m]))
```

### Latencia promedio

```promql
sum(rate(http_server_requests_seconds_sum[5m]))
/
clamp_min(sum(rate(http_server_requests_seconds_count[5m])), 1e-9)
```

### p95

```promql
histogram_quantile(
  0.95,
  sum by (le) (rate(http_server_requests_seconds_bucket[5m]))
)
```

Las consultas de módulos filtran por las rutas reales `/api/v1/categorias`, `/api/v1/clasess` y `/api/v1/subclases`. No se agrega DELETE porque no existe en estos controladores.

## Caché Redis

Las cachés funcionales existentes se observan mediante `cache_gets_total` cuando está disponible:

- Categorías: `categorias:list:v3` y `categorias:id:v3`.
- Clases: `clasess:list:v1` y `clasess:id:v1`.
- Subclases: `subclases:list:v1` y `subclases:id:v1`.

Los dashboards muestran hits y misses por caché. Si una instalación no publica `cache_gets_total`, el panel aparece sin datos y no representa un valor inventado.

## Inicio local

1. Iniciar la API con el perfil `dev` y los valores de `.env`.
2. Ejecutar `docker compose up -d`.
3. Abrir [Grafana](http://localhost:3000).
4. Confirmar en Prometheus que el job `spring-boot` esté `UP`.
5. Generar tráfico mediante los endpoints de la API y observar las series después del siguiente scrape.

Validaciones recomendadas:

```powershell
docker compose config
Invoke-WebRequest http://localhost:8990/actuator/health
Invoke-WebRequest http://localhost:8990/actuator/prometheus
```

## Incorporar nuevos endpoints o módulos

Las métricas HTTP se agrupan por `uri`, `method` y `status`. Para agregar un módulo:

1. Confirmar la ruta real del controller.
2. Crear un dashboard o agregar una variable de filtro con la ruta normalizada.
3. Reutilizar `http_server_requests_seconds_count`, `_sum` y `_bucket`.
4. Excluir `/actuator/**` de los paneles funcionales.
5. Validar que el endpoint produzca series antes de publicar el dashboard.

## Rendimiento futuro

Este cambio no ejecuta carga ni estrés. Para una etapa posterior se puede agregar k6 con escenarios controlados de 10, 50, 100, 500 y 1000 usuarios concurrentes. Esos valores son escenarios de prueba futuros y no capacidades confirmadas del sistema.
