package fiji.plugin.trackmate.io.geff;

import static fiji.plugin.trackmate.Spot.FRAME;
import static fiji.plugin.trackmate.Spot.POSITION_X;
import static fiji.plugin.trackmate.Spot.POSITION_Y;
import static fiji.plugin.trackmate.Spot.POSITION_Z;
import static fiji.plugin.trackmate.Spot.RADIUS;
import static fiji.plugin.trackmate.SpotCollection.VISIBILITY;
import static fiji.plugin.trackmate.features.edges.EdgeTargetAnalyzer.SPOT_SOURCE_ID;
import static fiji.plugin.trackmate.features.edges.EdgeTargetAnalyzer.SPOT_TARGET_ID;
import static fiji.plugin.trackmate.features.edges.EdgeTimeLocationAnalyzer.Z_LOCATION;
import static fiji.plugin.trackmate.features.track.TrackDurationAnalyzer.TRACK_START;
import static fiji.plugin.trackmate.features.track.TrackIndexAnalyzer.TRACK_ID;
import static fiji.plugin.trackmate.features.track.TrackMotilityAnalyzer.TRACK_MAX_DISTANCE_TRAVELED;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.GUI_STATE_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.LOG_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.PLUGIN_VERSION_ATTRIBUTE_NAME;

import java.io.IOException;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToLongFunction;

import org.janelia.saalfeldlab.n5.Compression;
import org.janelia.saalfeldlab.n5.N5Writer;
import org.janelia.scicomp.n5.zstandard.ZstandardCompression;
import org.jgrapht.graph.DefaultWeightedEdge;
import org.litt.geff.GeffMetadata;
import org.litt.geff.RelatedObjects;
import org.litt.geff.io.GeffPropertyWriter;
import org.litt.geff.io.IoUtils;
import org.litt.geff.props.ElementType;
import org.litt.geff.props.FunctionTypes.ToLongArrayFunction;
import org.litt.geff.props.FunctionTypes.ToMaybeStringFunction;
import org.litt.geff.props.FunctionTypes.ToNullableDoubleFunction;
import org.litt.geff.props.FunctionTypes.ToNullableIntFunction;
import org.litt.geff.props.Maybe;

import com.google.gson.JsonElement;

import fiji.plugin.trackmate.FeatureModel;
import fiji.plugin.trackmate.Model;
import fiji.plugin.trackmate.Settings;
import fiji.plugin.trackmate.Spot;
import fiji.plugin.trackmate.SpotCollection;
import fiji.plugin.trackmate.SpotMesh;
import fiji.plugin.trackmate.SpotRoi;
import fiji.plugin.trackmate.TrackMate;
import fiji.plugin.trackmate.TrackModel;
import fiji.plugin.trackmate.detection.DetectionUtils;
import fiji.plugin.trackmate.features.track.TrackIndexAnalyzer;
import fiji.plugin.trackmate.features.track.TrackLocationAnalyzer;
import fiji.plugin.trackmate.gui.displaysettings.DisplaySettings;
import fiji.plugin.trackmate.gui.displaysettings.DisplaySettingsIO;
import fiji.plugin.trackmate.io.IOUtils;
import fiji.plugin.trackmate.io.json.FeatureModelIO;
import fiji.plugin.trackmate.io.json.SettingsIO;
import fiji.plugin.trackmate.util.TMUtils;
import gnu.trove.map.TObjectIntMap;
import gnu.trove.map.hash.TObjectIntHashMap;

/**
 * Let's try to write a GEFF writer with Tobias' new writer and reader APIs.
 */
public class TmGeffWriter
{

	// Because we specify meshes. To check later.
	static final String GEFF_VERSION = "1.3.1";

	static final String TRACKMATE_SPOT_ID_PROP = "trackmate_spot_id";

	/** The GEFF conventional name for the radius property. */
	static final String RADIUS_PROP_NAME = "radius";

	static final String NAME_PROP = "name";

	static final String POLYGON_PROP = "polygon";

	static final String MESH_V_PROP = "mesh_vertices";

	static final String MESH_VN_PROP = "mesh_vertex_normals";

	static final String MESH_F_PROP = "mesh_triangles";

	/** Name of the sub-GEFF file that holds the track nodes (geffception). */
	static final String TRACK_GEFF_NAME = "tracks.geff";

