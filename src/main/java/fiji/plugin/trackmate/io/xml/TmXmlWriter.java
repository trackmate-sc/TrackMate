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
package fiji.plugin.trackmate.io.xml;

import static fiji.plugin.trackmate.detection.DetectorKeys.XML_ATTRIBUTE_DETECTOR_NAME;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.ANALYSER_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.ANALYSER_KEY_ATTRIBUTE;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.ANALYZER_COLLECTION_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.CROP_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.CROP_TEND_ATTRIBUTE_NAME;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.CROP_TSTART_ATTRIBUTE_NAME;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.CROP_XEND_ATTRIBUTE_NAME;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.CROP_XSTART_ATTRIBUTE_NAME;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.CROP_YEND_ATTRIBUTE_NAME;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.CROP_YSTART_ATTRIBUTE_NAME;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.CROP_ZEND_ATTRIBUTE_NAME;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.CROP_ZSTART_ATTRIBUTE_NAME;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.DETECTOR_SETTINGS_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.DISPLAY_SETTINGS_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.EDGE_ANALYSERS_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.EDGE_FEATURES_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.FEATURE_ATTRIBUTE;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.FEATURE_DECLARATIONS_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.FEATURE_DIMENSION_ATTRIBUTE;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.FEATURE_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.FEATURE_ISINT_ATTRIBUTE;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.FEATURE_NAME_ATTRIBUTE;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.FEATURE_SHORT_NAME_ATTRIBUTE;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.FILTERED_TRACK_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.FILTER_ABOVE_ATTRIBUTE_NAME;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.FILTER_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.FILTER_FEATURE_ATTRIBUTE_NAME;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.FILTER_VALUE_ATTRIBUTE_NAME;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.FRAME_ATTRIBUTE_NAME;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.GUI_STATE_ATTRIBUTE;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.GUI_STATE_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.IMAGE_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.IMAGE_FILENAME_ATTRIBUTE_NAME;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.IMAGE_FOLDER_ATTRIBUTE_NAME;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.IMAGE_HEIGHT_ATTRIBUTE_NAME;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.IMAGE_NFRAMES_ATTRIBUTE_NAME;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.IMAGE_NSLICES_ATTRIBUTE_NAME;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.IMAGE_PIXEL_HEIGHT_ATTRIBUTE_NAME;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.IMAGE_PIXEL_WIDTH_ATTRIBUTE_NAME;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.IMAGE_TIME_INTERVAL_ATTRIBUTE_NAME;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.IMAGE_VOXEL_DEPTH_ATTRIBUTE_NAME;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.IMAGE_WIDTH_ATTRIBUTE_NAME;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.INITIAL_SPOT_FILTER_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.LOG_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.MODEL_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.PLUGIN_VERSION_ATTRIBUTE_NAME;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.ROI_N_POINTS_ATTRIBUTE_NAME;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.ROOT_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.SETTINGS_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.SPATIAL_UNITS_ATTRIBUTE_NAME;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.SPOT_ANALYSERS_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.SPOT_COLLECTION_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.SPOT_COLLECTION_NSPOTS_ATTRIBUTE_NAME;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.SPOT_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.SPOT_FEATURES_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.SPOT_FILTER_COLLECTION_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.SPOT_FRAME_COLLECTION_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.SPOT_ID_ATTRIBUTE_NAME;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.SPOT_NAME_ATTRIBUTE_NAME;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.TIME_UNITS_ATTRIBUTE_NAME;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.TRACKER_SETTINGS_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.TRACK_ANALYSERS_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.TRACK_COLLECTION_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.TRACK_EDGE_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.TRACK_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.TRACK_FEATURES_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.TRACK_FILTER_COLLECTION_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.TRACK_ID_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.TRACK_NAME_ATTRIBUTE_NAME;
import static fiji.plugin.trackmate.tracking.TrackerKeys.XML_ATTRIBUTE_TRACKER_NAME;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.jdom2.Attribute;
import org.jdom2.Document;
import org.jdom2.Element;
import org.jdom2.output.Format;
import org.jdom2.output.XMLOutputter;
import org.jgrapht.graph.DefaultWeightedEdge;

