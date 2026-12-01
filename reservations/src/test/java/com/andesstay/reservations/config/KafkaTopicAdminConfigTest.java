package com.andesstay.reservations.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.config.TopicConfig;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class KafkaTopicAdminConfigTest {

	private KafkaMessagingProperties properties() {
		KafkaMessagingProperties properties = new KafkaMessagingProperties();
		KafkaMessagingProperties.Topic events = new KafkaMessagingProperties.Topic("events.custom");
		events.setPartitions(6);
		events.setReplicas(1);
		events.setMinInsyncReplicas(1);
		KafkaMessagingProperties.Topic activity = new KafkaMessagingProperties.Topic("activity.custom");
		activity.setPartitions(6);
		activity.setReplicas(1);
		activity.setMinInsyncReplicas(1);
		properties.getTopics().setEvents(events);
		properties.getTopics().setActivity(activity);
		return properties;
	}

	@Test
	void declaraTopicsConNombreParticionesReplicasYMinIsrParametrizados() {
		KafkaTopicAdminConfig config = new KafkaTopicAdminConfig();
		KafkaMessagingProperties properties = properties();

		NewTopic events = config.reservationsEventsTopic(properties);
		NewTopic activity = config.reservationsActivityTopic(properties);

		assertEquals("events.custom", events.name());
		assertEquals("activity.custom", activity.name());
		assertEquals(6, events.numPartitions());
		assertEquals(6, activity.numPartitions());
		assertEquals((short) 1, events.replicationFactor());
		assertEquals((short) 1, activity.replicationFactor());
		assertEquals("1", events.configs().get(TopicConfig.MIN_IN_SYNC_REPLICAS_CONFIG));
		assertEquals("1", activity.configs().get(TopicConfig.MIN_IN_SYNC_REPLICAS_CONFIG));
	}

	@Test
	void defaultsDeTopicSonTresParticionesTresReplicasYMinIsrDos() {
		KafkaTopicAdminConfig config = new KafkaTopicAdminConfig();
		NewTopic topic = config.reservationsEventsTopic(new KafkaMessagingProperties());

		assertEquals("reservations.events", topic.name());
		assertEquals(3, topic.numPartitions());
		assertEquals((short) 3, topic.replicationFactor());
		assertEquals("2", topic.configs().get(TopicConfig.MIN_IN_SYNC_REPLICAS_CONFIG));
	}
}
