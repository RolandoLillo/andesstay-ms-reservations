package com.andesstay.reservations.event;

import com.andesstay.reservations.config.KafkaMessagingProperties;
import com.andesstay.reservations.domain.Reservation;
import com.andesstay.reservations.domain.ReservationStatus;
import com.andesstay.reservations.exception.EventPublishException;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.kafka.support.serializer.JacksonJsonSerializer;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReservationEventProducerTest {

	private KafkaMessagingProperties properties() {
		return new KafkaMessagingProperties();
	}

	private Reservation sampleReservation() {
		return Reservation.builder()
				.id(7L)
				.customerUserId("user-1")
				.unitId(10L)
				.checkInDate(LocalDate.of(2026, 10, 15))
				.checkOutDate(LocalDate.of(2026, 10, 20))
				.amount(new BigDecimal("120000"))
				.status(ReservationStatus.CREADA)
				.unitName("Cabana A")
				.guests(2)
				.customerName("Juan Perez")
				.build();
	}

	private Map<String, String> headers(ProducerRecord<String, Object> record) {
		Map<String, String> values = new HashMap<>();
		record.headers().forEach(header -> values.put(header.key(), new String(header.value(), StandardCharsets.UTF_8)));
		return values;
	}

	@Test
	void serializaElEventoComoJsonConLosCamposEsperados() {
		ReservationEvent event = ReservationEvent.created(sampleReservation(), "user-1");

		byte[] payload = new JacksonJsonSerializer<ReservationEvent>().serialize("7", event);
		String json = new String(payload, StandardCharsets.UTF_8);

		assertTrue(json.contains("\"eventId\":\""), json);
		assertTrue(json.contains("\"occurredAt\":\""), json);
		assertTrue(json.contains("\"actor\":\"user-1\""), json);
		assertTrue(json.contains("\"action\":\"RESERVATION_CREATED\""), json);
		assertTrue(json.contains("\"resourceType\":\"RESERVATION\""), json);
		assertTrue(json.contains("\"resourceId\":7"), json);
		assertTrue(json.contains("\"newStatus\":\"CREADA\""), json);
		assertTrue(json.contains("\"previousStatus\":null"), json);
		assertTrue(json.contains("\"unitName\":\"Cabana A\""), json);
	}

	@Test
	void serializaElCambioDeEstadoConStatusAnteriorYNuevo() {
		Reservation reservation = sampleReservation();
		reservation.setStatus(ReservationStatus.CONFIRMADA);

		byte[] payload = new JacksonJsonSerializer<ReservationEvent>()
				.serialize("7", ReservationEvent.statusChanged(reservation, ReservationStatus.CREADA, "system"));
		String json = new String(payload, StandardCharsets.UTF_8);

		assertTrue(json.contains("\"action\":\"RESERVATION_STATUS_CHANGED\""), json);
		assertTrue(json.contains("\"previousStatus\":\"CREADA\""), json);
		assertTrue(json.contains("\"newStatus\":\"CONFIRMADA\""), json);
		assertTrue(json.contains("\"actor\":\"system\""), json);
	}

	@Test
	void serializaLaActividadConElContratoDeNotify() {
		ReservationEvent event = ReservationEvent.created(sampleReservation(), "user-1");
		ReservationActivity activity = ReservationActivity.from(event);

		byte[] payload = new JacksonJsonSerializer<ReservationActivity>().serialize("7", activity);
		String json = new String(payload, StandardCharsets.UTF_8);

		assertTrue(json.contains("\"eventId\":\"" + event.eventId() + "\""), json);
		assertTrue(json.contains("\"occurredAt\":\"" + event.occurredAt() + "\""), json);
		assertTrue(json.contains("\"action\":\"RESERVATION_CREATED\""), json);
		assertTrue(json.contains("\"resourceType\":\"RESERVATION\""), json);
		assertTrue(json.contains("\"resourceId\":7"), json);
		assertTrue(json.contains("\"unitName\":\"Cabana A\""), json);
	}

	@SuppressWarnings("unchecked")
	@Test
	void publishPublicaEnAmbosTopicosConClaveYHeaders() {
		KafkaTemplate<String, Object> kafkaTemplate = mock(KafkaTemplate.class);
		SendResult<String, Object> sendResult = mock(SendResult.class);
		when(sendResult.getRecordMetadata()).thenReturn(
				new RecordMetadata(new TopicPartition("reservations.events", 0), 0L, 0, 0L, 1, 1));
		when(kafkaTemplate.send(any(ProducerRecord.class)))
				.thenReturn(CompletableFuture.completedFuture(sendResult));
		ReservationEventProducer producer = new ReservationEventProducer(kafkaTemplate, properties());
		ReservationEvent event = ReservationEvent.created(sampleReservation(), "user-1");

		producer.publish(event);

		ArgumentCaptor<ProducerRecord<String, Object>> captor = ArgumentCaptor.forClass(ProducerRecord.class);
		verify(kafkaTemplate, times(2)).send(captor.capture());
		List<ProducerRecord<String, Object>> records = captor.getAllValues();
		assertEquals(List.of("reservations.events", "reservations.activity"),
				records.stream().map(ProducerRecord::topic).toList());
		assertEquals(List.of("7", "7"), records.stream().map(ProducerRecord::key).toList());
		assertInstanceOf(ReservationEvent.class, records.get(0).value());
		assertInstanceOf(ReservationActivity.class, records.get(1).value());
		assertEquals(event.eventId(), ((ReservationActivity) records.get(1).value()).eventId());

		Map<String, String> eventsHeaders = headers(records.get(0));
		Map<String, String> activityHeaders = headers(records.get(1));
		assertEquals(event.eventId(), eventsHeaders.get(ReservationEventHeaders.EVENT_ID));
		assertEquals(event.eventId(), activityHeaders.get(ReservationEventHeaders.EVENT_ID));
		assertEquals(event.action().name(), eventsHeaders.get(ReservationEventHeaders.EVENT_TYPE));
		assertEquals(event.action().name(), activityHeaders.get(ReservationEventHeaders.EVENT_TYPE));
		assertNotNull(eventsHeaders.get(ReservationEventHeaders.CORRELATION_ID));
		assertEquals(eventsHeaders.get(ReservationEventHeaders.CORRELATION_ID),
				activityHeaders.get(ReservationEventHeaders.CORRELATION_ID));
		assertEquals("andesstay-ms-reservations", eventsHeaders.get(ReservationEventHeaders.SOURCE));
		assertEquals("andesstay-ms-reservations", activityHeaders.get(ReservationEventHeaders.SOURCE));
		assertEquals(event.occurredAt().toString(), eventsHeaders.get(ReservationEventHeaders.TIMESTAMP));
		assertEquals(event.occurredAt().toString(), activityHeaders.get(ReservationEventHeaders.TIMESTAMP));
	}

	@SuppressWarnings("unchecked")
	@Test
	void publishPropagaExcepcionesCuandoElBrokerNoResponde() {
		KafkaTemplate<String, Object> kafkaTemplate = mock(KafkaTemplate.class);
		when(kafkaTemplate.send(any(ProducerRecord.class)))
				.thenThrow(new IllegalStateException("broker no disponible"));

		ReservationEventProducer producer = new ReservationEventProducer(kafkaTemplate, properties());

		assertThrows(EventPublishException.class,
				() -> producer.publish(ReservationEvent.created(sampleReservation(), "user-1")));
	}

	@SuppressWarnings("unchecked")
	@Test
	void publishPropagaExcepcionesCuandoElEnvioFallaDeFormaAsincrona() {
		KafkaTemplate<String, Object> kafkaTemplate = mock(KafkaTemplate.class);
		when(kafkaTemplate.send(any(ProducerRecord.class)))
				.thenReturn(CompletableFuture.failedFuture(new RuntimeException("fallo en el envio")));

		ReservationEventProducer producer = new ReservationEventProducer(kafkaTemplate, properties());

		assertThrows(EventPublishException.class,
				() -> producer.publish(ReservationEvent.created(sampleReservation(), "user-1")));
	}
}
