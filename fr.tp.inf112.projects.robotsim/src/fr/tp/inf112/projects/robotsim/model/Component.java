package fr.tp.inf112.projects.robotsim.model;

import java.io.Serializable;

import fr.tp.inf112.projects.canvas.model.Figure;
import fr.tp.inf112.projects.canvas.model.Style;
import fr.tp.inf112.projects.robotsim.model.shapes.PositionedShape;
import fr.tp.inf112.projects.canvas.model.Shape;


import java.util.logging.Level;
import java.util.logging.Logger;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonIgnore;


public abstract class Component implements Figure, Serializable, Runnable {
	// Runnable: each component (robot, room, machine…) can be run by its own thread

	private static final long serialVersionUID = -5960950869184030220L;

	// ex2 - Logger:
	private static final Logger LOGGER = Logger.getLogger(Component.class.getName());



	private String id;

	// ex3 - back reference of Factory.components (bidirectional relationship)
	@JsonBackReference
	private final Factory factory;

	private final PositionedShape positionedShape;

	private final String name;

	protected Component(final Factory factory,
						final PositionedShape shape,
						final String name) {
		this.factory = factory;
		this.positionedShape = shape;
		this.name = name;

		if (factory != null) {
			factory.addComponent(this);
		}
	}

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public PositionedShape getPositionedShape() {
		return positionedShape;
	}

	// ex3 - derived from the shape, not serialized
	@JsonIgnore
	public Position getPosition() {
		final PositionedShape shape = getPositionedShape();

		return shape == null ? null : shape.getPosition();
	}

	protected Factory getFactory() {
		return factory;
	}

	// ex3 - derived, not serialized (null safe)
	@JsonIgnore
	@Override
	public int getxCoordinate() {
		final PositionedShape shape = getPositionedShape();

		return shape == null ? -1 : shape.getxCoordinate();
	}

	protected boolean setxCoordinate(int xCoordinate) {
		if ( getPositionedShape().setxCoordinate( xCoordinate ) ) {
			notifyObservers();

			return true;
		}

		return false;
	}

	// ex3 - derived, not serialized (null safe)
	@JsonIgnore
	@Override
	public int getyCoordinate() {
		final PositionedShape shape = getPositionedShape();

		return shape == null ? -1 : shape.getyCoordinate();
	}

	protected boolean setyCoordinate(final int yCoordinate) {
		if (getPositionedShape().setyCoordinate(yCoordinate) ) {
			notifyObservers();

			return true;
		}

		return false;
	}

	protected void notifyObservers() {
		// ex3 - the factory is null while Jackson builds the object
		if (getFactory() != null) {
			getFactory().notifyObservers();
		}
	}

	public String getName() {
		return name;
	}

	@Override
	public String toString() {
		return getClass().getSimpleName() + " [name=" + name + " xCoordinate=" + getxCoordinate() + ", yCoordinate=" + getyCoordinate()
				+ ", shape=" + getPositionedShape();
	}

	// ex3 - derived from the shape, not serialized
	@JsonIgnore
	public int getWidth() {
		final PositionedShape shape = getPositionedShape();

		return shape == null ? -1 : shape.getWidth();
	}

	// ex3 - derived from the shape, not serialized
	@JsonIgnore
	public int getHeight() {
		final PositionedShape shape = getPositionedShape();

		return shape == null ? -1 : shape.getHeight();
	}

	public boolean behave() {
		return false;
	}

	// ex3 - not serialized
	@JsonIgnore
	public boolean isMobile() {
		return false;
	}

	public boolean overlays(final Component component) {
		return overlays(component.getPositionedShape());
	}

	public boolean overlays(final PositionedShape shape) {
		return getPositionedShape().overlays(shape);
	}

	public boolean canBeOverlayed(final PositionedShape shape) {
		return false;
	}

	// ex3 - derived, not serialized
	@JsonIgnore
	@Override
	public Style getStyle() {
		return ComponentStyle.DEFAULT;
	}

	// ex3 - same object as getPositionedShape(), not serialized twice
	@JsonIgnore
	@Override
	public Shape getShape() {
		return getPositionedShape();
	}

	// ex3 - derived from the factory, not serialized
	@JsonIgnore
	public boolean isSimulationStarted() {
		return getFactory() != null && getFactory().isSimulationStarted();
	}







	// added by me
	@Override
	public void run() {
		while (isSimulationStarted()) {  // runs until the simulation is stopped
			behave();  // one step of the component (one cell for a robot)

			try {
				Thread.sleep(50);
			}
			catch (final InterruptedException ex) {
				LOGGER.log(Level.WARNING,"Component " + getName() + " was interrupted");
			}
		}
	}
}
