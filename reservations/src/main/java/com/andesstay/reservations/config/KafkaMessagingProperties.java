package com.andesstay.reservations.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "andesstay.kafka")
public class KafkaMessagingProperties {

	private String source = "andesstay-ms-reservations";

	private Topics topics = new Topics();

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

	public static class Topics {
		private Topic events = new Topic("reservations.events");

		private Topic activity = new Topic("reservations.activity");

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

		public Topic() {
		}

		public Topic(String name) {
			this.name = name;
		}

		public String getName() {
			return name;
		}

		public void setName(String name) {
			this.name = name;
		}
	}
}
