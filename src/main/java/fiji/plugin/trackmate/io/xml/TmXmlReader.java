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
import static fiji.plugin.trackmate.io.xml.TmXmlWriter.MESH_FILE_EXTENSION;
import static fiji.plugin.trackmate.io.xml.XmlUtils.readBooleanAttribute;
import static fiji.plugin.trackmate.io.xml.XmlUtils.readDoubleAttribute;
import static fiji.plugin.trackmate.io.xml.XmlUtils.readIntAttribute;
import static fiji.plugin.trackmate.tracking.TrackerKeys.XML_ATTRIBUTE_TRACKER_NAME;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;

import org.jdom2.Attribute;
import org.jdom2.DataConversionException;
import org.jdom2.Document;
import org.jdom2.Element;
import org.jdom2.JDOMException;
import org.jdom2.input.SAXBuilder;
import org.jgrapht.graph.DefaultWeightedEdge;
import org.jgrapht.graph.SimpleWeightedGraph;

import fiji.plugin.trackmate.Dimension;
import fiji.plugin.trackmate.FeatureModel;
import fiji.plugin.trackmate.Logger;
import fiji.plugin.trackmate.Logger.StringBuilderLogger;
import fiji.plugin.trackmate.Model;
import fiji.plugin.trackmate.Settings;
import fiji.plugin.trackmate.Spot;
import fiji.plugin.trackmate.SpotBase;
import fiji.plugin.trackmate.SpotCollection;
import fiji.plugin.trackmate.SpotMesh;
import fiji.plugin.trackmate.SpotRoi;
import fiji.plugin.trackmate.TrackMateFactoryBase;
import fiji.plugin.trackmate.detection.DetectorKeys;
import fiji.plugin.trackmate.detection.SpotDetectorFactoryBase;
import fiji.plugin.trackmate.features.FeatureFilter;
import fiji.plugin.trackmate.features.edges.EdgeAnalyzer;
import fiji.plugin.trackmate.features.edges.EdgeTargetAnalyzer;
import fiji.plugin.trackmate.features.spot.SpotAnalyzerFactoryBase;
import fiji.plugin.trackmate.features.track.TrackAnalyzer;
import fiji.plugin.trackmate.features.track.TrackIndexAnalyzer;
import fiji.plugin.trackmate.gui.displaysettings.DisplaySettings;
import fiji.plugin.trackmate.gui.displaysettings.DisplaySettingsIO;
import fiji.plugin.trackmate.gui.wizard.descriptors.ConfigureViewsDescriptor;
import fiji.plugin.trackmate.io.TrackMateFileReader;
import fiji.plugin.trackmate.io.geff.TmGeffReader;
import fiji.plugin.trackmate.providers.DetectorProvider;
import fiji.plugin.trackmate.providers.EdgeAnalyzerProvider;
import fiji.plugin.trackmate.providers.Spot2DMorphologyAnalyzerProvider;
import fiji.plugin.trackmate.providers.Spot3DMorphologyAnalyzerProvider;
import fiji.plugin.trackmate.providers.SpotAnalyzerProvider;
import fiji.plugin.trackmate.providers.TrackAnalyzerProvider;
import fiji.plugin.trackmate.providers.TrackerProvider;
import fiji.plugin.trackmate.tracking.SpotTrackerFactory;
import fiji.plugin.trackmate.tracking.TrackerKeys;
import fiji.plugin.trackmate.tracking.jaqaman.SparseLAPTrackerFactory;
import fiji.plugin.trackmate.tracking.kalman.AdvancedKalmanTrackerFactory;
import ij.IJ;
import ij.ImagePlus;
import net.imglib2.mesh.Mesh;
import net.imglib2.mesh.Meshes;
import net.imglib2.mesh.impl.nio.BufferMesh;
import net.imglib2.mesh.io.ply.PLYMeshIO;

/**
 * Deprecated in TrackMate v9.
 * <p>
 * We now use the GEFF file format. See {@link TmGeffReader}.
 */
public class TmXmlReader implements TrackMateFileReader
{

	protected static final boolean DEBUG = true;

	protected Document document = null;

	/**
	 * The path to the file this reader reads from.
	 */
	protected final String path;

	/**
	 * A map of all spots loaded. We need this for performance, since we need to
	 * recreate both the filtered spot collection and the tracks graph from the
	 * same spot objects that the main spot collection.. In the file, they are
	 * referenced by their {@link Spot#ID()}, and parsing them all to retrieve
	 * the one with the right ID is a drag. We made this cache a
	 * {@link ConcurrentHashMap} because we hope to load large data in a
	 * multi-threaded way.
	 */
	protected ConcurrentHashMap< Integer, Spot > cache;

	protected StringBuilderLogger logger = new StringBuilderLogger();

	public final Element root;

	/**
	 * If <code>false</code>, an error occurred during reading.
	 *
	 * @see #getErrorMessage()
	 */

	protected boolean ok = true;

	/*
	 * CONSTRUCTORS
	 */

	/**
	 * Initializes this reader to read the file given in argument.
	 *
	 * @param path
	 *            the path to the file to read.
	 */
	public TmXmlReader( final String path )
	{
		this.path = path;
		final SAXBuilder sb = new SAXBuilder();
		Element r = null;
		try
		{
			document = sb.build( new File( path ) );
			r = document.getRootElement();
		}
		catch ( final JDOMException e )
		{
			ok = false;
			logger.error( "Problem parsing " + path + ", it is not a valid TrackMate XML file.\nError message is:\n"
					+ e.getLocalizedMessage() + '\n' );
		}
		catch ( final IOException e )
		{
			logger.error( "Problem reading " + path
					+ ".\nError message is:\n" + e.getLocalizedMessage() + '\n' );
			ok = false;
		}
		this.root = r;
	}

	/*
	 * PUBLIC METHODS
	 */

	/**
	 * Returns the log text saved in the file, or <code>null</code> if log text
	 * was not saved.
	 *
	 * @return the log.
	 */
	@Override

	public String getLog()
	{
		final Element logElement = root.getChild( LOG_ELEMENT_KEY );
		if ( null != logElement )
			return logElement.getTextTrim();

		return "";
	}

	/**
	 * Returns the GUI state saved in the file.
	 *
	 * @return the saved GUI state, as a string.
	 */
	@Override

	public String getGUIState()
	{
		final Element guiel = root.getChild( GUI_STATE_ELEMENT_KEY );
		if ( null != guiel )
		{
			final String guiState = guiel.getAttributeValue( GUI_STATE_ATTRIBUTE );
			if ( null == guiState )
			{
				logger.error( "Could not find GUI state attribute. Returning defaults.\n" );
				ok = false;
				return ConfigureViewsDescriptor.KEY;
			}
			return guiState;
		}

		logger.error( "Could not find GUI state element. Returning defaults.\n" );
		ok = false;
		return ConfigureViewsDescriptor.KEY;
	}

	@Override

