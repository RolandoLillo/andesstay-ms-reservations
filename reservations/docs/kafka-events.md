# Contrato de eventos Kafka — `ms-reservations`

Este servicio publica dos eventos por cada caso de uso que antes publicaba únicamente
`reservations.events`. Ambos mensajes comparten `eventId`, `occurredAt`, `actor`, `action`,
`resourceType`, `resourceId` y `detail`.

## Tópicos

| Tópico (propiedad) | Default | Consumidor |
| --- | --- | --- |
| `andesstay.kafka.topics.events.name` (`RESERVATIONS_EVENTS_TOPIC`) | `reservations.events` | `ms-audit` |
| `andesstay.kafka.topics.activity.name` (`RESERVATIONS_ACTIVITY_TOPIC`) | `reservations.activity` | `ms-notify` |

La clave del mensaje es `String.valueOf(resourceId)` en ambos tópicos.

## Declaración de tópicos (`KafkaAdmin`)

`KafkaTopicAdminConfig` declara dos beans `NewTopic` con `TopicBuilder` y un `KafkaAdmin` propio:

| Propiedad | Default | Variable de entorno |
| --- | --- | --- |
| `andesstay.kafka.topics.{events,activity}.name` | ver tabla anterior | `RESERVATIONS_EVENTS_TOPIC` / `RESERVATIONS_ACTIVITY_TOPIC` |
| `andesstay.kafka.topics.{events,activity}.partitions` | `3` | `KAFKA_TOPIC_PARTITIONS` |
| `andesstay.kafka.topics.{events,activity}.replicas` | `3` | `KAFKA_TOPIC_REPLICATION_FACTOR` |
| `andesstay.kafka.topics.{events,activity}.min-insync-replicas` | `2` | `KAFKA_MIN_INSYNC_REPLICAS` |
| `andesstay.kafka.topics.{events,activity}.cleanup-policy` | `delete` | `RESERVATIONS_EVENTS_CLEANUP_POLICY` / `RESERVATIONS_ACTIVITY_CLEANUP_POLICY` |
| `andesstay.kafka.topics.events.retention-ms` | `604800000` (7 días) | `RESERVATIONS_EVENTS_RETENTION_MS` |
| `andesstay.kafka.topics.activity.retention-ms` | `86400000` (1 día) | `RESERVATIONS_ACTIVITY_RETENTION_MS` |

Para un broker local, configurar `KAFKA_TOPIC_REPLICATION_FACTOR=1` y `KAFKA_MIN_INSYNC_REPLICAS=1`.

`CreateOnlyKafkaAdmin` consulta los tópicos existentes y solo pasa al `KafkaAdmin` los que faltan.
Por eso no modifica particiones ni configuraciones creadas por `kafka-init` (`--if-not-exists`).
`fatalIfBrokerNotAvailable=false`: si los brokers están caídos, se registra el error y el contexto arranca.
Los tres casos se registran en logs al arrancar:

1. `Topics Kafka inexistentes, seran creados: [...]`
2. `Topics Kafka ya existentes, sin modificaciones: [...]`
3. `Brokers Kafka no disponibles; no se crea ningun topic. Topics declarados: [...]`

## Productor

`KafkaProducerConfig` construye un `ProducerFactory<String, Object>` y el `KafkaTemplate` usado por ambos tópicos.

| Propiedad | Default | Variable de entorno |
| --- | --- | --- |
| `andesstay.kafka.producer.enable-idempotence` | `true` | `KAFKA_PRODUCER_ENABLE_IDEMPOTENCE` |
| `andesstay.kafka.producer.acks` | `all` | `KAFKA_PRODUCER_ACKS` |
| `andesstay.kafka.producer.retries` | `10` | `KAFKA_PRODUCER_RETRIES` |
| `andesstay.kafka.producer.delivery-timeout-ms` | `120000` | `KAFKA_PRODUCER_DELIVERY_TIMEOUT_MS` |
| `andesstay.kafka.producer.request-timeout-ms` | `30000` | `KAFKA_PRODUCER_REQUEST_TIMEOUT_MS` |
| `andesstay.kafka.producer.linger-ms` | `20` | `KAFKA_PRODUCER_LINGER_MS` |
| `andesstay.kafka.producer.batch-size` | `16384` | `KAFKA_PRODUCER_BATCH_SIZE` |
| `andesstay.kafka.producer.max-in-flight-requests-per-connection` | `5` | `KAFKA_PRODUCER_MAX_IN_FLIGHT` |

Si la configuración solicitada incumple `delivery.timeout.ms >= linger.ms + request.timeout.ms`, se eleva
`delivery.timeout.ms` automáticamente y se registra un aviso. Al arrancar, un `ApplicationRunner` registra
los valores efectivos de `ProducerConfig` (sin secretos ni contenido de `.env`):

```
ProducerConfig efectivos: bootstrap.servers=... enable.idempotence=true acks=all retries=10
delivery.timeout.ms=120000 request.timeout.ms=30000 linger.ms=20 batch.size=16384
max.in.flight.requests.per.connection=5 key.serializer=... value.serializer=...
```

## Clave y headers

Ambos tópicos usan como key `String.valueOf(resourceId)` (id de reserva), por lo que los eventos de una
misma reserva quedan en la misma partición.

Todos los mensajes llevan estos headers (`ReservationEventHeaders`), con valores UTF-8:

| Header | Valor |
| --- | --- |
| `eventId` | Igual al `eventId` del payload (UUID) |
| `eventType` | `action` del payload (`RESERVATION_CREATED` / `RESERVATION_STATUS_CHANGED`) |
| `correlationId` | UUID compartido por los dos mensajes publicados en el mismo caso de uso |
| `source` | `andesstay.kafka.source` (default `andesstay-ms-reservations`) |
| `timestamp` | `occurredAt` del payload en ISO-8601 UTC |

El payload de `reservations.events` no se modifica y `ms-audit` sigue deserializándolo con
`spring.json.use.type.headers=false`. El productor desactiva el header de tipo de Spring (`__TypeId__`) para
que solo aparezcan los headers declarados aquí.

## Flujo

1. `POST /api/reservations` (`create`) publica `RESERVATION_CREATED` en ambos tópicos.
2. `PUT /api/reservations/{id}/status` (`updateStatus`) publica `RESERVATION_STATUS_CHANGED` en ambos tópicos.
3. La publicación es síncrona: un fallo Kafka lanza `EventPublishException`, responde `503` y revierte la transacción.

## Payload de `reservations.activity`

Compatible con `cl.duoc.andesstay.notify.activity.ReservationActivity` (7 campos, sin headers de tipo):

```json
{
  "eventId": "3f2504e0-4f89-41d3-9a0c-0305e82c3301",
  "occurredAt": "2026-11-30T12:34:56.123Z",
  "actor": "user-1",
  "action": "RESERVATION_CREATED",
  "resourceType": "RESERVATION",
  "resourceId": 7,
  "detail": {"newStatus": "CREADA", "previousStatus": null, "unitName": "Cabana A", "guests": 2}
}
```

Correspondencia de nombres exigida por el contrato: `action` es el `eventType` y `resourceId` es el
`reservationId`. `eventId` es un UUID en formato texto y `occurredAt` es ISO-8601 UTC (`Instant`).

`ms-audit` deserializa `reservations.events` con `spring.json.use.type.headers=false` y
`spring.json.value.default.type=com.andesstay.audit.event.ReservationEvent`; `ms-notify` hace lo propio
con `ReservationActivity`. Por ello el productor no cambia la forma del payload de `reservations.events`.
