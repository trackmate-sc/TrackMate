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

import java.util.ArrayList;
import java.util.List;

import org.jgrapht.graph.DefaultWeightedEdge;
import org.jgrapht.graph.SimpleWeightedGraph;
import org.litt.geff.bind.Construction.EdgeConstructor;
import org.litt.geff.bind.Construction.FromId;
import org.litt.geff.bind.ElementCreator;

import fiji.plugin.trackmate.Spot;
import gnu.trove.map.TIntObjectMap;

/**
 * Same annotation framework as for the spots, but with the
 * {@link EdgeConstructor} annotation, picked automatically by
 * {@link ElementCreator} because the properties have the EDGE element type. The
 * edge id is the fixed-length pair of GEFF node ids (source first), bound as a
 * {@code long[]} array.
 */
public final class EdgeBuilder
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
		 * The graph rejects parallel edges and self-loops; the null entry is
		 * skipped in the post-processing pass. We will need to add something to
		 * the list to keep it aligned with the read elements.
		 */
		edgeList.add( source.equals( target ) ? null : graph.addEdge( source, target ) );
	}
}