	public DisplaySettings getDisplaySettings()
	{
		final Element dsel = root.getChild( DISPLAY_SETTINGS_ELEMENT_KEY );
		if ( null == dsel )
		{
			logger.error( "Could not find the display-settings element. Returning user defaults.\n" );
			ok = false;
			return DisplaySettingsIO.readUserDefault();
		}
		return DisplaySettingsIO.fromJson( dsel.getText() );
	}

	/**
	 * Returns the model saved in the file, or <code>null</code> if a saved
	 * model cannot be found in the xml file.
	 *
	 * @return a new {@link Model}.
	 */
	@Override

	public Model getModel()
	{
		final Element modelElement = root.getChild( MODEL_ELEMENT_KEY );
		if ( null == modelElement )
			return null;

		final Model model = createModel();
		model.pauseUndo(); // TODO

		// Physical units
		final String spaceUnits = modelElement.getAttributeValue( SPATIAL_UNITS_ATTRIBUTE_NAME );
		final String timeUnits = modelElement.getAttributeValue( TIME_UNITS_ATTRIBUTE_NAME );
		model.setPhysicalUnits( spaceUnits, timeUnits );

		// Feature declarations
		readFeatureDeclarations( modelElement, model );

		// Spots
		final SpotCollection spots = getSpots( modelElement );
		model.setSpots( spots, false );

		// Tracks
		if ( !readTracks( modelElement, model ) )
			ok = false;

		// Track features
		try
		{
			final Map< Integer, Map< String, Double > > savedFeatureMap = readTrackFeatures( modelElement );
			for ( final Integer savedKey : savedFeatureMap.keySet() )
			{

				final Map< String, Double > savedFeatures = savedFeatureMap.get( savedKey );
				for ( final String feature : savedFeatures.keySet() )
					model.getFeatureModel().putTrackFeature( savedKey, feature, savedFeatures.get( feature ) );
			}
		}
		catch ( final RuntimeException re )
		{
			logger.error( "Problem populating track features:\n" );
			logger.error( re.getMessage() );
			ok = false;
		}

		// That's it
		model.resumeUndo();
		return model;
	}

	/**
	 * Hook for subclassers:<br>
	 * Creates the instance of {@link Model} that will be built upon loading
	 * with this reader.
	 *
	 * @return a new {@link Model} instance.
	 */

	protected Model createModel()
	{
		return new Model();
	}

	@Override

	public ImagePlus readImage()
	{
		final Element settingsElement = root.getChild( SETTINGS_ELEMENT_KEY );
		if ( null == settingsElement )
			return null;

		return getImage( settingsElement );
	}

	@Override

	public Settings readSettings( final ImagePlus imp )
	{
		return readSettings( imp,
				new DetectorProvider(),
				new TrackerProvider(),
				new SpotAnalyzerProvider( ( imp == null ) ? 1 : imp.getNChannels() ),
				new EdgeAnalyzerProvider(),
				new TrackAnalyzerProvider(),
				new Spot2DMorphologyAnalyzerProvider( ( imp == null ) ? 1 : imp.getNChannels() ),
				new Spot3DMorphologyAnalyzerProvider( ( imp == null ) ? 1 : imp.getNChannels() ) );
	}

	/**
	 * Reads the settings element of the file, and sets the fields of the
	 * specified {@link Settings} object according to the xml file content.
	 * Returns <code>null</code> if the settings element cannot be found in the
	 * file.
	 *
	 * @param imp
	 *            the image to store in the new Settings object.
	 * @param detectorProvider
	 *            the detector provider, required to configure the settings with
	 *            a correct <code>SpotDetectorFactory</code>. If
	 *            <code>null</code>, will skip reading detector parameters.
	 * @param trackerProvider
	 *            the tracker provider, required to configure the settings with
	 *            a correct SpotTracker. If <code>null</code>, will skip reading
	 *            tracker parameters.
	 * @param spotAnalyzerProvider
	 *            the spot analyzer provider, required to instantiates the saved
	 *            <code>SpotAnalyzerFactory</code>s. If <code>null</code>, will
	 *            skip reading spot analyzers.
	 * @param edgeAnalyzerProvider
	 *            the edge analyzer provider, required to instantiates the saved
	 *            {@link EdgeAnalyzer}s. If <code>null</code>, will skip reading
	 *            edge analyzers.
	 * @param trackAnalyzerProvider
	 *            the track analyzer provider, required to instantiates the
	 *            saved {@link TrackAnalyzer}s. If <code>null</code>, will skip
	 *            reading track analyzers.
	 * @param spot2DMorphologyAnalyzerProvider
	 *            the spot 2D morphology provider.
	 * @param spot3DMorphologyAnalyzerProvider
	 *            the spot 3D morphology provider.
	 * @return a new Settings object.
	 */

	public Settings readSettings(
			final ImagePlus imp,
			final DetectorProvider detectorProvider,
			final TrackerProvider trackerProvider,
			final SpotAnalyzerProvider spotAnalyzerProvider,
			final EdgeAnalyzerProvider edgeAnalyzerProvider,
			final TrackAnalyzerProvider trackAnalyzerProvider,
			final Spot2DMorphologyAnalyzerProvider spot2DMorphologyAnalyzerProvider,
			final Spot3DMorphologyAnalyzerProvider spot3DMorphologyAnalyzerProvider )
	{
		final Element settingsElement = root.getChild( SETTINGS_ELEMENT_KEY );
		if ( null == settingsElement )
			return null;

		final Settings settings = new Settings( imp );

		/*
		 * Backward compatibility: for now we add all the analyzers we know of
		 * at runtime. This kind of kills the need to read the analyzers list
		 * specified in the TrackMate file, but this gives a fully working
		 * application with the file loaded, and that can be saved without
		 * issues.
		 */
		settings.addAllAnalyzers();

		// Base
		getBaseSettings( settingsElement, settings );

		// Detector
		if ( null != detectorProvider )
			getDetectorSettings( settingsElement, settings, detectorProvider );

		// Tracker
		if ( null != trackerProvider )
			getTrackerSettings( settingsElement, settings, trackerProvider );

		// Spot Filters
		final FeatureFilter initialFilter = getInitialFilter( settingsElement );
		if ( null != initialFilter )
			settings.initialSpotFilterValue = initialFilter.value;

		final List< FeatureFilter > spotFilters = getSpotFeatureFilters( settingsElement );
		settings.setSpotFilters( spotFilters );

		// Track Filters
		final List< FeatureFilter > trackFilters = getTrackFeatureFilters( settingsElement );
		settings.setTrackFilters( trackFilters );

		// Features analyzers
		readAnalyzers(
				settingsElement,
				settings,
				spotAnalyzerProvider,
				edgeAnalyzerProvider,
				trackAnalyzerProvider,
				spot2DMorphologyAnalyzerProvider,
				spot3DMorphologyAnalyzerProvider );

		return settings;
	}

	/**
	 * Returns the version string stored in the file.
	 *
	 * @return the version string stored in the file.
	 */

	@Override
	public String getVersion()
	{
		if ( null == root )
			return null;
		return root.getAttribute( PLUGIN_VERSION_ATTRIBUTE_NAME ).getValue();
	}

