package fr.tp.inf112.projects.robotsim.model;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import fr.tp.inf112.projects.canvas.model.Style;
import fr.tp.inf112.projects.canvas.model.impl.RGBColor;
import fr.tp.inf112.projects.robotsim.model.motion.Motion;
import fr.tp.inf112.projects.robotsim.model.path.FactoryPathFinder;
import fr.tp.inf112.projects.robotsim.model.shapes.CircularShape;
import fr.tp.inf112.projects.robotsim.model.shapes.PositionedShape;
import fr.tp.inf112.projects.robotsim.model.shapes.RectangularShape;


import fr.tp.inf112.projects.robotsim.model.concurrency.SynchronizedPosition;

import com.fasterxml.jackson.annotation.JsonIgnore;




public class Robot extends Component {

	private static final long serialVersionUID = -1218857231970296747L;

	private static final Style STYLE = new ComponentStyle(RGBColor.GREEN, RGBColor.BLACK, 3.0f, null);

	private static final Style BLOCKED_STYLE = new ComponentStyle(RGBColor.RED, RGBColor.BLACK, 3.0f, new float[]{4.0f});

	private final Battery battery;

	private int speed;

	private List<Component> targetComponents;

	@JsonIgnore
	private transient Iterator<Component> targetComponentsIterator;

	private Component currTargetComponent;

	@JsonIgnore
	private transient Iterator<Position> currentPathPositionsIter;

	// ex3 - transient but NOT @JsonIgnore: it is serialized so that the remote viewer shows
	// the blocked robots in red (through isBlocked() / setBlocked())
	private transient boolean blocked;

	private Position blockedTargetPosition;

	private FactoryPathFinder pathFinder;

	// Added for Exercise 1
	// locks held by the robot: currentCell = cell it stands on, nextCell = cell reserved for the next move
	@JsonIgnore
	private transient SynchronizedPosition currentCell;
	@JsonIgnore
	private transient SynchronizedPosition nextCell;



	// ex3 - empty constructor for Jackson
	public Robot() {
		this(null, null, null, null, null);
	}

	public Robot(final Factory factory,
				 final FactoryPathFinder pathFinder,
				 final CircularShape shape,
				 final Battery battery,
				 final String name ) {
		super(factory, shape, name);

		this.pathFinder = pathFinder;

		this.battery = battery;

		targetComponents = new ArrayList<>();
		currTargetComponent = null;
		currentPathPositionsIter = null;
		speed = 5;
		setBlocked(false);
		blockedTargetPosition = null;
	}

	@Override
	public String toString() {
		return super.toString() + " battery=" + battery + "]";
	}

	// ex3 - public so that Jackson serializes it
	public int getSpeed() {
		return speed;
	}

	public void setSpeed(final int speed) {
		this.speed = speed;
	}

	// ex3 - getters so that Jackson serializes these attributes
	public Battery getBattery() {
		return battery;
	}

	public FactoryPathFinder getPathFinder() {
		return pathFinder;
	}

	public Position getBlockedTargetPosition() {
		return blockedTargetPosition;
	}

	// ex3 - public so that Jackson serializes the targets
	public List<Component> getTargetComponents() {
		if (targetComponents == null) {
			targetComponents = new ArrayList<>();
		}

		return targetComponents;
	}

	public boolean addTargetComponent(final Component targetComponent) {
		return getTargetComponents().add(targetComponent);
	}

	public boolean removeTargetComponent(final Component targetComponent) {
		return getTargetComponents().remove(targetComponent);
	}

	@Override
	public boolean isMobile() {
		return true;
	}

	public boolean isBlocked() {
		return blocked;
	}

	public void setBlocked(boolean blocked) {
		if ( this.blocked != blocked) {
			this.blocked = blocked;
			notifyObservers();
		}
	}

	@Override
	public boolean behave() {
		if (getTargetComponents().isEmpty()) {
			return false;
		}

		if (currTargetComponent == null || hasReachedCurrentTarget()) {
			currTargetComponent = nextTargetComponentToVisit();

			computePathToCurrentTargetComponent();
		}

		else if (currentPathPositionsIter == null) {
			// after reading the factory from a file the path is null (transient): computed again
			computePathToCurrentTargetComponent();
		}

		return moveToNextPathPosition() != 0;
	}

	private Component nextTargetComponentToVisit() {
		// after reading the factory from a file the iterator is null (transient): continue
		// after the current target instead of starting the list again
		if (targetComponentsIterator == null && currTargetComponent != null) {
			targetComponentsIterator = getTargetComponents().iterator();

			while (targetComponentsIterator.hasNext() && targetComponentsIterator.next() != currTargetComponent) {
				// skip the targets before the current one
			}
		}

		if (targetComponentsIterator == null || !targetComponentsIterator.hasNext()) {
			targetComponentsIterator = getTargetComponents().iterator();
		}

		return targetComponentsIterator.hasNext() ? targetComponentsIterator.next() : null;
	}



	// i modified this method
	private int moveToNextPathPosition() {
		final Motion motion = computeMotion();

		int displacement = motion == null ? 0 : motion.moveToTarget();
		// Added for Exercise 1: free the cell the robot just left
		if (motion != null) {  // otherwise every visited cell would stay locked
			releasePreviousCell();
		}


		if (displacement != 0) {
			notifyObservers();
		}
		else if (isLivelyLocked()) {
			final Position freeNeighbouringPosition = findFreeNeighbouringPosition();

			if (freeNeighbouringPosition != null) {
				blockedTargetPosition = freeNeighbouringPosition;
				displacement = moveToNextPathPosition();
				computePathToCurrentTargetComponent();
			}
		}

		return displacement;
	}


