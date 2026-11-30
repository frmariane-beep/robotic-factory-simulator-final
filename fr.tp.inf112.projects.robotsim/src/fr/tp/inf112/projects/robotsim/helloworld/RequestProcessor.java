package fr.tp.inf112.projects.robotsim.helloworld;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.io.Reader;
import java.net.Socket;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Exercise 2: handles one client connection in its own thread
 */
public class RequestProcessor implements Runnable { // Runnable: each client is handled in its own thread, the same idea as Exercise 1

	private static final Logger LOGGER = Logger.getLogger(RequestProcessor.class.getName());

	private final Socket socket;

	public RequestProcessor(final Socket socket) {
		this.socket = socket;
	}

	@Override
	public void run() {
		try {
			// Read the request
			final InputStream inpStr = socket.getInputStream();
			final Reader strReader = new InputStreamReader(inpStr);
			final BufferedReader buffReader = new BufferedReader(strReader);

			final String message = buffReader.readLine();
			LOGGER.info("Received '" + message + "'.");

			// Build and write the response
			final OutputStream outStr = socket.getOutputStream();
			final PrintWriter writer = new PrintWriter(outStr, true); // Autoflush
			writer.println("I received " + message + "! ");
		}
		catch (final IOException ex) {
			LOGGER.log(Level.SEVERE, "Error while processing the request.", ex);
		}
		finally {
			try {
				socket.close(); // always close the connection, even after an error
			}
			catch (final IOException ex) {
				LOGGER.log(Level.WARNING, "Could not close the socket.", ex);
			}
		}
	}
}