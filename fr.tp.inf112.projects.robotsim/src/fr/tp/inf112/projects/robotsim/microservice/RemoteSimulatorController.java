package fr.tp.inf112.projects.robotsim.microservice;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.JOptionPane;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.jsontype.BasicPolymorphicTypeValidator;
import com.fasterxml.jackson.databind.jsontype.PolymorphicTypeValidator;

import fr.tp.inf112.projects.canvas.controller.Observer;
import fr.tp.inf112.projects.canvas.model.Canvas;
import fr.tp.inf112.projects.canvas.model.CanvasPersistenceManager;
import fr.tp.inf112.projects.canvas.model.impl.BasicPoint;
import fr.tp.inf112.projects.graph.impl.BasicVertex;
import fr.tp.inf112.projects.robotsim.app.SimulatorController;
import fr.tp.inf112.projects.robotsim.kafka.FactorySimulationEventConsumer;
import fr.tp.inf112.projects.robotsim.model.Component;
import fr.tp.inf112.projects.robotsim.model.Factory;
import fr.tp.inf112.projects.robotsim.model.notifier.LocalFactoryModelChangedNotifier;
import fr.tp.inf112.projects.robotsim.model.shapes.PositionedShape;

/**
 * Exercise 3: controller that runs the simulation on the simulation microservice
 * instead of on the local factory model.
 */
public class RemoteSimulatorController extends SimulatorController {

	private static final Logger LOGGER = Logger.getLogger(RemoteSimulatorController.class.getName());

	// Address of the simulation microservice (server.port in its application.properties)
	private static final String SERVICE_HOST = "localhost";

	private static final int SERVICE_PORT = 8082;

	private final HttpClient httpClient;

	private final ObjectMapper objectMapper;

	// ex4 - holds the viewer and notifies it when a new model is received
	private final LocalFactoryModelChangedNotifier notifier;

	public RemoteSimulatorController(final Factory factoryModel,
									 final CanvasPersistenceManager persistenceManager) {
		super(factoryModel, persistenceManager);

		notifier = new LocalFactoryModelChangedNotifier();

		httpClient = HttpClient.newHttpClient();

		// same object mapper configuration as in the serialization test
		objectMapper = new ObjectMapper();

		final PolymorphicTypeValidator typeValidator = BasicPolymorphicTypeValidator.builder()
				.allowIfSubType(PositionedShape.class.getPackageName())
				.allowIfSubType(Component.class.getPackageName())
				.allowIfSubType(BasicVertex.class.getPackageName())
				// the conveyor shape uses BasicPoint objects of the canvas library
				.allowIfSubType(BasicPoint.class.getPackageName())
				.allowIfSubType(ArrayList.class.getName())
				.allowIfSubType(LinkedHashSet.class.getName())
				.build();

		objectMapper.activateDefaultTyping(typeValidator, ObjectMapper.DefaultTyping.NON_FINAL);
	}

	/**
	 * Asks the microservice to start simulating the displayed factory model, then
	 * refreshes the viewer with the simulation events received from Kafka until the
	 * simulation is stopped.
	 * The viewer calls this method in a background thread (ControllerWorker), so
	 * the loop of consumeMessages() does not freeze the window.
	 */
	@Override
	public void startAnimation() {
		final Factory factory = (Factory) getCanvas();

		// ex4 - the microservice reads the model from the persistence server,
		// so the model must be saved or opened first
		if (factory.getId() == null) {
			JOptionPane.showMessageDialog(null, "Save or open the factory model first.");

			return;
		}

		try {
			final String started = sendRequest("/simulation/start/" + factory.getId());
			LOGGER.info("Simulation of factory model '" + factory.getId() + "' started by the microservice: " + started + ".");

			if (Boolean.parseBoolean(started)) {
				// the displayed model is not started, so the remote model is read once,
				// otherwise the loop of consumeMessages() would stop at once
				setCanvas(getFactory());

				// ex4 - consume the simulation events instead of polling the microservice
				final FactorySimulationEventConsumer eventConsumer = new FactorySimulationEventConsumer(this);
				eventConsumer.consumeMessages();
			}
		}
		catch (final IOException | URISyntaxException ex) {
			LOGGER.log(Level.SEVERE, "Could not start the remote simulation.", ex);
		}
		catch (final InterruptedException ex) {
			LOGGER.log(Level.WARNING, "The remote simulation display was interrupted.", ex);
		}
	}

	/**
	 * Asks the microservice to stop the simulation. The loop of consumeMessages() then
	 * ends because the last event received from Kafka contains a model that is not
	 * started anymore.
	 */
	@Override
	public void stopAnimation() {
		final Factory factory = (Factory) getCanvas();

		try {
			final String stopped = sendRequest("/simulation/stop/" + factory.getId());
			LOGGER.info("Simulation of factory model '" + factory.getId() + "' stopped by the microservice: " + stopped + ".");
		}
		catch (final IOException | URISyntaxException ex) {
			LOGGER.log(Level.SEVERE, "Could not stop the remote simulation.", ex);
		}
		catch (final InterruptedException ex) {
			LOGGER.log(Level.WARNING, "Stopping the remote simulation was interrupted.", ex);
		}
	}

	/**
	 * Reads the factory model being simulated by the microservice.
	 * Only used once, when the animation is started.
	 */
	private Factory getFactory()
	throws InterruptedException, URISyntaxException, IOException {
		final String factoryAsJsonString = sendRequest("/simulation/" + getCanvas().getId());

		return objectMapper.readValue(factoryAsJsonString, Factory.class);
	}

	/**
	 * Sends a GET request to the microservice and returns the body of its response
	 */
	private String sendRequest(final String path)
	throws InterruptedException, URISyntaxException, IOException {
		final URI uri = new URI("http", null, SERVICE_HOST, SERVICE_PORT, path, null, null);

		final HttpRequest request = HttpRequest.newBuilder().uri(uri).GET().build();

		final HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

		if (response.statusCode() != 200) {
			throw new IOException("The microservice answered " + response.statusCode() + " to " + uri + ".");
		}

		return response.body();
	}

	/**
	 * Called by the event consumer with the JSON text of a simulation
	 * event. The object mapper parses it into a factory model.
	 */
	public void setCanvas(final String factoryAsJsonString) {
		try {
			setCanvas(objectMapper.readValue(factoryAsJsonString, Factory.class));
		}
		catch (final JsonProcessingException ex) {
			LOGGER.log(Level.SEVERE, "Could not read the factory model of a simulation event.", ex);
		}
	}

	/**
	 * Displays a new factory model and notifies the viewer that the model has
	 * changed.
	 */
	@Override
	public void setCanvas(final Canvas canvasModel) {
		super.setCanvas(canvasModel);

		notifier.notifyObservers();
	}

	/**
	 * The viewer is an observer of the local notifier of this
	 * controller, not of the factory model, which changes at each event.
	 */
	@Override
	public boolean addObserver(final Observer observer) {
		return notifier.addObserver(observer);
	}

	@Override
	public boolean removeObserver(final Observer observer) {
		return notifier.removeObserver(observer);
	}
}
