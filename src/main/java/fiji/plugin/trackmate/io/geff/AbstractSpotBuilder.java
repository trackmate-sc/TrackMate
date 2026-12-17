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

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

import org.litt.geff.props.Maybe;

import fiji.plugin.trackmate.Spot;
import fiji.plugin.trackmate.SpotBase;
import fiji.plugin.trackmate.SpotCollection;
import fiji.plugin.trackmate.SpotRoi;
import net.imglib2.mesh.Meshes;
import net.imglib2.mesh.impl.nio.BufferMesh;
import net.imglib2.mesh.impl.nio.BufferMesh.Triangles;
import net.imglib2.mesh.impl.nio.BufferMesh.Vertices;

/**
 * Base class for the spot builders: they are bound to the properties of the
 * file by the annotation framework, one method annotated with
 * {@link org.litt.geff.bind.Construction.NodeConstructor}, one parameter per
 * property. They only take care of instantiating the right spot class and
 * adding it to the collection; everything else (GEFF id mapping, other
 * features) is done in the post-processing pass of the spot reader.
 */
public abstract class AbstractSpotBuilder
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
	 * Returns the TrackMate spot ID to use: the one from the file when it is
	 * present, or a fresh one from the {@link SpotBase#IDcounter} otherwise
	 * (for foreign GEFF files without a spot-ID property).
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

	/**
	 * Builds a {@link SpotRoi} from the interleaved XY polygon vertices of the
	 * GEFF file, relative to the spot center.
	 */
	static SpotRoi buildRoi( final int id, final double[] p )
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
	static BufferMesh buildMesh2( final float[] v, final long[] f )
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
}
