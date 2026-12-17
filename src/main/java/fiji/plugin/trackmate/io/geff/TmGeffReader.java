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
package fiji.plugin.trackmate.io.geff;

import static fiji.plugin.trackmate.io.xml.TmXmlKeys.GUI_STATE_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.LOG_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.PLUGIN_VERSION_ATTRIBUTE_NAME;

import java.io.File;
import java.io.IOException;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import org.janelia.saalfeldlab.n5.N5Reader;
import org.litt.geff.GeffAxis;
import org.litt.geff.GeffException;
import org.litt.geff.GeffMetadata;
import org.litt.geff.RelatedObjects;
import org.litt.geff.io.IoUtils;
import org.litt.geff.io.PropertyReader;
import org.litt.geff.props.ElementType;
import org.litt.geff.props.GeffProperties;

import fiji.plugin.trackmate.Logger;
import fiji.plugin.trackmate.Logger.StringBuilderLogger;
import fiji.plugin.trackmate.Model;
import fiji.plugin.trackmate.Settings;
import fiji.plugin.trackmate.Spot;
import fiji.plugin.trackmate.gui.displaysettings.DisplaySettings;
import fiji.plugin.trackmate.gui.displaysettings.DisplaySettingsIO;
import fiji.plugin.trackmate.gui.wizard.descriptors.ConfigureViewsDescriptor;
import fiji.plugin.trackmate.io.TrackMateFileReader;
import fiji.plugin.trackmate.io.json.FeatureModelIO;
import fiji.plugin.trackmate.io.json.SettingsIO;
import ij.IJ;
import ij.ImagePlus;

/**
 * Reads a GEFF file into a TrackMate with Tobias' new GEFF property binding
 * framework.
 * <p>
 * This reader follows the <em>accumulate and degrade</em> error model of
 * {@link TrackMateFileReader}: recoverable problems are logged internally and
 * reported via {@link #isReadingOk()} and {@link #getErrorMessage()}, instead
 * of being thrown.
 */
public class TmGeffReader implements TrackMateFileReader
{

	private final String geffPath;

	private GeffMetadata metadata;

	/**
	 * The logger the reading errors are accumulated into, exposed via
	 * {@link #getErrorMessage()}.
	 */
	private final StringBuilderLogger errorLogger = new StringBuilderLogger();

	/**
	 * The logger to report what the reader does to the user. It is the one
	 * given by the caller, so that the reading progress is visible in the
	 * user's log window.
	 */
	private final Logger logger;

	/**
	 * If <code>false</code>, an error occurred during reading.
	 *
	 * @see #getErrorMessage()
	 */
	private boolean ok = true;

	public TmGeffReader( final String geffPath )
	{
		this( geffPath, Logger.VOID_LOGGER );
	}

	public TmGeffReader( final String geffPath, final Logger logger )
	{
		this.geffPath = geffPath;
		this.logger = logger;
	}

	/**
	 * Loads the metadata of the file if not done yet. On failure, records the
	 * error and leaves the {@link #metadata} field to <code>null</code>; all
	 * the public methods must then return their sensible fallback.
	 */
	private void ensureMetadata()
	{
		if ( null != metadata )
			return;
		try
		{
			metadata = GeffMetadata.readFromZarr( geffPath );
		}
		catch ( final RuntimeException e )
		{
			ok = false;
			errorLogger.error( "Problem reading the GEFF file " + geffPath
					+ ".\nError message is:\n" + e + '\n' );
		}
	}

	@Override
	public String getVersion()
	{
		ensureMetadata();
		if ( metadata == null )
			return null;

		final Map< String, Object > trackmateMD = ForeignGeffFileMapper.trackmateMetadata( metadata );
		if ( trackmateMD == null )
			return null;

		final String version = ( String ) trackmateMD.get( PLUGIN_VERSION_ATTRIBUTE_NAME );
		return version;

	}

	@Override
	public String getLog()
	{
		ensureMetadata();
		if ( metadata == null )
			return null;

		final Map< String, Object > trackmateMD = ForeignGeffFileMapper.trackmateMetadata( metadata );
		if ( trackmateMD == null )
			return null;
		final String log = ( String ) trackmateMD.get( LOG_ELEMENT_KEY );
		return log;
	}

	@Override
	public String getGUIState()
	{
		ensureMetadata();
		if ( metadata == null )
			return ConfigureViewsDescriptor.KEY;

		final Map< String, Object > trackmateMD = ForeignGeffFileMapper.trackmateMetadata( metadata );
		if ( trackmateMD == null )
			return ConfigureViewsDescriptor.KEY;
		final String guiState = ( String ) trackmateMD.get( GUI_STATE_ELEMENT_KEY );
		return guiState;
	}

