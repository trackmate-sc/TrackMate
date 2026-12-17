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

import static fiji.plugin.trackmate.SpotCollection.VISIBILITY;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.NAME_PROP;

import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

import org.litt.geff.bind.Construction.FromId;
import org.litt.geff.bind.Construction.FromProperty;
import org.litt.geff.bind.Construction.NodeConstructor;

/*
 * Same annotation framework as for the spots. We only bind the properties
 * needed to fill the visibility and name maps; the feature values are
 * restored in the post-processing pass of {@link TrackPropertiesReader#readTracks}.
 */
public final class TrackBuilder
{

	private final Map< Integer, Boolean > visibility;

	private final Map< Integer, String > savedTrackNames;

	TrackBuilder( final Map< Integer, Boolean > visibility, final Map< Integer, String > savedTrackNames )
	{
		this.visibility = visibility;
		this.savedTrackNames = savedTrackNames;
	}

	@NodeConstructor
	public void addNode(
			@FromId final long id,
			@FromProperty( VISIBILITY ) final OptionalInt visibilityFlag,
			@FromProperty( NAME_PROP ) final Optional< String > name )
	{
		final int trackID = ( int ) id;
		// Tracks of foreign files without a visibility property are
		// visible by default.
		final boolean visible = !visibilityFlag.isPresent() || visibilityFlag.getAsInt() > 0;
		visibility.put( Integer.valueOf( trackID ), Boolean.valueOf( visible ) );
		if ( name.isPresent() )
			savedTrackNames.put( Integer.valueOf( trackID ), name.get() );
	}
}
