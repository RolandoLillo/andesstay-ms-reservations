package com.andesstay.reservations.event;

import com.andesstay.reservations.config.KafkaMessagingProperties;
import com.andesstay.reservations.exception.EventPublishException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
@RequiredArgsConstructor
public class ReservationEventProducer {

	private static final Logger log = LoggerFactory.getLogger(ReservationEventProducer.class);

	private static final long PUBLISH_TIMEOUT_SECONDS = 5;

	private final KafkaTemplate<String, Object> kafkaTemplate;

	private final KafkaMessagingProperties properties;

	public void publish(ReservationEvent event) {
		String key = String.valueOf(event.resourceId());
		String eventsTopic = properties.getTopics().getEvents().getName();
		String activityTopic = properties.getTopics().getActivity().getName();
		send(eventsTopic, key, event);
		send(activityTopic, key, ReservationActivity.from(event));
	}

	private void send(String topic, String key, Object payload) {
		try {
			SendResult<String, Object> result = kafkaTemplate.send(topic, key, payload)
					.get(PUBLISH_TIMEOUT_SECONDS, TimeUnit.SECONDS);
			log.info("Evento publicado en el topico {} con clave {} (particion {})",
					topic, key, result.getRecordMetadata().partition());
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