	/**
	 * Features not in the general props, because they are the core node
	 * properties (written as {@code t}, {@code x}, {@code y}, {@code z} and the
	 * {@code sphere} shape), or because they are written as a dedicated node
	 * property mapped to the GEFF {@code lineage} track node prop
	 * ({@link TrackIndexAnalyzer#TRACK_ID}).
	 */
	static final Set< String > SKIP_PROPS = Set.of( FRAME, POSITION_X, POSITION_Y, POSITION_Z, RADIUS, TRACK_ID );

	private final String geffPath;

	private final GeffMetadata metadata;

	private final Map< String, Object > trackmateInfo;

	/** The spot writer configured by {@link #appendModel(Model)}. */
	private GeffPropertyWriter< Spot > spotWriter;

	/**
	 * The edge writer configured by {@link #appendModel(Model)}, or
	 * {@code null} if the model has no edges.
	 */
	private GeffPropertyWriter< DefaultWeightedEdge > edgeWriter;

	/**
	 * The writer of the tracks sub-GEFF file configured by {@link
	 * #appendModel(Model)}, or {@code null} if the model has no tracks.
	 */
	private GeffPropertyWriter< Integer > trackWriter;

	/** The metadata of the tracks sub-GEFF file, or {@code null}. */
	private GeffMetadata trackMetadata;

	/** The chunk size to use when writing the GEFF file. */
	private int chunkSize = 8 * 1024; // 8 kiB;

	/**
	 * The compression to use for writing the Zarr. Zstandard is used because
	 * its Zarr v3 codec configuration is spec-compliant and readable by other
	 * implementations (zarr-python), whereas the blosc configuration written
	 * by n5-zarr contains an n5-specific parameter ("nthreads") that
	 * zarr-python rejects.
	 */
	private Compression compression = new ZstandardCompression();

	/**
	 * Creates a new writer that will write a GEFF file to the specified path (a
	 * Zarr container).
	 *
	 * @param zarrPath
	 *            the path to the GEFF file (a Zarr container).
	 */
	public TmGeffWriter( final String zarrPath )
	{
		this.geffPath = zarrPath;
		this.metadata = new GeffMetadata( GEFF_VERSION, true );
		this.trackmateInfo = new HashMap<>();
		metadata.setExtra( Map.of( "trackmate", trackmateInfo ) );
		trackmateInfo.put( PLUGIN_VERSION_ATTRIBUTE_NAME, TrackMate.PLUGIN_NAME_VERSION );
	}

	/**
	 * The actual writing to disk is done by {@link #write()}.
	 *
	 * @param model
	 *            the model whose {@link SpotCollection} to serialize.
	 */
	public void appendModel( final Model model )
	{
		final boolean is2D = DetectionUtils.is2D( model );

		final SpotsReport spotsReport = appendSpots( model, is2D );
		final EdgesReport edgesReport = appendEdges( model, is2D, spotsReport.spotToId() );
		final TracksReport tracksReport = appendTracks( model, is2D );

		/*
		 * Metadata: only property datasets are written by the
		 * GeffPropertyWriter; we have to build the GEFF metadata ourselves.
		 */
		buildMetadata( model, is2D, spotsReport, edgesReport, tracksReport );

		// Feature declarations, as in TmGeffWriter.
		trackmateInfo.put( "featureDeclarations", FeatureModelIO.toJsonTree( model.getFeatureModel() ) );
	}

