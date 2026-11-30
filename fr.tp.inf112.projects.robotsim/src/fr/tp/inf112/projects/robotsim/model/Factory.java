package fr.tp.inf112.projects.robotsim.model;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import fr.tp.inf112.projects.canvas.controller.Observable;
import fr.tp.inf112.projects.canvas.controller.Observer;
import fr.tp.inf112.projects.canvas.model.Canvas;
import fr.tp.inf112.projects.canvas.model.Figure;
import fr.tp.inf112.projects.canvas.model.Style;
import fr.tp.inf112.projects.robotsim.model.shapes.PositionedShape;
import fr.tp.inf112.projects.robotsim.model.shapes.RectangularShape;

import fr.tp.inf112.projects.robotsim.model.concurrency.SynchronizedPosition;
import fr.tp.inf112.projects.robotsim.model.notifier.FactoryModelChangedNotifier;
import fr.tp.inf112.projects.robotsim.model.notifier.LocalFactoryModelChangedNotifier;

import com.fasterxml.jackson.annotation.JsonGetter;
import com.fasterxml.jackson.annotation.JsonIdentityInfo;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.ObjectIdGenerators;



// ex3 - the path finders of the robots also refer to the factory: it is written once
// in the JSON text and the other references are written as an id
@JsonIdentityInfo(generator = ObjectIdGenerators.IntSequenceGenerator.class)
public class Factory extends Component implements Canvas, Observable {

	private static final long serialVersionUID = 5156526483612458192L;

	private static final ComponentStyle DEFAULT = new ComponentStyle(5.0f);

	// ex3 - bidirectional relationship with Component.factory
	@JsonManagedReference
    private final List<Component> components;

	// ex4 - the observers are notified by a separate notifier object (SRP)
	// transient and @JsonIgnore: not part of the model data
	@JsonIgnore
	private transient FactoryModelChangedNotifier notifier;

	private transient boolean simulationStarted;

	private int pathResolution;


	// Added for Exercise 1: one lock per grid cell
	@JsonIgnore
	private transient SynchronizedPosition[][] synchronizedPositions;  // transient: the locks are only used while the program runs


	// ex3 - empty constructor for Jackson
	public Factory() {
		this(0, 0, null, 5);
	}

	public Factory(final int width,
				   final int height,
				   final String name,
				   final int pathResolution) {
		super(null, new RectangularShape(0, 0, width, height), name);

		this.pathResolution = pathResolution;
		components = new ArrayList<>();
		// ex4 - default notifier (simulation on the same computer)
		notifier = new LocalFactoryModelChangedNotifier();
		simulationStarted = false;
	}

	// ex4 - the notifier is null after reading the factory from a file (transient),
	// so a local notifier is created again
	@JsonIgnore
	public FactoryModelChangedNotifier getNotifier() {
		if (notifier == null) {
			notifier = new LocalFactoryModelChangedNotifier();
		}

		return notifier;
	}

	// ex4 - used by the microservice to set the Kafka notifier
	public void setNotifier(final FactoryModelChangedNotifier notifier) {
		this.notifier = notifier;
	}

	@Override
	public boolean addObserver(Observer observer) {
		return getNotifier().addObserver(observer);
	}

	@Override
	public boolean removeObserver(Observer observer) {
		return getNotifier().removeObserver(observer);
	}

	// ex4 - the notification is done by the notifier
	public void notifyObservers() {
		if (notifier != null) {
			notifier.notifyObservers();
		}

//		for (final Observer observer : getObservers()) {
//			observer.modelChanged();
//		}
	}

	public boolean addComponent(final Component component) {
		if (components.add(component)) {
			notifyObservers();

			return true;
		}

		return false;
	}

	public boolean removeComponent(final Component component) {
		if (components.remove(component)) {
			notifyObservers();

			return true;
		}

		return false;
	}

	protected List<Component> getComponents() {
		return components;
	}

	// ex3 - same list as the components, not serialized twice
	@JsonIgnore
	@SuppressWarnings({ "unchecked", "rawtypes" })
	@Override
	public Collection<Figure> getFigures() {
		return (Collection) components;
	}

	public int getPathResolution() {
		return pathResolution;
	}


