package fr.tp.inf112.projects.robotsim.model.notifier;

import java.util.ArrayList;
import java.util.List;

import fr.tp.inf112.projects.canvas.controller.Observer;

/**
 * Exercise 4: notifier used when the factory model is simulated on the same
 * computer as the user interface. It holds the list of observers that was
 * previously held by the Factory class.
 */
public class LocalFactoryModelChangedNotifier implements FactoryModelChangedNotifier {

	private final List<Observer> observers;

	public LocalFactoryModelChangedNotifier() {
		observers = new ArrayList<>();
	}

	@Override
	public void notifyObservers() {
		for (final Observer observer : observers) {
			observer.modelChanged();
		}
	}

	@Override
	public boolean addObserver(final Observer observer) {
		return observers.add(observer);
	}

	@Override
	public boolean removeObserver(final Observer observer) {
		return observers.remove(observer);
	}
}