	/**
	 * Returns an explanatory message about the last unsuccessful read attempt.
	 *
	 * @return an error message.
	 * @see #isReadingOk()
	 */
	@Override

	public String getErrorMessage()
	{
		return logger.toString();
	}

	/**
	 * Returns <code>true</code> if the last reading method call happened
	 * without any warning or error, <code>false</code> otherwise.
	 *
	 * @return <code>true</code> if reading was ok.
	 * @see #getErrorMessage()
	 */
	@Override

	public boolean isReadingOk()
	{
		return ok;
	}

	/**
	 * Returns the path of the GEFF file a subsequent save operation should
	 * propose by default: the twin of the XML file, with the <code>.xml</code>
	 * extension replaced by <code>.geff</code>.
	 */

	@Override
	public String getSuggestedSaveFile()
	{
		return path.replace( ".xml", ".geff" );
	}

	/*
	 * PRIVATE METHODS
	 */

	private ImagePlus getImage( final Element settingsElement )
	{
		final Element imageInfoElement = settingsElement.getChild( IMAGE_ELEMENT_KEY );
		final String filename = imageInfoElement.getAttributeValue( IMAGE_FILENAME_ATTRIBUTE_NAME );
		String folder = imageInfoElement.getAttributeValue( IMAGE_FOLDER_ATTRIBUTE_NAME );
		if ( null == filename || filename.isEmpty() )
		{
			logger.error( "Cannot find image file name in xml file.\n" );
			ok = false;
			return null;
		}
		if ( null == folder || folder.isEmpty() )
			folder = new File( path ).getParent(); // it is a relative path,
													// then

		File imageFile = new File( folder, filename );
		if ( !imageFile.exists() || !imageFile.canRead() )
		{
			// Could not find it to the absolute path. Then we look for the same
			// path of the xml file
			folder = new File( path ).getParent();
			imageFile = new File( folder, filename );
			if ( !imageFile.exists() || !imageFile.canRead() )
			{
				logger.error( "Cannot read image file: " + imageFile + ".\n" );
				ok = false;
				return null;
			}
		}
		return IJ.openImage( imageFile.getAbsolutePath() );
	}

	/**
	 * Returns a map of the saved track features, as they appear in the file
	 */
	private Map< Integer, Map< String, Double > > readTrackFeatures( final Element modelElement )
	{

		final HashMap< Integer, Map< String, Double > > featureMap = new HashMap<>();

		final Element allTracksElement = modelElement.getChild( TRACK_COLLECTION_ELEMENT_KEY );
		if ( null == allTracksElement )
		{
			logger.error( "Cannot find the track collection in file.\n" );
			ok = false;
			return null;
		}

		// Load tracks
		final List< Element > trackElements = allTracksElement.getChildren( TRACK_ELEMENT_KEY );
		for ( final Element trackElement : trackElements )
		{

			int trackID = -1;
			try
			{
				trackID = trackElement.getAttribute( TrackIndexAnalyzer.TRACK_ID ).getIntValue();
			}
			catch ( final DataConversionException e1 )
			{
				logger.error( "Found a track with invalid trackID for " + trackElement + ". Skipping.\n" );
				ok = false;
				continue;
			}

			final HashMap< String, Double > trackMap = new HashMap<>();

			final List< Attribute > attributes = trackElement.getAttributes();
			for ( final Attribute attribute : attributes )
			{

				final String attName = attribute.getName();
				if ( attName.equals( TRACK_NAME_ATTRIBUTE_NAME ) )
					continue; // Skip trackID attribute

				Double attVal = Double.NaN;
				try
				{
					attVal = attribute.getDoubleValue();
				}
				catch ( final DataConversionException e )
				{
					logger.error( "Track " + trackID + ": Cannot read the feature " + attName + " value. Skipping.\n" );
					ok = false;
					continue;
				}

				trackMap.put( attName, attVal );

			}

			featureMap.put( trackID, trackMap );
		}

		return featureMap;

	}

	/**
	 * Return the initial filter value on quality stored in this file. Return
	 * <code>null</code> if the initial threshold data cannot be found in the
	 * file.
	 *
	 * @param settingsElement
	 *            the settings {@link Element} to read from.
	 * @return the initial filter, as a {@link FeatureFilter}.
	 */

	protected FeatureFilter getInitialFilter( final Element settingsElement )
	{
		final Element itEl = settingsElement.getChild( INITIAL_SPOT_FILTER_ELEMENT_KEY );
		final String feature = itEl.getAttributeValue( FILTER_FEATURE_ATTRIBUTE_NAME );
		final Double value = readDoubleAttribute( itEl, FILTER_VALUE_ATTRIBUTE_NAME, logger );
		final boolean isAbove = readBooleanAttribute( itEl, FILTER_ABOVE_ATTRIBUTE_NAME, logger );
		final FeatureFilter ft = new FeatureFilter( feature, value, isAbove );
		return ft;
	}

	/**
	 * Return the list of {@link FeatureFilter} for spots stored in this file.
	 *
	 * @param settingsElement
	 *            the settings {@link Element} to read from.
	 * @return a list of {@link FeatureFilter}s.
	 */

	protected List< FeatureFilter > getSpotFeatureFilters( final Element settingsElement )
	{
		final List< FeatureFilter > featureThresholds = new ArrayList<>();
		final Element ftCollectionEl = settingsElement.getChild( SPOT_FILTER_COLLECTION_ELEMENT_KEY );
		final List< Element > ftEls = ftCollectionEl.getChildren( FILTER_ELEMENT_KEY );
		for ( final Element ftEl : ftEls )
		{
			final String feature = ftEl.getAttributeValue( FILTER_FEATURE_ATTRIBUTE_NAME );
			final Double value = readDoubleAttribute( ftEl, FILTER_VALUE_ATTRIBUTE_NAME, logger );
			final boolean isAbove = readBooleanAttribute( ftEl, FILTER_ABOVE_ATTRIBUTE_NAME, logger );
			final FeatureFilter ft = new FeatureFilter( feature, value, isAbove );
			featureThresholds.add( ft );
		}
		return featureThresholds;
	}

	/**
	 * Returns the list of {@link FeatureFilter} for tracks stored in this file.
	 *
	 * @param settingsElement
	 *            the settings {@link Element} to read from.
	 * @return a list of {@link FeatureFilter}s.
	 */

	protected List< FeatureFilter > getTrackFeatureFilters( final Element settingsElement )
	{
		final List< FeatureFilter > featureThresholds = new ArrayList<>();
		final Element ftCollectionEl = settingsElement.getChild( TRACK_FILTER_COLLECTION_ELEMENT_KEY );
		final List< Element > ftEls = ftCollectionEl.getChildren( FILTER_ELEMENT_KEY );
		for ( final Element ftEl : ftEls )
		{
			final String feature = ftEl.getAttributeValue( FILTER_FEATURE_ATTRIBUTE_NAME );
			final Double value = readDoubleAttribute( ftEl, FILTER_VALUE_ATTRIBUTE_NAME, logger );
			final boolean isAbove = readBooleanAttribute( ftEl, FILTER_ABOVE_ATTRIBUTE_NAME, logger );
			final FeatureFilter ft = new FeatureFilter( feature, value, isAbove );
			featureThresholds.add( ft );
		}
		return featureThresholds;
	}

