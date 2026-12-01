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
