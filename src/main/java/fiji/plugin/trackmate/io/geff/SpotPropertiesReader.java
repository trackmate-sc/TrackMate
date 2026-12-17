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
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.MESH_VN_PROP;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.MESH_V_PROP;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.NAME_PROP;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.POLYGON_PROP;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.RADIUS_PROP_NAME;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.TRACKMATE_SPOT_ID_PROP;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import org.litt.geff.GeffException;
import org.litt.geff.GeffMetadata;
import org.litt.geff.bind.ElementCreator;
import org.litt.geff.props.GeffProperties;
import org.litt.geff.props.GeffProperty;
import org.litt.geff.props.Suppliers;

import fiji.plugin.trackmate.Logger;
import fiji.plugin.trackmate.Spot;
import fiji.plugin.trackmate.SpotCollection;
import gnu.trove.map.TIntObjectMap;
import gnu.trove.map.TObjectIntMap;
import gnu.trove.map.hash.TIntObjectHashMap;
import gnu.trove.map.hash.TObjectIntHashMap;
import net.imglib2.type.logic.BoolType;
import net.imglib2.type.numeric.RealType;
import net.imglib2.type.numeric.integer.UnsignedIntType;
import net.imglib2.type.numeric.real.DoubleType;

/**
 * Reads the node properties of the spots of a GEFF file into a
 * {@link SpotCollection}: it maps the file properties to the TrackMate
 * canonical names, builds the spots with the right builder, then puts back all
 * the non-bound properties as spot features.
 * <p>
 * The maps needed to read the rest of the file are exposed as fields: the GEFF
 * node id to spot map, and the spot to TrackMate track id map.
 */
final class SpotPropertiesReader
{

	/**
	 * Node properties consumed by the spot builders, or handled specially in
	 * the post-processing pass. All other node properties are put back as spot
	 * features as-is.
	 */
	private static final Set< String > CONSUMED_PROPS = Set.of(
			"t", "x", "y", "z",
			RADIUS_PROP_NAME,
			TRACKMATE_SPOT_ID_PROP,
			NAME_PROP,
			POLYGON_PROP,
			MESH_V_PROP, MESH_VN_PROP, MESH_F_PROP );

	/**
	 * How the consumed node properties are used, to report to the user. The
	 * lineage property is added to this map at read time, as its name is
	 * dynamic.
	 */
	private static final Map< String, String > SPOT_ROLES = Map.ofEntries(
			Map.entry( "t", "read as the spot time" ),
			Map.entry( "x", "read as the spot X position" ),
			Map.entry( "y", "read as the spot Y position" ),
			Map.entry( "z", "read as the spot Z position" ),
			Map.entry( RADIUS_PROP_NAME, "read as the spot radius" ),
			Map.entry( TRACKMATE_SPOT_ID_PROP, "read as the TrackMate spot ID" ),
			Map.entry( NAME_PROP, "read as the spot name" ),
			Map.entry( POLYGON_PROP, "read as the spot polygon shape" ),
			Map.entry( MESH_V_PROP, "read as the spot mesh vertices" ),
			Map.entry( MESH_VN_PROP, "read as the spot mesh vertex normals" ),
			Map.entry( MESH_F_PROP, "read as the spot mesh triangles" ) );

	final TIntObjectMap< Spot > spotIdMap = new TIntObjectHashMap<>();

	/** The map from spots to their TrackMate track id, when known. */
	final TObjectIntMap< Spot > spotTrackIDMap = new TObjectIntHashMap<>();

