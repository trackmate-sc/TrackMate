/*-
 * #%L
 * TrackMate: your buddy for everyday tracking.
 * %%
 * Copyright (C) 2010 - 2026 TrackMate developers.
 * %%
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as
 * published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 * 
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 * 
 * You should have received a copy of the GNU General Public
 * License along with this program.  If not, see
 * <http://www.gnu.org/licenses/gpl-3.0.html>.
 * #L%
 */
package fiji.plugin.trackmate.gui.wizard.descriptors;

import java.awt.Frame;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;

import javax.swing.SwingUtilities;

import fiji.plugin.trackmate.Logger;
import fiji.plugin.trackmate.TrackMate;
import fiji.plugin.trackmate.TrackMatePlugIn;
import fiji.plugin.trackmate.gui.GuiModel;
import fiji.plugin.trackmate.gui.components.LogPanel;
import fiji.plugin.trackmate.gui.wizard.WizardPanelDescriptor;
import fiji.plugin.trackmate.gui.wizard.WizardSequence;
import fiji.plugin.trackmate.io.IOUtils;
import fiji.plugin.trackmate.io.geff.TmGeffWriter;
import fiji.plugin.trackmate.util.TMUtils;

public class SaveDescriptor extends WizardPanelDescriptor
{

	private static final String KEY = "Saving";

	private final WizardSequence sequence;

	private final GuiModel guiModel;

	public SaveDescriptor( final GuiModel guiModel, final WizardSequence sequence )
	{
		super( KEY );
		this.guiModel = guiModel;
		this.targetPanel = sequence.logDescriptor().getPanelComponent();
		this.sequence = sequence;
	}

	@Override
	public void displayingPanel()
	{
		final LogPanel logPanel = ( LogPanel ) targetPanel;
		final Logger logger = logPanel.getLogger();
		logger.log( "Saving data...\n", Logger.BLUE_COLOR );
		File file;

		if ( TrackMatePlugIn.lastLoadedFile != null && TrackMatePlugIn.lastLoadedFile.exists() )
			file = TrackMatePlugIn.lastLoadedFile;
		else
			file = TMUtils.proposeTrackMateSaveFile( guiModel.getSettings(), logger );

		/*
		 * If we are to save tracks, we better ensures that track and edge
		 * features are there, even if we have to enforce it.
		 */
		if ( guiModel.getModel().getTrackModel().nTracks( false ) > 0 )
		{
			final TrackMate trackmate = guiModel.getTrackMate();
			trackmate.computeEdgeFeatures( true );
			trackmate.computeTrackFeatures( true );
		}

		file = IOUtils.askForFileForSaving( file, ( Frame ) SwingUtilities.getWindowAncestor( logPanel ) );
		if ( file == null )
		{
			logger.log( "Saving aborted.\n" );
			return;
		}
		TrackMatePlugIn.lastLoadedFile = file;

		/*
		 * Write model, settings and GUI state
		 */

		final TmGeffWriter writer = new TmGeffWriter( file.getAbsolutePath(), logger );

		writer.appendLog( logPanel.getTextContent() );
		writer.appendModel( guiModel.getModel() );
		writer.appendSettings( guiModel.getSettings() );
		writer.appendGUIState( sequence.current().getPanelDescriptorIdentifier() );
		writer.appendDisplaySettings( guiModel.getDisplaySettings() );

		try
		{
			writer.write();
			logger.log( "Data saved to: " + file.toString() + '\n' );
		}
		catch ( final FileNotFoundException e )
		{
			logger.error( "File not found:\n" + e.getMessage() + '\n' );
			return;
		}
		catch ( final IOException e )
		{
			logger.error( "Input/Output error:\n" + e.getMessage() + '\n' );
			return;
		}
	}
}
