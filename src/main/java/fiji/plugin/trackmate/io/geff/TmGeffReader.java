package fiji.plugin.trackmate.io.geff;

import static fiji.plugin.trackmate.Spot.FRAME;
import static fiji.plugin.trackmate.SpotCollection.VISIBILITY;
import static fiji.plugin.trackmate.features.edges.EdgeTargetAnalyzer.EDGE_COST;
import static fiji.plugin.trackmate.features.edges.EdgeTargetAnalyzer.SPOT_SOURCE_ID;
import static fiji.plugin.trackmate.features.edges.EdgeTargetAnalyzer.SPOT_TARGET_ID;
import static fiji.plugin.trackmate.features.edges.EdgeTimeLocationAnalyzer.Z_LOCATION;
import static fiji.plugin.trackmate.features.track.TrackDurationAnalyzer.TRACK_START;
import static fiji.plugin.trackmate.features.track.TrackIndexAnalyzer.TRACK_ID;
import static fiji.plugin.trackmate.features.track.TrackLocationAnalyzer.X_LOCATION;
import static fiji.plugin.trackmate.features.track.TrackLocationAnalyzer.Y_LOCATION;
import static fiji.plugin.trackmate.features.track.TrackMotilityAnalyzer.TRACK_MAX_DISTANCE_TRAVELED;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.MESH_F_PROP;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.MESH_VN_PROP;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.MESH_V_PROP;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.NAME_PROP;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.POLYGON_PROP;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.RADIUS_PROP_NAME;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.TRACKMATE_SPOT_ID_PROP;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.TRACK_GEFF_NAME;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.GUI_STATE_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.LOG_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.PLUGIN_VERSION_ATTRIBUTE_NAME;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import org.janelia.saalfeldlab.n5.N5Reader;
import org.jgrapht.alg.connectivity.ConnectivityInspector;
import org.jgrapht.graph.DefaultWeightedEdge;
import org.jgrapht.graph.SimpleWeightedGraph;
import org.litt.geff.GeffAxis;
import org.litt.geff.GeffException;
import org.litt.geff.GeffMetadata;
import org.litt.geff.RelatedObjects;
import org.litt.geff.bind.Construction.EdgeConstructor;
import org.litt.geff.bind.Construction.FromId;
import org.litt.geff.bind.Construction.FromProperty;
import org.litt.geff.bind.Construction.NodeConstructor;
import org.litt.geff.bind.ElementCreator;
import org.litt.geff.io.IoUtils;
import org.litt.geff.io.PropertyReader;
import org.litt.geff.props.ElementType;
import org.litt.geff.props.GeffProperties;
import org.litt.geff.props.GeffProperty;
import org.litt.geff.props.Maybe;
import org.litt.geff.props.Suppliers;

