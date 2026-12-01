package com.andesstay.reservations.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "andesstay.kafka")
public class KafkaMessagingProperties {

	private String source = "andesstay-ms-reservations";

	private Topics topics = new Topics();

	private Producer producer = new Producer();

	public String getSource() {
		return source;
	}

	public void setSource(String source) {
		this.source = source;
	}

	public Topics getTopics() {
		return topics;
	}

	public void setTopics(Topics topics) {
		this.topics = topics;
	}

	public Producer getProducer() {
		return producer;
	}

	public void setProducer(Producer producer) {
		this.producer = producer;
	}

	public static class Topics {
		private Topic events = new Topic("reservations.events", 604800000L, "delete");

		private Topic activity = new Topic("reservations.activity", 86400000L, "delete");

		public Topic getEvents() {
			return events;
		}

		public void setEvents(Topic events) {
			this.events = events;
		}

		public Topic getActivity() {
			return activity;
		}

		public void setActivity(Topic activity) {
			this.activity = activity;
		}
	}

	public static class Topic {
		private String name;

		private int partitions = 3;

		private int replicas = 3;

		private int minInsyncReplicas = 2;

		private long retentionMs = 604800000L;

		private String cleanupPolicy = "delete";

		public Topic() {
		}

		public Topic(String name) {
			this.name = name;
		}

		public Topic(String name, long retentionMs, String cleanupPolicy) {
			this.name = name;
			this.retentionMs = retentionMs;
			this.cleanupPolicy = cleanupPolicy;
		}

		public String getName() {
			return name;
		}

		public void setName(String name) {
			this.name = name;
		}

		public int getPartitions() {
			return partitions;
		}

		public void setPartitions(int partitions) {
			this.partitions = partitions;
		}

		public int getReplicas() {
			return replicas;
		}

		public void setReplicas(int replicas) {
			this.replicas = replicas;
		}

		public int getMinInsyncReplicas() {
			return minInsyncReplicas;
		}

		public void setMinInsyncReplicas(int minInsyncReplicas) {
			this.minInsyncReplicas = minInsyncReplicas;
		}

		public long getRetentionMs() {
			return retentionMs;
		}

		public void setRetentionMs(long retentionMs) {
			this.retentionMs = retentionMs;
		}

		public String getCleanupPolicy() {
			return cleanupPolicy;
		}

		public void setCleanupPolicy(String cleanupPolicy) {
			this.cleanupPolicy = cleanupPolicy;
		}
	}

	public static class Producer {
		private boolean enableIdempotence = true;

		private String acks = "all";

		private int retries = 10;

		private int deliveryTimeoutMs = 120000;

		private int requestTimeoutMs = 30000;

		private int lingerMs = 20;

		private int batchSize = 16384;

		private int maxInFlightRequestsPerConnection = 5;

		public boolean isEnableIdempotence() {
			return enableIdempotence;
		}

		public void setEnableIdempotence(boolean enableIdempotence) {
			this.enableIdempotence = enableIdempotence;
		}

		public String getAcks() {
			return acks;
		}

		public void setAcks(String acks) {
			this.acks = acks;
		}

		public int getRetries() {
			return retries;
		}

		public void setRetries(int retries) {
			this.retries = retries;
		}

		public int getDeliveryTimeoutMs() {
			return deliveryTimeoutMs;
		}

		public void setDeliveryTimeoutMs(int deliveryTimeoutMs) {
			this.deliveryTimeoutMs = deliveryTimeoutMs;
		}

		public int getRequestTimeoutMs() {
			return requestTimeoutMs;
		}

		public void setRequestTimeoutMs(int requestTimeoutMs) {
			this.requestTimeoutMs = requestTimeoutMs;
		}

		public int getLingerMs() {
			return lingerMs;
		}

		public void setLingerMs(int lingerMs) {
			this.lingerMs = lingerMs;
		}

		public int getBatchSize() {
			return batchSize;
		}

		public void setBatchSize(int batchSize) {
			this.batchSize = batchSize;
		}

		public int getMaxInFlightRequestsPerConnection() {
			return maxInFlightRequestsPerConnection;
		}

		public void setMaxInFlightRequestsPerConnection(int maxInFlightRequestsPerConnection) {
			this.maxInFlightRequestsPerConnection = maxInFlightRequestsPerConnection;
		}

		public int effectiveDeliveryTimeoutMs() {
			return Math.max(deliveryTimeoutMs, lingerMs + requestTimeoutMs);
		}
	}
}