import fiji.plugin.trackmate.Dimension;
import fiji.plugin.trackmate.FeatureModel;
import fiji.plugin.trackmate.Logger;
import fiji.plugin.trackmate.Model;
import fiji.plugin.trackmate.Settings;
import fiji.plugin.trackmate.Spot;
import fiji.plugin.trackmate.SpotCollection;
import fiji.plugin.trackmate.SpotMesh;
import fiji.plugin.trackmate.SpotRoi;
import fiji.plugin.trackmate.features.FeatureFilter;
import fiji.plugin.trackmate.features.edges.EdgeAnalyzer;
import fiji.plugin.trackmate.features.edges.EdgeTargetAnalyzer;
import fiji.plugin.trackmate.features.spot.SpotAnalyzerFactoryBase;
import fiji.plugin.trackmate.features.track.TrackAnalyzer;
import fiji.plugin.trackmate.features.track.TrackIndexAnalyzer;
import fiji.plugin.trackmate.gui.displaysettings.DisplaySettings;
import fiji.plugin.trackmate.gui.displaysettings.DisplaySettingsIO;
import fiji.plugin.trackmate.io.IOUtils;
import fiji.plugin.trackmate.io.geff.TmGeffWriter;
import fiji.plugin.trackmate.tracking.jaqaman.SparseLAPTrackerFactory;
import fiji.plugin.trackmate.tracking.kalman.AdvancedKalmanTrackerFactory;
import gnu.trove.map.hash.TIntIntHashMap;
import gnu.trove.procedure.TIntIntProcedure;
import net.imglib2.mesh.Mesh;
import net.imglib2.mesh.io.ply.PLYMeshIO;
import net.imglib2.mesh.view.TranslateMesh;

/**
 * Deprecated in TrackMate v9.
 * <p>
 * We now use the GEFF file format. Check {@link TmGeffWriter}.
 */

public class TmXmlWriter
{

	static final String MESH_FILE_EXTENSION = ".meshes";

	/** Zip compression level (0-9) */
	private static final int COMPRESSION_LEVEL = 5;

	/*
	 * FIELD
	 */

	protected final Element root;

	protected final Logger logger;

	private final File file;

	/*
	 * CONSTRUCTORS
	 */

	/**
	 * Creates a new XML file writer for TrackMate.
	 *
	 * @param file
	 *            the xml file to write to, will be overwritten.
	 */

	public TmXmlWriter( final File file )
	{
		this( file, new Logger.StringBuilderLogger() );
	}

	/**
	 * Creates a new XML file writer for TrackMate.
	 *
	 * @param file
	 *            the xml file to write to, will be overwritten.
	 * @param logger
	 *            a logger instance to log writing progress and errors.
	 */

	public TmXmlWriter( final File file, final Logger logger )
	{
		this.root = new Element( ROOT_ELEMENT_KEY );
		root.setAttribute( PLUGIN_VERSION_ATTRIBUTE_NAME, fiji.plugin.trackmate.TrackMate.PLUGIN_NAME_VERSION );
		this.logger = logger;
		this.file = file;
	}

	/*
	 * PUBLIC METHODS
	 */

	/**
	 * Writes the document to the file. Content must be appended first.
	 *
	 * @throws FileNotFoundException
	 *             if the file exists but is a directory rather than a regular
	 *             file, does not exist but cannot be created, or cannot be
	 *             opened for any other reason.
	 * @throws IOException
	 *             if there's any problem writing.
	 * @see #appendLog(String)
	 * @see #appendModel(Model)
	 * @see #appendSettings(Settings)
	 */

	public void writeToFile() throws FileNotFoundException, IOException
	{
		try (FileOutputStream fos = new FileOutputStream( file ))
		{
			logger.log( "  Writing to file.\n" );
			final Document document = new Document( root );
			final XMLOutputter outputter = new XMLOutputter( Format.getPrettyFormat() );
			outputter.output( document, fos );
		}
	}

	@Override
	public String toString()
	{
		final Document document = new Document( root );
		final XMLOutputter outputter = new XMLOutputter( Format.getPrettyFormat() );
		final StringWriter writer = new StringWriter();
		try
		{
			outputter.output( document, writer );
		}
		catch ( final IOException e )
		{
			e.printStackTrace();
		}
		return writer.toString();
	}

	/**
	 * Appends the content of a {@link Model} to the file generated by this
	 * writer.
	 *
	 * @param model
	 *            the {@link Model} to write.
	 */

