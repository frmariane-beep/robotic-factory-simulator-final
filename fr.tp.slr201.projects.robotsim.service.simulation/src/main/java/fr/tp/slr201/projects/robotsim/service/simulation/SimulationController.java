package fr.tp.slr201.projects.robotsim.service.simulation;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import fr.tp.inf112.projects.robotsim.model.Factory;
import fr.tp.inf112.projects.robotsim.model.notifier.FactoryModelChangedNotifier;
import fr.tp.inf112.projects.robotsim.persistence.RemoteFactoryPersistenceManager;

/**
 * Exercise 3: REST controller of the simulation microservice. It runs the
 * simulation of factory models read from the persistence server of Exercise 2.
 */
@RestController
public class SimulationController {

	private static final Logger LOGGER = Logger.getLogger(SimulationController.class.getName());

	// The factory models currently simulated by this server, identified by their id
	private final Map<String, Factory> simulatedFactories;

	// Client of the persistence server developed in Exercise 2
	private final RemoteFactoryPersistenceManager persistenceManager;

	// ex4 - created by SimulationServiceConfig and injected by Spring
	@Autowired
	private KafkaTemplate<String, Factory> simulationEventTemplate;

	public SimulationController() {
		simulatedFactories = new HashMap<>();
		persistenceManager = new RemoteFactoryPersistenceManager(null);
	}

	/**
	 * 1. Starts simulating the factory model identified by the given id.
	 */
	@GetMapping("/simulation/start/{id}")
	public synchronized boolean startSimulation(@PathVariable("id") final String id) {
		LOGGER.info("Request to start the simulation of factory model '" + id + "'.");

		try {
			// a. Read the factory model from the persistence server
			final Factory factory = (Factory) persistenceManager.read(id);

			// If this model was already simulated, stop the old simulation first
			final Factory previousFactory = simulatedFactories.get(id);

			if (previousFactory != null) {
				previousFactory.stopSimulation();
			}

			// b. Store it in the list of models being simulated
			simulatedFactories.put(id, factory);

			// ex4 - the changes of the model are published to Kafka
			final FactoryModelChangedNotifier notifier = new KafkaFactoryModelChangeNotifier(factory, simulationEventTemplate);
			factory.setNotifier(notifier);

			// c. Start its simulation
			factory.startSimulation();
			LOGGER.info("Simulation of factory model '" + id + "' started.");

			// d. Everything went well
			return true;
		}
		catch (final IOException | ClassCastException ex) {
			LOGGER.log(Level.SEVERE, "Could not start the simulation of factory model '" + id + "'.", ex);

			return false;
		}
	}

	/**
	 * 2. Returns the factory model identified by the given id, as it is currently
	 * being simulated.
	 */
	@GetMapping("/simulation/{id}")
	public synchronized Factory getSimulatedFactory(@PathVariable("id") final String id) {
		final Factory factory = simulatedFactories.get(id);

		if (factory == null) {
			LOGGER.warning("Factory model '" + id + "' is not being simulated.");
		}
		else {
			LOGGER.fine("Sending factory model '" + id + "'.");
		}

		return factory;
	}

	/**
	 * 3. Stops the simulation of the factory model identified by the given id.
	 */
	@GetMapping("/simulation/stop/{id}")
	public synchronized boolean stopSimulation(@PathVariable("id") final String id) {
		LOGGER.info("Request to stop the simulation of factory model '" + id + "'.");

		final Factory factory = simulatedFactories.get(id);

		if (factory == null) {
			LOGGER.warning("Factory model '" + id + "' is not being simulated.");

			return false;
		}

		factory.stopSimulation();
		LOGGER.info("Simulation of factory model '" + id + "' stopped.");

		return true;
	}
}