	/**
	 * Registers the node properties of the spots on a new
	 * {@link GeffPropertyWriter}, and stores it in {@link #spotWriter}.
	 *
	 * @param model
	 *            the model whose {@link SpotCollection} to serialize.
	 * @param is2D
	 *            whether the model is 2D (no {@code z} property).
	 * @return a report with the things needed to build the main GEFF metadata:
	 *         the spot {@code id -> GEFF id} map (needed to write the edges),
	 *         the features with an actual value in at least one spot, and
	 *         whether shapes are present in the collection.
	 */
	private SpotsReport appendSpots( final Model model, final boolean is2D )
	{
		final SpotCollection spots = model.getSpots();
		final FeatureModel fm = model.getFeatureModel();
		final TrackModel trackModel = model.getTrackModel();
		final boolean hasTracks = !trackModel.trackIDs( false ).isEmpty();

		/*
		 * Collect spots in a stable order, and build the map Spot -> GEFF id.
		 * We will probably need it to write the tracks.
		 */
		final List< Spot > spotList = new ArrayList<>();
		spots.iterable( false ).forEach( spotList::add );
		final TObjectIntMap< Spot > spotToId = new TObjectIntHashMap<>();
		for ( int i = 0; i < spotList.size(); i++ )
			spotToId.put( spotList.get( i ), i );

		/*
		 * Detect the spot shapes present in the collection, and the features
		 * that have an actual value in at least one spot.
		 */
		boolean hasRoi = false;
		boolean hasMesh = false;
		final Set< String > spotFeatureKeys = new LinkedHashSet<>();
		for ( final Spot spot : spotList )
		{
			hasRoi |= spot instanceof SpotRoi;
			hasMesh |= spot instanceof SpotMesh;
			spotFeatureKeys.addAll( spot.getFeatures().keySet() );
		}

		// Initialize the property writer for the spots.
		final GeffPropertyWriter< Spot > writer = new GeffPropertyWriter<>( spotList, ElementType.NODE );

		// Now we create an accessor for each property we want to write.
		// Ids: sequential, in iteration order.
		final ToLongFunction< Spot > idAccessor = spot -> spotToId.get( spot );
		writer.id( idAccessor, "<u8" );

		// Time and position. Space and time properties use the GEFF
		// conventional names 't', 'x', 'y', 'z'
		writer.add( "t", TmGeffWriter::t );
		writer.add( "x", TmGeffWriter::x );
		writer.add( "y", TmGeffWriter::y );
		if ( !is2D )
			writer.add( "z", TmGeffWriter::z );

		// Radius, possibly missing.
		writer.add( RADIUS_PROP_NAME, TmGeffWriter::radius );

		// TrackMate ID and name.
		writer.add( TRACKMATE_SPOT_ID_PROP, Spot::ID );
		// Only write the 'name' property name if there is at least one spot with a name.
		final boolean hasSpotNames = spotList.stream().anyMatch( Spot::hasName );
		if ( hasSpotNames )
			writer.add( NAME_PROP, TmGeffWriter::name );

		// Track ID, mapped to the GEFF 'lineage' track node prop in the
		// metadata. Possibly missing, for spots that are not part of a track.
		// Only registered when the model has tracks; otherwise the property
		// would consist of only missing values.
		if ( hasTracks )
		{
			final ToNullableIntFunction< Spot > trackIdAccessor = spot -> trackId( spot, trackModel );
			writer.add( TRACK_ID, trackIdAccessor );
		}

		// Other spot features, possibly missing per spot. These accessors are
		// lambdas capturing the feature key (method references are not
		// possible for a dynamic key), and must be explicitly typed, as raw
		// lambdas are ambiguous against the many add() overloads.
		for ( final String feature : spotFeatureKeys )
		{
			if ( SKIP_PROPS.contains( feature ) )
				continue;
			final boolean isInt = fm.getSpotFeatureIsInt().getOrDefault( feature, Boolean.FALSE ).booleanValue();
			if ( isInt )
			{
				final ToNullableIntFunction< Spot > accessor = spot -> featureAsInt( spot, feature );
				writer.add( feature, accessor );
			}
			else
			{
				final ToNullableDoubleFunction< Spot > accessor = spot -> featureAsDouble( spot, feature );
				writer.add( feature, accessor );
			}
		}

		// SpotRoi: polygon vertices, relative to the spot center,
		// interleaved XY as mandated by the GEFF spec. Written as a 2D
		// var-length property: each entry is an (n_points, 2) array of
		// points, flattened X,Y-interleaved.
		if ( hasRoi )
			writer.add( POLYGON_PROP, TmGeffWriter::polygon, 2, TmGeffWriter::polygonDims );

		// SpotMesh: vertices positions and normals, triangle indices.
		// Written as 2D var-length properties, as in the GEFF mesh
		// specification draft: each entry is an (n_vertices, 3) or
		// (n_triangles, 3) array of values, flattened XYZ-interleaved.
		if ( hasMesh )
		{
			writer.add( MESH_V_PROP, TmGeffWriter::meshVertices, 2, TmGeffWriter::meshVertexDims );
			writer.add( MESH_VN_PROP, TmGeffWriter::meshNormals, 2, TmGeffWriter::meshVertexDims );
			writer.add( MESH_F_PROP, TmGeffWriter::meshTriangles, 2, TmGeffWriter::meshTriangleDims, "<i8" );
		}

		// Store the writer for later use in write().
		this.spotWriter = writer;

		return new SpotsReport( spotToId, spotFeatureKeys, hasRoi, hasMesh, hasSpotNames );
	}

