package fr.tp.inf112.projects.robotsim.persistence;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.logging.Level;
import java.util.logging.Logger;

/*
 * Exercise 2: server storing the factory models on its file system.
 */


public class PersistenceServer {

	private static final Logger LOGGER = Logger.getLogger(PersistenceServer.class.getName());

	public static final String HOST = "localhost";

	public static final int PORT = 9091;

	public static void main(final String[] args) {
		try (
			final ServerSocket serverSocket = new ServerSocket(PORT);
		) {
			LOGGER.info("Persistence server waiting for clients on port " + PORT + ".");

			while (true) {
				try {
					final Socket socket = serverSocket.accept();
					final Runnable reqProcessor = new PersistenceRequestProcessor(socket);
					new Thread(reqProcessor).start();
				}
				catch (final IOException ex) {
					LOGGER.log(Level.WARNING, "Could not accept a client connection.", ex);
				}
			}
		}
		catch (final IOException ex) {
			LOGGER.log(Level.SEVERE, "Could not start the server on port " + PORT + ".", ex);
		}
	}
}