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
import static fiji.plugin.trackmate.Spot.POSITION_X;
import static fiji.plugin.trackmate.Spot.POSITION_Y;
import static fiji.plugin.trackmate.Spot.POSITION_Z;
import static fiji.plugin.trackmate.Spot.RADIUS;
import static fiji.plugin.trackmate.SpotCollection.VISIBILITY;
import static fiji.plugin.trackmate.features.track.TrackDurationAnalyzer.TRACK_START;
import static fiji.plugin.trackmate.features.track.TrackIndexAnalyzer.TRACK_ID;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.GEFF_VERSION;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.MESH_F_PROP;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.MESH_VN_PROP;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.MESH_V_PROP;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.NAME_PROP;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.POLYGON_PROP;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.RADIUS_PROP_NAME;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.SKIP_PROPS;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.TRACKMATE_SPOT_ID_PROP;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.litt.geff.GeffAxis;
import org.litt.geff.GeffDisplayHints;
import org.litt.geff.GeffMetadata;
import org.litt.geff.MeshMetadata;
import org.litt.geff.PropMetadata;

import fiji.plugin.trackmate.Dimension;
import fiji.plugin.trackmate.FeatureModel;
import fiji.plugin.trackmate.Model;
import fiji.plugin.trackmate.Spot;
import fiji.plugin.trackmate.features.FeatureUtils;
import fiji.plugin.trackmate.features.track.TrackLocationAnalyzer;
import fiji.plugin.trackmate.gui.displaysettings.DisplaySettings.TrackMateObject;

/**
 * Builds the GEFF metadata of the main GEFF file and of the tracks sub-GEFF
 * file, from a TrackMate model.
 */
final class GeffMetadataBuilder
{

	private GeffMetadataBuilder()
	{}

	/**
	 * Populates the metadata of the main GEFF file: the axes, the display
	 * hints, the node and edge properties metadata, the track node properties
	 * and the shape declarations.
	 */
	static void buildMainMetadata(
			final GeffMetadata metadata,
			final Model model,
			final boolean is2D,
			final SpotPropertiesWriter spots,
			final EdgePropertiesWriter edges,
			final TrackPropertiesWriter tracks )
	{
		final FeatureModel fm = model.getFeatureModel();
		final String spaceUnits = model.getSpaceUnits();
		final String timeUnits = model.getTimeUnits();
		final boolean hasRoi = spots.hasRoi;
		final boolean hasMesh = spots.hasMesh;

		metadata.setGeffAxes( axes( model, TrackMateObject.SPOTS, is2D, FRAME,
				is2D ? new String[] { POSITION_X, POSITION_Y } : new String[] { POSITION_X, POSITION_Y, POSITION_Z } ) );
		metadata.setDisplayHints( displayHints( is2D ) );

		// Node properties metadata.
		final Map< String, Boolean > isInt = fm.getSpotFeatureIsInt();
		final Map< String, PropMetadata > nodePropsMetadata = new LinkedHashMap<>();
		nodePropsMetadata.put( "t", new PropMetadata( "t", "uint32", false, timeUnits, Spot.FEATURE_NAMES.get( FRAME ), null ) );
		nodePropsMetadata.put( "x", new PropMetadata( "x", "float64", false, spaceUnits, Spot.FEATURE_NAMES.get( POSITION_X ), null ) );
		nodePropsMetadata.put( "y", new PropMetadata( "y", "float64", false, spaceUnits, Spot.FEATURE_NAMES.get( POSITION_Y ), null ) );
		if ( !is2D )
			nodePropsMetadata.put( "z", new PropMetadata( "z", "float64", false, spaceUnits, Spot.FEATURE_NAMES.get( POSITION_Z ), null ) );
		nodePropsMetadata.put( RADIUS_PROP_NAME, new PropMetadata( RADIUS_PROP_NAME, "float64", false, spaceUnits, Spot.FEATURE_NAMES.get( RADIUS ), "The radius of the spot" ) );
		nodePropsMetadata.put( TRACKMATE_SPOT_ID_PROP, new PropMetadata( TRACKMATE_SPOT_ID_PROP, "uint32", false, null, "TrackMate ID", "The TrackMate internal ID of spots" ) );
		if ( spots.hasNames )
			nodePropsMetadata.put( NAME_PROP, new PropMetadata( NAME_PROP, "str", false, null, "Spot name", "The name of the spot" ) );

		// Track ID, mapped to the GEFF 'lineage' track node prop. Only when
		// the model has tracks (the property would consist of only missing
		// values otherwise).
		if ( tracks.hasTracks() )
		{
			nodePropsMetadata.put( TRACK_ID, new PropMetadata( TRACK_ID, "uint32", false, null, "Track ID", "The TrackMate track ID of the spot" ) );
			metadata.setTrackNodeProps( Map.of( "lineage", TRACK_ID ) );
		}

		for ( final String feature : spots.featureKeys )
		{
			if ( SKIP_PROPS.contains( feature ) )
				continue;
			nodePropsMetadata.put( feature, propFor( feature, isInt, fm.getSpotFeatureDimensions(), fm.getSpotFeatureNames(), spaceUnits, timeUnits ) );
		}

		if ( hasRoi )
			nodePropsMetadata.put( POLYGON_PROP, new PropMetadata( POLYGON_PROP, "float64", true, spaceUnits, "Polygon", "Interleaved XY coordinates of the polygon vertices, relative to the spot center" ) );

		if ( hasMesh )
		{
			nodePropsMetadata.put( MESH_V_PROP, new PropMetadata( MESH_V_PROP, "float32", true, spaceUnits, "Mesh vertices", "Interleaved XYZ coordinates of the mesh vertices, relative to the spot center" ) );
			nodePropsMetadata.put( MESH_VN_PROP, new PropMetadata( MESH_VN_PROP, "float32", true, null, "Mesh vertex normals", "Interleaved XYZ coordinates of the mesh vertex normals" ) );
			nodePropsMetadata.put( MESH_F_PROP, new PropMetadata( MESH_F_PROP, "int64", true, null, "Mesh triangles", "Flattened indices of the mesh triangles" ) );
		}

		metadata.setNodePropsMetadata( nodePropsMetadata );

		// Edge properties metadata.
		final Map< String, PropMetadata > edgePropsMetadata = new LinkedHashMap<>();
		for ( final String feature : edges.featureKeys )
			edgePropsMetadata.put( feature, propFor( feature, fm.getEdgeFeatureIsInt(), fm.getEdgeFeatureDimensions(), fm.getEdgeFeatureNames(), spaceUnits, timeUnits ) );
		metadata.setEdgePropsMetadata( edgePropsMetadata );

		// Shape declarations: declare which node property holds the shapes,
		// as mandated by the GEFF specification.
		metadata.setSphere( RADIUS_PROP_NAME );
		if ( hasRoi )
			metadata.setPolygon( POLYGON_PROP );
		if ( hasMesh )
		{
			final MeshMetadata meshMetadata = new MeshMetadata( MESH_V_PROP, MESH_F_PROP, MESH_VN_PROP, null );
			meshMetadata.setVertexAxes( List.of( "x", "y", "z" ) );
			metadata.setMesh( meshMetadata );
		}
	}