	/**
	 * Registers the edge properties of the tracks on a new
	 * {@link GeffPropertyWriter}, and stores it in {@link #edgeWriter}. We
	 * write the edges of all tracks as one flat set, regardless of track
	 * membership: track membership is conveyed by the TRACK_ID lineage node
	 * property written by {@link #appendSpots(Model, boolean)}. If the model
	 * has no edges, we do not write the edges part at all.
	 *
	 * @param model
	 *            the model whose edges to serialize.
	 * @param is2D
	 *            whether the model is 2D (no edge {@code Z_LOCATION} feature).
	 * @param spotToId
	 *            the map from spots to their GEFF id, as written by
	 *            {@link #appendSpots(Model, boolean)}.
	 * @return a report with the things needed to build the main GEFF metadata:
	 *         the edge features with an actual value in at least one edge.
	 */
	private EdgesReport appendEdges( final Model model, final boolean is2D, final TObjectIntMap< Spot > spotToId )
	{
		final FeatureModel fm = model.getFeatureModel();
		final TrackModel trackModel = model.getTrackModel();

		if ( trackModel.edgeSet().isEmpty() )
		{
			this.edgeWriter = null;
			return new EdgesReport( Set.of() );
		}

		final List< DefaultWeightedEdge > edgeList = new ArrayList<>( trackModel.edgeSet() );

		/*
		 * Determine the edge features that have an actual value in at least
		 * one edge. We skip the spot source and target IDs, which are
		 * structural (they are the edge ids themselves), and the edge Z
		 * location in 2D.
		 */
		final Set< String > edgeFeatureKeys = new LinkedHashSet<>();
		for ( final DefaultWeightedEdge edge : edgeList )
			for ( final String feature : fm.getEdgeFeatures() )
				if ( fm.getEdgeFeature( edge, feature ) != null )
					edgeFeatureKeys.add( feature );
		edgeFeatureKeys.remove( SPOT_SOURCE_ID );
		edgeFeatureKeys.remove( SPOT_TARGET_ID );
		if ( is2D )
			edgeFeatureKeys.remove( Z_LOCATION );

		final GeffPropertyWriter< DefaultWeightedEdge > edgeWriter = new GeffPropertyWriter<>( edgeList, ElementType.EDGE );

		/*
		 * Edge ids: the pair of node ids, source first. The source is
		 * always the spot that is earlier in time, as in TmXmlWriter.
		 */
		final ToLongArrayFunction< DefaultWeightedEdge > edgeIdAccessor = edge -> {
			final Spot source = trackModel.getEdgeSource( edge );
			final Spot target = trackModel.getEdgeTarget( edge );
			final boolean swap = source.getFeature( FRAME ).doubleValue() > target.getFeature( FRAME ).doubleValue();
			return new long[] {
					spotToId.get( swap ? target : source ),
					spotToId.get( swap ? source : target ) };
		};
		edgeWriter.id( edgeIdAccessor, 2, "<u8" );

		// Edge features, possibly missing per edge. Same lambda pattern
		// as for the spot features.
		for ( final String feature : edgeFeatureKeys )
		{
			final boolean isInt = fm.getEdgeFeatureIsInt().getOrDefault( feature, Boolean.FALSE ).booleanValue();
			if ( isInt )
			{
				final ToNullableIntFunction< DefaultWeightedEdge > accessor = edge -> edgeFeatureAsInt( edge, feature, fm );
				edgeWriter.add( feature, accessor );
			}
			else
			{
				final ToNullableDoubleFunction< DefaultWeightedEdge > accessor = edge -> edgeFeatureAsDouble( edge, feature, fm );
				edgeWriter.add( feature, accessor );
			}
		}

		// Store the writer for later use in write().
		this.edgeWriter = edgeWriter;
		return new EdgesReport( edgeFeatureKeys );
	}

