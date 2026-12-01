package com.andesstay.reservations.event;

import java.time.Instant;
import java.util.Map;

public record ReservationActivity(String eventId, Instant occurredAt, String actor, String action,
		String resourceType, Long resourceId, Map<String, Object> detail) {

	public static ReservationActivity from(ReservationEvent event) {
		return new ReservationActivity(event.eventId(), event.occurredAt(), event.actor(), event.action().name(),
				event.resourceType(), event.resourceId(), event.detail());
	}
}