	@Override
	public DisplaySettings getDisplaySettings()
	{
		ensureMetadata();
		if ( metadata == null )
			return DisplaySettingsIO.readUserDefault();

		final Map< String, Object > trackmateMD = ForeignGeffFileMapper.trackmateMetadata( metadata );
		if ( trackmateMD == null )
			return DisplaySettingsIO.readUserDefault();
		@SuppressWarnings( "unchecked" )
		final Map< String, Object > displaySettingsJson = ( Map< String, Object > ) trackmateMD.get( "displaySettings" );
		return DisplaySettingsIO.fromJsonTree( displaySettingsJson );
	}

	@Override
	public synchronized ImagePlus readImage()
	{
		ensureMetadata();
		if ( metadata == null )
			return null;

		final RelatedObjects relatedObjects = metadata.getRelatedObjects();
		if ( null == relatedObjects )
		{
			logger.log( "No image related-object in the GEFF file.\n" );
			return null;
		}

		final List< String > imagePaths = relatedObjects.getImagePaths();
		for ( final String imagePath : imagePaths )
		{
			final File imageFile = Paths.get( geffPath ).getParent().resolve( imagePath ).toFile();
			if ( !imageFile.exists() || !imageFile.canRead() )
			{
				logger.error( "Referenced image file missing or unreadable: " + imageFile + ".\n" );
				continue;
			}

			final ImagePlus imp = IJ.openImage( imageFile.getAbsolutePath() );
			if ( null == imp )
			{
				logger.error( "Could not open image file: " + imageFile + ".\n" );
				continue;
			}
			return imp;
		}
		return null;
	}

	@Override
	@SuppressWarnings( "unchecked" )
	public synchronized Settings readSettings( final ImagePlus imp )
	{
		ensureMetadata();
		final Settings settings = new Settings( imp );
		if ( metadata == null )
			return settings;

		final Map< String, Object > trackmateMD = ForeignGeffFileMapper.trackmateMetadata( metadata );
		if ( trackmateMD == null )
			return settings;
		final Map< String, Object > settingsJson = ( Map< String, Object > ) trackmateMD.get( "settings" );

		SettingsIO.updateFromJsonTree( settingsJson, settings );
		return settings;
	}