	/**
	 * Registers the properties of the tracks on a new
	 * {@link GeffPropertyWriter}, and stores it in {@link #trackWriter}, with
	 * its metadata in {@link #trackMetadata}. We write the track features to a
	 * sub-GEFF file (geffception), with one node per track: its start time,
	 * location, excursion radius, visibility and name, plus all the other
	 * track features. The node ids are the TrackMate track ids. If the model
	 * has no tracks, we do not write the sub-file at all.
	 *
	 * @param model
	 *            the model whose tracks to serialize.
	 * @param is2D
	 *            whether the model is 2D (no {@code z} property).
	 * @return a report with the things needed to build the main GEFF metadata:
	 *         whether the model has tracks, and the track features with an
	 *         actual value in at least one track.
	 */
	private TracksReport appendTracks( final Model model, final boolean is2D )
	{
		final FeatureModel fm = model.getFeatureModel();
		final TrackModel trackModel = model.getTrackModel();
		final List< Integer > trackIDList = new ArrayList<>( trackModel.trackIDs( false ) );

		if ( trackIDList.isEmpty() )
		{
			this.trackWriter = null;
			this.trackMetadata = null;
			return new TracksReport( false, Set.of(), false );
		}

		/*
		 * Determine the track features that have an actual value in at
		 * least one track. We skip the ones that are written as core
		 * properties (t, x, y, z), and the one that is repurposed as the
		 * excursion radius of the track node.
		 */
		final Set< String > trackFeatureKeys = new LinkedHashSet<>();
		for ( final Integer trackID : trackIDList )
			for ( final String feature : fm.getTrackFeatures() )
				if ( fm.getTrackFeature( trackID, feature ) != null )
					trackFeatureKeys.add( feature );
		trackFeatureKeys.remove( TRACK_ID );
		trackFeatureKeys.remove( TRACK_START );
		trackFeatureKeys.remove( TrackLocationAnalyzer.X_LOCATION );
		trackFeatureKeys.remove( TrackLocationAnalyzer.Y_LOCATION );
		trackFeatureKeys.remove( TrackLocationAnalyzer.Z_LOCATION );
		// Repurposed as the radius of the track node, so that we can
		// declare the sphere shape.
		trackFeatureKeys.remove( TRACK_MAX_DISTANCE_TRAVELED );
		final boolean hasTrackRadius = fm.getTrackFeatures().contains( TRACK_MAX_DISTANCE_TRAVELED );

		final GeffPropertyWriter< Integer > trackWriter = new GeffPropertyWriter<>( trackIDList, ElementType.NODE );

		// Ids: the track ids themselves.
		final ToLongFunction< Integer > trackIdAccessor = Integer::longValue;
		trackWriter.id( trackIdAccessor, "<u8" );

		// Core properties: time (track start) and position (track
		// location), with the GEFF conventional names. Possibly missing.
		final ToNullableIntFunction< Integer > tAccessor = id -> {
			final Double v = fm.getTrackFeature( id, TRACK_START );
			return ( v == null ) ? null : Integer.valueOf( v.intValue() );
		};
		trackWriter.add( "t", tAccessor );
		final ToNullableDoubleFunction< Integer > xAccessor = id -> fm.getTrackFeature( id, TrackLocationAnalyzer.X_LOCATION );
		trackWriter.add( "x", xAccessor );
		final ToNullableDoubleFunction< Integer > yAccessor = id -> fm.getTrackFeature( id, TrackLocationAnalyzer.Y_LOCATION );
		trackWriter.add( "y", yAccessor );
		if ( !is2D )
		{
			final ToNullableDoubleFunction< Integer > zAccessor = id -> fm.getTrackFeature( id, TrackLocationAnalyzer.Z_LOCATION );
			trackWriter.add( "z", zAccessor );
		}

		// Excursion radius: half of the max distance traveled, as in
		// TmGeffWriter. Possibly missing.
		if ( hasTrackRadius )
		{
			final ToNullableDoubleFunction< Integer > radiusAccessor = id -> {
				final Double r = fm.getTrackFeature( id, TRACK_MAX_DISTANCE_TRAVELED );
				return ( r == null ) ? null : Double.valueOf( r.doubleValue() / 2 );
			};
			trackWriter.add( RADIUS_PROP_NAME, radiusAccessor );
		}

		// Visibility and name.
		final ToNullableIntFunction< Integer > visibilityAccessor = id -> trackModel.isVisible( id ) ? 1 : 0;
		trackWriter.add( VISIBILITY, visibilityAccessor );
		final ToMaybeStringFunction< Integer > trackNameAccessor = id -> {
			final String n = trackModel.name( id );
			return ( n == null ) ? new Maybe.MaybeString() : new Maybe.MaybeString( n );
		};
		trackWriter.add( NAME_PROP, trackNameAccessor );

		// Other track features, possibly missing per track. Same lambda
		// pattern as for the spot and edge features.
		for ( final String feature : trackFeatureKeys )
		{
			final boolean isInt = fm.getTrackFeatureIsInt().getOrDefault( feature, Boolean.FALSE ).booleanValue();
			if ( isInt )
			{
				final ToNullableIntFunction< Integer > accessor = id -> trackFeatureAsInt( id, feature, fm );
				trackWriter.add( feature, accessor );
			}
			else
			{
				final ToNullableDoubleFunction< Integer > accessor = id -> trackFeatureAsDouble( id, feature, fm );
				trackWriter.add( feature, accessor );
			}
		}

		// Store the writer for later use in write().
		this.trackWriter = trackWriter;
		this.trackMetadata = GeffMetadataBuilder.buildTrackMetadata( model, is2D, trackFeatureKeys, hasTrackRadius );
		return new TracksReport( true, trackFeatureKeys, hasTrackRadius );
	}

