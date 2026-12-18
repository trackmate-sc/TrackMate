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
package fiji.plugin.trackmate.features;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

import fiji.plugin.trackmate.SpotBase;
import fiji.plugin.trackmate.features.edges.EdgeTimeLocationAnalyzer;
import fiji.plugin.trackmate.features.spot.Spot2DShapeAnalyzer;
import fiji.plugin.trackmate.features.spot.Spot2DShapeAnalyzerFactory;
import fiji.plugin.trackmate.features.track.TrackDurationAnalyzer;
import net.imglib2.type.numeric.real.FloatType;

public class AnalyzerWorkerCountTest
{
	@Test
	public void defaultAnalyzersAlwaysHaveAWorker()
	{
		if ( Boolean.getBoolean( "trackmate.test.singleCpu" ) )
			assertEquals( 1, Runtime.getRuntime().availableProcessors() );

		assertTrue( new EdgeTimeLocationAnalyzer().getNumThreads() > 0 );
		assertTrue( new TrackDurationAnalyzer().getNumThreads() > 0 );

		final Spot2DShapeAnalyzer< FloatType > analyzer = new Spot2DShapeAnalyzer<>( true );
		final SpotBase spot = new SpotBase( 0, 0, 0, 2, 1 );
		analyzer.process( List.of( spot ) );
		assertEquals( 4 * Math.PI, spot.getFeature( Spot2DShapeAnalyzerFactory.AREA ), 0. );
	}
}