	SpotPropertiesReader(
			final GeffProperties props,
			final GeffMetadata metadata,
			final boolean is2D,
			final SpotCollection spots,
			final Logger logger,
			final boolean isForeign ) throws GeffException
	{
		/*
		 * Map the properties of the file to the TrackMate-canonical names the
		 * builders expect. We try the display hints first, then heuristics on
		 * the axis names, then accept the GEFF-conventional literal names.
		 * TrackMate-specific properties that are missing are synthesized with
		 * sensible defaults. See {@link
		 * ForeignGeffFileMapper#mapCoreSpotProps(GeffProperties, boolean)}.
		 */
		ForeignGeffFileMapper.mapCoreSpotProps( props, metadata, is2D, logger, isForeign );

		final String trackIdProp = metadata.getTrackNodeProps() == null
				? null
				: metadata.getTrackNodeProps().get( "lineage" );

		final Map< String, String > roles = new HashMap<>( SPOT_ROLES );
		if ( trackIdProp != null )
			roles.put( trackIdProp, "read as the spot track id (lineage)" );
		reportProps( logger, "spot", props, roles, isForeign );

		final boolean hasPolygons = props.properties().containsKey( POLYGON_PROP );

		// Select the builder adapted to the content of the file. In 3D the
		// shape properties are always present (synthesized as absent when
		// missing by the mapper), so one builder dispatches per spot.
		final AbstractSpotBuilder builder;
		if ( is2D )
		{
			if ( hasPolygons )
				builder = new SpotRoiBuilder2D( spots );
			else
				builder = new SpotBaseBuilder2D( spots );
		}
		else
		{
			builder = new SpotShapeBuilder3D( spots );
		}

		createElements( builder, props );

		/*
		 * Post-processing pass: rebuild the maps we need for the graph (GEFF id
		 * -> spot; spot -> TrackMate track id), and put back all the features
		 * that are not bound in the builders.
		 */
		final List< Spot > spotList = builder.spots();
		// The GEFF id is normally stored as u8, but some writers use other
		// integer dtypes. Convert it to a common type before reading it,
		// so that the supplier below works for all of them.
		final IntSupplier idSupplier = Suppliers.asIntSupplier( props.id().convert( UnsignedIntType::new ) );
		final Supplier< OptionalInt > trackIdSupplier = ( trackIdProp == null )
				? null
				: Suppliers.asOptionalIntSupplier( props.properties().get( trackIdProp ) );

		for ( int i = 0; i < props.numElements(); i++ )
		{
			props.elementIndex().set( i );
			final Spot spot = spotList.get( i );

			// GEFF id -> spot.
			spotIdMap.put( idSupplier.getAsInt(), spot );

			// spot -> TrackMate track id.
			if ( trackIdSupplier != null )
			{
				final OptionalInt trackID = trackIdSupplier.get();
				if ( trackID.isPresent() )
					spotTrackIDMap.put( spot, trackID.getAsInt() );
			}

			// All the other properties become features.
			for ( final Map.Entry< String, GeffProperty< ? > > entry : props.properties().entrySet() )
			{
				final String key = entry.getKey();
				if ( CONSUMED_PROPS.contains( key ) )
					continue;
				if ( trackIdProp != null && trackIdProp.equals( key ) )
					continue;
				final GeffProperty< ? > prop = entry.getValue();
				final Double value = asFeatureValue( prop );
				if ( value != null )
					spot.putFeature( key, value );
			}
		}
	}

	/**
	 * The value of the property at the current element index, as a TrackMate
	 * feature, or null when the property does not map to one: var-length
	 * properties, missing values, and non-numeric types. Booleans map to 0 and
	 * 1.
	 */
	static Double asFeatureValue( final GeffProperty< ? > prop )
	{
		if ( prop.isVarlength() )
			return null; // We do not know how to interpret it as a feature.
		if ( prop.isMissing() )
			return null; // Leave the feature unset, as in the XML format.
		if ( prop.type() instanceof BoolType )
			return Suppliers.asMaybeBooleanSupplier( prop ).get().get() ? Double.valueOf( 1. ) : Double.valueOf( 0. );
		if ( !( prop.type() instanceof RealType ) )
			return null; // Strings and other non-numeric types are not
							// features.
		return Double.valueOf( Suppliers.asDoubleSupplier( prop.convert( DoubleType::new ) ).getAsDouble() );
	}

	/**
	 * Logs once per property what will happen to it: consumed properties with
	 * the role they play (from the specified map), the others classified by
	 * type as features to import or skipped properties. The
	 * <code>objectName</code> is used in the messages ("spot", "edge",
	 * "track"). The informative messages are only logged for foreign files;
	 * for TrackMate files the routine report is omitted and only the error
	 * ones (var-length and string properties) are shown.
	 */
	static void reportProps(
			final Logger logger,
			final String objectName,
			final GeffProperties props,
			final Map< String, String > roles,
			final boolean isForeign )
	{
		for ( final Map.Entry< String, GeffProperty< ? > > entry : props.properties().entrySet() )
		{
			final String key = entry.getKey();
			final GeffProperty< ? > prop = entry.getValue();
			final String role = roles.get( key );
			if ( role != null )
			{
				if ( isForeign )
					logger.log( "Property '" + key + "' " + role + ".\n" );
				continue;
			}
			if ( prop.isVarlength() )
				logger.error( "Property '" + key + "' is var-length: not imported as a " + objectName + " feature.\n" );
			else if ( !( prop.type() instanceof BoolType ) && !( prop.type() instanceof RealType ) )
				logger.error( "Property '" + key + "' is a string: not imported as a " + objectName + " feature.\n" );
			else if ( isForeign )
				logger.log( "Property '" + key + "' imported as " + objectName + " feature"
						+ ( prop.type() instanceof BoolType ? " (0/1)" : "" ) + ".\n" );
		}
	}

	/**
	 * Creates all the elements of the specified properties with the annotation
	 * framework, wrapping the reflection exceptions it may throw into a
	 * {@link GeffException}.
	 */
	static void createElements( final Object builder, final GeffProperties props ) throws GeffException
	{
		try
		{
			final ElementCreator creator = ElementCreator.of( builder, props );
			for ( int i = 0; i < props.numElements(); i++ )
				creator.createElement( i );
		}
		catch ( final IllegalAccessException | NoSuchMethodException | GeffException e )
		{
			throw ( e instanceof GeffException )
					? ( GeffException ) e
					: new GeffException( e );
		}
	}
}