	public void appendModel( final Model model )
	{
		final Element modelElement = new Element( MODEL_ELEMENT_KEY );
		modelElement.setAttribute( SPATIAL_UNITS_ATTRIBUTE_NAME, model.getSpaceUnits() );
		modelElement.setAttribute( TIME_UNITS_ATTRIBUTE_NAME, model.getTimeUnits() );

		final Element featureDeclarationElement = echoFeaturesDeclaration( model );
		modelElement.addContent( featureDeclarationElement );

		final Element spotElement = echoSpots( model );
		modelElement.addContent( spotElement );

		final Element trackElement = echoTracks( model );
		modelElement.addContent( trackElement );

		final Element filteredTrackElement = echoFilteredTracks( model );
		modelElement.addContent( filteredTrackElement );

		root.addContent( modelElement );

		writeSpotMeshes( model.getSpots().iterable( false ) );
	}

	/**
	 * Appends the content of a {@link Settings} object to the document.
	 *
	 * @param settings
	 *            the {@link Settings} to write.
	 */

	public void appendSettings( final Settings settings )
	{
		final Element settingsElement = new Element( SETTINGS_ELEMENT_KEY );

		final Element imageInfoElement = echoImageInfo( settings );
		settingsElement.addContent( imageInfoElement );

		final Element cropElement = echoCropSettings( settings );
		settingsElement.addContent( cropElement );

		final Element detectorElement = echoDetectorSettings( settings );
		settingsElement.addContent( detectorElement );

		final Element initFilter = echoInitialSpotFilter( settings );
		settingsElement.addContent( initFilter );

		final Element spotFiltersElement = echoSpotFilters( settings );
		settingsElement.addContent( spotFiltersElement );

		final Element trackerElement = echoTrackerSettings( settings );
		settingsElement.addContent( trackerElement );

		final Element trackFiltersElement = echoTrackFilters( settings );
		settingsElement.addContent( trackFiltersElement );

		final Element analyzersElement = echoAnalyzers( settings );
		settingsElement.addContent( analyzersElement );

		root.addContent( settingsElement );
	}

	/**
	 * Appends the log content to the document.
	 *
	 * @param log
	 *            the log content, as a String.
	 */

	public void appendLog( final String log )
	{
		if ( null != log )
		{
			final Element logElement = new Element( LOG_ELEMENT_KEY );
			logElement.addContent( IOUtils.cleanInvalidXmlChars( log ) );
			root.addContent( logElement );
			logger.log( "  Added log.\n" );
		}
	}

	/**
	 * Appends the current GUI state as a state string to the document.
	 *
	 * @param currentPanelIdentifier
	 *            the key to the panel currently displaying.
	 */

	public void appendGUIState( final String currentPanelIdentifier )
	{
		final Element guiel = new Element( GUI_STATE_ELEMENT_KEY );
		guiel.setAttribute( GUI_STATE_ATTRIBUTE, currentPanelIdentifier );
		root.addContent( guiel );
		logger.log( "  Added GUI current state.\n" );
	}

	public void appendDisplaySettings( final DisplaySettings ds )
	{
		final Element dsel = new Element( DISPLAY_SETTINGS_ELEMENT_KEY );
		DisplaySettingsIO.toXML( ds, dsel );
		root.addContent( dsel );
		logger.log( "  Added display settings.\n" );
	}

	/*
	 * PRIVATE METHODS
	 */

	private Element echoCropSettings( final Settings settings )
	{
		final Element settingsElement = new Element( CROP_ELEMENT_KEY );
		settingsElement.setAttribute( CROP_XSTART_ATTRIBUTE_NAME, "" + settings.getXstart() );
		settingsElement.setAttribute( CROP_XEND_ATTRIBUTE_NAME, "" + settings.getXend() );
		settingsElement.setAttribute( CROP_YSTART_ATTRIBUTE_NAME, "" + settings.getYstart() );
		settingsElement.setAttribute( CROP_YEND_ATTRIBUTE_NAME, "" + settings.getYend() );
		settingsElement.setAttribute( CROP_ZSTART_ATTRIBUTE_NAME, "" + settings.zstart );
		settingsElement.setAttribute( CROP_ZEND_ATTRIBUTE_NAME, "" + settings.zend );
		settingsElement.setAttribute( CROP_TSTART_ATTRIBUTE_NAME, "" + settings.tstart );
		settingsElement.setAttribute( CROP_TEND_ATTRIBUTE_NAME, "" + settings.tend );
		logger.log( "  Added crop settings.\n" );
		return settingsElement;
	}

