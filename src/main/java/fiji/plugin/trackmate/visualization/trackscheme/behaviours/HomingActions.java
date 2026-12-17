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
package fiji.plugin.trackmate.visualization.trackscheme.behaviours;

import java.awt.event.ActionEvent;
import java.util.List;

import com.mxgraph.model.mxCell;
import com.mxgraph.model.mxICell;

import fiji.plugin.trackmate.Spot;
import fiji.plugin.trackmate.visualization.trackscheme.JGraphXAdapter;
import fiji.plugin.trackmate.visualization.trackscheme.TrackSchemeGraphComponent;

public class HomingActions
{

	/**
	 * Centers the view to the first cell in selection, sorted by frame number.
	 */
	public static class HomeAction extends AbstractTrackSchemeAction
	{

		private static final long serialVersionUID = 1L;

		private final TrackSchemeGraphComponent graphComponent;

		public HomeAction( final TrackSchemeGraphComponent graphComponent )
		{
			super( TrackSchemeActions.CENTER_ON_FIRST_SELECTED );
			this.graphComponent = graphComponent;
		}

		@Override
		public void actionPerformed( final ActionEvent e )
		{

			mxCell cell = null;
			final JGraphXAdapter graph = graphComponent.getGraph();
			final List< mxCell > vertices = getSelectionVertices( graph );
			if ( !vertices.isEmpty() )
			{
				int minFrame = Integer.MAX_VALUE;
				for ( final mxCell mxCell : vertices )
				{
					final int frame = graph.getSpotFor( mxCell ).getFeature( Spot.FRAME ).intValue();
					if ( frame < minFrame )
					{
						minFrame = frame;
						cell = mxCell;
					}
				}
			}
			else
			{
				final List< mxCell > edges = getSelectionEdges( graph );
				if ( !edges.isEmpty() )
				{
					int minFrame = Integer.MAX_VALUE;
					for ( final mxCell mxCell : edges )
					{
						final mxICell target = mxCell.getTarget();
						final int frame = graph.getSpotFor( target ).getFeature( Spot.FRAME ).intValue();
						if ( frame < minFrame )
						{
							minFrame = frame;
							cell = mxCell;
						}
					}
					cell = edges.get( edges.size() - 1 );
				}
				else
				{
					return;
				}
			}
			graphComponent.scrollCellToVisible( cell, true );
		}
	}

	/**
	 * Centers the view to the last cell in selection, sorted by frame number.
	 */
	public static class EndAction extends AbstractTrackSchemeAction
	{

		private static final long serialVersionUID = 1L;

		private final TrackSchemeGraphComponent graphComponent;

		public EndAction( final TrackSchemeGraphComponent graphComponent )
		{
			super( TrackSchemeActions.CENTER_ON_LAST_SELECTED );
			this.graphComponent = graphComponent;
		}

		@Override
		public void actionPerformed( final ActionEvent e )
		{
			mxCell cell = null;
			final JGraphXAdapter graph = graphComponent.getGraph();
			final List< mxCell > vertices = getSelectionVertices( graph );

			if ( !vertices.isEmpty() )
			{
				int maxFrame = Integer.MIN_VALUE;
				for ( final mxCell mxCell : vertices )
				{
					final int frame = graph.getSpotFor( mxCell ).getFeature( Spot.FRAME ).intValue();
					if ( frame > maxFrame )
					{
						maxFrame = frame;
						cell = mxCell;
					}
				}
			}
			else
			{
				final List< mxCell > edges = getSelectionEdges( graph );
				if ( !edges.isEmpty() )
				{
					int maxFrame = Integer.MIN_VALUE;
					for ( final mxCell mxCell : edges )
					{
						final mxICell target = mxCell.getTarget();
						final int frame = graph.getSpotFor( target ).getFeature( Spot.FRAME ).intValue();
						if ( frame > maxFrame )
						{
							maxFrame = frame;
							cell = mxCell;
						}
					}
					cell = edges.get( edges.size() - 1 );
				}
				else
				{
					return;
				}
			}
			graphComponent.scrollCellToVisible( cell, true );
		}
	}
}