	/**
	 * Reads the model from the GEFF file.
	 *
	 * @return a new {@link Model} with the spots (and later: edges, tracks,
	 *         features) read from the file, or <code>null</code> if it cannot
	 *         be read at all, in which case the cause is available via
	 *         {@link #getErrorMessage()}.
	 */
	@Override
	public synchronized Model getModel()
	{
		logger.log( "Reading the GEFF file " + geffPath + ".\n" );
		final Model model = new Model();
		try
		{
			ensureMetadata();
			if ( metadata == null )
				return null;

			// Node properties, loaded once: the units and the spot reader
			// both need them.
			final GeffProperties props;
			try (final N5Reader n5 = IoUtils.openZarrReader( geffPath ))
			{
				props = PropertyReader.loadProperties( n5, ElementType.NODE );
			}

			// Foreign files: those without the TrackMate extra metadata. Their
			// properties are mapped heuristically, so everything done to them
			// is reported.
			final boolean isForeign = ForeignGeffFileMapper.trackmateMetadata( metadata ) == null;
			if ( isForeign )
				logger.log( "Foreign GEFF file: TrackMate-specific metadata not found; mapping its properties heuristically.\n" );

			// Units
			final boolean is2D = readUnits( model, props );

			// Spots
			final SpotPropertiesReader spots = new SpotPropertiesReader( props, metadata, is2D, model.getSpots(), logger, isForeign );

			// Edges: build the graph and, when the spot lineage is known, the
			// track membership maps. The graph is not wired into the model yet:
			// TrackModel.from() also needs the track visibility and names, which
			// are read from the tracks sub-file afterwards.
			final EdgePropertiesReader edges = new EdgePropertiesReader( geffPath, model, is2D, spots.spotIdMap, spots.spotTrackIDMap, logger, isForeign );

			// Add all spots as vertices in the graph.
			for ( final Spot spot : model.getSpots().iterable( false ) )
				edges.graph.addVertex( spot );

			// Tracks sub-file: track visibility, names and feature values. It is
			// absent when the model has no tracks.
			final TrackPropertiesReader tracks = new TrackPropertiesReader( geffPath, model, logger, isForeign );

			if ( tracks.hasTracks && !spots.spotTrackIDMap.isEmpty() )
			{
				/*
				 * Single-spot tracks: their spots are not referenced by any
				 * edge, so they are not in the connected vertex sets yet. Add
				 * them from the spot lineage (a set, so already-present spots
				 * are not added twice).
				 */
				for ( final Spot spot : spots.spotTrackIDMap.keySet() )
				{
					final int trackID = spots.spotTrackIDMap.get( spot );
					edges.connectedVertexSet
							.computeIfAbsent( Integer.valueOf( trackID ), k -> new HashSet<>() )
							.add( spot );
				}
			}
			else
			{
				/*
				 * No tracks sub-file, or a sub-file whose nodes have no lineage
				 * property: the saved track data cannot be linked to spots.
				 * Reconstruct the tracks from the graph connectivity instead.
				 * Nothing to report when the file has no edges: there are no
				 * tracks to reconstruct.
				 */
				if ( !edges.graph.edgeSet().isEmpty() )
					logger.log( "No track lineage in the file: reconstructing tracks from graph connectivity.\n" );
				tracks.visibility.clear();
				tracks.savedTrackNames.clear();
				TrackPropertiesReader.synthesizeTracksFromGraph( model, edges.graph, edges.connectedVertexSet, edges.connectedEdgeSet, tracks.visibility, tracks.savedTrackNames );
			}

			// Wire the graph into the model.
			model.getTrackModel().from( edges.graph, edges.connectedVertexSet, edges.connectedEdgeSet, tracks.visibility, tracks.savedTrackNames );

			// Feature declarations, from the TrackMate extra metadata.
			readFeatureDeclarations( model );

			logger.log( "Read " + model.getSpots().getNSpots( false ) + " spots, "
					+ model.getTrackModel().edgeSet().size() + " edges, "
					+ model.getTrackModel().nTracks( false ) + " tracks.\n" );

			return model;
		}
		catch ( final GeffException | IOException | RuntimeException e )
		{
			ok = false;
			errorLogger.error( "Problem reading the model:\n" + e + '\n' );
			e.printStackTrace();
			return null;
		}
	}

	@Override
	public boolean isReadingOk()
	{
		return ok;
	}

	@Override
	public String getErrorMessage()
	{
		return errorLogger.toString();
	}

	@Override
	public String getSuggestedSaveFile()
	{
		return geffPath;
	}

	/**
	 * Restores the feature declarations of the model from the TrackMate extra
	 * metadata, using {@link FeatureModelIO#fromJsonTree}. If the extra
	 * metadata is absent or does not contain the declarations, the feature
	 * model is left without declarations (the feature values are restored
	 * regardless).
	 *
	 * @param model
	 *            the model being built.
	 */
	@SuppressWarnings( "unchecked" )
	private void readFeatureDeclarations( final Model model )
	{
		final Map< String, Object > trackmateMD = ForeignGeffFileMapper.trackmateMetadata( metadata );
		if ( trackmateMD == null )
			return;

		final Object featureDeclarations = trackmateMD.get( "featureDeclarations" );
		if ( featureDeclarations instanceof Map )
			FeatureModelIO.fromJsonTree( ( Map< String, Object > ) featureDeclarations, model.getFeatureModel() );
	}

	private boolean readUnits( final Model model, final GeffProperties props )
	{
		String spaceUnits = null;
		String timeUnits = null;
		int spaceDim = 0;
		final List< GeffAxis > axes = metadata.getGeffAxes();
		if ( axes == null )
		{
			// No declared axes: infer the space dimension from the literal
			// axis names, which the mapper accepts as-is.
			spaceDim = props.properties().containsKey( "z" ) ? 3 : 2;
			logger.error( "No axes declared in the GEFF metadata: inferring "
					+ spaceDim + "D from the node property names.\n" );
		}
		else for ( final GeffAxis axis : axes )
		{
			if ( axis.getType().equals( GeffAxis.TYPE_SPACE ) )
			{
				spaceDim++;
				if ( spaceUnits == null )
					spaceUnits = axis.getUnit();
			}
			else if ( axis.getType().equals( GeffAxis.TYPE_TIME ) )
			{
				if ( timeUnits == null )
					timeUnits = axis.getUnit();
			}
		}
		model.setPhysicalUnits( spaceUnits, timeUnits );
		final boolean is2D = spaceDim < 3;
		return is2D;
	}

}