	/**
	 * Set the base settings of the provided {@link Settings} object, extracted
	 * from the specified {@link Element}.
	 *
	 * @param settingsElement
	 *            the settings {@link Element} to read parameters from.
	 * @param settings
	 *            the {@link Settings} to feed.
	 */
	private void getBaseSettings( final Element settingsElement, final Settings settings )
	{
		// Basic settings
		final Element settingsEl = settingsElement.getChild( CROP_ELEMENT_KEY );
		if ( null != settingsEl )
		{
			settings.zstart = readIntAttribute( settingsEl, CROP_ZSTART_ATTRIBUTE_NAME, logger, 1 );
			settings.zend = readIntAttribute( settingsEl, CROP_ZEND_ATTRIBUTE_NAME, logger, 10 );
			settings.tstart = readIntAttribute( settingsEl, CROP_TSTART_ATTRIBUTE_NAME, logger, 1 );
			settings.tend = readIntAttribute( settingsEl, CROP_TEND_ATTRIBUTE_NAME, logger, 10 );
		}
		// Image info settings
		final Element infoEl = settingsElement.getChild( IMAGE_ELEMENT_KEY );
		if ( null != infoEl )
		{
			settings.dx = readDoubleAttribute( infoEl, IMAGE_PIXEL_WIDTH_ATTRIBUTE_NAME, logger );
			settings.dy = readDoubleAttribute( infoEl, IMAGE_PIXEL_HEIGHT_ATTRIBUTE_NAME, logger );
			settings.dz = readDoubleAttribute( infoEl, IMAGE_VOXEL_DEPTH_ATTRIBUTE_NAME, logger );
			settings.dt = readDoubleAttribute( infoEl, IMAGE_TIME_INTERVAL_ATTRIBUTE_NAME, logger );
			settings.width = readIntAttribute( infoEl, IMAGE_WIDTH_ATTRIBUTE_NAME, logger, 512 );
			settings.height = readIntAttribute( infoEl, IMAGE_HEIGHT_ATTRIBUTE_NAME, logger, 512 );
			settings.nslices = readIntAttribute( infoEl, IMAGE_NSLICES_ATTRIBUTE_NAME, logger, 1 );
			settings.nframes = readIntAttribute( infoEl, IMAGE_NFRAMES_ATTRIBUTE_NAME, logger, 1 );
			settings.imageFileName = infoEl.getAttributeValue( IMAGE_FILENAME_ATTRIBUTE_NAME );
			settings.imageFolder = infoEl.getAttributeValue( IMAGE_FOLDER_ATTRIBUTE_NAME );
		}
	}

	/**
	 * Update the given {@link Settings} object with the
	 * <code>SpotDetectorFactory</code> and settings map fields named
	 * {@link Settings#detectorFactory} and {@link Settings#detectorSettings}
	 * read within the XML file this reader is initialized with.
	 *
	 * @param settingsElement
	 *            the Element in which the {@link Settings} parameters are
	 *            stored.
	 * @param settings
	 *            the base {@link Settings} object to update.
	 * @param provider
	 *            a {@link DetectorProvider}, required to read detector
	 *            parameters.
	 */

	protected void getDetectorSettings(
			final Element settingsElement,
			final Settings settings,
			final DetectorProvider provider )
	{
		final Element element = settingsElement.getChild( DETECTOR_SETTINGS_ELEMENT_KEY );

		if ( null == element )
		{
			logger.error( "Could not find the detector element in file.\n" );
			this.ok = false;
			return;
		}

		// Get the detector key
		final String detectorKey = element.getAttributeValue( XML_ATTRIBUTE_DETECTOR_NAME );
		if ( null == detectorKey )
		{
			logger.error( "Could not find the detector key element in file.\n" );
			this.ok = false;
			return;
		}

		final SpotDetectorFactoryBase< ? > factory = provider.getFactory( detectorKey );
		if ( null == factory )
		{
			logger.error( "The detector identified by the key " + detectorKey + " is unknown to TrackMate.\n" );
			this.ok = false;
			return;
		}
		settings.detectorFactory = factory;

		final Map< String, Object > ds = new HashMap<>();
		final String errorMessage = unmarshal( element, ds, factory );
		ok = ( errorMessage == null );

		settings.detectorSettings = ds;
		if ( !ok )
			logger.error( errorMessage );
	}

	/**
	 * Update the given {@link Settings} object with <code>SpotTracker</code>
	 * proper settings map fields named {@link Settings#trackerSettings} and
	 * {@link Settings#trackerFactory} read within the XML file this reader is
	 * initialized with.
	 * <p>
	 * If the tracker settings or the tracker info can be read, but cannot be
	 * understood (most likely because the class the XML refers to is unknown)
	 * then a default object is substituted.
	 *
	 * @param settingsElement
	 *            the {@link Element} in which the tracker parameters are
	 *            stored.
	 * @param settings
	 *            the base {@link Settings} object to update.
	 * @param provider
	 *            the {@link TrackerProvider}, required to read the tracker
	 *            parameters.
	 */

	protected void getTrackerSettings(
			final Element settingsElement,
			final Settings settings,
			final TrackerProvider provider )
	{
		final Element element = settingsElement.getChild( TRACKER_SETTINGS_ELEMENT_KEY );
		if ( null == element )
		{
			logger.error( "Could not find the tracker element in file.\n" );
			this.ok = false;
			return;
		}

		final Map< String, Object > ds = new HashMap<>();

		// Get the tracker key
		final String trackerKey = element.getAttributeValue( XML_ATTRIBUTE_TRACKER_NAME );
		if ( null == trackerKey )
		{
			logger.error( "Could not find the tracker key element in file.\n" );
			this.ok = false;
			return;
		}

		final SpotTrackerFactory factory = provider.getFactory( trackerKey );
		if ( null == factory )
		{
			logger.error( "The tracker identified by the key " + trackerKey + " is unknown to TrackMate.\n" );
			this.ok = false;
			return;
		}
		settings.trackerFactory = factory;

		// All the hard work is delegated to the factory.
		final String error = unmarshal( element, ds, factory );
		if ( error == null )
		{
			settings.trackerSettings = ds;
		}
		else
		{
			logger.error( "Problem reading the tracker settings:\n" + error );
			logger.error( "Substituting default tracker settings.\n" );
			settings.trackerSettings = factory.getDefaultSettings();
			this.ok = false;
		}
	}