	protected Element echoDetectorSettings( final Settings settings )
	{
		final Element el = new Element( DETECTOR_SETTINGS_ELEMENT_KEY );

		if ( null == settings.detectorFactory )
			return el;

		// Set the detector factory key NOW.
		el.setAttribute( XML_ATTRIBUTE_DETECTOR_NAME, settings.detectorFactory.getKey() );

		// Marshal the rest.
		if ( null != settings.detectorFactory )
		{
			final String errorMessage = marshal( settings.detectorSettings, el );
			if ( errorMessage != null )
				logger.error( errorMessage );
			else
				logger.log( "  Added detector settings.\n" );
		}

		return el;
	}

	protected Element echoTrackerSettings( final Settings settings )
	{
		final Element el = new Element( TRACKER_SETTINGS_ELEMENT_KEY );

		if ( null == settings.trackerFactory )
			return el;

		// Set the tracker factory key NOW.
		el.setAttribute( XML_ATTRIBUTE_TRACKER_NAME, settings.trackerFactory.getKey() );

		// Marshal the rest.
		if ( null != settings.trackerFactory )
		{
			final String error;

			// Special cases for backward compatibility.
			if ( settings.trackerFactory instanceof SparseLAPTrackerFactory )
			{
				error = SparseLAPTrackerFactory.marshal( settings.trackerSettings, el );
			}
			else if ( settings.trackerFactory instanceof AdvancedKalmanTrackerFactory )
			{
				error = AdvancedKalmanTrackerFactory.marshal( settings.trackerSettings, el );
			}
			else
			{
				// 'Normal' case.
				error = marshal( settings.trackerSettings, el );
			}

			if ( error != null )
				logger.error( error );
			else
				logger.log( "  Added tracker settings.\n" );
		}

		return el;
	}

	private Element echoTracks( final Model model )
	{

		/*
		 * Some numerical features are REQUIRED to be able to save to XML.
		 * Namely: the track ID feature for track and the edge spot source and
		 * spot target for edges. Whether the model provides them as features or
		 * not, we get them from the model and put them in the XML.
		 */

		final Element allTracksElement = new Element( TRACK_COLLECTION_ELEMENT_KEY );

		// Prepare track features for writing: we separate ints from doubles
		final List< String > trackFeatures = new ArrayList<>( model.getFeatureModel().getTrackFeatures() );
		// TrackID is treated separately.
		trackFeatures.remove( TrackIndexAnalyzer.TRACK_ID );

		// Same thing for edge features
		final List< String > edgeFeatures = new ArrayList<>( model.getFeatureModel().getEdgeFeatures() );
		// We will treat edge source and target separately.
		edgeFeatures.remove( EdgeTargetAnalyzer.SPOT_SOURCE_ID );
		edgeFeatures.remove( EdgeTargetAnalyzer.SPOT_TARGET_ID );

		final Set< Integer > trackIDs = model.getTrackModel().trackIDs( false );
		for ( final int trackID : trackIDs )
		{

			final Element trackElement = new Element( TRACK_ELEMENT_KEY );

			// Track name.
			trackElement.setAttribute( TRACK_NAME_ATTRIBUTE_NAME, model.getTrackModel().name( trackID ) );
			// Track ID.
			trackElement.setAttribute( TrackIndexAnalyzer.TRACK_ID, Integer.toString( trackID ) );

			for ( final String feature : trackFeatures )
			{
				final Double val = model.getFeatureModel().getTrackFeature( trackID, feature );
				if ( null == val )
					continue;

				final String str;
				if ( model.getFeatureModel().getTrackFeatureIsInt().get( feature ).booleanValue() )
					str = Integer.toString( val.intValue() );
				else
					str = val.toString();
				trackElement.setAttribute( feature, str );
			}

			// Echo edges
			final Set< DefaultWeightedEdge > track = model.getTrackModel().trackEdges( trackID );
			if ( track.isEmpty() )
			{
				/*
				 * Special case: the track has only one spot in it, therefore no
				 * edge. It just should not be, since the model never returns a
				 * track with less than one edge. So we skip writing it.
				 */
				continue;
			}

			for ( final DefaultWeightedEdge edge : track )
			{
				final Element edgeElement = new Element( TRACK_EDGE_ELEMENT_KEY );

				/*
				 * Make sure the edge has the right orientation: forward in
				 * time.
				 */
				final int sourceFrame = model.getTrackModel().getEdgeSource( edge ).getFeature( Spot.FRAME ).intValue();
				final int targetFrame = model.getTrackModel().getEdgeTarget( edge ).getFeature( Spot.FRAME ).intValue();
				final int sourceID;
				final int targetID;
				if ( targetFrame >= sourceFrame )
				{
					sourceID = model.getTrackModel().getEdgeSource( edge ).ID();
					targetID = model.getTrackModel().getEdgeTarget( edge ).ID();
				}
				else
				{
					sourceID = model.getTrackModel().getEdgeTarget( edge ).ID();
					targetID = model.getTrackModel().getEdgeSource( edge ).ID();
				}
				edgeElement.setAttribute( EdgeTargetAnalyzer.SPOT_SOURCE_ID, Integer.toString( sourceID ) );
				edgeElement.setAttribute( EdgeTargetAnalyzer.SPOT_TARGET_ID, Integer.toString( targetID ) );

				for ( final String feature : edgeFeatures )
				{
					final Double val = model.getFeatureModel().getEdgeFeature( edge, feature );
					if ( null == val )
						continue;

					final String str;
					if ( model.getFeatureModel().getEdgeFeatureIsInt().get( feature ).booleanValue() )
						str = Integer.toString( val.intValue() );
					else
						str = val.toString();

					edgeElement.setAttribute( feature, str );
				}

				trackElement.addContent( edgeElement );
			}
			allTracksElement.addContent( trackElement );
		}
		logger.log( "  Added tracks.\n" );
		return allTracksElement;
	}

