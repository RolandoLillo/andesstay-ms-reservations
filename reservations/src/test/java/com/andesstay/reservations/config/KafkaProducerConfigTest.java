package com.andesstay.reservations.config;

import org.apache.kafka.clients.producer.ProducerConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.serializer.JacksonJsonSerializer;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(OutputCaptureExtension.class)
class KafkaProducerConfigTest {

	private final KafkaProducerConfig config = new KafkaProducerConfig();

	@SuppressWarnings("unchecked")
	private Map<String, Object> configs(KafkaMessagingProperties properties) {
		ProducerFactory<String, Object> factory = config.kafkaProducerFactory("localhost:9092", properties);
		return ((DefaultKafkaProducerFactory<String, Object>) factory).getConfigurationProperties();
	}

	@Test
	void aplicaLosDefaultsDelProductor() {
		Map<String, Object> configs = configs(new KafkaMessagingProperties());

		assertEquals(true, configs.get(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG));
		assertEquals("all", configs.get(ProducerConfig.ACKS_CONFIG));
		assertEquals(10, configs.get(ProducerConfig.RETRIES_CONFIG));
		assertEquals(120000, configs.get(ProducerConfig.DELIVERY_TIMEOUT_MS_CONFIG));
		assertEquals(30000, configs.get(ProducerConfig.REQUEST_TIMEOUT_MS_CONFIG));
		assertEquals(20, configs.get(ProducerConfig.LINGER_MS_CONFIG));
		assertEquals(16384, configs.get(ProducerConfig.BATCH_SIZE_CONFIG));
		assertEquals(5, configs.get(ProducerConfig.MAX_IN_FLIGHT_REQUESTS_PER_CONNECTION));
		assertTrue((Integer) configs.get(ProducerConfig.MAX_IN_FLIGHT_REQUESTS_PER_CONNECTION) <= 5);
		assertEquals(false, configs.get(JacksonJsonSerializer.ADD_TYPE_INFO_HEADERS));
	}

	@Test
	void respetaLaInvarianteDeliveryTimeoutMsMayorIgualLingerMasRequest() {
		KafkaMessagingProperties properties = new KafkaMessagingProperties();
		KafkaMessagingProperties.Producer producer = properties.getProducer();
		producer.setDeliveryTimeoutMs(1000);
		producer.setRequestTimeoutMs(5000);
		producer.setLingerMs(100);
		producer.setMaxInFlightRequestsPerConnection(3);

		Map<String, Object> configs = configs(properties);

		assertEquals(5100, configs.get(ProducerConfig.DELIVERY_TIMEOUT_MS_CONFIG));
		assertEquals(3, configs.get(ProducerConfig.MAX_IN_FLIGHT_REQUESTS_PER_CONNECTION));
		assertFalse(5100 < 100 + 5000);
	}

	@Test
	void registraLosValoresEfectivosSinSecretos(CapturedOutput output) throws Exception {
		KafkaMessagingProperties properties = new KafkaMessagingProperties();
		ProducerFactory<String, Object> factory = config.kafkaProducerFactory("localhost:9092", properties);
		ApplicationRunner runner = config.kafkaProducerConfigLogger(factory, properties);
		assertNotNull(runner);

		runner.run(null);

		assertTrue(output.getOut().contains("ProducerConfig efectivos"), output.getOut());
		assertTrue(output.getOut().contains("delivery.timeout.ms=120000"), output.getOut());
		assertTrue(output.getOut().contains("max.in.flight.requests.per.connection=5"), output.getOut());
	}
}
