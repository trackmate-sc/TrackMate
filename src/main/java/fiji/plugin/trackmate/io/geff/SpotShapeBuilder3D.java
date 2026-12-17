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

import static fiji.plugin.trackmate.io.geff.TmGeffWriter.MESH_F_PROP;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.MESH_V_PROP;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.NAME_PROP;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.POLYGON_PROP;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.RADIUS_PROP_NAME;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.TRACKMATE_SPOT_ID_PROP;

import java.util.Optional;
import java.util.OptionalInt;

import org.litt.geff.bind.Construction.FromId;
import org.litt.geff.bind.Construction.FromProperty;
import org.litt.geff.bind.Construction.NodeConstructor;
import org.litt.geff.props.Maybe;

import fiji.plugin.trackmate.Spot;
import fiji.plugin.trackmate.SpotBase;
import fiji.plugin.trackmate.SpotCollection;
import fiji.plugin.trackmate.SpotMesh;

/**
 * The 3D spot builder: dispatches per spot between a mesh, a planar ROI and a
 * plain spot, based on which shape properties are present for the spot. Both
 * shape properties are always bound: the mapper synthesizes them as absent when
 * the file does not have them.
 */
public final class SpotShapeBuilder3D extends AbstractSpotBuilder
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
