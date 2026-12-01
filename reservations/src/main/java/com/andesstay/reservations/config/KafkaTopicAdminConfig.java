package com.andesstay.reservations.config;

import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.config.TopicConfig;
import org.springframework.kafka.config.TopicBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaAdmin;

import java.util.Map;

@Configuration
public class KafkaTopicAdminConfig {

	private static final Logger log = LoggerFactory.getLogger(KafkaTopicAdminConfig.class);

	@Bean
	public KafkaAdmin kafkaAdmin(@Value("${spring.kafka.bootstrap-servers}") String bootstrapServers) {
		CreateOnlyKafkaAdmin admin = new CreateOnlyKafkaAdmin(
				Map.of(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers));
		admin.setFatalIfBrokerNotAvailable(false);
		admin.setModifyTopicConfigs(false);
		admin.setOperationTimeout(10);
		return admin;
	}

	@Bean
	public NewTopic reservationsEventsTopic(KafkaMessagingProperties properties) {
		return buildTopic(properties.getTopics().getEvents());
	}

	@Bean
	public NewTopic reservationsActivityTopic(KafkaMessagingProperties properties) {
		return buildTopic(properties.getTopics().getActivity());
	}

	private NewTopic buildTopic(KafkaMessagingProperties.Topic topic) {
		log.info("Declarando topic Kafka name={} partitions={} replicas={} min.insync.replicas={} cleanup.policy={} retention.ms={}",
				topic.getName(), topic.getPartitions(), topic.getReplicas(),
				topic.getMinInsyncReplicas(), topic.getCleanupPolicy(), topic.getRetentionMs());
		return TopicBuilder.name(topic.getName())
				.partitions(topic.getPartitions())
				.replicas(topic.getReplicas())
				.config(TopicConfig.MIN_IN_SYNC_REPLICAS_CONFIG, String.valueOf(topic.getMinInsyncReplicas()))
				.config(TopicConfig.CLEANUP_POLICY_CONFIG, topic.getCleanupPolicy())
				.config(TopicConfig.RETENTION_MS_CONFIG, String.valueOf(topic.getRetentionMs()))
				.build();
	}
}
