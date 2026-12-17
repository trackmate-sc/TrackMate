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
package fiji.plugin.trackmate.visualization.ui;

import org.scijava.ui.behaviour.io.gui.CommandDescriptionProvider.Scope;

import fiji.plugin.trackmate.visualization.hyperstack.HyperStackDisplayer;

public interface KeyConfigContexts
{

	/**
	 * The scope of the TrackMate app.
	 */
	Scope KEY_CONFIG_SCOPE = new Scope( "TrackMate" );

	/**
	 * The action or behaviour applies to the whole app.
	 */
	String TRACKMATE = "trackmate";

	/**
	 * The action or behaviour applies to the {@link HyperStackDisplayer} view
	 * (the main view).
	 */
	String HYPERSTACK_DISPLAYER = "main-view";

	/**
	 * The action or behaviour applies to TrackScheme views.
	 */
	String TRACKSCHEME = "trackscheme";

	/**
	 * The action or behaviour applies to the all spot table views.
	 */
	String ALL_SPOTS_TABLE = "all-spots-table";

	/**
	 * The action or behaviour applies to the track table views.
	 */
	String TRACK_TABLE = "track-table";

	/**
	 * The action or behaviour applies to the BVV views.
	 */
	String BIGVOLUMEVIEWER = "3d-view";

}
