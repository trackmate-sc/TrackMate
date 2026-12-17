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
/**
 *
 */
package fiji.plugin.trackmate.action;

import static fiji.plugin.trackmate.gui.Icons.MERGE_ICON;

import java.awt.Frame;
import java.io.File;
import java.util.HashMap;
import java.util.Set;

import javax.swing.ImageIcon;
import javax.swing.filechooser.FileFilter;
import javax.swing.filechooser.FileNameExtensionFilter;

import org.jgrapht.graph.DefaultWeightedEdge;
import org.scijava.plugin.Plugin;
import org.scijava.ui.config.utils.FileChooser;
import org.scijava.ui.config.utils.FileChooser.DialogType;
import org.scijava.ui.config.utils.FileChooser.SelectionMode;

import fiji.plugin.trackmate.Model;
import fiji.plugin.trackmate.Spot;
import fiji.plugin.trackmate.SpotBase;
import fiji.plugin.trackmate.gui.GuiModel;
import fiji.plugin.trackmate.io.TrackMateFileReader;
import fiji.plugin.trackmate.io.TrackMateFileReaders;
import fiji.plugin.trackmate.util.TMUtils;

public class MergeFileAction extends AbstractTMAction
{

	public static final String NAME = "Merge a TrackMate file";

	public static final String KEY = "MERGE_OTHER_FILE";

	public static final String INFO_TEXT = "<html>"
			+ "Merge the current model with the data from another <br>"
			+ "file, specified by the user. This is useful <i>e.g.</i> <br>"
			+ "if two operators have been annotating the same datasets <br>"
			+ "and want to merge their work in a single file."
			+ "<p>"
			+ "Only the spots belonging to visible tracks are imported <br>"
			+ "from the target file, which makes this action non-entirely <br>"
			+ "symmetrical.  Numerical features are re-calculated using <br>"
			+ "the current settings. There is no check that the imported <br>"
			+ "data was generated on the raw source."
			+ "</html>";

	@Override
	public void execute( final GuiModel guiModel, final Frame parent )
	{
		File file = TMUtils.proposeTrackMateSaveFile( guiModel.getSettings(), logger );
		if ( null == file )
		{
			final File folder = new File( System.getProperty( "user.dir" ) ).getParentFile().getParentFile();
			file = new File( folder.getPath() + File.separator + "TrackMateData.xml" );
		}

		final FileFilter fileFilter = new FileNameExtensionFilter( "TrackMate GEFF file", "geff", "xml" );
		final DialogType dialogType = DialogType.LOAD;
		final SelectionMode selectionMode = SelectionMode.FILES_AND_DIRECTORIES;
		final File tmpFile = FileChooser.chooseFile( null, file.getAbsolutePath(), fileFilter, "Load a TrackMate GEFF file", dialogType, selectionMode );
		if ( null == tmpFile )
			return;
		file = tmpFile;

		// Read the file content
		final TrackMateFileReader reader = TrackMateFileReaders.open( file.getPath(), logger );
		if ( !reader.isReadingOk() )
		{
			logger.error( reader.getErrorMessage() );
			logger.error( "Aborting.\n" );
			return;
		}

		// Model
		final Model modelToMerge = reader.getModel();
		if ( null == modelToMerge )
		{
			logger.error( reader.getErrorMessage() );
			logger.error( "Aborting.\n" );
			return;
		}
		final Model model = guiModel.getModel();
		final int nNewTracks = modelToMerge.getTrackModel().nTracks( true );

		int progress = 0;
		model.beginUpdate();

		int nNewSpots = 0;
		try
		{
			for ( final int id : modelToMerge.getTrackModel().trackIDs( true ) )
			{

				/*
				 * Add new spots built on the ones in the file.
				 */

				final Set< Spot > spots = modelToMerge.getTrackModel().trackSpots( id );
				final HashMap< Spot, Spot > mapOldToNew = new HashMap<>( spots.size() );

				Spot newSpot = null;
				for ( final Spot oldSpot : spots )
				{
					/*
					 * An awkward way to avoid spot ID conflicts after loading
					 * two files
					 */
					newSpot = new SpotBase( oldSpot );
					for ( final String feature : oldSpot.getFeatures().keySet() )
						newSpot.putFeature( feature, oldSpot.getFeature( feature ) );

					mapOldToNew.put( oldSpot, newSpot );
					model.addSpotTo( newSpot, oldSpot.getFeature( Spot.FRAME ).intValue() );
					nNewSpots++;
				}

				/*
				 * Link new spots from info in the file.
				 */

				final Set< DefaultWeightedEdge > edges = modelToMerge.getTrackModel().trackEdges( id );
				for ( final DefaultWeightedEdge edge : edges )
				{
					final Spot oldSource = modelToMerge.getTrackModel().getEdgeSource( edge );
					final Spot oldTarget = modelToMerge.getTrackModel().getEdgeTarget( edge );
					final Spot newSource = mapOldToNew.get( oldSource );
					final Spot newTarget = mapOldToNew.get( oldTarget );
					final double weight = modelToMerge.getTrackModel().getEdgeWeight( edge );

					model.addEdge( newSource, newTarget, weight );
				}

				/*
				 * Put back track names
				 */

				final String trackName = modelToMerge.getTrackModel().name( id );
				final int newId = model.getTrackModel().trackIDOf( newSpot );
				model.setTrackName( newId, trackName );

				progress++;
				logger.setProgress( ( double ) progress / nNewTracks );
			}

		}
		finally
		{
			model.endUpdate();
			logger.setProgress( 0 );
			logger.log( "Imported " + nNewTracks + " tracks made of " + nNewSpots + " spots.\n" );
		}
	}

	@Plugin( type = TrackMateActionFactory.class, visible = true )
	public static class Factory implements TrackMateActionFactory
	{

		@Override
		public String getInfoText()
		{
			return INFO_TEXT;
		}

		@Override
		public String getName()
		{
			return NAME;
		}

		@Override
		public String getKey()
		{
			return KEY;
		}

		@Override
		public ImageIcon getIcon()
		{
			return MERGE_ICON;
		}

		@Override
		public TrackMateAction create()
		{
			return new MergeFileAction();
		}
	}
}
