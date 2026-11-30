package fr.tp.inf112.projects.robotsim.persistence;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.InetAddress;
import java.net.Socket;
import java.util.logging.Logger;

import fr.tp.inf112.projects.canvas.model.Canvas;
import fr.tp.inf112.projects.canvas.model.CanvasChooser;
import fr.tp.inf112.projects.canvas.model.impl.AbstractCanvasPersistenceManager;

/**
 * Exercise 2 : persistence manager playing the role of the client of the persistence server. 
 * The factory model is still serialized, but sent to the server through a socket instead of 
 * being written to a local file.
 */
public class RemoteFactoryPersistenceManager extends AbstractCanvasPersistenceManager {

	private static final Logger LOGGER = Logger.getLogger(RemoteFactoryPersistenceManager.class.getName());

	public RemoteFactoryPersistenceManager(final CanvasChooser canvasChooser) {
		super(canvasChooser);
	}


	
	@Override
	public Canvas read(final String canvasId)
	throws IOException {
		LOGGER.info("Asking the server for factory model '" + canvasId + "'.");

		return (Canvas) sendRequest(canvasId);
	}


	@Override
	public void persist(final Canvas canvasModel)
	throws IOException {
		LOGGER.info("Sending factory model '" + canvasModel.getId() + "' to the server.");

		sendRequest(canvasModel);
	}

	
	
	@Override
	public boolean delete(final Canvas canvasModel)
	throws IOException {
		throw new UnsupportedOperationException("Deleting a factory model is not supported.");
		// not needed (never called by the viewer)
	}

	
	
	/*
	 * Sends a request object to the persistence server and returns its answer.
	 * Also used by the RemoteFileCanvasChooser to get the list of model files.
	 */
	static Object sendRequest(final Object request)
	throws IOException {
		final InetAddress netAddr = InetAddress.getByName(PersistenceServer.HOST);

		try (
			final Socket socket = new Socket(netAddr, PersistenceServer.PORT);
		) {
			// Send the request object
			final ObjectOutputStream objOutStream = new ObjectOutputStream(socket.getOutputStream());
			objOutStream.writeObject(request);
			objOutStream.flush();

			// Read the response object
			final ObjectInputStream objInStream = new ObjectInputStream(socket.getInputStream());
			final Object response = objInStream.readObject();

			// The server sends back the exception if something went wrong on its side
			if (response instanceof IOException) {
				throw (IOException) response;
			}

			return response;
		}
		catch (final ClassNotFoundException ex) {
			throw new IOException(ex);
		}
	}
}