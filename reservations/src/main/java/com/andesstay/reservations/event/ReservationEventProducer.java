package com.andesstay.reservations.event;

import com.andesstay.reservations.config.KafkaMessagingProperties;
import com.andesstay.reservations.exception.EventPublishException;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
@RequiredArgsConstructor
public class ReservationEventProducer {

	private static final Logger log = LoggerFactory.getLogger(ReservationEventProducer.class);

	private static final long SEND_MARGIN_MS = 5000;

	private final KafkaTemplate<String, Object> kafkaTemplate;

	private final KafkaMessagingProperties properties;

	public void publish(ReservationEvent event) {
		String key = String.valueOf(event.resourceId());
		String correlationId = UUID.randomUUID().toString();
		send(properties.getTopics().getEvents().getName(), key, event, event, correlationId);
		send(properties.getTopics().getActivity().getName(), key, event, ReservationActivity.from(event),
				correlationId);
	}

	private void send(String topic, String key, ReservationEvent event, Object payload, String correlationId) {
		ProducerRecord<String, Object> record = new ProducerRecord<>(topic, null,
				Date.from(event.occurredAt()).getTime(), key, payload,
				ReservationEventHeaders.of(event, correlationId, properties.getSource()));
		try {
			SendResult<String, Object> result = kafkaTemplate.send(record)
					.get(properties.getProducer().effectiveDeliveryTimeoutMs() + SEND_MARGIN_MS,
							TimeUnit.MILLISECONDS);
			log.info("Evento {} publicado en el topico {} con clave {} eventId={} correlationId={} (particion {})",
					event.action(), topic, key, event.eventId(), correlationId,
					result.getRecordMetadata().partition());
		} catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
			log.error("Interrumpido al publicar en el topico {} con clave {}", topic, key, ex);
			throw new EventPublishException("Publicacion interrumpida en " + topic, ex);
		} catch (ExecutionException | TimeoutException ex) {
			log.error("No se pudo publicar en el topico {} con clave {}", topic, key, ex);
			throw new EventPublishException("No se pudo publicar en " + topic, ex);
		} catch (RuntimeException ex) {
			log.error("No se pudo encolar el evento hacia el topico {} con clave {}", topic, key, ex);
			throw new EventPublishException("No se pudo encolar en " + topic, ex);
		}
	}
}