	// ex3 - derived, not serialized
	@JsonIgnore
	public boolean isLivelyLocked() {
		final Position blockedTargetPosition = getBlockedTargetPosition();

		if (blockedTargetPosition == null) {
			return false;
		}

		final Component otherRobot = getFactory().getMobileComponentAt(blockedTargetPosition, this);

		return otherRobot != null &&
			   getPosition().equals(((Robot) otherRobot).getBlockedTargetPosition());
	}

	private Position findFreeNeighbouringPosition() {
		final int resolution = getFactory().getPathResolution();
		final int xCoordinate = getxCoordinate();
		final int yCoordinate = getyCoordinate();

		// step aside, perpendicular to the direction of the other robot,
		// to leave its path instead of moving backward along it
		final Position[] neighbours;

		if (getBlockedTargetPosition().getyCoordinate() == yCoordinate) {
			neighbours = new Position[] { new Position(xCoordinate, yCoordinate + resolution),
										  new Position(xCoordinate, yCoordinate - resolution) };
		}
		else {
			neighbours = new Position[] { new Position(xCoordinate + resolution, yCoordinate),
										  new Position(xCoordinate - resolution, yCoordinate) };
		}

		for (final Position neighbour : neighbours) {
			if (isFreePosition(neighbour)) {
				return neighbour;
			}
		}

		return null;
	}

	private boolean isFreePosition(final Position position) {
		final int xCoordinate = position.getxCoordinate();
		final int yCoordinate = position.getyCoordinate();

		if (xCoordinate < 0 || yCoordinate < 0 ||
			xCoordinate >= getFactory().getWidth() || yCoordinate >= getFactory().getHeight()) {
			return false;
		}

		final int resolution = getFactory().getPathResolution();
		final PositionedShape shape = new RectangularShape(xCoordinate, yCoordinate, resolution, resolution);

		return !getFactory().hasObstacleAt(shape) && !getFactory().hasMobileComponentAt(shape, this);
	}



	////////////////////////////////////////


	private void computePathToCurrentTargetComponent() {
		final List<Position> currentPathPositions = pathFinder.findPath(this, currTargetComponent);
		currentPathPositionsIter = currentPathPositions.iterator();
	}

	private Motion computeMotion() {
		if (blockedTargetPosition == null && !currentPathPositionsIter.hasNext()) {  // no path (red) only if there is no remembered cell and no next cell
			// There is no free path to the target
			setBlocked(true);

			return null;
		}

		// a path exists again, so the robot is not blocked anymore (green)
		setBlocked(false);

		final Position targetPosition = getTargetPosition();
		final PositionedShape shape = new RectangularShape(targetPosition.getxCoordinate(),
														   targetPosition.getyCoordinate(),
				   										   2,
				   										   2);

		// If there is another robot, memorize the blocked target position for the next run
		if (getFactory().hasMobileComponentAt(shape, this)) {
			this.blockedTargetPosition = targetPosition;

			return null;
		}


		// Added for Exercise 1, Step 5: lock the target cell before moving;
		// if another robot holds it, wait for the next behave() call
		if (!lockNextCell(targetPosition)) {
			this.blockedTargetPosition = targetPosition;

			return null;
		}

		// Reset the memorized position
		this.blockedTargetPosition = null;

		return new Motion(getPosition(), targetPosition);
	}

	private Position getTargetPosition() {
		// If a target position was memorized, it means that the robot was blocked during the last iteration
		// so it waited for another robot to pass. So try to move to this memorized position otherwise move to
		// the next position from the path
		return this.blockedTargetPosition == null ? currentPathPositionsIter.next() : this.blockedTargetPosition;
	}

	private boolean hasReachedCurrentTarget() {
		return getPositionedShape().overlays(currTargetComponent.getPositionedShape());
	}

	@Override
	public boolean canBeOverlayed(final PositionedShape shape) {
		return true;
	}

	@Override
	public Style getStyle() {
		return isBlocked() ? BLOCKED_STYLE : STYLE;
	}








	///// the used mehods:
	// Added for Exercise 1
	// first locks the cell the robot stands on (first move), then tries to lock the target cell
	/*
	 * Deadlock prevention (Exercise 1)
	 *
	 * Why not lock ordering (exp : always lock the smaller cell first, or let the robot with the bigger id wait)?
	 * A robot already holds the cell it stands on, so it cannot choose the
	 * order of its locks, and a priority on the robot id does not help either.
	 *
	 * Chosen solution: tryLock() instead of lock().
	 * tryLock() never blocks while holding a cell, so there is no hold and wait
	 * and no deadlock. The livelock code makes one robot step aside.
	 */
	private boolean lockNextCell(final Position targetPosition) {
		if (currentCell == null) {
			final SynchronizedPosition startCell = getFactory().getSynchronizedPosition(getPosition());

			if (startCell == null || !startCell.tryLock()) {
				return false;
			}

			currentCell = startCell;
		}

		final SynchronizedPosition targetCell = getFactory().getSynchronizedPosition(targetPosition);

		if (targetCell == null) {
			return false;
		}

		if (targetCell != currentCell && !targetCell.tryLock()) {
			return false;
		}

		nextCell = targetCell;

		return true;
	}



	// Added for Exercise 1
	// after the move, it unlocks the old cell, and the reserved cell becomes the current one.
	private void releasePreviousCell() {
		if (nextCell == null) {
			return;
		}

		if (currentCell != null && currentCell != nextCell) {
			currentCell.unlock();
		}

		currentCell = nextCell;
		nextCell = null;
	}

	// Added for Exercise 1
	@Override
	public void run() {
		try {
			super.run();
		}
		finally {
			if (nextCell != null && nextCell != currentCell) {
				nextCell.unlock();
			}

			if (currentCell != null) {
				currentCell.unlock();
			}

			currentCell = null;
			nextCell = null;
		}
	}
}