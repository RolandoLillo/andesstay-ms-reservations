package com.andesstay.reservations.event;

import org.apache.kafka.common.header.Header;
import org.apache.kafka.common.header.internals.RecordHeaders;

import java.nio.charset.StandardCharsets;

public final class ReservationEventHeaders {

	public static final String EVENT_ID = "eventId";

	public static final String EVENT_TYPE = "eventType";

	public static final String CORRELATION_ID = "correlationId";

	public static final String SOURCE = "source";

	public static final String TIMESTAMP = "timestamp";

	private ReservationEventHeaders() {
	}

	public static Iterable<Header> of(ReservationEvent event, String correlationId, String source) {
		RecordHeaders headers = new RecordHeaders();
		add(headers, EVENT_ID, event.eventId());
		add(headers, EVENT_TYPE, event.action().name());
		add(headers, CORRELATION_ID, correlationId);
		add(headers, SOURCE, source);
		add(headers, TIMESTAMP, event.occurredAt().toString());
		return headers;
	}

	private static void add(RecordHeaders headers, String name, String value) {
		headers.add(name, value.getBytes(StandardCharsets.UTF_8));
	}
}