	/**
	 * Builds the metadata of the tracks sub-GEFF file. It has one node per
	 * track, with the core properties {@code t} (the track start), {@code x},
	 * {@code y}, and possibly {@code z} (the track location), the {@code
	 * radius} property derived from the excursion of the track, the
	 * {@code name} property, the {@code VISIBILITY} property, and the other
	 * track features. There are no edges in this file.
	 *
	 * @param model
	 *            the model the properties come from.
	 * @param is2D
	 *            whether the model is 2D (no {@code z} axis).
	 * @param trackFeatureKeys
	 *            the track features present somewhere in the model, that are
	 *            not written as core properties.
	 * @param hasTrackRadius
	 *            whether the {@code TRACK_MAX_DISTANCE_TRAVELED} feature is
	 *            present (the {@code radius} property is written).
	 * @return the {@link GeffMetadata} to write to the tracks sub-GEFF file.
	 */
	static GeffMetadata buildTrackMetadata(
			final Model model,
			final boolean is2D,
			final Set< String > trackFeatureKeys,
			final boolean hasTrackRadius )
	{
		final FeatureModel fm = model.getFeatureModel();
		final String spaceUnits = model.getSpaceUnits();
		final String timeUnits = model.getTimeUnits();

		final GeffMetadata trackMetadata = new GeffMetadata( GEFF_VERSION, true );

		// Axes. Same as for the spots, but over the track features.
		trackMetadata.setGeffAxes( axes( model, TrackMateObject.TRACKS, is2D, TRACK_START,
				is2D
						? new String[] { TrackLocationAnalyzer.X_LOCATION, TrackLocationAnalyzer.Y_LOCATION }
						: new String[] { TrackLocationAnalyzer.X_LOCATION, TrackLocationAnalyzer.Y_LOCATION, TrackLocationAnalyzer.Z_LOCATION } ) );
		trackMetadata.setDisplayHints( displayHints( is2D ) );

		// Node properties metadata.
		final Map< String, Boolean > isInt = fm.getTrackFeatureIsInt();
		final Map< String, PropMetadata > nodePropsMetadata = new LinkedHashMap<>();
		nodePropsMetadata.put( "t", new PropMetadata( "t", "uint32", false, timeUnits, fm.getTrackFeatureNames().get( TRACK_START ), null ) );
		nodePropsMetadata.put( "x", new PropMetadata( "x", "float64", false, spaceUnits, fm.getTrackFeatureNames().get( TrackLocationAnalyzer.X_LOCATION ), null ) );
		nodePropsMetadata.put( "y", new PropMetadata( "y", "float64", false, spaceUnits, fm.getTrackFeatureNames().get( TrackLocationAnalyzer.Y_LOCATION ), null ) );
		if ( !is2D )
			nodePropsMetadata.put( "z", new PropMetadata( "z", "float64", false, spaceUnits, fm.getTrackFeatureNames().get( TrackLocationAnalyzer.Z_LOCATION ), null ) );
		if ( hasTrackRadius )
			nodePropsMetadata.put( RADIUS_PROP_NAME, new PropMetadata( RADIUS_PROP_NAME, "float64", false, spaceUnits, "Radius", "The radius of excursion of the track" ) );
		nodePropsMetadata.put( VISIBILITY, new PropMetadata( VISIBILITY, "uint32", false, null, Spot.FEATURE_NAMES.get( VISIBILITY ), "Whether the track is visible in the display" ) );
		nodePropsMetadata.put( NAME_PROP, new PropMetadata( NAME_PROP, "str", false, null, "Track name", "The name of the track" ) );

		for ( final String feature : trackFeatureKeys )
			nodePropsMetadata.put( feature, propFor( feature, isInt, fm.getTrackFeatureDimensions(), fm.getTrackFeatureNames(), spaceUnits, timeUnits ) );

		trackMetadata.setNodePropsMetadata( nodePropsMetadata );

		return trackMetadata;
	}

