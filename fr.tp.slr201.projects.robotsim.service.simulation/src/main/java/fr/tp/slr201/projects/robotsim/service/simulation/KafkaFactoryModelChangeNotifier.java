package fr.tp.slr201.projects.robotsim.service.simulation;

import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.kafka.support.SendResult;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;

import fr.tp.inf112.projects.canvas.controller.Observer;
import fr.tp.inf112.projects.robotsim.kafka.SimulationServiceUtils;
import fr.tp.inf112.projects.robotsim.model.Factory;
import fr.tp.inf112.projects.robotsim.model.notifier.FactoryModelChangedNotifier;

/**
 * Exercise 4: instead of notifying observers directly, publishes each change of
 * the factory model as an event to a Kafka topic.
 */
public class KafkaFactoryModelChangeNotifier implements FactoryModelChangedNotifier {

	private static final Logger LOGGER = Logger.getLogger(KafkaFactoryModelChangeNotifier.class.getName());

	private final Factory factoryModel;

	private final KafkaTemplate<String, Factory> simulationEventTemplate;

	public KafkaFactoryModelChangeNotifier(final Factory factoryModel,
										   final KafkaTemplate<String, Factory> simulationEventTemplate) {
		this.factoryModel = factoryModel;
		this.simulationEventTemplate = simulationEventTemplate;

		// topic of this factory model, named with its id as suffix
		final NewTopic topic = TopicBuilder.name(SimulationServiceUtils.getTopicName(factoryModel)).build();
		LOGGER.info("Simulation events of factory model '" + factoryModel.getId() + "' are published to topic '" + topic.name() + "'.");
	}

	/**
	 * Publishes the factory model as a message to its Kafka topic.
	 */
	@Override
	public void notifyObservers() {
		final Message<Factory> factoryMessage = MessageBuilder.withPayload(factoryModel)
				.setHeader(KafkaHeaders.TOPIC, SimulationServiceUtils.getTopicName(factoryModel))
				.build();

		final CompletableFuture<SendResult<String, Factory>> sendResult = simulationEventTemplate.send(factoryMessage);

		sendResult.whenComplete((result, ex) -> {
			if (ex != null) {
				LOGGER.log(Level.SEVERE, "Could not publish a simulation event of factory model '" + factoryModel.getId() + "'.", ex);
			}
		});
	}

	/**
	 * The observers of a remote simulation are the Kafka consumers: they subscribe
	 * to the topic, not to this object.
	 */
	@Override
	public boolean addObserver(final Observer observer) {
		return false;
	}

	@Override
	public boolean removeObserver(final Observer observer) {
		return false;
	}
}