	private Element echoFilteredTracks( final Model model )
	{
		final Element filteredTracksElement = new Element( FILTERED_TRACK_ELEMENT_KEY );
		final Set< Integer > filteredTrackKeys = model.getTrackModel().trackIDs( true );
		for ( final int trackID : filteredTrackKeys )
		{
			final Element trackIDElement = new Element( TRACK_ID_ELEMENT_KEY );
			trackIDElement.setAttribute( TrackIndexAnalyzer.TRACK_ID, "" + trackID );
			filteredTracksElement.addContent( trackIDElement );
		}
		logger.log( "  Added filtered tracks.\n" );
		return filteredTracksElement;
	}

	protected Element echoImageInfo( final Settings settings )
	{
		final Element imEl = new Element( IMAGE_ELEMENT_KEY );

		final String imFileName = ( settings.imageFileName == null ) ? "" : settings.imageFileName;
		imEl.setAttribute( IMAGE_FILENAME_ATTRIBUTE_NAME, imFileName );
		final String imFolder = ( settings.imageFolder == null ) ? "" : settings.imageFolder;
		imEl.setAttribute( IMAGE_FOLDER_ATTRIBUTE_NAME, imFolder );
		imEl.setAttribute( IMAGE_WIDTH_ATTRIBUTE_NAME, "" + settings.width );
		imEl.setAttribute( IMAGE_HEIGHT_ATTRIBUTE_NAME, "" + settings.height );
		imEl.setAttribute( IMAGE_NSLICES_ATTRIBUTE_NAME, "" + settings.nslices );
		imEl.setAttribute( IMAGE_NFRAMES_ATTRIBUTE_NAME, "" + settings.nframes );
		imEl.setAttribute( IMAGE_PIXEL_WIDTH_ATTRIBUTE_NAME, "" + settings.dx );
		imEl.setAttribute( IMAGE_PIXEL_HEIGHT_ATTRIBUTE_NAME, "" + settings.dy );
		imEl.setAttribute( IMAGE_VOXEL_DEPTH_ATTRIBUTE_NAME, "" + settings.dz );
		imEl.setAttribute( IMAGE_TIME_INTERVAL_ATTRIBUTE_NAME, "" + settings.dt );
		logger.log( "  Added image information.\n" );
		return imEl;
	}

	private Element echoSpots( final Model model )
	{
		final SpotCollection spots = model.getSpots();

		final Element spotCollectionElement = new Element( SPOT_COLLECTION_ELEMENT_KEY );
		// Store total number of spots
		spotCollectionElement.setAttribute( SPOT_COLLECTION_NSPOTS_ATTRIBUTE_NAME, "" + spots.getNSpots( false ) );

		for ( final int frame : spots.keySet() )
		{

			final Element frameSpotsElement = new Element( SPOT_FRAME_COLLECTION_ELEMENT_KEY );
			frameSpotsElement.setAttribute( FRAME_ATTRIBUTE_NAME, "" + frame );

			for ( final Iterator< Spot > it = spots.iterator( frame, false ); it.hasNext(); )
			{
				final Element spotElement = marshalSpot( it.next(), model.getFeatureModel() );
				frameSpotsElement.addContent( spotElement );
			}
			spotCollectionElement.addContent( frameSpotsElement );
		}
		logger.log( "  Added " + spots.getNSpots( false ) + " spots.\n" );
		return spotCollectionElement;
	}

