package fr.tp.inf112.projects.robotsim.helloworld;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Exercise 2 : waits for clients and answers each one in a new thread
 */


public class HelloWorldServer {

	private static final Logger LOGGER = Logger.getLogger(HelloWorldServer.class.getName());

	public static final int PORT = 9090;

	public static void main(final String[] args) {
		try (
			final ServerSocket serverSocket = new ServerSocket(PORT);  // the server "listens" on port 9090
		) {
			LOGGER.info("Hello World server waiting for clients on port " + PORT + ".");

			while (true) {  // a server never stops by itself. It keeps waiting for the next client.
				try {
					final Socket socket = serverSocket.accept();  // blocks until a client connects, then returns a Socket for that client
					final Runnable reqProcessor = new RequestProcessor(socket);
					new Thread(reqProcessor).start();   // one thread per client, so the server goes back to accept() at once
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