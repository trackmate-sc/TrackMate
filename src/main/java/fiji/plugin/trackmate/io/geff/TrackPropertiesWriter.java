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
import static fiji.plugin.trackmate.features.track.TrackDurationAnalyzer.TRACK_START;
import static fiji.plugin.trackmate.features.track.TrackIndexAnalyzer.TRACK_ID;
import static fiji.plugin.trackmate.features.track.TrackMotilityAnalyzer.TRACK_MAX_DISTANCE_TRAVELED;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.NAME_PROP;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.RADIUS_PROP_NAME;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.ToLongFunction;

import org.litt.geff.io.GeffPropertyWriter;
import org.litt.geff.props.ElementType;
import org.litt.geff.props.FunctionTypes.ToMaybeStringFunction;
import org.litt.geff.props.FunctionTypes.ToNullableDoubleFunction;
import org.litt.geff.props.FunctionTypes.ToNullableIntFunction;
import org.litt.geff.props.Maybe;

import fiji.plugin.trackmate.FeatureModel;
import fiji.plugin.trackmate.Model;
import fiji.plugin.trackmate.TrackModel;
import fiji.plugin.trackmate.features.track.TrackLocationAnalyzer;

/**
 * Registers the node properties of the tracks of a model on a
 * {@link GeffPropertyWriter}: the core properties (start time, location,
 * excursion radius, visibility and name) plus the other track features. The
 * node ids are the TrackMate track ids.
 * <p>
 * The registration happens in the constructor; the writer and the bits of
 * information needed to build the tracks GEFF metadata are exposed by the
 * fields.
 */
final class TrackPropertiesWriter
{

	/**
	 * The track writer, or {@code null} if the model has no tracks (the
	 * sub-GEFF file is not written at all in that case).
	 */
	final GeffPropertyWriter< Integer > writer;

	/** The track features that have an actual value in at least one track. */
	final Set< String > featureKeys;

	/** Whether the {@code radius} property is written. */
	final boolean hasTrackRadius;

	TrackPropertiesWriter( final Model model, final boolean is2D )
	{
		final FeatureModel fm = model.getFeatureModel();
		final TrackModel trackModel = model.getTrackModel();
		final List< Integer > trackIDList = new ArrayList<>( trackModel.trackIDs( false ) );

		if ( trackIDList.isEmpty() )
		{
			this.writer = null;
			this.featureKeys = Set.of();
			this.hasTrackRadius = false;
			return;
		}

		/*
		 * Determine the track features that have an actual value in at least
		 * one track. We skip the ones that are written as core properties (t,
		 * x, y, z), and the one that is repurposed as the excursion radius of
		 * the track node.
		 */
		final Set< String > trackFeatureKeys = new LinkedHashSet<>();
		for ( final Integer trackID : trackIDList )
			for ( final String feature : fm.getTrackFeatures() )
				if ( fm.getTrackFeature( trackID, feature ) != null )
					trackFeatureKeys.add( feature );
		trackFeatureKeys.remove( TRACK_ID );
		trackFeatureKeys.remove( TRACK_START );
		trackFeatureKeys.remove( TrackLocationAnalyzer.X_LOCATION );
		trackFeatureKeys.remove( TrackLocationAnalyzer.Y_LOCATION );
		trackFeatureKeys.remove( TrackLocationAnalyzer.Z_LOCATION );
		// Repurposed as the radius of the track node, so that we can
		// declare the sphere shape.
		trackFeatureKeys.remove( TRACK_MAX_DISTANCE_TRAVELED );
		final boolean hasTrackRadius = fm.getTrackFeatures().contains( TRACK_MAX_DISTANCE_TRAVELED );

		final GeffPropertyWriter< Integer > trackWriter = new GeffPropertyWriter<>( trackIDList, ElementType.NODE );

		// Ids: the track ids themselves.
		final ToLongFunction< Integer > trackIdAccessor = Integer::longValue;
		trackWriter.id( trackIdAccessor, "<u8" );

		// Core properties: time (track start) and position (track
		// location), with the GEFF conventional names. Possibly missing.
		final ToNullableIntFunction< Integer > tAccessor = id -> {
			final Double v = fm.getTrackFeature( id, TRACK_START );
			return ( v == null ) ? null : Integer.valueOf( v.intValue() );
		};
		trackWriter.add( "t", tAccessor );
		final ToNullableDoubleFunction< Integer > xAccessor = id -> fm.getTrackFeature( id, TrackLocationAnalyzer.X_LOCATION );
		trackWriter.add( "x", xAccessor );
		final ToNullableDoubleFunction< Integer > yAccessor = id -> fm.getTrackFeature( id, TrackLocationAnalyzer.Y_LOCATION );
		trackWriter.add( "y", yAccessor );
		if ( !is2D )
		{
			final ToNullableDoubleFunction< Integer > zAccessor = id -> fm.getTrackFeature( id, TrackLocationAnalyzer.Z_LOCATION );
			trackWriter.add( "z", zAccessor );
		}

		// Excursion radius: half of the max distance traveled, as in
		// TmXmlWriter. Possibly missing.
		if ( hasTrackRadius )
		{
			final ToNullableDoubleFunction< Integer > radiusAccessor = id -> {
				final Double r = fm.getTrackFeature( id, TRACK_MAX_DISTANCE_TRAVELED );
				return ( r == null ) ? null : Double.valueOf( r.doubleValue() / 2 );
			};
			trackWriter.add( RADIUS_PROP_NAME, radiusAccessor );
		}

		// Visibility and name.
		final ToNullableIntFunction< Integer > visibilityAccessor = id -> trackModel.isVisible( id ) ? 1 : 0;
		trackWriter.add( VISIBILITY, visibilityAccessor );
		final ToMaybeStringFunction< Integer > trackNameAccessor = id -> {
			final String n = trackModel.name( id );
			return ( n == null ) ? new Maybe.MaybeString() : new Maybe.MaybeString( n );
		};
		trackWriter.add( NAME_PROP, trackNameAccessor );

		// Other track features, possibly missing per track. Same lambda
		// pattern as for the spot and edge features.
		for ( final String feature : trackFeatureKeys )
		{
			final boolean isInt = fm.getTrackFeatureIsInt().getOrDefault( feature, Boolean.FALSE ).booleanValue();
			if ( isInt )
			{
				final ToNullableIntFunction< Integer > accessor = id -> trackFeatureAsInt( id, feature, fm );
				trackWriter.add( feature, accessor );
			}
			else
			{
				final ToNullableDoubleFunction< Integer > accessor = id -> trackFeatureAsDouble( id, feature, fm );
				trackWriter.add( feature, accessor );
			}
		}

		this.writer = trackWriter;
		this.featureKeys = trackFeatureKeys;
		this.hasTrackRadius = hasTrackRadius;
	}

	/** Whether the model has tracks, and a sub-GEFF file will be written. */
	boolean hasTracks()
	{
		return writer != null;
	}

	private static Integer trackFeatureAsInt( final Integer trackID, final String feature, final FeatureModel fm )
	{
		final Double v = fm.getTrackFeature( trackID, feature );
		return ( v == null ) ? null : Integer.valueOf( v.intValue() );
	}

	private static Double trackFeatureAsDouble( final Integer trackID, final String feature, final FeatureModel fm )
	{
		final Double v = fm.getTrackFeature( trackID, feature );
		return ( v == null ) ? null : Double.valueOf( v.doubleValue() );
	}
}