	private Element echoFeaturesDeclaration( final Model model )
	{

		final FeatureModel fm = model.getFeatureModel();
		final Element featuresElement = new Element( FEATURE_DECLARATIONS_ELEMENT_KEY );

		// Spots
		final Element spotFeaturesElement = new Element( SPOT_FEATURES_ELEMENT_KEY );
		Collection< String > features = fm.getSpotFeatures();
		Map< String, String > featureNames = fm.getSpotFeatureNames();
		Map< String, String > featureShortNames = fm.getSpotFeatureShortNames();
		Map< String, Dimension > featureDimensions = fm.getSpotFeatureDimensions();
		Map< String, Boolean > featureIsInt = fm.getSpotFeatureIsInt();
		for ( final String feature : features )
		{
			final Element fel = new Element( FEATURE_ELEMENT_KEY );
			fel.setAttribute( FEATURE_ATTRIBUTE, feature );
			fel.setAttribute( FEATURE_NAME_ATTRIBUTE, featureNames.get( feature ) );
			fel.setAttribute( FEATURE_SHORT_NAME_ATTRIBUTE, featureShortNames.get( feature ) );
			fel.setAttribute( FEATURE_DIMENSION_ATTRIBUTE, featureDimensions.get( feature ).name() );
			fel.setAttribute( FEATURE_ISINT_ATTRIBUTE, featureIsInt.get( feature ).toString() );
			spotFeaturesElement.addContent( fel );
		}
		featuresElement.addContent( spotFeaturesElement );

		// Edges
		final Element edgeFeaturesElement = new Element( EDGE_FEATURES_ELEMENT_KEY );
		features = fm.getEdgeFeatures();
		featureNames = fm.getEdgeFeatureNames();
		featureShortNames = fm.getEdgeFeatureShortNames();
		featureDimensions = fm.getEdgeFeatureDimensions();
		featureIsInt = fm.getEdgeFeatureIsInt();
		for ( final String feature : features )
		{
			final Element fel = new Element( FEATURE_ELEMENT_KEY );
			fel.setAttribute( FEATURE_ATTRIBUTE, feature );
			fel.setAttribute( FEATURE_NAME_ATTRIBUTE, featureNames.get( feature ) );
			fel.setAttribute( FEATURE_SHORT_NAME_ATTRIBUTE, featureShortNames.get( feature ) );
			fel.setAttribute( FEATURE_DIMENSION_ATTRIBUTE, featureDimensions.get( feature ).name() );
			fel.setAttribute( FEATURE_ISINT_ATTRIBUTE, featureIsInt.get( feature ).toString() );
			edgeFeaturesElement.addContent( fel );
		}
		featuresElement.addContent( edgeFeaturesElement );

		// Tracks
		final Element trackFeaturesElement = new Element( TRACK_FEATURES_ELEMENT_KEY );
		features = fm.getTrackFeatures();
		featureNames = fm.getTrackFeatureNames();
		featureShortNames = fm.getTrackFeatureShortNames();
		featureDimensions = fm.getTrackFeatureDimensions();
		featureIsInt = fm.getTrackFeatureIsInt();
		for ( final String feature : features )
		{
			final Element fel = new Element( FEATURE_ELEMENT_KEY );
			fel.setAttribute( FEATURE_ATTRIBUTE, feature );
			fel.setAttribute( FEATURE_NAME_ATTRIBUTE, featureNames.get( feature ) );
			fel.setAttribute( FEATURE_SHORT_NAME_ATTRIBUTE, featureShortNames.get( feature ) );
			fel.setAttribute( FEATURE_DIMENSION_ATTRIBUTE, featureDimensions.get( feature ).name() );
			fel.setAttribute( FEATURE_ISINT_ATTRIBUTE, featureIsInt.get( feature ).toString() );
			trackFeaturesElement.addContent( fel );
		}
		featuresElement.addContent( trackFeaturesElement );

		logger.log( "  Added spot, edge and track feature declarations.\n" );
		return featuresElement;
	}