	/**
	 * Read the list of all spots stored in this file.
	 * <p>
	 * Internally, this methods also builds the cache field, which will be
	 * required by the other methods.
	 *
	 * It is therefore sensible to call this method first, just after parsing
	 * the file. If not called, this method will be called anyway by the other
	 * methods to build the cache.
	 *
	 * @param modelElement
	 *            the {@link Element} in which the model content was written.
	 * @return a new {@link SpotCollection}.
	 */
	private SpotCollection getSpots( final Element modelElement )
	{
		// Root element for collection
		final Element spotCollection = modelElement.getChild( SPOT_COLLECTION_ELEMENT_KEY );

		// Retrieve children elements for each frame
		final List< Element > frameContent = spotCollection.getChildren( SPOT_FRAME_COLLECTION_ELEMENT_KEY );

		// Determine total number of spots
		int nspots = readIntAttribute( spotCollection, SPOT_COLLECTION_NSPOTS_ATTRIBUTE_NAME, Logger.VOID_LOGGER );
		if ( nspots == 0 )
		{
			/*
			 * Could not find it or read it. Determine it by quick sweeping
			 * through children element.
			 */
			for ( final Element currentFrameContent : frameContent )
				nspots += currentFrameContent.getChildren( SPOT_ELEMENT_KEY ).size();
		}

		// Instantiate cache
		cache = new ConcurrentHashMap<>( nspots );

		// Load collection and build cache
		int currentFrame = 0;
		final Map< Integer, Set< Spot > > content = new HashMap<>( frameContent.size() );
		for ( final Element currentFrameContent : frameContent )
		{
			currentFrame = readIntAttribute( currentFrameContent, FRAME_ATTRIBUTE_NAME, logger );
			final List< Element > spotContent = currentFrameContent.getChildren( SPOT_ELEMENT_KEY );
			final Set< Spot > spotSet = new HashSet<>( spotContent.size() );
			for ( final Element spotElement : spotContent )
			{
				final Spot spot = createSpotFrom( spotElement );
				spotSet.add( spot );
				cache.put( spot.ID(), spot );
			}
			content.put( currentFrame, spotSet );
		}

		// Do we have a mesh file?
		final File meshFile = new File( path + MESH_FILE_EXTENSION );
		if ( meshFile.exists() )
		{
			// Matcher for zipped file name.
			final String regex = "(\\d+)\\.ply";
			final Pattern pattern = Pattern.compile( regex );
			// Iterate through entries.
			try (final ZipFile zipFile = new ZipFile( meshFile ))
			{
				zipFile.stream().forEach( entry -> {
					final String name = entry.getName();
					final Matcher matcher = pattern.matcher( name );
					if ( matcher.matches() )
					{
						// Get corresponding spot.
						final int id = Integer.parseInt( matcher.group( 1 ) );
						final Spot spot = cache.get( id );
						// Deserialize mesh.
						try
						{
							final Mesh m = PLYMeshIO.open( zipFile.getInputStream( entry ) );
							final BufferMesh mesh = new BufferMesh( m.vertices().size(), m.triangles().size() );
							Meshes.calculateNormals( m, mesh );

							// Create new spot in the mesh and replace it in the
							// cache.
							final SpotMesh spotMesh = new SpotMesh( id, mesh );
							spotMesh.copyFeaturesFrom( spot );
							spotMesh.setName( spot.getName() );
							cache.put( id, spotMesh );

							// And in the content.
							final Set< Spot > spots = content.get( spot.getFeature( Spot.FRAME ).intValue() );
							spots.remove( spot );
							spots.add( spotMesh );
						}
						catch ( final Exception e )
						{
							ok = false;
							logger.error( "Problem reading mesh for spot " + id + ":\n"
									+ e.getMessage() + '\n' );
							e.printStackTrace();
						}
					}

				} );
			}
			catch ( final ZipException e )
			{
				ok = false;
				logger.error( "Issues reading the mesh file:\n" + e.getMessage() + '\n' );
				e.printStackTrace();
			}
			catch ( final IOException e )
			{
				ok = false;
				logger.error( "Issues reading the mesh file:\n" + e.getMessage() + '\n' );
				e.printStackTrace();
			}
		}

		final SpotCollection allSpots = SpotCollection.fromMap( content );
		return allSpots;
	}

	/**
	 * Load the tracks, the track features and the ID of the filtered tracks
	 * into the model specified. The track collection element is expected to be
	 * found as a child of the specified element.
	 *
	 * @param modelElement
	 *            the element to read from.
	 * @param model
	 *            the model to add to.
	 * @return <code>true</code> if reading tracks was successful,
	 *         <code>false</code> otherwise.
	 */

