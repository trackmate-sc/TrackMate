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

import static fiji.plugin.trackmate.SpotCollection.VISIBILITY;
import static fiji.plugin.trackmate.features.track.TrackDurationAnalyzer.TRACK_START;
import static fiji.plugin.trackmate.features.track.TrackIndexAnalyzer.TRACK_ID;
import static fiji.plugin.trackmate.features.track.TrackLocationAnalyzer.X_LOCATION;
import static fiji.plugin.trackmate.features.track.TrackLocationAnalyzer.Y_LOCATION;
import static fiji.plugin.trackmate.features.track.TrackMotilityAnalyzer.TRACK_MAX_DISTANCE_TRAVELED;
import static fiji.plugin.trackmate.io.geff.SpotPropertiesReader.asFeatureValue;
import static fiji.plugin.trackmate.io.geff.SpotPropertiesReader.reportProps;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.NAME_PROP;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.RADIUS_PROP_NAME;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.TRACK_GEFF_NAME;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntSupplier;

import org.janelia.saalfeldlab.n5.N5Reader;
import org.jgrapht.alg.connectivity.ConnectivityInspector;
import org.jgrapht.graph.DefaultWeightedEdge;
import org.jgrapht.graph.SimpleWeightedGraph;
import org.litt.geff.GeffException;
import org.litt.geff.io.IoUtils;
import org.litt.geff.io.PropertyReader;
import org.litt.geff.props.ElementType;
import org.litt.geff.props.GeffProperties;
import org.litt.geff.props.GeffProperty;
import org.litt.geff.props.Suppliers;

import fiji.plugin.trackmate.FeatureModel;
import fiji.plugin.trackmate.Logger;
import fiji.plugin.trackmate.Model;
import fiji.plugin.trackmate.Spot;
import fiji.plugin.trackmate.features.track.TrackLocationAnalyzer;
import net.imglib2.type.numeric.integer.UnsignedIntType;

/**
 * Reads the tracks sub-GEFF file, if there is one, and fills the track
 * visibility and name maps, as well as the per-track feature values. The
 * sub-file is absent when the model has no tracks, in which case this reader
 * leaves the maps empty.
 * <p>
 * The GEFF node ids of the sub-file are the TrackMate track ids. The
 * {@code VISIBILITY} and {@code name} properties are restored to the maps, and
 * the core {@code t}, {@code x}, {@code y}, {@code z} properties are mapped
 * back to the {@code TRACK_START}, {@code X_LOCATION}, {@code Y_LOCATION} and
 * {@code Z_LOCATION} features. The {@code radius} property is restored as twice
 * the {@code TRACK_MAX_DISTANCE_TRAVELED} feature, since it was repurposed as
 * the sphere radius of the track node on writing.
 * <p>
 * The tracks sub-GEFF file is a TrackMate extension and is not required to read
 * a GEFF file: when it is missing, the tracks are reconstructed from the graph
 * connectivity instead, via {@link #synthesizeTracksFromGraph}, so that foreign
 * files with edges are read into a coherent track model.
 */
final class TrackPropertiesReader
{

	/**
	 * How the track node properties that are not features are used, to report
	 * to the user.
	 */
	private static final Map< String, String > TRACK_ROLES = Map.of(
			VISIBILITY, "read as the track visibility",
			NAME_PROP, "read as the track name",
			RADIUS_PROP_NAME, "read as the track excursion radius",
			"t", "read as the track start time",
			"x", "read as the track X location",
			"y", "read as the track Y location",
			"z", "read as the track Z location" );

	final Map< Integer, Boolean > visibility = new HashMap<>();

	final Map< Integer, String > savedTrackNames = new HashMap<>();

	/** Whether the tracks sub-file exists and was read. */
	final boolean hasTracks;

	TrackPropertiesReader( final String geffPath, final Model model, final Logger logger, final boolean isForeign ) throws IOException, GeffException
	{
		final Path trackGeffPath = Paths.get( geffPath, TRACK_GEFF_NAME );
		if ( !Files.exists( trackGeffPath ) )
		{
			this.hasTracks = false;
			return;
		}

		final FeatureModel fm = model.getFeatureModel();
		try (final N5Reader n5 = IoUtils.openZarrReader( trackGeffPath.toString() ))
		{
			final GeffProperties props = PropertyReader.loadProperties( n5, ElementType.NODE );
			reportProps( logger, "track", props, TRACK_ROLES, isForeign );

			/*
			 * The tracks sub-file is normally written by TrackMate, but be
			 * tolerant with foreign or incomplete ones: the visibility defaults
			 * to true, and the names to the TrackMate default naming.
			 */
			if ( !props.properties().containsKey( VISIBILITY ) )
			{
				props.put( ForeignGeffFileMapper.missingIntProperty( VISIBILITY, props.numElements() ) );
				logger.log( "No visibility property in the tracks sub-file: all tracks are set visible.\n" );
			}
			if ( !props.properties().containsKey( NAME_PROP ) )
			{
				props.put( ForeignGeffFileMapper.missingStringProperty( NAME_PROP, props.numElements() ) );
				logger.log( "No name property in the tracks sub-file: tracks keep their default names.\n" );
			}

			// Build the track nodes with the annotation framework.
			final TrackBuilder builder = new TrackBuilder( visibility, savedTrackNames );
			SpotPropertiesReader.createElements( builder, props );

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
		this.hasTracks = true;
	}

	/**
	 * Fallback for foreign GEFF files that have edges but no tracks sub-file:
	 * reconstruct the tracks by grouping the edges of the graph into connected
	 * components (with JGraphT {@code ConnectivityInspector}, like elsewhere in
	 * TrackMate), and give each of them a fresh synthetic track id, a default
	 * {@code true} visibility and a default {@code Track_<n>} name. No
	 * per-track feature value is restored, except the track id itself.
	 * <p>
	 * Every spot is a vertex of the graph, but only components with edges are
	 * turned into tracks: isolated spots remain untracked, as they do in a
	 * TrackMate model after tracking (cf.
	 * {@link fiji.plugin.trackmate.TrackModel}).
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
	static void synthesizeTracksFromGraph(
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
}