	protected Element echoInitialSpotFilter( final Settings settings )
	{
		final Element itElement = new Element( INITIAL_SPOT_FILTER_ELEMENT_KEY );
		itElement.setAttribute( FILTER_FEATURE_ATTRIBUTE_NAME, Spot.QUALITY );
		itElement.setAttribute( FILTER_VALUE_ATTRIBUTE_NAME, "" + settings.initialSpotFilterValue );
		itElement.setAttribute( FILTER_ABOVE_ATTRIBUTE_NAME, "" + true );
		logger.log( "  Added initial spot filter.\n" );
		return itElement;
	}

	protected Element echoSpotFilters( final Settings settings )
	{
		final List< FeatureFilter > featureThresholds = settings.getSpotFilters();

		final Element filtersElement = new Element( SPOT_FILTER_COLLECTION_ELEMENT_KEY );
		for ( final FeatureFilter threshold : featureThresholds )
		{
			final Element thresholdElement = new Element( FILTER_ELEMENT_KEY );
			thresholdElement.setAttribute( FILTER_FEATURE_ATTRIBUTE_NAME, threshold.feature );
			thresholdElement.setAttribute( FILTER_VALUE_ATTRIBUTE_NAME, Double.toString( threshold.value ) );
			thresholdElement.setAttribute( FILTER_ABOVE_ATTRIBUTE_NAME, "" + threshold.isAbove );
			filtersElement.addContent( thresholdElement );
		}
		logger.log( "  Added spot feature filters.\n" );
		return filtersElement;
	}

	protected Element echoTrackFilters( final Settings settings )
	{
		final List< FeatureFilter > filters = settings.getTrackFilters();

		final Element trackFiltersElement = new Element( TRACK_FILTER_COLLECTION_ELEMENT_KEY );
		for ( final FeatureFilter filter : filters )
		{
			final Element thresholdElement = new Element( FILTER_ELEMENT_KEY );
			thresholdElement.setAttribute( FILTER_FEATURE_ATTRIBUTE_NAME, filter.feature );
			thresholdElement.setAttribute( FILTER_VALUE_ATTRIBUTE_NAME, Double.toString( filter.value ) );
			thresholdElement.setAttribute( FILTER_ABOVE_ATTRIBUTE_NAME, "" + filter.isAbove );
			trackFiltersElement.addContent( thresholdElement );
		}
		logger.log( "  Added track feature filters.\n" );
		return trackFiltersElement;
	}

	protected Element echoAnalyzers( final Settings settings )
	{
		final Element analyzersElement = new Element( ANALYZER_COLLECTION_ELEMENT_KEY );

		// Spot analyzers
		final Element spotAnalyzersEl = new Element( SPOT_ANALYSERS_ELEMENT_KEY );
		for ( final SpotAnalyzerFactoryBase< ? > analyzer : settings.getSpotAnalyzerFactories() )
		{
			final Element el = new Element( ANALYSER_ELEMENT_KEY );
			el.setAttribute( ANALYSER_KEY_ATTRIBUTE, analyzer.getKey() );
			spotAnalyzersEl.addContent( el );
		}
		analyzersElement.addContent( spotAnalyzersEl );

		// Edge analyzers
		final Element edgeAnalyzersEl = new Element( EDGE_ANALYSERS_ELEMENT_KEY );
		for ( final EdgeAnalyzer analyzer : settings.getEdgeAnalyzers() )
		{
			final Element el = new Element( ANALYSER_ELEMENT_KEY );
			el.setAttribute( ANALYSER_KEY_ATTRIBUTE, analyzer.getKey() );
			edgeAnalyzersEl.addContent( el );
		}
		analyzersElement.addContent( edgeAnalyzersEl );

		// Track analyzers
		final Element trackAnalyzersEl = new Element( TRACK_ANALYSERS_ELEMENT_KEY );
		for ( final TrackAnalyzer analyzer : settings.getTrackAnalyzers() )
		{
			final Element el = new Element( ANALYSER_ELEMENT_KEY );
			el.setAttribute( ANALYSER_KEY_ATTRIBUTE, analyzer.getKey() );
			trackAnalyzersEl.addContent( el );
		}
		analyzersElement.addContent( trackAnalyzersEl );

		logger.log( "  Added spot, edge and track analyzers.\n" );
		return analyzersElement;
	}

