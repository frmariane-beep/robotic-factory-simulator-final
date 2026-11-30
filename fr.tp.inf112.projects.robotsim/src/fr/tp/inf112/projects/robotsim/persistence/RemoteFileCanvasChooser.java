package fr.tp.inf112.projects.robotsim.persistence;

import java.io.IOException;

import javax.swing.JOptionPane;

import fr.tp.inf112.projects.canvas.view.FileCanvasChooser;

/**
 * Exercise 2: lets the user choose a factory model stored on the persistence server 
 * instead of on the local file system.
 */

public class RemoteFileCanvasChooser extends FileCanvasChooser {

	public RemoteFileCanvasChooser(final String fileExtension,
								   final String documentTypeLabel) {
		super(fileExtension, documentTypeLabel);
	}

	@Override
	protected String browseCanvases(final boolean open)
	throws IOException {
		if (open) {
			// Ask the server for the model files it stores
			final String[] fileNames = (String[]) RemoteFactoryPersistenceManager.sendRequest(new ListFilesRequest());

			if (fileNames.length == 0) {
				JOptionPane.showMessageDialog(getViewer(), "There is no factory model on the server.");

				return null;
			}

			// A combo box listing the files
			return (String) JOptionPane.showInputDialog(getViewer(),
														"Choose the factory model to open:",
														"Open Canvas",
														JOptionPane.QUESTION_MESSAGE,
														null,
														fileNames,
														fileNames[0]);
		}

		// A single text field for the name of the model to save
		return JOptionPane.showInputDialog(getViewer(), "Name of the factory model:");
	}
}