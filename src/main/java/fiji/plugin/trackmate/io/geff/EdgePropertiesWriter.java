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

import static fiji.plugin.trackmate.Spot.FRAME;
import static fiji.plugin.trackmate.features.edges.EdgeTargetAnalyzer.SPOT_SOURCE_ID;
import static fiji.plugin.trackmate.features.edges.EdgeTargetAnalyzer.SPOT_TARGET_ID;
import static fiji.plugin.trackmate.features.edges.EdgeTimeLocationAnalyzer.Z_LOCATION;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.jgrapht.graph.DefaultWeightedEdge;
import org.litt.geff.io.GeffPropertyWriter;
import org.litt.geff.props.ElementType;
import org.litt.geff.props.FunctionTypes.ToLongArrayFunction;
import org.litt.geff.props.FunctionTypes.ToNullableDoubleFunction;
import org.litt.geff.props.FunctionTypes.ToNullableIntFunction;

import fiji.plugin.trackmate.FeatureModel;
import fiji.plugin.trackmate.Model;
import fiji.plugin.trackmate.Spot;
import fiji.plugin.trackmate.TrackModel;
import gnu.trove.map.TObjectIntMap;

/**
 * Registers the edge properties of the tracks of a model on a
 * {@link GeffPropertyWriter}: the edge ids and the edge features.
 * <p>
 * The registration happens in the constructor; the writer and the bits of
 * information needed to build the GEFF metadata are exposed by the fields.
 */
final class EdgePropertiesWriter
{

	/**
	 * The edge writer, or {@code null} if the model has no edges (the edges
	 * part is not written at all in that case).
	 */
	final GeffPropertyWriter< DefaultWeightedEdge > writer;

	/** The edge features that have an actual value in at least one edge. */
	final Set< String > featureKeys;

	/**
	 * We write the edges of all tracks as one flat set, regardless of track
	 * membership: track membership is conveyed by the TRACK_ID lineage node
	 * property written by {@link SpotPropertiesWriter}.
	 */
	EdgePropertiesWriter( final Model model, final boolean is2D, final TObjectIntMap< Spot > spotToId )
	{
		final FeatureModel fm = model.getFeatureModel();
		final TrackModel trackModel = model.getTrackModel();

		if ( trackModel.edgeSet().isEmpty() )
		{
			this.writer = null;
			this.featureKeys = Set.of();
			return;
		}

		final List< DefaultWeightedEdge > edgeList = new ArrayList<>( trackModel.edgeSet() );

		/*
		 * Determine the edge features that have an actual value in at least one
		 * edge. We skip the spot source and target IDs, which are structural
		 * (they are the edge ids themselves), and the edge Z location in 2D.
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
		 * Edge ids: the pair of node ids, source first. The source is always
		 * the spot that is earlier in time, as in TmXmlWriter.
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

		// Edge features, possibly missing per edge. These accessors are
		// lambdas capturing the feature key (method references are not
		// possible for a dynamic key), and must be explicitly typed, as raw
		// lambdas are ambiguous against the many add() overloads.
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

		this.writer = edgeWriter;
		this.featureKeys = edgeFeatureKeys;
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
}
