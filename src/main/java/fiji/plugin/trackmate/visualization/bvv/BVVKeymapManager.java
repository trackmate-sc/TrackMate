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
package fiji.plugin.trackmate.visualization.bvv;

import java.io.File;

import org.scijava.Context;
import org.scijava.ui.behaviour.io.gui.CommandDescriptionsBuilder;

import bdv.ui.keymap.KeymapManager;
import fiji.plugin.trackmate.util.TMUtils;

/**
 * Keymap manager for BigVolumeViewer (BVV) actions in TrackMate.
 * <p>
 * This manager is separate from the global TrackMate keymap and handles
 * BVV-specific key bindings (navigation, rotation, zoom, etc.).
 * It uses its own subdirectory to avoid conflicts with other keymap managers.
 */
public class BVVKeymapManager extends KeymapManager
{

	private static final String KEYMAP_HOME = new File(
			new File( System.getProperty( "user.home" ), ".trackmate" ), "bvv"
	).getAbsolutePath();

	public BVVKeymapManager()
	{
		super( KEYMAP_HOME );
	}

	@Override
	public synchronized void discoverCommandDescriptions()
	{
		final CommandDescriptionsBuilder builder = new CommandDescriptionsBuilder();
		final Context context = TMUtils.getContext();
		context.inject( builder );
		// Discover BVV-specific command descriptions
		builder.discoverProviders(
				bvv.core.KeyConfigScopes.BIGVOLUMEVIEWER,
				bdv.KeyConfigScopes.BIGDATAVIEWER );
		setCommandDescriptions( builder.build() );
	}
}