	private final Element marshalSpot( final Spot spot, final FeatureModel fm )
	{
		final Collection< Attribute > attributes = new ArrayList<>();
		final Attribute IDattribute = new Attribute( SPOT_ID_ATTRIBUTE_NAME, "" + spot.ID() );
		attributes.add( IDattribute );
		final Attribute nameAttribute = new Attribute( SPOT_NAME_ATTRIBUTE_NAME, spot.getName() );
		attributes.add( nameAttribute );

		for ( final String feature : spot.getFeatures().keySet() )
		{
			final Double val = spot.getFeature( feature );
			if ( null == val )
				continue;

			final String str;
			if ( fm.getSpotFeatureIsInt().getOrDefault( feature, Boolean.FALSE ).booleanValue() )
				str = Integer.toString( val.intValue() );
			else
				str = val.toString();

			attributes.add( new Attribute( feature, str ) );
		}
		final Element spotElement = new Element( SPOT_ELEMENT_KEY );

		if ( spot instanceof SpotRoi )
		{
			final SpotRoi roi = ( SpotRoi ) spot;
			final int nPoints = roi.nPoints();
			attributes.add( new Attribute( ROI_N_POINTS_ATTRIBUTE_NAME, Integer.toString( nPoints ) ) );
			final StringBuilder str = new StringBuilder();
			for ( int i = 0; i < nPoints; i++ )
			{
				str.append( Double.toString( roi.xr( i ) ) );
				str.append( ' ' );
				str.append( Double.toString( roi.yr( i ) ) );
				str.append( ' ' );
			}
			spotElement.setText( str.toString() );
		}
		spotElement.setAttributes( attributes );
		return spotElement;
	}

	protected void writeSpotMeshes( final Iterable< Spot > spots )
	{
		// Only create the meshes file if at least one spot has a mesh.
		boolean hasMesh = false;
		for ( final Spot spot : spots )
		{
			if ( spot instanceof SpotMesh )
			{
				hasMesh = true;
				break;
			}
		}
		if ( !hasMesh )
			return;

		// Holder for map spot -> frame
		final TIntIntHashMap frameMap = new TIntIntHashMap();

		// Create zip output stream and write to it.
		final File meshFile = new File( file.getAbsolutePath() + MESH_FILE_EXTENSION );
		logger.log( "  Writing spot meshes to " + meshFile.getName() + "\n" );

		try (final ZipOutputStream zos = new ZipOutputStream( new FileOutputStream( meshFile ) ))
		{
			zos.setMethod( ZipOutputStream.DEFLATED );
			zos.setLevel( COMPRESSION_LEVEL );

			// Write spot meshes.
			for ( final Spot spot : spots )
			{
				if ( spot instanceof SpotMesh )
				{
					// Save mesh in true coordinates.
					final SpotMesh sm = ( SpotMesh ) spot;
					final Mesh mesh = sm.getMesh();
					final Mesh translated = TranslateMesh.translate( mesh, spot );
					final byte[] bs = PLYMeshIO.writeBinary( translated );

					final String entryName = spot.ID() + ".ply";
					zos.putNextEntry( new ZipEntry( entryName ) );
					zos.write( bs );
					zos.closeEntry();

					frameMap.put( spot.ID(), spot.getFeature( Spot.FRAME ).intValue() );
				}
			}

			// Write dict text file.
			final StringBuilder str = new StringBuilder();
			str.append( "frame,ID\n" );
			frameMap.forEachEntry( new TIntIntProcedure()
			{

				@Override
				public boolean execute( final int ID, final int t )
				{
					str.append( String.format( "%d,%d\n", t, ID ) );
					return true;
				}
			} );
			zos.putNextEntry( new ZipEntry( "mesh-info.txt" ) );
			zos.write( str.toString().getBytes() );
		}
		catch ( final IOException e )
		{
			logger.error( "Problem writing the mesh file:\n" + e.getMessage() );
			e.printStackTrace();
		}
	}

	private static String marshal( final Map< String, Object > settings, final Element element )
	{
		for ( final Map.Entry< String, Object > entry : settings.entrySet() )
		{
			final String key = entry.getKey();
			final Object value = entry.getValue();
			if ( null == value )
				return "No value set for parameter " + key;

			element.setAttribute( key, value.toString() );
		}
		return null;
	}
}
