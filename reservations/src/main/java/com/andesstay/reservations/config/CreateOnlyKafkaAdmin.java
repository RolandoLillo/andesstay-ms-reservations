package com.andesstay.reservations.config;

import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.NewTopic;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaAdmin;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

public class CreateOnlyKafkaAdmin extends KafkaAdmin {

	private static final Logger log = LoggerFactory.getLogger(CreateOnlyKafkaAdmin.class);

	public CreateOnlyKafkaAdmin(Map<String, Object> config) {
		super(config);
	}

	@Override
	protected Collection<NewTopic> newTopics() {
		Collection<NewTopic> candidates = super.newTopics();
		if (candidates.isEmpty()) {
			return candidates;
		}
		Set<String> existing;
		try (Admin admin = createAdmin()) {
			existing = admin.listTopics().names().get(getOperationTimeout(), TimeUnit.SECONDS);
		} catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
			log.error("Interrumpido al consultar topics Kafka existentes; no se crea ningun topic", ex);
			return List.of();
		} catch (Exception ex) {
			log.error("Brokers Kafka no disponibles; no se crea ningun topic. Topics declarados: {}",
					names(candidates), ex);
			return List.of();
		}
		List<NewTopic> missing = candidates.stream()
				.filter(topic -> !existing.contains(topic.name()))
				.toList();
		if (missing.isEmpty()) {
			log.info("Topics Kafka ya existentes, sin modificaciones: {}", names(candidates));
			return missing;
		}

		List<NewTopic> compatible = compatibleReplicas(missing);
		if (compatible.size() == missing.size()) {
			log.info("Topics Kafka inexistentes, seran creados: {}", names(missing));
		}
		return compatible;
	}

	private List<NewTopic> compatibleReplicas(List<NewTopic> topics) {
		try (Admin admin = createAdmin()) {
			int brokerCount = admin.describeCluster().nodes().get(getOperationTimeout(), TimeUnit.SECONDS).size();
			List<NewTopic> compatible = topics.stream()
					.filter(topic -> topic.replicationFactor() <= brokerCount)
					.toList();
			if (compatible.size() != topics.size()) {
				log.warn("Topics Kafka con replication factor superior a los {} brokers disponibles; no se declararan",
						brokerCount);
			}
			return compatible;
		} catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
			log.error("Interrumpido al verificar los brokers disponibles; no se crea ningun topic", ex);
			return List.of();
		} catch (Exception ex) {
			log.error("No fue posible verificar los brokers disponibles; no se crea ningun topic", ex);
			return List.of();
		}
	}

	private List<String> names(Collection<NewTopic> topics) {
		return topics.stream().map(NewTopic::name).collect(Collectors.toList());
	}
}
