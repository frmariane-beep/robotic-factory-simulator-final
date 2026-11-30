package fr.tp.inf112.projects.robotsim.persistence;

import java.io.File;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import fr.tp.inf112.projects.robotsim.model.Factory;
import fr.tp.inf112.projects.robotsim.model.FactoryPersistenceManager;

/*
 * Exercise 2 : handles one request of a persistence client in its own thread. 
 */


public class PersistenceRequestProcessor implements Runnable {

	private static final Logger LOGGER = Logger.getLogger(PersistenceRequestProcessor.class.getName());

	private static final String FILE_EXTENSION = ".factory";

	private final Socket socket;

	// The original persistence class is reused to read and write the files
	private final FactoryPersistenceManager persistenceManager;

	public PersistenceRequestProcessor(final Socket socket) {
		this.socket = socket;
		this.persistenceManager = new FactoryPersistenceManager(null);
	}

	@Override
	public void run() {
		try {
			// Read the request object sent by the client
			final ObjectInputStream objInStream = new ObjectInputStream(socket.getInputStream());
			final Object request = objInStream.readObject();

			Object response;

			try {
				response = processRequest(request);
			}
			catch (final IOException ex) {
				LOGGER.log(Level.WARNING, "Could not process the request " + request + ".", ex);

				// The exception is sent back so that the client can report it
				response = ex;
			}

			// Write the response object
			final ObjectOutputStream objOutStream = new ObjectOutputStream(socket.getOutputStream());
			objOutStream.writeObject(response);
			objOutStream.flush();
		}
		catch (final IOException | ClassNotFoundException ex) {
			LOGGER.log(Level.SEVERE, "Error while communicating with the client.", ex);
		}
		finally {
			try {
				socket.close();
			}
			catch (final IOException ex) {
				LOGGER.log(Level.WARNING, "Could not close the socket.", ex);
			}
		}
	}

	private Object processRequest(final Object request) throws IOException {
		// A String is the id (file name) of a factory model to read
		if (request instanceof String) {
			LOGGER.info("Reading factory model '" + request + "'.");

			return persistenceManager.read((String) request);
		}

		// A Factory must be saved, using its id as file name
		if (request instanceof Factory) {
			final Factory factory = (Factory) request;
			LOGGER.info("Saving factory model '" + factory.getId() + "'.");
			persistenceManager.persist(factory);

			return null;
		}

		// The client asks for the list of available models
		if (request instanceof ListFilesRequest) {
			LOGGER.info("Listing the factory model files.");

			return listFactoryFiles();
		}

		throw new IOException("Unknown request type: " + request + ".");
	}

	private String[] listFactoryFiles() {
		final List<String> fileNames = new ArrayList<>();
		final File[] files = new File(".").listFiles();

		if (files != null) {
			for (final File file : files) {
				if (file.isFile() && file.getName().endsWith(FILE_EXTENSION)) {
					fileNames.add(file.getName());
				}
			}
		}

		return fileNames.toArray(new String[0]);
	}
}