	/** The things returned by {@link #appendSpots(Model, boolean)}. */
	record SpotsReport(
			TObjectIntMap< Spot > spotToId,
			Set< String > featureKeys,
			boolean hasRoi,
			boolean hasMesh,
			boolean hasNames )
	{}

	/** The things returned by {@link #appendEdges(Model, boolean, TObjectIntMap)}. */
	record EdgesReport( Set< String > featureKeys )
	{}

	/** The things returned by {@link #appendTracks(Model, boolean)}. */
	record TracksReport(
			boolean hasTracks,
			Set< String > featureKeys,
			boolean hasTrackRadius )
	{}

	public void appendSettings( final Settings settings )
	{
		// All settings
		final JsonElement settingsJson = SettingsIO.toJsonTree( settings );
		trackmateInfo.put( "settings", settingsJson );

		// Path to the image
		String imagePathStr = TMUtils.getImagePathWithoutExtension( settings );
		if ( settings.imageFileName != null && !settings.imageFileName.isEmpty() )
			imagePathStr = imagePathStr + "." + settings.imageFileName.substring( settings.imageFileName.lastIndexOf( '.' ) + 1 );

		// Only session saves reference the image; the last-used-settings
		// file has no model. (Also avoids relativizing across drives.)
		if ( spotWriter == null )
			return;

		final Path imagePath = Paths.get( imagePathStr ).toAbsolutePath().normalize();
		final Path savePath = Paths.get( geffPath ).toAbsolutePath().normalize();
		final String imageRelatedPath = imagePathFor( savePath.getParent(), imagePath );
		metadata.setRelatedObjects( new RelatedObjects().image( imageRelatedPath ) );
	}

	/**
	 * The path for an 'image' related object: relative to the GEFF
	 * directory when both share a root, absolute otherwise (Windows
	 * throws across roots); separators always '/'.
	 */
	static String imagePathFor( final Path saveDir, final Path imagePath )
	{
		final String path;
		if ( saveDir != null && saveDir.getRoot() != null && saveDir.getRoot().equals( imagePath.getRoot() ) )
			path = saveDir.relativize( imagePath ).toString();
		else
			path = imagePath.toString();
		return path.replace( '\\', '/' );
	}

	public void appendLog( final String log )
	{
		trackmateInfo.put( LOG_ELEMENT_KEY, log );
	}

	public void appendDisplaySettings( final DisplaySettings ds )
	{
		final JsonElement json = DisplaySettingsIO.toJsonTree( ds );
		trackmateInfo.put( "displaySettings", json );
	}

	public void appendGUIState( final String currentPanelIdentifier )
	{
		trackmateInfo.put( GUI_STATE_ELEMENT_KEY, currentPanelIdentifier );
	}

	/**
	 * Writes the model to the GEFF file at the path specified in the
	 * constructor.
	 * <p>
	 * A GEFF file is a directory-based Zarr store. Any content already
	 * present at the target path is removed before writing: otherwise a
	 * re-save would merge the new content with the stale one (e.g. the
	 * {@code edges} group of a previous save would resurrect deleted tracks
	 * in a model that now has none).
	 *
	 * @throws IOException
	 *             if an I/O error occurs.
	 */
	public void write() throws IOException
	{
		// TODO: log?

		// Write to a temporary store first, so that a failed write leaves
		// the previous file untouched.
		final Path path = Paths.get( geffPath );
		final Path tmp = path.resolveSibling( path.getFileName().toString() + ".tmp" );
		IOUtils.deleteRecursively( tmp );
		writeStore( tmp.toString() );

		IOUtils.deleteRecursively( path );
		Files.move( tmp, path );
	}

