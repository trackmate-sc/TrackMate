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

import static fiji.plugin.trackmate.features.edges.EdgeTargetAnalyzer.EDGE_COST;
import static fiji.plugin.trackmate.features.edges.EdgeTargetAnalyzer.SPOT_SOURCE_ID;
import static fiji.plugin.trackmate.features.edges.EdgeTargetAnalyzer.SPOT_TARGET_ID;
import static fiji.plugin.trackmate.features.edges.EdgeTimeLocationAnalyzer.Z_LOCATION;
import static fiji.plugin.trackmate.io.geff.SpotPropertiesReader.asFeatureValue;
import static fiji.plugin.trackmate.io.geff.SpotPropertiesReader.reportProps;

import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.janelia.saalfeldlab.n5.N5Reader;
import org.jgrapht.graph.DefaultWeightedEdge;
import org.jgrapht.graph.SimpleWeightedGraph;
import org.litt.geff.GeffException;
import org.litt.geff.io.IoUtils;
import org.litt.geff.io.PropertyReader;
import org.litt.geff.props.ElementType;
import org.litt.geff.props.GeffProperties;
import org.litt.geff.props.GeffProperty;

import fiji.plugin.trackmate.FeatureModel;
import fiji.plugin.trackmate.Logger;
import fiji.plugin.trackmate.Model;
import fiji.plugin.trackmate.Spot;
import gnu.trove.map.TIntObjectMap;
import gnu.trove.map.TObjectIntMap;

/**
 * Reads the edges of a GEFF file and builds the graph, plus the track
 * membership maps from the spot lineage. The graph is not wired into the model
 * by this class: {@link fiji.plugin.trackmate.TrackModel#from} also needs the
 * track visibility and names, which are read from the tracks sub-file by the
 * track reader.
 * <p>
 * Edge features are put back as-is, except the structural ones: the source and
 * target spot IDs are restored from the spots themselves, and the
 * {@code Z_LOCATION} feature is given a dummy value of 0 in 2D (it was not
 * serialized). The edge weight is taken from the {@code EDGE_COST} feature if
 * present.
 */
final class EdgePropertiesReader
{

	/**
	 * How the structural edge properties are used, to report to the user. They
	 * are normally not present in the file (they are not written by
	 * TrackMate), but foreign files might have them.
	 */
	private static final Map< String, String > EDGE_ROLES = Map.of(
			SPOT_SOURCE_ID, "structural, restored from the spots themselves",
			SPOT_TARGET_ID, "structural, restored from the spots themselves" );

	final SimpleWeightedGraph< Spot, DefaultWeightedEdge > graph = new SimpleWeightedGraph<>( DefaultWeightedEdge.class );

	final Map< Integer, Set< Spot > > connectedVertexSet = new HashMap<>();

	final Map< Integer, Set< DefaultWeightedEdge > > connectedEdgeSet = new HashMap<>();

	EdgePropertiesReader(
			final String geffPath,
			final Model model,
			final boolean is2D,
			final TIntObjectMap< Spot > spotIdMap,
			final TObjectIntMap< Spot > spotTrackIDMap,
			final Logger logger,
			final boolean isForeign ) throws IOException, GeffException
	{
		try (final N5Reader n5 = IoUtils.openZarrReader( geffPath ))
		{
			// The file might not have any edge at all.
			if ( !n5.datasetExists( "edges/ids" ) )
				return;

			final GeffProperties edgeProps = PropertyReader.loadProperties( n5, ElementType.EDGE );
			if ( isForeign && is2D )
				logger.log( "2D file: the edge Z-location feature is set to 0.\n" );
			reportProps( logger, "edge", edgeProps, EDGE_ROLES, isForeign );

			// Build the edges with the annotation framework.
			final EdgeBuilder builder = new EdgeBuilder( spotIdMap, graph );
			SpotPropertiesReader.createElements( builder, edgeProps );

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
					continue; // A duplicate or self-loop edge, rejected by the
								// graph.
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
				// instead (see TmGeffReader).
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
}
