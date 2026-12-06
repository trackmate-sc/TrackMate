package fiji.plugin.trackmate.io.geff;

import static fiji.plugin.trackmate.Spot.FRAME;
import static fiji.plugin.trackmate.Spot.RADIUS;
import static fiji.plugin.trackmate.features.track.TrackIndexAnalyzer.TRACK_ID;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.MESH_F_PROP;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.MESH_VN_PROP;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.MESH_V_PROP;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.NAME_PROP;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.POLYGON_PROP;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.RADIUS_PROP_NAME;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.SKIP_PROPS;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.TRACKMATE_SPOT_ID_PROP;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToLongFunction;

import org.litt.geff.io.GeffPropertyWriter;
import org.litt.geff.props.ElementType;
import org.litt.geff.props.FunctionTypes.ToNullableDoubleFunction;
import org.litt.geff.props.FunctionTypes.ToNullableIntFunction;
import org.litt.geff.props.Maybe;

import fiji.plugin.trackmate.FeatureModel;
import fiji.plugin.trackmate.Logger;
import fiji.plugin.trackmate.Model;
import fiji.plugin.trackmate.Spot;
import fiji.plugin.trackmate.SpotCollection;
import fiji.plugin.trackmate.SpotMesh;
import fiji.plugin.trackmate.SpotRoi;
import fiji.plugin.trackmate.TrackModel;
import gnu.trove.map.TObjectIntMap;
import gnu.trove.map.hash.TObjectIntHashMap;

/**
 * Registers the node properties of the spots of a model on a
 * {@link GeffPropertyWriter}: the core properties (time, position, radius,
 * TrackMate ID, name, track id) and the features, plus the polygon and mesh
 * shape properties.
 * <p>
 * The registration happens in the constructor; the writer and the bits of
 * information needed to build the GEFF metadata are exposed by the fields.
 */
final class SpotPropertiesWriter
{

	final GeffPropertyWriter< Spot > writer;

	/** The map from spots to their GEFF id, in iteration order. */
	final TObjectIntMap< Spot > spotToId;

	/** The spot features that have an actual value in at least one spot. */
	final Set< String > featureKeys;

	final boolean hasRoi;

	final boolean hasMesh;

	final boolean hasNames;

	SpotPropertiesWriter( final Model model, final boolean is2D, final Logger logger )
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
		logger.log( "Writing " + spotList.size() + " spots.\n" );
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
		writer.add( "t", SpotPropertiesWriter::t );
		writer.add( "x", SpotPropertiesWriter::x );
		writer.add( "y", SpotPropertiesWriter::y );
		if ( !is2D )
			writer.add( "z", SpotPropertiesWriter::z );

		// Radius, possibly missing.
		writer.add( RADIUS_PROP_NAME, SpotPropertiesWriter::radius );

		// TrackMate ID and name.
		writer.add( TRACKMATE_SPOT_ID_PROP, Spot::ID );
		// Only write the 'name' property name if there is at least one spot
		// with a name.
		final boolean hasSpotNames = spotList.stream().anyMatch( Spot::hasName );
		if ( hasSpotNames )
			writer.add( NAME_PROP, SpotPropertiesWriter::name );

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
			writer.add( POLYGON_PROP, SpotPropertiesWriter::polygon, 2, SpotPropertiesWriter::polygonDims );

		// SpotMesh: vertices positions and normals, triangle indices.
		// Written as 2D var-length properties, as in the GEFF mesh
		// specification draft: each entry is an (n_vertices, 3) or
		// (n_triangles, 3) array of values, flattened XYZ-interleaved.
		if ( hasMesh )
		{
			writer.add( MESH_V_PROP, SpotPropertiesWriter::meshVertices, 2, SpotPropertiesWriter::meshVertexDims );
			writer.add( MESH_VN_PROP, SpotPropertiesWriter::meshNormals, 2, SpotPropertiesWriter::meshVertexDims );
			writer.add( MESH_F_PROP, SpotPropertiesWriter::meshTriangles, 2, SpotPropertiesWriter::meshTriangleDims, "<i8" );
		}

		this.writer = writer;
		this.spotToId = spotToId;
		this.featureKeys = spotFeatureKeys;
		this.hasRoi = hasRoi;
		this.hasMesh = hasMesh;
		this.hasNames = hasSpotNames;

		// Report.
		logger.log( "Node properties: t, x, y"
				+ ( is2D ? "" : ", z" )
				+ ", radius, trackmate_spot_id"
				+ ( hasSpotNames ? ", name" : "" )
				+ ( hasTracks ? ", track id (lineage)" : "" )
				+ ".\n" );
		if ( hasRoi )
			logger.log( "Shape: polygon.\n" );
		if ( hasMesh )
			logger.log( "Shape: mesh.\n" );
		reportProps( logger, "spot", spotFeatureKeys, fm.getSpotFeatureIsInt(), SKIP_PROPS );
	}

	/**
	 * Logs what is written for each feature in the specified set, skipping the
	 * ones in the skip set (they are rewritten as core properties): int or
	 * double property per the isInt map.
	 */
	static void reportProps(
			final Logger logger,
			final String objectName,
			final Set< String > featureKeys,
			final Map< String, Boolean > isInt,
			final Set< String > skip )
	{
		for ( final String feature : featureKeys )
		{
			if ( skip.contains( feature ) )
				continue;
			final boolean isIntFeature = isInt.getOrDefault( feature, Boolean.FALSE ).booleanValue();
			logger.log( "Feature '" + feature + "' written as "
					+ ( isIntFeature ? "an int" : "a double" ) + " " + objectName + " property.\n" );
		}
	}

	/*
	 * Static accessors, used as method references. The ones that depend on the
	 * concrete spot class dispatch with instanceof.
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
	 * imglib2 order (last dimension fastest). Only called for spots that have a
	 * mesh, but kept safe against non-mesh spots.
	 */
	private static final long[] meshVertexDims( final Spot spot )
	{
		if ( spot instanceof SpotMesh )
			return new long[] { ( ( SpotMesh ) spot ).getMesh().vertices().size(), 3 };
		return new long[] { 0, 3 };
	}

	/**
	 * Returns the per-element dimensions of the mesh triangles property for the
	 * specified spot: {@code (n_triangles, 3)} in imglib2 order (last dimension
	 * fastest). Only called for spots that have a mesh, but kept safe against
	 * non-mesh spots.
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
	 * Returns the interleaved XYZ coordinates of the mesh vertex normals of the
	 * specified spot. Returns {@code null} if the spot is not a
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
