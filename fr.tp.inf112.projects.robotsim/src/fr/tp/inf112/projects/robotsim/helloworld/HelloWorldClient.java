package fr.tp.inf112.projects.robotsim.helloworld;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetAddress;
import java.net.Socket;
import java.util.logging.Level;
import java.util.logging.Logger;

/*
 * Exercise 2: sends a message to the server and reads its answer
 */



public class HelloWorldClient {

	private static final Logger LOGGER = Logger.getLogger(HelloWorldClient.class.getName());

	public static void main(final String[] args) {
		final String message = "my message";

		try {
			final InetAddress netAddr = InetAddress.getByName("localhost");   // the server's address ( localhost means "this same computer", since both JVMs run on my PC.

			try (
				final Socket socket = new Socket(netAddr, HelloWorldServer.PORT);   // connects to the server
			) {
				// Send the message
				final PrintWriter writer = new PrintWriter(socket.getOutputStream(), true); // Autoflush
				writer.println(message);
				LOGGER.info("Sent '" + message + "'.");

				// Read the answer
				final BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
				final String response = reader.readLine();
				LOGGER.info("Server answered '" + response + "'.");
			}
		}
		catch (final IOException ex) {
			LOGGER.log(Level.SEVERE, "Could not communicate with the server.", ex);
		}
	}
}