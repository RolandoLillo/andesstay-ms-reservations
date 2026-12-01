package com.andesstay.reservations.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.config.TopicConfig;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class KafkaTopicAdminConfigTest {

	private KafkaMessagingProperties properties() {
		KafkaMessagingProperties properties = new KafkaMessagingProperties();
		KafkaMessagingProperties.Topic events = new KafkaMessagingProperties.Topic("events.custom", 12345L, "compact");
		events.setPartitions(6);
		events.setReplicas(1);
		events.setMinInsyncReplicas(1);
		KafkaMessagingProperties.Topic activity = new KafkaMessagingProperties.Topic("activity.custom", 67890L, "compact");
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
		assertEquals("compact", events.configs().get(TopicConfig.CLEANUP_POLICY_CONFIG));
		assertEquals("compact", activity.configs().get(TopicConfig.CLEANUP_POLICY_CONFIG));
		assertEquals("12345", events.configs().get(TopicConfig.RETENTION_MS_CONFIG));
		assertEquals("67890", activity.configs().get(TopicConfig.RETENTION_MS_CONFIG));
	}

	@Test
	void defaultsDeTopicSonTresParticionesTresReplicasMinIsrDosYRetencionesPorTopic() {
		KafkaTopicAdminConfig config = new KafkaTopicAdminConfig();
		KafkaMessagingProperties defaults = new KafkaMessagingProperties();
		NewTopic events = config.reservationsEventsTopic(defaults);
		NewTopic activity = config.reservationsActivityTopic(defaults);

		assertEquals("reservations.events", events.name());
		assertEquals(3, events.numPartitions());
		assertEquals((short) 3, events.replicationFactor());
		assertEquals("2", events.configs().get(TopicConfig.MIN_IN_SYNC_REPLICAS_CONFIG));
		assertEquals("delete", events.configs().get(TopicConfig.CLEANUP_POLICY_CONFIG));
		assertEquals("604800000", events.configs().get(TopicConfig.RETENTION_MS_CONFIG));

		assertEquals("reservations.activity", activity.name());
		assertEquals(3, activity.numPartitions());
		assertEquals((short) 3, activity.replicationFactor());
		assertEquals("2", activity.configs().get(TopicConfig.MIN_IN_SYNC_REPLICAS_CONFIG));
		assertEquals("delete", activity.configs().get(TopicConfig.CLEANUP_POLICY_CONFIG));
		assertEquals("86400000", activity.configs().get(TopicConfig.RETENTION_MS_CONFIG));
	}
}