	protected boolean readTracks( final Element modelElement, final Model model )
	{
		boolean ok = true;
		final Element allTracksElement = modelElement.getChild( TRACK_COLLECTION_ELEMENT_KEY );
		final List< Element > trackElements = allTracksElement.getChildren( TRACK_ELEMENT_KEY );

		// What we have to flesh out from the file
		final SimpleWeightedGraph< Spot, DefaultWeightedEdge > graph = new SimpleWeightedGraph<>( DefaultWeightedEdge.class );
		final Map< Integer, Set< Spot > > connectedVertexSet = new HashMap<>( trackElements.size() );
		final Map< Integer, Set< DefaultWeightedEdge > > connectedEdgeSet = new HashMap<>( trackElements.size() );
		final Map< Integer, String > savedTrackNames = new HashMap<>( trackElements.size() );

		// The list of edge features. that we will set.
		final FeatureModel fm = model.getFeatureModel();
		final Collection< String > edgeFeatures = fm.getEdgeFeatures();
		final Map< String, Boolean > edgeFeatureIsInt = fm.getEdgeFeatureIsInt();

		for ( final Element trackElement : trackElements )
		{

			// Get track ID as it is saved on disk
			final int trackID = readIntAttribute( trackElement, TrackIndexAnalyzer.TRACK_ID, logger );
			String trackName = trackElement.getAttributeValue( TRACK_NAME_ATTRIBUTE_NAME );
			if ( null == trackName )
				trackName = "Unnamed";

			// Iterate over edges & spots
			final List< Element > edgeElements = trackElement.getChildren( TRACK_EDGE_ELEMENT_KEY );
			final Set< DefaultWeightedEdge > edges = new HashSet<>( edgeElements.size() );
			final Set< Spot > spots = new HashSet<>( edgeElements.size() );

			for ( final Element edgeElement : edgeElements )
			{

				// Get source and target ID for this edge
				final int sourceID = readIntAttribute( edgeElement, EdgeTargetAnalyzer.SPOT_SOURCE_ID, logger );
				final int targetID = readIntAttribute( edgeElement, EdgeTargetAnalyzer.SPOT_TARGET_ID, logger );

				// Get matching spots from the cache
				final Spot sourceSpot = cache.get( sourceID );
				final Spot targetSpot = cache.get( targetID );

				// Get weight
				double weight = 0;
				if ( null != edgeElement.getAttribute( EdgeTargetAnalyzer.EDGE_COST ) )
					weight = readDoubleAttribute( edgeElement, EdgeTargetAnalyzer.EDGE_COST, logger );

				// Error check
				if ( null == sourceSpot )
				{
					logger.error( "Unknown spot ID: " + sourceID + " - skipping edge " + sourceID + " → " + targetID + ".\n" );
					ok = false;
					continue;
				}
				if ( null == targetSpot )
				{
					logger.error( "Unknown spot ID: " + targetID + " - skipping edge " + sourceID + " → " + targetID + ".\n" );
					ok = false;
					continue;
				}

				if ( sourceSpot.equals( targetSpot ) )
				{
					logger.error( "Bad link for track " + trackID + ". Source = Target with ID: " + sourceID + "\n" );
					ok = false;
					continue;
				}

				/*
				 * Add spots to connected set. We might add the same spot twice
				 * (because we iterate over edges) but this is fine for we use a
				 * set.
				 */
				spots.add( sourceSpot );
				spots.add( targetSpot );

				// Add spots to graph and build edge
				graph.addVertex( sourceSpot );
				graph.addVertex( targetSpot );
				final DefaultWeightedEdge edge = graph.addEdge( sourceSpot, targetSpot );

				if ( edge == null )
				{
					logger.error( "Bad edge found for track " + trackID + "\n" );
					ok = false;
					continue;
				}

				graph.setEdgeWeight( edge, weight );

				// Put edge features
				for ( final String feature : edgeFeatures )
				{
					if ( null == edgeElement.getAttribute( feature ) )
						continue; // Skip missing values.

					final double val;
					if ( edgeFeatureIsInt.get( feature ).booleanValue() )
						val = readIntAttribute( edgeElement, feature, logger );
					else
						val = readDoubleAttribute( edgeElement, feature, logger );

					fm.putEdgeFeature( edge, feature, val );
				}

				// Adds the edge to the set
				edges.add( edge );

			} // Finished parsing over the edges of the track

			// Store one of the spot in the saved trackID key map
			connectedVertexSet.put( trackID, spots );
			connectedEdgeSet.put( trackID, edges );
			savedTrackNames.put( trackID, trackName );
		}

		// Add all spots as vertices to the graph, even the lonely ones.
		for ( final Spot spot : model.getSpots().iterable( false ) )
			graph.addVertex( spot );

		/*
		 * Now on to the visibility.
		 */
		final Set< Integer > savedFilteredTrackIDs = readFilteredTrackIDs( modelElement );
		final Map< Integer, Boolean > visibility = new HashMap<>( connectedEdgeSet.size() );
		final Set< Integer > ids = new HashSet<>( connectedEdgeSet.keySet() );
		for ( final Integer id : savedFilteredTrackIDs )
			visibility.put( id, Boolean.TRUE );

		ids.removeAll( savedFilteredTrackIDs );
		for ( final Integer id : ids )
			visibility.put( id, Boolean.FALSE );

		/*
		 * Pass read results to model.
		 */
		model.getTrackModel().from( graph, connectedVertexSet, connectedEdgeSet, visibility, savedTrackNames );

		return ok;
	}

	/**
	 * Reads and returns the list of track indices that define the filtered
	 * track collection.
	 */
	private Set< Integer > readFilteredTrackIDs( final Element modelElement )
	{
		final Element filteredTracksElement = modelElement.getChild( FILTERED_TRACK_ELEMENT_KEY );
		if ( null == filteredTracksElement )
		{
			logger.error( "Could not find the filtered track IDs in file.\n" );
			ok = false;
			return null;
		}

		/*
		 * We double-check that all trackID in the filtered list exist in the
		 * track list. First, prepare a sorted array of all track IDs.
		 */
		final Element allTracksElement = modelElement.getChild( TRACK_COLLECTION_ELEMENT_KEY );
		if ( null == allTracksElement )
		{
			logger.error( "Could not find the track collection in file.\n" );
			ok = false;
			return null;
		}

		final List< Element > trackElements = allTracksElement.getChildren( TRACK_ELEMENT_KEY );
		final int[] IDs = new int[ trackElements.size() ];
		int index = 0;
		for ( final Element trackElement : trackElements )
		{
			final int trackID = readIntAttribute( trackElement, TrackIndexAnalyzer.TRACK_ID, logger );
			IDs[ index ] = trackID;
			index++;
		}
		Arrays.sort( IDs );

		final List< Element > elements = filteredTracksElement.getChildren( TRACK_ID_ELEMENT_KEY );
		final HashSet< Integer > filteredTrackIndices = new HashSet<>( elements.size() );
		for ( final Element indexElement : elements )
		{
			final int trackID = readIntAttribute( indexElement, TrackIndexAnalyzer.TRACK_ID, logger );

			// Check if this one exist in the list
			final int search = Arrays.binarySearch( IDs, trackID );
			if ( search < 0 )
			{
				logger.error( "Invalid filtered track index: " + trackID + ". Track ID does not exist.\n" );
				ok = false;
			}
			else
			{
				filteredTrackIndices.add( trackID );
			}
		}
		return filteredTrackIndices;
	}

	private Spot createSpotFrom( final Element spotEl )
	{
		// Read id.
		final int ID = readIntAttribute( spotEl, SPOT_ID_ATTRIBUTE_NAME, logger );
//
		final List< Attribute > atts = spotEl.getAttributes();
		removeAttributeFromName( atts, SPOT_ID_ATTRIBUTE_NAME );

		/*
		 * Try to read ROI if any.
		 */
		final int roiNPoints = readIntAttribute( spotEl, ROI_N_POINTS_ATTRIBUTE_NAME, Logger.VOID_LOGGER );
		final Spot spot;
		if ( roiNPoints > 2 )
		{
			final double[] xrois = new double[ roiNPoints ];
			final double[] yrois = new double[ roiNPoints ];
			final String str = spotEl.getText();
			final String[] vals = str.split( "\\s+" );
			int index = 0;
			for ( int i = 0; i < roiNPoints; i++ )
			{
				final double x = Double.parseDouble( vals[ index++ ] );
				xrois[ i ] = x;
				final double y = Double.parseDouble( vals[ index++ ] );
				yrois[ i ] = y;
			}
			spot = new SpotRoi( ID, xrois, yrois );
		}
		else
		{
			spot = new SpotBase( ID );
		}
		removeAttributeFromName( atts, ROI_N_POINTS_ATTRIBUTE_NAME );

		// Read name.
		String name = spotEl.getAttributeValue( SPOT_NAME_ATTRIBUTE_NAME );
		if ( null == name || name.equals( "" ) )
			name = "ID" + ID;

		spot.setName( name );
		removeAttributeFromName( atts, SPOT_NAME_ATTRIBUTE_NAME );

		/*
		 * Read all other attributes -> features.
		 */
		for ( final Attribute att : atts )
		{
			if ( att.getName().equals( SPOT_NAME_ATTRIBUTE_NAME ) || att.getName().equals( SPOT_ID_ATTRIBUTE_NAME ) )
				continue;

			spot.putFeature( att.getName(), Double.valueOf( att.getValue() ) );
		}
		return spot;
	}

