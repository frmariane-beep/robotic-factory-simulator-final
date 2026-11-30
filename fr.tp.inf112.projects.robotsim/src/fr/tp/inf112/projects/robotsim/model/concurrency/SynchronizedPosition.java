package fr.tp.inf112.projects.robotsim.model.concurrency;

import fr.tp.inf112.projects.robotsim.model.Position;

import java.util.concurrent.locks.ReentrantLock;


/*
 Synchronize access to positions

one lock per grid cell: a robot locks the next cell before moving into it,
so two robots can never enter the same cell at the same time


*/
public class SynchronizedPosition extends Position {

	private static final long serialVersionUID = 3427621590364457791L;  // required because Position is Serializable.

	private final ReentrantLock lock = new ReentrantLock();

	public SynchronizedPosition(final int xCoordinate,
								final int yCoordinate) {
		super(xCoordinate, yCoordinate);
	}

	public void lock() {
		lock.lock();
	}

	public boolean tryLock() {
		return lock.tryLock();
	}

	public void unlock() {
		lock.unlock();
	}
}