import fiji.plugin.trackmate.FeatureModel;
import fiji.plugin.trackmate.Logger.StringBuilderLogger;
import fiji.plugin.trackmate.Model;
import fiji.plugin.trackmate.Settings;
import fiji.plugin.trackmate.Spot;
import fiji.plugin.trackmate.SpotBase;
import fiji.plugin.trackmate.SpotCollection;
import fiji.plugin.trackmate.SpotMesh;
import fiji.plugin.trackmate.SpotRoi;
import fiji.plugin.trackmate.features.track.TrackLocationAnalyzer;
import fiji.plugin.trackmate.gui.displaysettings.DisplaySettings;
import fiji.plugin.trackmate.gui.displaysettings.DisplaySettingsIO;
import fiji.plugin.trackmate.gui.wizard.descriptors.ConfigureViewsDescriptor;
import fiji.plugin.trackmate.io.TrackMateFileReader;
import fiji.plugin.trackmate.io.json.FeatureModelIO;
import fiji.plugin.trackmate.io.json.SettingsIO;
import gnu.trove.map.TIntObjectMap;
import gnu.trove.map.TObjectIntMap;
import gnu.trove.map.hash.TIntObjectHashMap;
import gnu.trove.map.hash.TObjectIntHashMap;
import ij.IJ;
import ij.ImagePlus;
import net.imglib2.mesh.Meshes;
import net.imglib2.mesh.impl.nio.BufferMesh;
import net.imglib2.mesh.impl.nio.BufferMesh.Triangles;
import net.imglib2.mesh.impl.nio.BufferMesh.Vertices;
import net.imglib2.type.logic.BoolType;
import net.imglib2.type.numeric.RealType;
import net.imglib2.type.numeric.integer.UnsignedIntType;
import net.imglib2.type.numeric.real.DoubleType;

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
	private final StringBuilderLogger logger = new StringBuilderLogger();

	/**
	 * If <code>false</code>, an error occurred during reading.
	 *
	 * @see #getErrorMessage()
	 */
	private boolean ok = true;

	public TmGeffReader( final String geffPath )
	{
		this.geffPath = geffPath;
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
			logger.error( "Problem reading the GEFF file " + geffPath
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
			return null;

		final List< String > imagePaths = relatedObjects.getImagePaths();
		for ( final String imagePath : imagePaths )
		{
			final File imageFile = Paths.get( geffPath ).getParent().resolve( imagePath ).toFile();
			if ( !imageFile.exists() || !imageFile.canRead() )
				continue;

			final ImagePlus imp = IJ.openImage( imageFile.getAbsolutePath() );
			if ( null == imp )
				continue;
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
		final Model model = new Model();
		try
		{
			ensureMetadata();
			if ( metadata == null )
				return null;

			// Node properties, loaded once: the units and the spot builders
			// both need them.
			final GeffProperties props;
			try (final N5Reader n5 = IoUtils.openZarrReader( geffPath ))
			{
				props = PropertyReader.loadProperties( n5, ElementType.NODE );
			}

			// Units
			final boolean is2D = readUnits( model, props );

			// Spots
			final TIntObjectMap< Spot > spotIdMap = new TIntObjectHashMap<>();
			final TObjectIntMap< Spot > spotTrackIDMap = new TObjectIntHashMap<>();
			readSpots( model, props, is2D, spotIdMap, spotTrackIDMap );

			// Edges: build the graph and, when the spot lineage is known, the
			// track membership maps. The graph is not wired into the model yet:
			// TrackModel.from() also needs the track visibility and names, which
			// are read from the tracks sub-file afterwards.
			final SimpleWeightedGraph< Spot, DefaultWeightedEdge > graph = new SimpleWeightedGraph<>( DefaultWeightedEdge.class );
			final Map< Integer, Set< Spot > > connectedVertexSet = new HashMap<>();
			final Map< Integer, Set< DefaultWeightedEdge > > connectedEdgeSet = new HashMap<>();
			readEdges( model, is2D, spotIdMap, spotTrackIDMap, graph, connectedVertexSet, connectedEdgeSet );

			// Add all spots as vertices in the graph.
			for ( final Spot spot : model.getSpots().iterable( false ) )
				graph.addVertex( spot );

			// Tracks sub-file: track visibility, names and feature values. It is
			// absent when the model has no tracks.
			final Map< Integer, Boolean > visibility = new HashMap<>();
			final Map< Integer, String > savedTrackNames = new HashMap<>();
			final boolean hasTracks = readTracks( model, visibility, savedTrackNames );

			if ( hasTracks && !spotTrackIDMap.isEmpty() )
			{
				/*
				 * Single-spot tracks: their spots are not referenced by any
				 * edge, so they are not in the connected vertex sets yet. Add
				 * them from the spot lineage (a set, so already-present spots
				 * are not added twice).
				 */
				for ( final Spot spot : spotTrackIDMap.keySet() )
				{
					final int trackID = spotTrackIDMap.get( spot );
					connectedVertexSet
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
				 */
				visibility.clear();
				savedTrackNames.clear();
				synthesizeTracksFromGraph( model, graph, connectedVertexSet, connectedEdgeSet, visibility, savedTrackNames );
			}

			// Wire the graph into the model.
			model.getTrackModel().from( graph, connectedVertexSet, connectedEdgeSet, visibility, savedTrackNames );

			// Feature declarations, from the TrackMate extra metadata.
			readFeatureDeclarations( model );

			return model;
		}
		catch ( final GeffException | IOException | RuntimeException e )
		{
			ok = false;
			logger.error( "Problem reading the model:\n" + e + '\n' );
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
		return logger.toString();
	}

	@Override
	public String getSuggestedSaveFile()
	{
		return geffPath;
	}

	/**
	 * Fallback for foreign GEFF files that have edges but no tracks sub-file:
	 * reconstruct the tracks by grouping the edges of the graph into connected
	 * components (with JGraphT {@code ConnectivityInspector}, like elsewhere
	 * in TrackMate), and give each of them a fresh synthetic track id, a
	 * default {@code true} visibility and a default {@code Track_<n>} name.
	 * No per-track feature value is restored, except the track id itself.
	 * <p>
	 * Every spot is a vertex of the graph, but only components with edges are
	 * turned into tracks: isolated spots remain untracked, as they do in a
	 * TrackMate model after tracking (cf. {@link fiji.plugin.trackmate.TrackModel}).
	 *
	 * @param model
	 *            the model being built (to access its feature model).
	 * @param graph
	 *            the graph built from the edges of the file.
	 * @param connectedVertexSet
	 *            the map from track id to the spots of the track, populated
	 *            here.
	 * @param connectedEdgeSet
	 *            the map from track id to the edges of the track, populated
	 *            here.
	 * @param visibility
	 *            the map from track id to visibility, populated here.
	 * @param savedTrackNames
	 *            the map from track id to track name, populated here.
	 */
	private static void synthesizeTracksFromGraph(
			final Model model,
			final SimpleWeightedGraph< Spot, DefaultWeightedEdge > graph,
			final Map< Integer, Set< Spot > > connectedVertexSet,
			final Map< Integer, Set< DefaultWeightedEdge > > connectedEdgeSet,
			final Map< Integer, Boolean > visibility,
			final Map< Integer, String > savedTrackNames )
	{
		if ( graph.vertexSet().isEmpty() )
			return;

		final FeatureModel fm = model.getFeatureModel();
		final List< Set< Spot > > components = new ConnectivityInspector<>( graph ).connectedSets();
		final Map< Spot, Integer > componentOf = new HashMap<>();
		int trackID = 0;
		for ( final Set< Spot > component : components )
		{
			if ( component.size() < 2 )
				continue; // Not a track.

			visibility.put( Integer.valueOf( trackID ), Boolean.TRUE );
			savedTrackNames.put( Integer.valueOf( trackID ), "Track_" + trackID );
			connectedVertexSet.put( Integer.valueOf( trackID ), component );
			for ( final Spot spot : component )
				componentOf.put( spot, Integer.valueOf( trackID ) );
			fm.putTrackFeature( Integer.valueOf( trackID ), TRACK_ID, Double.valueOf( trackID ) );
			trackID++;
		}

		// Dispatch the edges to the component of their source (both endpoints
		// belong to the same component by definition).
		for ( final DefaultWeightedEdge edge : graph.edgeSet() )
		{
			final Spot source = graph.getEdgeSource( edge );
			connectedEdgeSet
					.computeIfAbsent( componentOf.get( source ), k -> new HashSet<>() )
					.add( edge );
		}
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

	/**
	 * The value of the property at the current element index, as a TrackMate
	 * feature, or null when the property does not map to one: var-length
	 * properties, missing values, and non-numeric types. Booleans map to
	 * 0 and 1.
	 */
	private static Double asFeatureValue( final GeffProperty< ? > prop )
	{
		if ( prop.isVarlength() )
			return null; // We do not know how to interpret it as a feature.
		if ( prop.isMissing() )
			return null; // Leave the feature unset, as in the XML format.
		if ( prop.type() instanceof BoolType )
			return Suppliers.asMaybeBooleanSupplier( prop ).get().get() ? Double.valueOf( 1. ) : Double.valueOf( 0. );
		if ( !( prop.type() instanceof RealType ) )
			return null; // Strings and other non-numeric types are not features.
		return Double.valueOf( Suppliers.asDoubleSupplier( prop.convert( DoubleType::new ) ).getAsDouble() );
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

	/**
	 * Node properties consumed by the spot builders, or handled specially in
	 * the post-processing pass. All other node properties are put back as
	 * spot features as-is.
	 */
	private static final Set< String > CONSUMED_PROPS = Set.of(
			"t", "x", "y", "z",
			RADIUS_PROP_NAME,
			TRACKMATE_SPOT_ID_PROP,
			NAME_PROP,
			POLYGON_PROP,
			MESH_V_PROP, MESH_VN_PROP, MESH_F_PROP );

	private void readSpots(
			final Model model,
			final GeffProperties props,
			final boolean is2D,
			final TIntObjectMap< Spot > spotIdMap,
			final TObjectIntMap< Spot > spotTrackIDMap ) throws GeffException
	{
		final SpotCollection spots = model.getSpots();

		/*
		 * Map the properties of the file to the TrackMate-canonical names
		 * the builders expect. We try the display hints first, then
		 * heuristics on the axis names, then accept the GEFF-conventional
		 * literal names. TrackMate-specific properties that are missing
		 * are synthesized with sensible defaults. See
		 * {@link #mapCoreSpotProps(GeffProperties, boolean)}.
		 */
		ForeignGeffFileMapper.mapCoreSpotProps( props, metadata, is2D );

		final boolean hasPolygons = props.properties().containsKey( POLYGON_PROP );

		// Select the builder adapted to the content of the file. In 3D the
		// shape properties are always present (synthesized as absent when
		// missing by the mapper), so one builder dispatches per spot.
		final AbstractSpotBuilder builder;
		if ( is2D )
		{
			if ( hasPolygons )
				builder = new SpotRoiBuilder2D( spots );
			else
				builder = new SpotBaseBuilder2D( spots );
		}
		else
		{
			builder = new SpotShapeBuilder3D( spots );
		}

		// Build the spots.
		try
		{
			final ElementCreator creator = ElementCreator.of( builder, props );
			for ( int i = 0; i < props.numElements(); i++ )
				creator.createElement( i );
		}
		catch ( final IllegalAccessException | NoSuchMethodException | GeffException e )
		{
			throw ( e instanceof GeffException )
					? ( GeffException ) e
					: new GeffException( e );
		}

		/*
		 * Post-processing pass: rebuild the maps we need for the graph
		 * (GEFF id -> spot; spot -> TrackMate track id), and put back all
		 * the features that are not bound in the builders.
		 */
		final List< Spot > spotList = builder.spots();
		// The GEFF id is normally stored as u8, but some writers use other
		// integer dtypes. Convert it to a common type before reading it,
		// so that the supplier below works for all of them.
		final IntSupplier idSupplier = Suppliers.asIntSupplier( props.id().convert( UnsignedIntType::new ) );
		final String trackIdProp = metadata.getTrackNodeProps() == null
				? null
				: metadata.getTrackNodeProps().get( "lineage" );
		final Supplier< OptionalInt > trackIdSupplier = ( trackIdProp == null )
				? null
				: Suppliers.asOptionalIntSupplier( props.properties().get( trackIdProp ) );

		for ( int i = 0; i < props.numElements(); i++ )
		{
			props.elementIndex().set( i );
			final Spot spot = spotList.get( i );

			// GEFF id -> spot.
			spotIdMap.put( idSupplier.getAsInt(), spot );

			// spot -> TrackMate track id.
			if ( trackIdSupplier != null )
			{
				final OptionalInt trackID = trackIdSupplier.get();
				if ( trackID.isPresent() )
					spotTrackIDMap.put( spot, trackID.getAsInt() );
			}

			// All the other properties become features.
			for ( final Map.Entry< String, GeffProperty< ? > > entry : props.properties().entrySet() )
			{
				final String key = entry.getKey();
				if ( CONSUMED_PROPS.contains( key ) )
					continue;
				if ( trackIdProp != null && trackIdProp.equals( key ) )
					continue;
				final GeffProperty< ? > prop = entry.getValue();
				final Double value = asFeatureValue( prop );
				if ( value != null )
					spot.putFeature( key, value );
			}
		}
	}

	/**
	 * Reads the edges of the GEFF file and builds the graph. The graph is not
	 * wired into the model yet: {@link fiji.plugin.trackmate.TrackModel#from}
	 * needs the track visibility and names, which are read from the tracks
	 * sub-file in the next step.
	 * <p>
	 * Edge features are put back as-is, except the structural ones: the source
	 * and target spot IDs are restored from the spots themselves, and the
	 * {@code Z_LOCATION} feature is given a dummy value of 0 in 2D (it was not
	 * serialized). The edge weight is taken from the {@code EDGE_COST} feature
	 * if present.
	 *
	 * @param model
	 *            the model being built (to access its feature model).
	 * @param is2D
	 *            whether the model is 2D.
	 * @param spotIdMap
	 *            the map from GEFF node id to spot, as built by
	 *            {@link #readSpots}.
	 * @param spotTrackIDMap
	 *            the map from spot to TrackMate track id, as built by
	 *            {@link #readSpots}.
	 * @param graph
	 *            the graph to populate.
	 * @param connectedVertexSet
	 *            the map from track id to the spots of the track, populated
	 *            here from the spot lineage.
	 * @param connectedEdgeSet
	 *            the map from track id to the edges of the track, populated
	 *            here.
	 * @throws IOException
	 *             if an I/O error occurs.
	 * @throws GeffException
	 *             if the file is not a valid GEFF file.
	 */
	private void readEdges(
			final Model model,
			final boolean is2D,
			final TIntObjectMap< Spot > spotIdMap,
			final TObjectIntMap< Spot > spotTrackIDMap,
			final SimpleWeightedGraph< Spot, DefaultWeightedEdge > graph,
			final Map< Integer, Set< Spot > > connectedVertexSet,
			final Map< Integer, Set< DefaultWeightedEdge > > connectedEdgeSet ) throws IOException, GeffException
	{
		try (final N5Reader n5 = IoUtils.openZarrReader( geffPath ))
		{
			// The file might not have any edge at all.
			if ( !n5.datasetExists( "edges/ids" ) )
				return;

			final GeffProperties edgeProps = PropertyReader.loadProperties( n5, ElementType.EDGE );

			// Build the edges with the annotation framework.
			final EdgeBuilder builder = new EdgeBuilder( spotIdMap, graph );
			try
			{
				final ElementCreator creator = ElementCreator.of( builder, edgeProps );
				for ( int i = 0; i < edgeProps.numElements(); i++ )
					creator.createElement( i );
			}
			catch ( final IllegalAccessException | NoSuchMethodException | GeffException e )
			{
				throw ( e instanceof GeffException )
						? ( GeffException ) e
						: new GeffException( e );
			}

			/*
			 * Post-processing pass: put back the edge features, the edge
			 * weight, and the track membership from the spot lineage.
			 */
			final FeatureModel fm = model.getFeatureModel();
			final List< DefaultWeightedEdge > edgeList = builder.edgeList();
			for ( int i = 0; i < edgeProps.numElements(); i++ )
			{
				edgeProps.elementIndex().set( i );
				final DefaultWeightedEdge edge = edgeList.get( i );
				if ( edge == null )
					continue; // A duplicate or self-loop edge, rejected by the graph.
				final Spot source = graph.getEdgeSource( edge );
				final Spot target = graph.getEdgeTarget( edge );

				// Structural features, from the spots themselves.
				fm.putEdgeFeature( edge, SPOT_SOURCE_ID, Double.valueOf( source.ID() ) );
				fm.putEdgeFeature( edge, SPOT_TARGET_ID, Double.valueOf( target.ID() ) );

				// We did not serialize the Z location for the 2D case, but we
				// need to put something back, because the feature model
				// expects it to be there. This default value will be
				// overwritten if the edge has a Z feature value.
				if ( is2D )
					fm.putEdgeFeature( edge, Z_LOCATION, Double.valueOf( 0. ) );

				// All the other properties become features.
				for ( final Map.Entry< String, GeffProperty< ? > > entry : edgeProps.properties().entrySet() )
				{
					final String key = entry.getKey();
					if ( key.equals( SPOT_SOURCE_ID ) || key.equals( SPOT_TARGET_ID ) )
						continue;
					final GeffProperty< ? > prop = entry.getValue();
					final Double value = asFeatureValue( prop );
					if ( value != null )
						fm.putEdgeFeature( edge, key, value );
				}

				// Edge weight.
				final Double weight = fm.getEdgeFeature( edge, EDGE_COST );
				graph.setEdgeWeight( edge, ( weight == null ) ? 1.0 : weight.doubleValue() );

				// Track membership, from the spot lineage. Only for the spots
				// that have one: for foreign files without a lineage property,
				// the tracks are reconstructed from the graph connectivity
				// instead (see getModel).
				if ( spotTrackIDMap.containsKey( source ) )
				{
					final int trackID = spotTrackIDMap.get( source );
					connectedVertexSet.computeIfAbsent( trackID, k -> new HashSet<>() ).add( source );
					connectedVertexSet.get( trackID ).add( target );
					connectedEdgeSet.computeIfAbsent( trackID, k -> new HashSet<>() ).add( edge );
				}
			}
		}
	}

	/**
	 * Reads the tracks sub-GEFF file, if there is one, and fills the track
	 * visibility and name maps, as well as the per-track feature values. The
	 * sub-file is absent when the model has no tracks, in which case this
	 * method returns immediately with empty maps.
	 * <p>
	 * The GEFF node ids of the sub-file are the TrackMate track ids. The
	 * {@code VISIBILITY} and {@code name} properties are restored to the maps,
	 * and the core {@code t}, {@code x}, {@code y}, {@code z} properties are
	 * mapped back to the {@code TRACK_START}, {@code X_LOCATION},
	 * {@code Y_LOCATION} and {@code Z_LOCATION} features. The {@code radius}
	 * property is restored as twice the {@code TRACK_MAX_DISTANCE_TRAVELED}
	 * feature, since it was repurposed as the sphere radius of the track node
	 * on writing.
	 * <p>
	 * The tracks sub-GEFF file is a TrackMate extension and is not required to
	 * read a GEFF file: when it is missing, {@link #getModel} reconstructs the
	 * tracks from the graph connectivity instead, via
	 * {@link #synthesizeTracksFromGraph}, so that foreign files with edges are
	 * read into a coherent track model.
	 *
	 * @param model
	 *            the model being built (to access its feature model).
	 * @param visibility
	 *            the map from track id to visibility, populated here. It must
	 *            contain an entry for every track id, as
	 *            {@link fiji.plugin.trackmate.TrackModel#from} expects it.
	 * @param savedTrackNames
	 *            the map from track id to track name, populated here.
	 * @return whether the tracks sub-file exists and was read.
	 * @throws IOException
	 *             if an I/O error occurs.
	 * @throws GeffException
	 *             if the file is not a valid GEFF file.
	 */
	private boolean readTracks(
			final Model model,
			final Map< Integer, Boolean > visibility,
			final Map< Integer, String > savedTrackNames ) throws IOException, GeffException
	{
		final Path trackGeffPath = Paths.get( geffPath, TRACK_GEFF_NAME );
		if ( !Files.exists( trackGeffPath ) )
			return false;

		final FeatureModel fm = model.getFeatureModel();
		try (final N5Reader n5 = IoUtils.openZarrReader( trackGeffPath.toString() ))
		{
			final GeffProperties props = PropertyReader.loadProperties( n5, ElementType.NODE );

			/*
			 * The tracks sub-file is normally written by TrackMate, but be
			 * tolerant with foreign or incomplete ones: the visibility
			 * defaults to true, and the names to the TrackMate default
			 * naming.
			 */
			if ( !props.properties().containsKey( VISIBILITY ) )
				props.put( ForeignGeffFileMapper.missingIntProperty( VISIBILITY, props.numElements() ) );
			if ( !props.properties().containsKey( NAME_PROP ) )
				props.put( ForeignGeffFileMapper.missingStringProperty( NAME_PROP, props.numElements() ) );

			// Build the track nodes with the annotation framework.
			final TrackBuilder builder = new TrackBuilder( visibility, savedTrackNames );
			try
			{
				final ElementCreator creator = ElementCreator.of( builder, props );
				for ( int i = 0; i < props.numElements(); i++ )
					creator.createElement( i );
			}
			catch ( final IllegalAccessException | NoSuchMethodException | GeffException e )
			{
				throw ( e instanceof GeffException )
						? ( GeffException ) e
						: new GeffException( e );
			}

			/*
			 * Post-processing pass: put back the per-track feature values. The
			 * core properties have GEFF-conventional names, and must be mapped
			 * back to the TrackMate feature keys.
			 */
			// The GEFF id is normally stored as u8, but some writers (e.g. old
			// TrackMate versions) use other integer dtypes. Convert it to a
			// common type before reading it, so that the supplier below works
			// for all of them.
			final IntSupplier idSupplier = Suppliers.asIntSupplier( props.id().convert( UnsignedIntType::new ) );
			for ( int i = 0; i < props.numElements(); i++ )
			{
				props.elementIndex().set( i );
				final int trackID = idSupplier.getAsInt();

				// TRACK_ID as a track feature.
				fm.putTrackFeature( trackID, TRACK_ID, Double.valueOf( trackID ) );

				// Put Z = 0 in 2D.
				if ( !props.properties().containsKey( "z" ) )
					fm.putTrackFeature( trackID, TrackLocationAnalyzer.Z_LOCATION, Double.valueOf( 0. ) );

				for ( final Map.Entry< String, GeffProperty< ? > > entry : props.properties().entrySet() )
				{
					final String key = entry.getKey();
					if ( key.equals( VISIBILITY ) || key.equals( NAME_PROP ) )
						continue;

					final GeffProperty< ? > prop = entry.getValue();
					if ( key.equals( RADIUS_PROP_NAME ) )
					{
						// The excursion radius was serialized as the sphere
						// radius of the track node. Restore the TrackMate
						// feature as twice it.
						final Double r = asFeatureValue( prop );
						if ( r != null )
							fm.putTrackFeature( trackID, TRACK_MAX_DISTANCE_TRAVELED, Double.valueOf( 2. * r.doubleValue() ) );
						continue;
					}

					// Map the GEFF-conventional core property names back to
					// the TrackMate feature keys.
					final String featureKey;
					if ( key.equals( "t" ) )
						featureKey = TRACK_START;
					else if ( key.equals( "x" ) )
						featureKey = X_LOCATION;
					else if ( key.equals( "y" ) )
						featureKey = Y_LOCATION;
					else if ( key.equals( "z" ) )
						featureKey = TrackLocationAnalyzer.Z_LOCATION;
					else
						featureKey = key;

					final Double value = asFeatureValue( prop );
					if ( value != null )
						fm.putTrackFeature( trackID, featureKey, value );
				}
			}
		}
		return true;
	}

	/*
	 * TRACK BUILDER.
	 *
	 * Same annotation framework as for the spots. We only bind the properties
	 * needed to fill the visibility and name maps; the feature values are
	 * restored in the post-processing pass of {@link #readTracks}.
	 */
	public static class TrackBuilder
	{

		private final Map< Integer, Boolean > visibility;

		private final Map< Integer, String > savedTrackNames;

		TrackBuilder( final Map< Integer, Boolean > visibility, final Map< Integer, String > savedTrackNames )
		{
			this.visibility = visibility;
			this.savedTrackNames = savedTrackNames;
		}

		@NodeConstructor
		public void addNode(
				@FromId final long id,
				@FromProperty( VISIBILITY ) final OptionalInt visibilityFlag,
				@FromProperty( NAME_PROP ) final Optional< String > name )
		{
			final int trackID = ( int ) id;
			// Tracks of foreign files without a visibility property are
			// visible by default.
			final boolean visible = !visibilityFlag.isPresent() || visibilityFlag.getAsInt() > 0;
			visibility.put( Integer.valueOf( trackID ), Boolean.valueOf( visible ) );
			if ( name.isPresent() )
				savedTrackNames.put( Integer.valueOf( trackID ), name.get() );
		}
	}

	/*
	 * SPOT BUILDERS.
	 *
	 * Each builder is bound to the properties of the file by the annotation
	 * framework: one method annotated with {@link NodeConstructor}, one
	 * parameter per property. They only take care of instantiating the right
	 * spot class and adding it to the collection; everything else (GEFF id
	 * mapping, other features) is done in the post-processing pass of
	 * {@link #readSpots}.
	 */
	public abstract static class AbstractSpotBuilder
	{
		protected final SpotCollection spots;

		/** The spots created by this builder, in creation order. */
		final List< Spot > spotList = new ArrayList<>();

		AbstractSpotBuilder( final SpotCollection spots )
		{
			this.spots = spots;
		}

		List< Spot > spots()
		{
			return spotList;
		}

		/**
		 * Returns the TrackMate spot ID to use: the one from the file when it
		 * is present, or a fresh one from the {@link SpotBase#IDcounter}
		 * otherwise (for foreign GEFF files without a spot-ID property).
		 */
		protected static int spotId( final OptionalInt trackmateId )
		{
			return trackmateId.isPresent()
					? trackmateId.getAsInt()
					: SpotBase.IDcounter.incrementAndGet();
		}

		protected void setUp(
				final Spot spot,
				final double x,
				final double y,
				final double z,
				final int t,
				final Maybe.MaybeDouble r,
				final Optional< String > name )
		{
			spot.setPosition( x, 0 );
			spot.setPosition( y, 1 );
			spot.setPosition( z, 2 );
			spot.putFeature( Spot.POSITION_X, Double.valueOf( x ) );
			spot.putFeature( Spot.POSITION_Y, Double.valueOf( y ) );
			spot.putFeature( Spot.POSITION_Z, Double.valueOf( z ) );
			spot.putFeature( FRAME, Double.valueOf( t ) );
			if ( r.isPresent() )
				spot.putFeature( Spot.RADIUS, Double.valueOf( r.get() ) );
			if ( name.isPresent() )
				spot.setName( name.get() );
			spots.add( spot, t );
			spotList.add( spot );
		}
	}

	public static class SpotBaseBuilder2D extends AbstractSpotBuilder
	{
		SpotBaseBuilder2D( final SpotCollection spots )
		{
			super( spots );
		}

		@NodeConstructor
		public void addNode(
				@FromId final long id,
				@FromProperty( "x" ) final double x,
				@FromProperty( "y" ) final double y,
				@FromProperty( "t" ) final int t,
				@FromProperty( RADIUS_PROP_NAME ) final Maybe.MaybeDouble r,
				@FromProperty( TRACKMATE_SPOT_ID_PROP ) final OptionalInt trackmateId,
				@FromProperty( NAME_PROP ) final Optional< String > name )
		{
			final SpotBase spot = new SpotBase( spotId( trackmateId ) );
			setUp( spot, x, y, 0., t, r, name );
		}
	}

	public static class SpotRoiBuilder2D extends AbstractSpotBuilder
	{
		SpotRoiBuilder2D( final SpotCollection spots )
		{
			super( spots );
		}

		@NodeConstructor
		public void addNode(
				@FromId final long id,
				@FromProperty( "x" ) final double x,
				@FromProperty( "y" ) final double y,
				@FromProperty( "t" ) final int t,
				@FromProperty( RADIUS_PROP_NAME ) final Maybe.MaybeDouble r,
				@FromProperty( TRACKMATE_SPOT_ID_PROP ) final OptionalInt trackmateId,
				@FromProperty( POLYGON_PROP ) final Optional< double[] > polygon,
				@FromProperty( NAME_PROP ) final Optional< String > name )
		{
			final Spot spot;
			if ( polygon.isPresent() )
			{
				// Polygon coordinates are relative to the spot center, as
				// mandated by the GEFF spec — just like SpotRoi.
				spot = buildRoi( spotId( trackmateId ), polygon.get() );
			}
			else
			{
				spot = new SpotBase( spotId( trackmateId ) );
			}
			setUp( spot, x, y, 0., t, r, name );
		}
	}

	/**
	 * The 3D spot builder: dispatches per spot between a mesh, a planar ROI
	 * and a plain spot, based on which shape properties are present for the
	 * spot. Both shape properties are always bound: the mapper synthesizes
	 * them as absent when the file does not have them.
	 */
	public static class SpotShapeBuilder3D extends AbstractSpotBuilder
	{
		SpotShapeBuilder3D( final SpotCollection spots )
		{
			super( spots );
		}

		@NodeConstructor
		public void addNode(
				@FromId final long id,
				@FromProperty( "x" ) final double x,
				@FromProperty( "y" ) final double y,
				@FromProperty( "z" ) final double z,
				@FromProperty( "t" ) final int t,
				@FromProperty( RADIUS_PROP_NAME ) final Maybe.MaybeDouble r,
				@FromProperty( TRACKMATE_SPOT_ID_PROP ) final OptionalInt trackmateId,
				@FromProperty( POLYGON_PROP ) final Optional< double[] > polygon,
				@FromProperty( MESH_V_PROP ) final Optional< float[] > meshVertices,
				@FromProperty( MESH_F_PROP ) final Optional< long[] > meshTriangles,
				@FromProperty( NAME_PROP ) final Optional< String > name )
		{
			final Spot spot;
			if ( meshVertices.isPresent() && meshTriangles.isPresent() )
			{
				spot = new SpotMesh( spotId( trackmateId ), buildMesh2( meshVertices.get(), meshTriangles.get() ) );
			}
			else if ( polygon.isPresent() )
			{
				spot = buildRoi( spotId( trackmateId ), polygon.get() );
			}
			else
			{
				spot = new SpotBase( spotId( trackmateId ) );
			}
			setUp( spot, x, y, z, t, r, name );
		}
	}

	/**
	 * Builds a {@link SpotRoi} from the interleaved XY polygon vertices of the
	 * GEFF file, relative to the spot center.
	 */
	private static SpotRoi buildRoi( final int id, final double[] p )
	{
		final int nPoints = p.length / 2;
		final double[] xp = new double[ nPoints ];
		final double[] yp = new double[ nPoints ];
		for ( int i = 0; i < nPoints; i++ )
		{
			xp[ i ] = p[ 2 * i ];
			yp[ i ] = p[ 2 * i + 1 ];
		}
		return new SpotRoi( id, xp, yp );
	}

	/**
	 * Builds a {@link BufferMesh} from the interleaved vertex coordinates and
	 * flattened triangle indices, as stored in the GEFF file.
	 */
	private static BufferMesh buildMesh2( final float[] v, final long[] f )
	{
		final int nVertices = v.length / 3;
		final int nTriangles = f.length / 3;
		final BufferMesh tmp = new BufferMesh( nVertices, nTriangles );

		final Vertices vertices = tmp.vertices();
		for ( int i = 0; i < nVertices; i++ )
			vertices.addf( v[ 3 * i ], v[ 3 * i + 1 ], v[ 3 * i + 2 ] );

		final Triangles triangles = tmp.triangles();
		for ( int i = 0; i < nTriangles; i++ )
			triangles.add( ( int ) f[ 3 * i ], ( int ) f[ 3 * i + 1 ], ( int ) f[ 3 * i + 2 ], 0f, 0f, 0f );

		final BufferMesh mesh = new BufferMesh( tmp.vertices().size(), tmp.triangles().size() );
		Meshes.calculateNormals( tmp, mesh );
		return mesh;
	}

	/*
	 * EDGE BUILDER.
	 *
	 * Same annotation framework as for the spots, but with the
	 * {@link EdgeConstructor} annotation, picked automatically by
	 * {@link ElementCreator} because the properties have the EDGE element
	 * type. The edge id is the fixed-length pair of GEFF node ids (source
	 * first), bound as a {@code long[]} array.
	 */

	public static class EdgeBuilder
	{

		private final TIntObjectMap< Spot > spotIdMap;

		private final SimpleWeightedGraph< Spot, DefaultWeightedEdge > graph;

		/** The edges created by this builder, in creation order. */
		final List< DefaultWeightedEdge > edgeList = new ArrayList<>();

		EdgeBuilder( final TIntObjectMap< Spot > spotIdMap, final SimpleWeightedGraph< Spot, DefaultWeightedEdge > graph )
		{
			this.spotIdMap = spotIdMap;
			this.graph = graph;
		}

		List< DefaultWeightedEdge > edgeList()
		{
			return edgeList;
		}

		@EdgeConstructor
		public void addEdge( @FromId final long[] ids )
		{
			final Spot source = spotIdMap.get( ( int ) ids[ 0 ] );
			final Spot target = spotIdMap.get( ( int ) ids[ 1 ] );
			if ( source == null || target == null )
				throw new IllegalStateException( "Edge refers to unknown GEFF node ids: [" + ids[ 0 ] + ", " + ids[ 1 ] + "]." );
			graph.addVertex( source );
			graph.addVertex( target );
			/*
			 * The graph rejects parallel edges and self-loops; the null entry
			 * is skipped in the post-processing pass. We will need to add
			 * something to the list to keep it aligned with the read elements.
			 */
			edgeList.add( source.equals( target ) ? null : graph.addEdge( source, target ) );
		}
	}
}