	/**
	 * Writes the whole GEFF store (properties, metadata, track sub-file) to
	 * the specified path.
	 */
	private void writeStore( final String path ) throws IOException
	{
		try (final N5Writer n5 = IoUtils.createZarrWriter( path ))
		{
			if ( spotWriter != null )
				spotWriter.write( n5, compression, chunkSize );
			if ( edgeWriter != null )
				edgeWriter.write( n5, compression, chunkSize );
		}

		// Metadata.
		GeffMetadata.writeToZarr( metadata, path );

		// Track sub-GEFF file (geffception), one node per track.
		if ( trackWriter != null )
		{
			final String trackGeffPath = Paths.get( path, TRACK_GEFF_NAME ).toString();
			try (final N5Writer trackN5 = IoUtils.createZarrWriter( trackGeffPath ))
			{
				trackWriter.write( trackN5, compression, chunkSize );
			}
			GeffMetadata.writeToZarr( trackMetadata, trackGeffPath );
		}
	}


	public int getChunkSize()
	{
		return chunkSize;
	}

	public void setChunkSize( final int chunkSize )
	{
		this.chunkSize = chunkSize;
	}

	/**
	 * Sets the compression to use to write the GEFF file.
	 *
	 * @param compression
	 *            the compression to use.
	 */
	public void setCompression( final Compression compression )
	{
		this.compression = compression;
	}

	public Compression getCompression()
	{
		return compression;
	}

	private void buildMetadata(
			final Model model,
			final boolean is2D,
			final SpotsReport spotsReport,
			final EdgesReport edgesReport,
			final TracksReport tracksReport )
	{
		GeffMetadataBuilder.buildMainMetadata( metadata, model, is2D, spotsReport, edgesReport, tracksReport );
	}

	/*
	 * Static accessors, used as method references by the writer. The ones that
	 * depend on the concrete spot class dispatch with instanceof. TODO: Move to
	 * a utility class?
	 */

	private static int t( final Spot spot )
	{
		return ( int ) spot.getFeature( FRAME ).doubleValue();
	}

	private static double x( final Spot spot )
	{
		return spot.getDoublePosition( 0 );
	}

	private static double y( final Spot spot )
	{
		return spot.getDoublePosition( 1 );
	}

	private static double z( final Spot spot )
	{
		return spot.getDoublePosition( 2 );
	}

	private static Double radius( final Spot spot )
	{
		final Double r = spot.getFeature( RADIUS );
		return ( r == null ) ? null : Double.valueOf( r.doubleValue() );
	}

	private static Maybe.MaybeString name( final Spot spot )
	{
		return spot.hasName() ? new Maybe.MaybeString( spot.getName() ) : new Maybe.MaybeString();
	}

	/**
	 * Returns the track ID of the specified spot, or {@code null} if the spot
	 * is not part of a track.
	 */
	private static Integer trackId( final Spot spot, final TrackModel trackModel )
	{
		final Integer trackID = trackModel.trackIDOf( spot );
		return ( trackID == null ) ? null : Integer.valueOf( trackID.intValue() );
	}

	private static Integer featureAsInt( final Spot spot, final String feature )
	{
		final Double v = spot.getFeature( feature );
		return ( v == null ) ? null : Integer.valueOf( v.intValue() );
	}

	private static Double featureAsDouble( final Spot spot, final String feature )
	{
		final Double v = spot.getFeature( feature );
		return ( v == null ) ? null : Double.valueOf( v.doubleValue() );
	}

	private static Integer edgeFeatureAsInt( final DefaultWeightedEdge edge, final String feature, final FeatureModel fm )
	{
		final Double v = fm.getEdgeFeature( edge, feature );
		return ( v == null ) ? null : Integer.valueOf( v.intValue() );
	}

	private static Double edgeFeatureAsDouble( final DefaultWeightedEdge edge, final String feature, final FeatureModel fm )
	{
		final Double v = fm.getEdgeFeature( edge, feature );
		return ( v == null ) ? null : Double.valueOf( v.doubleValue() );
	}

	private static Integer trackFeatureAsInt( final Integer trackID, final String feature, final FeatureModel fm )
	{
		final Double v = fm.getTrackFeature( trackID, feature );
		return ( v == null ) ? null : Integer.valueOf( v.intValue() );
	}

	private static Double trackFeatureAsDouble( final Integer trackID, final String feature, final FeatureModel fm )
	{
		final Double v = fm.getTrackFeature( trackID, feature );
		return ( v == null ) ? null : Double.valueOf( v.doubleValue() );
	}

