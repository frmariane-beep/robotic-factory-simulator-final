package fr.tp.inf112.projects.robotsim.kafka;

import java.util.Properties;

import org.apache.kafka.clients.consumer.ConsumerConfig;

import fr.tp.inf112.projects.robotsim.model.Factory;

/**
 * Exercise 4: Kafka settings shared by the simulation microservice (producer)
 * and the simulator viewer (consumer).
 */
public class SimulationServiceUtils {

	public static final String BOOTSTRAP_SERVERS = "localhost:9092";

	private static final String GROUP_ID = "Factory-Simulation-Group";

	private static final String AUTO_OFFSET_RESET = "earliest";

	private static final String TOPIC = "simulation-topic-";

	/**
	 * Name of the topic receiving the simulation events of a factory model. It is
	 * used by both the producer and the consumer so that they use the same topic.
	 * A Kafka topic name accepts only letters, digits, '.', '_' and '-', so the
	 * other characters of the id (a space for example) are replaced by '_'.
	 */
	public static String getTopicName(final Factory factoryModel) {
		return TOPIC + factoryModel.getId().replaceAll("[^a-zA-Z0-9._-]", "_");
	}

	public static Properties getDefaultConsumerProperties() {
		final Properties props = new Properties();
		props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, BOOTSTRAP_SERVERS);
		props.put(ConsumerConfig.GROUP_ID_CONFIG, GROUP_ID);
		props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, AUTO_OFFSET_RESET);

		return props;
	}
}