	protected static final void removeAttributeFromName( final List< Attribute > attributes, final String attributeNameToRemove )
	{
		final List< Attribute > toRemove = new ArrayList<>();
		for ( final Attribute attribute : attributes )
			if ( attribute.getName().equals( attributeNameToRemove ) )
				toRemove.add( attribute );

		attributes.removeAll( toRemove );
	}

	private void readFeatureDeclarations( final Element modelElement, final Model model )
	{

		final FeatureModel fm = model.getFeatureModel();
		final Element featuresElement = modelElement.getChild( FEATURE_DECLARATIONS_ELEMENT_KEY );
		if ( null == featuresElement )
		{
			logger.error( "Could not find feature declarations in file.\n" );
			ok = false;
			return;
		}

		// Spots
		final Element spotFeaturesElement = featuresElement.getChild( SPOT_FEATURES_ELEMENT_KEY );
		if ( null == spotFeaturesElement )
		{
			logger.error( "Could not find spot feature declarations in file.\n" );
			ok = false;

		}
		else
		{

			final List< Element > children = spotFeaturesElement.getChildren( FEATURE_ELEMENT_KEY );
			final Collection< String > features = new ArrayList<>( children.size() );
			final Map< String, String > featureNames = new HashMap<>( children.size() );
			final Map< String, String > featureShortNames = new HashMap<>( children.size() );
			final Map< String, Dimension > featureDimensions = new HashMap<>( children.size() );
			final Map< String, Boolean > isIntFeature = new HashMap<>();
			for ( final Element child : children )
				readSingleFeatureDeclaration(
						child,
						features,
						featureNames,
						featureShortNames,
						featureDimensions,
						isIntFeature );

			fm.declareSpotFeatures( features, featureNames, featureShortNames, featureDimensions, isIntFeature );
		}

		// Edges
		final Element edgeFeaturesElement = featuresElement.getChild( EDGE_FEATURES_ELEMENT_KEY );
		if ( null == edgeFeaturesElement )
		{
			logger.error( "Could not find edge feature declarations in file.\n" );
			ok = false;

		}
		else
		{

			final List< Element > children = edgeFeaturesElement.getChildren( FEATURE_ELEMENT_KEY );
			final Collection< String > features = new ArrayList<>( children.size() );
			final Map< String, String > featureNames = new HashMap<>( children.size() );
			final Map< String, String > featureShortNames = new HashMap<>( children.size() );
			final Map< String, Dimension > featureDimensions = new HashMap<>( children.size() );
			final Map< String, Boolean > isIntFeature = new HashMap<>( children.size() );
			for ( final Element child : children )
				readSingleFeatureDeclaration(
						child,
						features,
						featureNames,
						featureShortNames,
						featureDimensions,
						isIntFeature );

			fm.declareEdgeFeatures( features, featureNames, featureShortNames, featureDimensions, isIntFeature );
		}

		// Tracks
		final Element trackFeaturesElement = featuresElement.getChild( TRACK_FEATURES_ELEMENT_KEY );
		if ( null == trackFeaturesElement )
		{
			logger.error( "Could not find track feature declarations in file.\n" );
			ok = false;

		}
		else
		{

			final List< Element > children = trackFeaturesElement.getChildren( FEATURE_ELEMENT_KEY );
			final Collection< String > features = new ArrayList<>( children.size() );
			final Map< String, String > featureNames = new HashMap<>( children.size() );
			final Map< String, String > featureShortNames = new HashMap<>( children.size() );
			final Map< String, Dimension > featureDimensions = new HashMap<>( children.size() );
			final Map< String, Boolean > isIntFeature = new HashMap<>();
			for ( final Element child : children )
				readSingleFeatureDeclaration(
						child,
						features,
						featureNames,
						featureShortNames,
						featureDimensions,
						isIntFeature );

			fm.declareTrackFeatures( features, featureNames, featureShortNames, featureDimensions, isIntFeature );
		}
	}

	private void readAnalyzers(
			final Element settingsElement,
			final Settings settings,
			final SpotAnalyzerProvider spotAnalyzerProvider,
			final EdgeAnalyzerProvider edgeAnalyzerProvider,
			final TrackAnalyzerProvider trackAnalyzerProvider,
			final Spot2DMorphologyAnalyzerProvider spot2DMorphologyAnalyzerProvider,
			final Spot3DMorphologyAnalyzerProvider spot3DMorphologyAnalyzerProvider )
	{

		final Element analyzersEl = settingsElement.getChild( ANALYZER_COLLECTION_ELEMENT_KEY );
		if ( null == analyzersEl )
		{
			logger.error( "Could not find the feature analyzer element.\n" );
			ok = false;
			return;
		}

		// Spot analyzers
		if ( null != spotAnalyzerProvider )
		{
			final Element spotAnalyzerEl = analyzersEl.getChild( SPOT_ANALYSERS_ELEMENT_KEY );
			if ( null == spotAnalyzerEl )
			{
				logger.error( "Could not find the spot analyzer element.\n" );
				ok = false;

			}
			else
			{

				if ( settings.imp == null )
				{
					logger.error( "The source image is not loaded; cannot instantiates spot analyzers.\n" );
					ok = false;

				}
				else
				{

					final List< Element > children = spotAnalyzerEl.getChildren( ANALYSER_ELEMENT_KEY );
					for ( final Element child : children )
					{

						final String key = child.getAttributeValue( ANALYSER_KEY_ATTRIBUTE );
						if ( null == key )
						{
							logger.error( "Could not find analyzer name for element " + child + ".\n" );
							ok = false;
							continue;
						}

						SpotAnalyzerFactoryBase< ? > spotAnalyzer = spotAnalyzerProvider.getFactory( key );
						if ( null == spotAnalyzer )
						{
							/*
							 * Special case: if we cannot find a matching
							 * analyzer for a declared factory, then we will try
							 * to see whether it is a morphology spot analyzer
							 * in 2D then in 3D, that are treated separately. If
							 * it is not, we give up.
							 */
							spotAnalyzer = spot2DMorphologyAnalyzerProvider.getFactory( key );
							if ( spotAnalyzer == null )
							{
								spotAnalyzer = spot3DMorphologyAnalyzerProvider.getFactory( key );
							}
						}

						if ( null == spotAnalyzer )
						{
							logger.error( "Unknown spot analyzer key: " + key + ".\n" );
							ok = false;
						}
						else
						{
							settings.addSpotAnalyzerFactory( spotAnalyzer );
						}
					}
				}
			}
		}

		// Edge analyzers
		if ( null != edgeAnalyzerProvider )
		{
			final Element edgeAnalyzerEl = analyzersEl.getChild( EDGE_ANALYSERS_ELEMENT_KEY );
			if ( null == edgeAnalyzerEl )
			{
				logger.error( "Could not find the edge analyzer element.\n" );
				ok = false;

			}
			else
			{

				final List< Element > children = edgeAnalyzerEl.getChildren( ANALYSER_ELEMENT_KEY );
				for ( final Element child : children )
				{

					final String key = child.getAttributeValue( ANALYSER_KEY_ATTRIBUTE );
					if ( null == key )
					{
						logger.error( "Could not find analyzer name for element " + child + ".\n" );
						ok = false;
						continue;
					}

					final EdgeAnalyzer edgeAnalyzer = edgeAnalyzerProvider.getFactory( key );
					if ( null == edgeAnalyzer )
					{
						logger.error( "Unknown edge analyzer key: " + key + ".\n" );
						ok = false;
					}
					else
					{
						settings.addEdgeAnalyzer( edgeAnalyzer );
					}
				}
			}
		}

		// Track analyzers
		if ( null != trackAnalyzerProvider )
		{
			final Element trackAnalyzerEl = analyzersEl.getChild( TRACK_ANALYSERS_ELEMENT_KEY );
			if ( null == trackAnalyzerEl )
			{
				logger.error( "Could not find the track analyzer element.\n" );
				ok = false;

			}
			else
			{

				final List< Element > children = trackAnalyzerEl.getChildren( ANALYSER_ELEMENT_KEY );
				for ( final Element child : children )
				{

					final String key = child.getAttributeValue( ANALYSER_KEY_ATTRIBUTE );
					if ( null == key )
					{
						logger.error( "Could not find analyzer name for element " + child + ".\n" );
						ok = false;
						continue;
					}

					final TrackAnalyzer trackAnalyzer = trackAnalyzerProvider.getFactory( key );
					if ( null == trackAnalyzer )
					{
						logger.error( "Unknown track analyzer key: " + key + ".\n" );
						ok = false;
					}
					else
					{
						settings.addTrackAnalyzer( trackAnalyzer );
					}
				}
			}
		}
	}

