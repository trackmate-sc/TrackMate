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

import java.awt.Rectangle;
import java.awt.event.ActionEvent;

import org.scijava.ui.behaviour.util.AbstractNamedAction;

import fiji.plugin.trackmate.visualization.trackscheme.TrackSchemeGraphComponent;

public class PanAction extends AbstractNamedAction
{

	private static final long serialVersionUID = 1L;

	private final int amountx;

	private final int amounty;

	private final TrackSchemeGraphComponent graphComponent;

	public PanAction( final String name, final int amountx, final int amounty, final TrackSchemeGraphComponent graphComponent )
	{
		super( name );
		this.graphComponent = graphComponent;
		this.amountx = amountx;
		this.amounty = amounty;
	}

	@Override
	public void actionPerformed( final ActionEvent e )
	{
		final Rectangle r = graphComponent.getViewport().getViewRect();
		final int right = r.x + ( ( amountx < 0 ) ? 0 : r.width ) + amountx;
		final int bottom = r.y + ( ( amounty < 0 ) ? 0 : r.height ) + amounty;
		graphComponent.getGraphControl().scrollRectToVisible( new Rectangle( right, bottom, 0, 0 ) );
	}
}
