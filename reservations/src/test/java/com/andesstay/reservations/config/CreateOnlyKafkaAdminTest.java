package com.andesstay.reservations.config;

import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.CreateTopicsResult;
import org.apache.kafka.clients.admin.DescribeClusterResult;
import org.apache.kafka.clients.admin.DescribeTopicsResult;
import org.apache.kafka.clients.admin.ListTopicsResult;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.admin.TopicDescription;
import org.apache.kafka.common.KafkaException;
import org.apache.kafka.common.KafkaFuture;
import org.apache.kafka.common.Node;
import org.apache.kafka.common.errors.InvalidReplicationFactorException;
import org.apache.kafka.common.errors.UnknownTopicOrPartitionException;
import org.apache.kafka.common.internals.KafkaFutureImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ApplicationContext;
import org.springframework.kafka.config.TopicBuilder;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(OutputCaptureExtension.class)
class CreateOnlyKafkaAdminTest {

	private final NewTopic events = TopicBuilder.name("reservations.events")
			.partitions(3).replicas(3).build();

	private final NewTopic activity = TopicBuilder.name("reservations.activity")
			.partitions(3).replicas(3).build();

	private CreateOnlyKafkaAdmin adminWith(Admin admin) {
		ApplicationContext context = mock(ApplicationContext.class);
		doReturn(Map.of("events", events, "activity", activity))
				.when(context).getBeansOfType(NewTopic.class, false, false);
		CreateOnlyKafkaAdmin kafkaAdmin = new CreateOnlyKafkaAdmin(Map.of("bootstrap.servers", "localhost:9092")) {
			@Override
			protected Admin createAdmin() {
				return admin;
			}
		};
		kafkaAdmin.setApplicationContext(context);
		return kafkaAdmin;
	}

	private Admin adminListing(Set<String> names) {
		Admin admin = mock(Admin.class);
		ListTopicsResult result = mock(ListTopicsResult.class);
		when(result.names()).thenReturn(KafkaFuture.completedFuture(names));
		when(admin.listTopics()).thenReturn(result);
		DescribeClusterResult clusterResult = mock(DescribeClusterResult.class);
		when(clusterResult.nodes()).thenReturn(KafkaFuture.completedFuture(
				java.util.List.of(
						new Node(1, "localhost", 9092),
						new Node(2, "localhost", 9093),
						new Node(3, "localhost", 9094))));
		when(admin.describeCluster()).thenReturn(clusterResult);
		return admin;
	}

	@Test
	void casoUnoSoloDeclaraTopicsInexistentes(CapturedOutput output) {
		CreateOnlyKafkaAdmin kafkaAdmin = adminWith(adminListing(Set.of("otro.topic")));

		assertEquals(Set.of("reservations.events", "reservations.activity"),
				kafkaAdmin.newTopics().stream().map(NewTopic::name).collect(java.util.stream.Collectors.toSet()));
		assertTrue(output.getOut().contains("Topics Kafka inexistentes"), output.getOut());
	}

	@Test
	void casoDosNoModificaTopicsYaExistentes(CapturedOutput output) {
		CreateOnlyKafkaAdmin kafkaAdmin = adminWith(
				adminListing(Set.of("reservations.events", "reservations.activity")));

		assertTrue(kafkaAdmin.newTopics().isEmpty());
		assertTrue(output.getOut().contains("Topics Kafka ya existentes, sin modificaciones"), output.getOut());
	}

	@Test
	void casoTresBrokersCaidosNoRompeElArranque(CapturedOutput output) {
		Admin admin = mock(Admin.class);
		when(admin.listTopics()).thenThrow(new KafkaException("broker caido"));
		CreateOnlyKafkaAdmin kafkaAdmin = adminWith(admin);
		kafkaAdmin.setFatalIfBrokerNotAvailable(false);

		assertTrue(kafkaAdmin.newTopics().isEmpty());
		assertDoesNotThrow(kafkaAdmin::initialize);
		assertTrue(output.getOut().contains("Brokers Kafka no disponibles"), output.getOut());
	}

	@Test
	void casoCuatroRfTresContraUnBrokerNoRompeElArranque() {
		Admin admin = mock(Admin.class);
		ListTopicsResult listResult = mock(ListTopicsResult.class);
		when(listResult.names()).thenReturn(KafkaFuture.completedFuture(Set.of()));
		when(admin.listTopics()).thenReturn(listResult);

		DescribeClusterResult clusterResult = mock(DescribeClusterResult.class);
		when(clusterResult.clusterId()).thenReturn(KafkaFuture.completedFuture("cluster-1"));
		when(clusterResult.nodes()).thenReturn(KafkaFuture.completedFuture(
				java.util.List.of(new Node(1, "localhost", 9092))));
		when(admin.describeCluster()).thenReturn(clusterResult);

		DescribeTopicsResult describeResult = mock(DescribeTopicsResult.class);
		KafkaFutureImpl<TopicDescription> missingTopicFuture = new KafkaFutureImpl<>();
		missingTopicFuture.completeExceptionally(new UnknownTopicOrPartitionException("missing"));
		when(describeResult.topicNameValues()).thenReturn(Map.of(
				"reservations.events", missingTopicFuture,
				"reservations.activity", missingTopicFuture));
		when(admin.describeTopics(anyCollection())).thenReturn(describeResult);

		CreateTopicsResult createResult = mock(CreateTopicsResult.class);
		KafkaFutureImpl<Void> rfError = new KafkaFutureImpl<>();
		rfError.completeExceptionally(new InvalidReplicationFactorException(
				"Replication factor: 3 larger than available brokers: 1."));
		when(createResult.all()).thenReturn(rfError);
		when(admin.createTopics(anyCollection())).thenReturn(createResult);

		CreateOnlyKafkaAdmin kafkaAdmin = adminWith(admin);
		kafkaAdmin.setFatalIfBrokerNotAvailable(false);
		kafkaAdmin.setModifyTopicConfigs(false);

		assertFalse(assertDoesNotThrow(kafkaAdmin::initialize));
	}
}
