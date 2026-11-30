package fr.tp.inf112.projects.robotsim.model.notifier;

import fr.tp.inf112.projects.canvas.controller.Observer;

/**
 * Exercise 4: notifies the observers of a factory model that its data has
 * changed. This responsibility was previously handled by the Factory class
 * itself (Single Responsibility Principle).
 */
public interface FactoryModelChangedNotifier {

	void notifyObservers();

	boolean addObserver(Observer observer);

	boolean removeObserver(Observer observer);
}
