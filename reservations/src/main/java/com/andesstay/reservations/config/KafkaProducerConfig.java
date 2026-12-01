package com.andesstay.reservations.config;

import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.serializer.JacksonJsonSerializer;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class KafkaProducerConfig {

	private static final Logger log = LoggerFactory.getLogger(KafkaProducerConfig.class);

	@Bean
	public ProducerFactory<String, Object> kafkaProducerFactory(
			@Value("${spring.kafka.bootstrap-servers}") String bootstrapServers,
			KafkaMessagingProperties properties) {
		KafkaMessagingProperties.Producer producer = properties.getProducer();
		int deliveryTimeoutMs = producer.effectiveDeliveryTimeoutMs();
		if (deliveryTimeoutMs != producer.getDeliveryTimeoutMs()) {
			log.warn("Ajustando delivery.timeout.ms de {} a {} para cumplir linger.ms + request.timeout.ms",
					producer.getDeliveryTimeoutMs(), deliveryTimeoutMs);
		}
		Map<String, Object> configs = new HashMap<>();
		configs.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
		configs.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
		configs.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, JacksonJsonSerializer.class);
		configs.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, producer.isEnableIdempotence());
		configs.put(ProducerConfig.ACKS_CONFIG, producer.getAcks());
		configs.put(ProducerConfig.RETRIES_CONFIG, producer.getRetries());
		configs.put(ProducerConfig.DELIVERY_TIMEOUT_MS_CONFIG, deliveryTimeoutMs);
		configs.put(ProducerConfig.REQUEST_TIMEOUT_MS_CONFIG, producer.getRequestTimeoutMs());
		configs.put(ProducerConfig.LINGER_MS_CONFIG, producer.getLingerMs());
		configs.put(ProducerConfig.BATCH_SIZE_CONFIG, producer.getBatchSize());
		configs.put(ProducerConfig.MAX_IN_FLIGHT_REQUESTS_PER_CONNECTION,
				producer.getMaxInFlightRequestsPerConnection());
		configs.put(JacksonJsonSerializer.ADD_TYPE_INFO_HEADERS, false);
		return new DefaultKafkaProducerFactory<>(configs);
	}

	@Bean
	public KafkaTemplate<String, Object> kafkaTemplate(ProducerFactory<String, Object> producerFactory) {
		return new KafkaTemplate<>(producerFactory);
	}

	@Bean
	public ApplicationRunner kafkaProducerConfigLogger(ProducerFactory<String, Object> producerFactory,
			KafkaMessagingProperties properties) {
		return args -> {
			Map<String, Object> configs = producerFactory.getConfigurationProperties();
			log.info("ProducerConfig efectivos: bootstrap.servers={} enable.idempotence={} acks={} retries={} "
							+ "delivery.timeout.ms={} request.timeout.ms={} linger.ms={} batch.size={} "
							+ "max.in.flight.requests.per.connection={} key.serializer={} value.serializer={}",
					configs.get(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG),
					configs.get(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG),
					configs.get(ProducerConfig.ACKS_CONFIG),
					configs.get(ProducerConfig.RETRIES_CONFIG),
					configs.get(ProducerConfig.DELIVERY_TIMEOUT_MS_CONFIG),
					configs.get(ProducerConfig.REQUEST_TIMEOUT_MS_CONFIG),
					configs.get(ProducerConfig.LINGER_MS_CONFIG),
					configs.get(ProducerConfig.BATCH_SIZE_CONFIG),
					configs.get(ProducerConfig.MAX_IN_FLIGHT_REQUESTS_PER_CONNECTION),
					configs.get(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG),
					configs.get(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG));
			log.info("ProducerConfig source={} delivery.timeout.ms >= linger.ms + request.timeout.ms: {}",
					properties.getSource(),
					(Integer) configs.get(ProducerConfig.DELIVERY_TIMEOUT_MS_CONFIG)
							>= (Integer) configs.get(ProducerConfig.LINGER_MS_CONFIG)
									+ (Integer) configs.get(ProducerConfig.REQUEST_TIMEOUT_MS_CONFIG));
		};
	}
}