	private void readSingleFeatureDeclaration(
			final Element child,
			final Collection< String > features,
			final Map< String, String > featureNames,
			final Map< String, String > featureShortNames,
			final Map< String, Dimension > featureDimensions,
			final Map< String, Boolean > isIntFeature )
	{

		final String feature = child.getAttributeValue( FEATURE_ATTRIBUTE );
		if ( null == feature )
		{
			logger.error( "Could not find feature declaration for element " + child + ".\n" );
			ok = false;
			return;
		}
		final String featureName = child.getAttributeValue( FEATURE_NAME_ATTRIBUTE );
		if ( null == featureName )
		{
			logger.error( "Could not find name for feature " + feature + ".\n" );
			ok = false;
			return;
		}
		final String featureShortName = child.getAttributeValue( FEATURE_SHORT_NAME_ATTRIBUTE );
		if ( null == featureShortName )
		{
			logger.error( "Could not find short name for feature " + feature + ".\n" );
			ok = false;
			return;
		}
		final Dimension featureDimension = Dimension.valueOf( child.getAttributeValue( FEATURE_DIMENSION_ATTRIBUTE ) );
		if ( null == featureDimension )
		{
			logger.error( "Could not find dimension for feature " + feature + ".\n" );
			ok = false;
			return;
		}
		boolean isInt = false;
		try
		{
			isInt = child.getAttribute( FEATURE_ISINT_ATTRIBUTE ).getBooleanValue();
		}
		catch ( final Exception e )
		{
			logger.error( "Could not read the isInt attribute for feature " + feature + ".\n" );
			ok = false;
		}

		features.add( feature );
		featureNames.put( feature, featureName );
		featureShortNames.put( feature, featureShortName );
		featureDimensions.put( feature, featureDimension );
		isIntFeature.put( feature, Boolean.valueOf( isInt ) );
	}

	/**
	 * Un-marshals a JDom element to update a settings map.
	 *
	 * @param element
	 *            the JDom element to read from.
	 * @param settings
	 *            the map to update. Is cleared prior to updating, so that it
	 *            contains only the parameters specific to the target detector
	 *            factory.
	 * @return an error message if un-marshaling was unsuccessful. If
	 *         successful, returns <code>null</code>.
	 */
	private static final String unmarshal( final Element element, final Map< String, Object > settings, final TrackMateFactoryBase< ? > factory )
	{
		// We get the class of the attribute to unmarshal from the default map.
		final Map< String, Object > defaultSettings = factory.getDefaultSettings();

		// Deal with special factories for backward compatibility.
		if ( factory instanceof AdvancedKalmanTrackerFactory )
		{
			final AdvancedKalmanTrackerFactory advancedKalmanFactory = ( AdvancedKalmanTrackerFactory ) factory;
			return advancedKalmanFactory.unmarshal( element, defaultSettings );
		}
		else if ( factory instanceof SparseLAPTrackerFactory )
		{
			final SparseLAPTrackerFactory lapFactory = ( SparseLAPTrackerFactory ) factory;
			return lapFactory.unmarshal( element, defaultSettings );
		}

		// 'Normal' case.
		settings.clear();
		for ( final Object key : element.getAttributes() )
		{
			final String keyString = ( ( org.jdom2.Attribute ) key ).getName();
			if ( DetectorKeys.XML_ATTRIBUTE_DETECTOR_NAME.equals( keyString ) || TrackerKeys.XML_ATTRIBUTE_TRACKER_NAME.equals( keyString ) )
			{
				// This is the name of the detector or tracker, we skip it.
				continue;
			}

			if ( !defaultSettings.containsKey( keyString ) )
				return "When unmarshaling: Unknown parameter " + keyString + " in factory " + factory.getName() + ".\n";

			final Attribute att = element.getAttribute( keyString );
			if ( null == att )
				return "When unmarshaling: No value set for parameter " + keyString + " in factory " + factory.getName() + ".\n";

			// Expected class
			final Class< ? > klass = defaultSettings.get( keyString ).getClass();
			try
			{
				final Object value;
				if ( klass == String.class )
				{
					value = att.getValue();
				}
				else if ( klass == Integer.class )
				{
					value = att.getIntValue();
				}
				else if ( klass == Double.class )
				{
					value = att.getDoubleValue();
				}
				else if ( klass == Float.class )
				{
					value = att.getFloatValue();
				}
				else if ( klass == Long.class )
				{
					value = att.getLongValue();
				}
				else if ( klass == Boolean.class )
				{
					value = att.getBooleanValue();
				}
				else if ( klass.isEnum() )
				{
					@SuppressWarnings( "unchecked" )
					final Class< Enum< ? > > enumClass = ( Class< Enum< ? > > ) klass;
					final Enum< ? >[] enums = enumClass.getEnumConstants();
					Enum< ? > tmp = null;
					for ( final Enum< ? > e : enums )
					{
						if ( e.toString().equals( att.getValue() ) )
						{
							tmp = e;
							break;
						}
					}
					value = tmp;
				}
				else
				{
					return "When unmarshalling: Unsupported type " + klass.getSimpleName() + " for parameter " + keyString + " in factory " + factory.getName();
				}
				settings.put( keyString, value );
			}
			catch ( final DataConversionException e )
			{
				return "When unmarshalling: Cannot parse value '" + att.getValue() + "' for parameter " + keyString + " in factory " + factory.getName() + ".";
			}
		}
		return null;
	}
}