	/**
	 * Returns the polygon vertices of the specified spot, relative to the spot
	 * center and interleaved as XY pairs, as mandated by the GEFF spec. Returns
	 * {@code null} if the spot is not a {@link SpotRoi}.
	 */
	private static double[] polygon( final Spot spot )
	{
		if ( spot instanceof SpotRoi )
		{
			final SpotRoi roi = ( SpotRoi ) spot;
			final double[] p = new double[ 2 * roi.nPoints() ];
			for ( int i = 0; i < roi.nPoints(); i++ )
			{
				p[ 2 * i ] = roi.xr( i );
				p[ 2 * i + 1 ] = roi.yr( i );
			}
			return p;
		}
		return null;
	}

	/**
	 * Returns the per-element dimensions of the polygon property for the
	 * specified spot: {@code (n_points, 2)} in imglib2 order (last dimension
	 * fastest). Only called for spots that have a polygon, but kept safe
	 * against non-ROI spots.
	 */
	private static final long[] polygonDims( final Spot spot )
	{
		if ( spot instanceof SpotRoi )
			return new long[] { ( ( SpotRoi ) spot ).nPoints(), 2 };
		return new long[] { 0, 2 };
	}

	/**
	 * Returns the per-element dimensions of the mesh vertices and vertex
	 * normals properties for the specified spot: {@code (n_vertices, 3)} in
	 * imglib2 order (last dimension fastest). Only called for spots that
	 * have a mesh, but kept safe against non-mesh spots.
	 */
	private static final long[] meshVertexDims( final Spot spot )
	{
		if ( spot instanceof SpotMesh )
			return new long[] { ( ( SpotMesh ) spot ).getMesh().vertices().size(), 3 };
		return new long[] { 0, 3 };
	}

	/**
	 * Returns the per-element dimensions of the mesh triangles property for
	 * the specified spot: {@code (n_triangles, 3)} in imglib2 order (last
	 * dimension fastest). Only called for spots that have a mesh, but kept
	 * safe against non-mesh spots.
	 */
	private static final long[] meshTriangleDims( final Spot spot )
	{
		if ( spot instanceof SpotMesh )
			return new long[] { ( ( SpotMesh ) spot ).getMesh().triangles().size(), 3 };
		return new long[] { 0, 3 };
	}

	/**
	 * Returns the interleaved XYZ coordinates of the mesh vertices of the
	 * specified spot, relative to the spot center. Returns {@code null} if the
	 * spot is not a {@link SpotMesh}.
	 */
	private static float[] meshVertices( final Spot spot )
	{
		if ( spot instanceof SpotMesh )
			return toArray( ( ( SpotMesh ) spot ).getMesh().vertices().verts() );
		return null;
	}

	/**
	 * Returns the interleaved XYZ coordinates of the mesh vertex normals of
	 * the specified spot. Returns {@code null} if the spot is not a
	 * {@link SpotMesh}.
	 * <p>
	 * Non-finite values are sanitized to {@code (0,0,0)}. imglib2-mesh's
	 * {@code Meshes.calculateNormals} divides by the magnitude of the
	 * area-weighted normal accumulated at each vertex, which yields NaN for
	 * saddle vertices whose surroundings normals cancel exactly (a legitimate
	 * geometric situation, with mean curvature zero). The GEFF mesh
	 * specification requires finite values.
	 */
	private static float[] meshNormals( final Spot spot )
	{
		if ( spot instanceof SpotMesh )
		{
			final float[] n = toArray( ( ( SpotMesh ) spot ).getMesh().vertices().normals() );
			for ( int i = 0; i < n.length; i++ )
				if ( !Float.isFinite( n[ i ] ) )
					n[ i ] = 0f;
			return n;
		}
		return null;
	}

	/**
	 * Returns the flattened indices of the mesh triangles of the specified
	 * spot. Returns {@code null} if the spot is not a {@link SpotMesh}.
	 */
	private static long[] meshTriangles( final Spot spot )
	{
		if ( spot instanceof SpotMesh )
			return toLongArray( ( ( SpotMesh ) spot ).getMesh().triangles().indices() );
		return null;
	}

	private static long[] toLongArray( final IntBuffer b )
	{
		final int n = b.limit();
		final long[] out = new long[ n ];
		for ( int i = 0; i < n; i++ )
			out[ i ] = b.get( i );
		return out;
	}

	private static float[] toArray( final FloatBuffer b )
	{
		try
		{
			return b.array();
		}
		catch ( final UnsupportedOperationException e )
		{}
		final int n = b.limit();
		final float[] out = new float[ n ];
		b.rewind();
		b.get( out );
		return out;
	}
}