	/**
	 * The time and space axes of the specified object in the model, using the
	 * GEFF conventional names 'x', 'y', 'z' and 't' (not the TrackMate feature
	 * keys), with their range.
	 */
	private static List< GeffAxis > axes(
			final Model model,
			final TrackMateObject object,
			final boolean is2D,
			final String timeFeature,
			final String[] spaceFeatures )
	{
		final String spaceUnits = model.getSpaceUnits();
		final String timeUnits = model.getTimeUnits();
		final List< GeffAxis > axes = new ArrayList<>();
		final double[] minMaxT = FeatureUtils.autoMinMax( model, object, timeFeature, false );
		axes.add( GeffAxis.createTimeAxis( "t", timeUnits, boundIfFinite( minMaxT[ 0 ] ), boundIfFinite( minMaxT[ 1 ] ) ) );
		for ( int i = 0; i < spaceFeatures.length; i++ )
		{
			final double[] minMax = FeatureUtils.autoMinMax( model, object, spaceFeatures[ i ], false );
			axes.add( GeffAxis.createSpaceAxis( "xyz".substring( i, i + 1 ), spaceUnits, boundIfFinite( minMax[ 0 ] ), boundIfFinite( minMax[ 1 ] ) ) );
		}
		return axes;
	}

	private static GeffDisplayHints displayHints( final boolean is2D )
	{
		final GeffDisplayHints displayHints = new GeffDisplayHints();
		displayHints.setDisplayHorizontal( "x" );
		displayHints.setDisplayVertical( "y" );
		displayHints.setDisplayTime( "t" );
		if ( !is2D )
			displayHints.setDisplayDepth( "z" );
		return displayHints;
	}

	/**
	 * The property metadata for the specified feature, taken from the feature
	 * model maps (int-ness, dimensions and name).
	 */
	private static PropMetadata propFor(
			final String feature,
			final Map< String, Boolean > isInt,
			final Map< String, Dimension > dimensions,
			final Map< String, String > names,
			final String spaceUnits,
			final String timeUnits )
	{
		final String dType = isInt.getOrDefault( feature, Boolean.FALSE ).booleanValue() ? "uint32" : "float64";
		final Dimension dimension = dimensions.get( feature );
		final String unit = ( dimension == null ) ? null : dimension.units( spaceUnits, timeUnits );
		return new PropMetadata( feature, dType, false, unit, names.get( feature ), null );
	}

	private static Double boundIfFinite( final double value )
	{
		return Double.isFinite( value ) ? Double.valueOf( value ) : null;
	}
}