	// Added for Exercise 1
	// returns the lock (synchronized position) of the cell containing the position
	/*
	 It returns null if the position is outside the factory.
	 It creates the cell's object the first time that cell is asked for.
	 */
	/*
	synchronized so that two robots asking for the same cell get the same object
	*/
	public synchronized SynchronizedPosition getSynchronizedPosition(final Position position) {
		final int xCoordinate = position.getxCoordinate();
		final int yCoordinate = position.getyCoordinate();

		if (xCoordinate < 0 || yCoordinate < 0 || xCoordinate >= getWidth() || yCoordinate >= getHeight()) {
			return null;
		}

		if (synchronizedPositions == null) {
			synchronizedPositions = new SynchronizedPosition[getWidth() / pathResolution + 1][getHeight() / pathResolution + 1];
		}

		final int xIndex = xCoordinate / pathResolution;
		final int yIndex = yCoordinate / pathResolution;

		if (synchronizedPositions[xIndex][yIndex] == null) {
			synchronizedPositions[xIndex][yIndex] = new SynchronizedPosition(xIndex * pathResolution, yIndex * pathResolution);
		}

		return synchronizedPositions[xIndex][yIndex];
	}



	public void setPathResolution(int pathResolution) {
		this.pathResolution = pathResolution;
	}

	@Override
	public String toString() {
		return super.toString() + " components=" + components + "]";
	}

	public boolean isSimulationStarted() {
		return simulationStarted;
	}

	// ex3 - simulationStarted is serialized by Jackson. isSimulationStarted() is @JsonIgnore
	// in Component, so a getter with another name is used
	@JsonGetter("simulationStarted")
	public boolean getMySimulationStarted() {
		return simulationStarted;
	}

	@JsonSetter("simulationStarted")
	public void setMySimulationStarted(final boolean simulationStarted) {
		this.simulationStarted = simulationStarted;
	}


	// old version (ex1): the global loop is replaced by one thread per component
	/*
	public void startSimulation() {
		if (!isSimulationStarted()) {
			this.simulationStarted = true;
			notifyObservers();

			while (isSimulationStarted()) {
				behave();

				try {
					Thread.sleep(100);
				}
				catch (final InterruptedException ex) {
					System.err.println("Simulation was abruptly interrupted");
				}
			}
		}
	}*/

	// the new method:
	public void startSimulation() {
		if (!isSimulationStarted()) {
			this.simulationStarted = true;
			notifyObservers();

			behave();
		}
	}

	public void stopSimulation() {
		if (isSimulationStarted()) {
			this.simulationStarted = false;

			notifyObservers();
		}
	}

	/*
	@Override
	public boolean behave() {
		boolean behaved = false;

		for (final Component component : getComponents()) {

			// Return true as soon as at least on of the components did behave
			behaved = component.behave() || behaved;
		}

		return behaved;
	}
	*/

	// the new method:
	@Override
	public boolean behave() {
		for (final Component component : getComponents()) {
			final Thread thread = new Thread(component);  // one thread per component, it executes the run() of the component
			thread.start();
			// start() and not run(): run() would be executed in the current thread
		}

		return true;
	}


	@Override
	public Style getStyle() {
		return DEFAULT;
	}

	public boolean hasObstacleAt(final PositionedShape shape) {
		for (final Component component : getComponents()) {
			if (component.overlays(shape) && !component.canBeOverlayed(shape)) {
				return true;
			}
		}

		return false;
	}

	public boolean hasMobileComponentAt(final PositionedShape shape,
										final Component movingComponent) {
		for (final Component component : getComponents()) {
			if (component != movingComponent && component.isMobile() && component.overlays(shape)) {
				return true;
			}
		}

		return false;
	}

	public Component getMobileComponentAt(	final Position position,
											final Component ignoredComponent) {
		if (position == null) {
			return null;
		}

		return getMobileComponentAt(new RectangularShape(position.getxCoordinate(), position.getyCoordinate(), 2, 2), ignoredComponent);
	}

	public Component getMobileComponentAt(	final PositionedShape shape,
											final Component ignoredComponent) {
		if (shape == null) {
			return null;
		}

		for (final Component component : getComponents()) {
			if (component != ignoredComponent && component.isMobile() && component.overlays(shape)) {
				return component;
			}
		}

		return null;
	}
}
