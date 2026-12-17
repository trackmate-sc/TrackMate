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
import static fiji.plugin.trackmate.features.track.TrackIndexAnalyzer.TRACK_ID;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.GUI_STATE_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.LOG_ELEMENT_KEY;
import static fiji.plugin.trackmate.io.xml.TmXmlKeys.PLUGIN_VERSION_ATTRIBUTE_NAME;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import org.janelia.saalfeldlab.n5.Compression;
import org.janelia.saalfeldlab.n5.N5Writer;
import org.janelia.scicomp.n5.zstandard.ZstandardCompression;
import org.litt.geff.GeffMetadata;
import org.litt.geff.RelatedObjects;
import org.litt.geff.io.IoUtils;

import com.google.gson.JsonElement;

import fiji.plugin.trackmate.Logger;
import fiji.plugin.trackmate.Model;
import fiji.plugin.trackmate.Settings;
import fiji.plugin.trackmate.TrackMate;
import fiji.plugin.trackmate.detection.DetectionUtils;
import fiji.plugin.trackmate.gui.displaysettings.DisplaySettings;
import fiji.plugin.trackmate.gui.displaysettings.DisplaySettingsIO;
import fiji.plugin.trackmate.io.IOUtils;
import fiji.plugin.trackmate.io.json.FeatureModelIO;
import fiji.plugin.trackmate.io.json.SettingsIO;
import fiji.plugin.trackmate.util.TMUtils;

/**
 * Let's try to write a GEFF writer with Tobias' new writer and reader APIs.
 */
public class TmGeffWriter
{

	// Because we specify meshes. To check later.
	static final String GEFF_VERSION = "1.3.1";

	static final String TRACKMATE_SPOT_ID_PROP = "trackmate_spot_id";

	/** The GEFF conventional name for the radius property. */
	static final String RADIUS_PROP_NAME = "radius";

	static final String NAME_PROP = "name";

	static final String POLYGON_PROP = "polygon";

	static final String MESH_V_PROP = "mesh_vertices";

	static final String MESH_VN_PROP = "mesh_vertex_normals";

	static final String MESH_F_PROP = "mesh_triangles";

	/** Name of the sub-GEFF file that holds the track nodes (geffception). */
	static final String TRACK_GEFF_NAME = "tracks.geff";

	/**
	 * Features not in the general props, because they are the core node
	 * properties (written as {@code t}, {@code x}, {@code y}, {@code z} and the
	 * {@code sphere} shape), or because they are written as a dedicated node
	 * property mapped to the GEFF {@code lineage} track node prop
	 * ({@link TrackIndexAnalyzer#TRACK_ID}).
	 */
	static final Set< String > SKIP_PROPS = Set.of( FRAME, POSITION_X, POSITION_Y, POSITION_Z, RADIUS, TRACK_ID );

	private final String geffPath;

	private final GeffMetadata metadata;

	private final Map< String, Object > trackmateInfo;

	/**
	 * The spot properties writer configured by {@link #appendModel(Model)}.
	 */
	private SpotPropertiesWriter spots;

	/**
	 * The edge properties writer configured by {@link #appendModel(Model)},
	 * with a {@code null} writer if the model has no edges.
	 */
	private EdgePropertiesWriter edges;

	/**
	 * The track properties writer configured by {@link #appendModel(Model)},
	 * with a {@code null} writer if the model has no tracks.
	 */
	private TrackPropertiesWriter tracks;

	/** The metadata of the tracks sub-GEFF file, or {@code null}. */
	private GeffMetadata trackMetadata;

	/** The chunk size to use when writing the GEFF file. */
	private final int chunkSize;

	/**
	 * The logger to report what the writer does to the user. It is the one
	 * given by the caller, so that the writing progress is visible in the
	 * user's log window.
	 */
	private final Logger logger;

	/**
	 * The compression to use for writing the Zarr. Zstandard is used because
	 * its Zarr v3 codec configuration is spec-compliant and readable by other
	 * implementations (zarr-python), whereas the blosc configuration written
	 * by n5-zarr contains an n5-specific parameter ("nthreads") that
	 * zarr-python rejects.
	 */
	private final Compression compression = new ZstandardCompression();

	/**
	 * Creates a new writer that will write a GEFF file to the specified path (a
	 * Zarr container).
	 *
	 * @param zarrPath
	 *            the path to the GEFF file (a Zarr container).
	 */
	public TmGeffWriter( final String zarrPath )
	{
		this( zarrPath, Logger.VOID_LOGGER );
	}

	/**
	 * Creates a new writer that reports its progress to the specified logger.
	 *
	 * @param zarrPath
	 *            the path to the GEFF file (a Zarr container).
	 * @param logger
	 *            the logger to report the writing progress to.
	 */
	public TmGeffWriter( final String zarrPath, final Logger logger )
	{
		this( zarrPath, 8 * 1024, logger ); // 8 kiB
	}

	/**
	 * Creates a new writer with the specified chunk size.
	 *
	 * @param zarrPath
	 *            the path to the GEFF file (a Zarr container).
	 * @param chunkSize
	 *            the chunk size to use when writing the GEFF file.
	 */
	TmGeffWriter( final String zarrPath, final int chunkSize )
	{
		this( zarrPath, chunkSize, Logger.VOID_LOGGER );
	}

	TmGeffWriter( final String zarrPath, final int chunkSize, final Logger logger )
	{
		this.geffPath = zarrPath;
		this.chunkSize = chunkSize;
		this.logger = logger;
		this.metadata = new GeffMetadata( GEFF_VERSION, true );
		this.trackmateInfo = new HashMap<>();
		metadata.setExtra( Map.of( "trackmate", trackmateInfo ) );
		trackmateInfo.put( PLUGIN_VERSION_ATTRIBUTE_NAME, TrackMate.PLUGIN_NAME_VERSION );
	}

	/**
	 * The actual writing to disk is done by {@link #write()}.
	 *
	 * @param model
	 *            the model whose {@link SpotCollection} to serialize.
	 */
	public void appendModel( final Model model )
	{
		final boolean is2D = DetectionUtils.is2D( model );

		this.spots = new SpotPropertiesWriter( model, is2D );
		this.edges = new EdgePropertiesWriter( model, is2D, spots.spotToId );
		this.tracks = new TrackPropertiesWriter( model, is2D );

		/*
		 * Metadata: only property datasets are written by the
		 * GeffPropertyWriter; we have to build the GEFF metadata ourselves.
		 */
		GeffMetadataBuilder.buildMainMetadata( metadata, model, is2D, spots, edges, tracks );

		this.trackMetadata = tracks.hasTracks()
				? GeffMetadataBuilder.buildTrackMetadata( model, is2D, tracks.featureKeys, tracks.hasTrackRadius )
				: null;

		// Feature declarations, as in TmXmlWriter.
		trackmateInfo.put( "featureDeclarations", FeatureModelIO.toJsonTree( model.getFeatureModel() ) );
	}

	public void appendSettings( final Settings settings )
	{
		// All settings
		final JsonElement settingsJson = SettingsIO.toJsonTree( settings );
		trackmateInfo.put( "settings", settingsJson );

		// Path to the image
		String imagePathStr = TMUtils.getImagePathWithoutExtension( settings );
		if ( settings.imageFileName != null && !settings.imageFileName.isEmpty() )
			imagePathStr = imagePathStr + "." + settings.imageFileName.substring( settings.imageFileName.lastIndexOf( '.' ) + 1 );

		// Only session saves reference the image; the last-used-settings
		// file has no model. (Also avoids relativizing across drives.)
		if ( spots == null )
			return;

		final Path imagePath = Paths.get( imagePathStr ).toAbsolutePath().normalize();
		final Path savePath = Paths.get( geffPath ).toAbsolutePath().normalize();
		final String imageRelatedPath = imagePathFor( savePath.getParent(), imagePath );
		metadata.setRelatedObjects( new RelatedObjects().image( imageRelatedPath ) );
	}

	/**
	 * The path for an 'image' related object: relative to the GEFF
	 * directory when both share a root, absolute otherwise (Windows
	 * throws across roots); separators always '/'.
	 */
	static String imagePathFor( final Path saveDir, final Path imagePath )
	{
		final String path;
		if ( saveDir != null && saveDir.getRoot() != null && saveDir.getRoot().equals( imagePath.getRoot() ) )
			path = saveDir.relativize( imagePath ).toString();
		else
			path = imagePath.toString();
		return path.replace( '\\', '/' );
	}

	public void appendLog( final String log )
	{
		trackmateInfo.put( LOG_ELEMENT_KEY, log );
	}

	public void appendDisplaySettings( final DisplaySettings ds )
	{
		final JsonElement json = DisplaySettingsIO.toJsonTree( ds );
		trackmateInfo.put( "displaySettings", json );
	}

	public void appendGUIState( final String currentPanelIdentifier )
	{
		trackmateInfo.put( GUI_STATE_ELEMENT_KEY, currentPanelIdentifier );
	}

	/**
	 * Writes the model to the GEFF file at the path specified in the
	 * constructor.
	 * <p>
	 * A GEFF file is a directory-based Zarr store. Any content already
	 * present at the target path is removed before writing: otherwise a
	 * re-save would merge the new content with the stale one (e.g. the
	 * {@code edges} group of a previous save would resurrect deleted tracks
	 * in a model that now has none).
	 *
	 * @throws IOException
	 *             if an I/O error occurs.
	 */
	public void write() throws IOException
	{
		logger.log( "Writing the GEFF file " + geffPath + ".\n" );

		// Write to a temporary store first, so that a failed write leaves
		// the previous file untouched.
		final Path path = Paths.get( geffPath );
		final Path tmp = path.resolveSibling( path.getFileName().toString() + ".tmp" );
		logger.log( "Writing to a temporary store first: " + tmp + "\n" );
		IOUtils.deleteRecursively( tmp );
		writeStore( tmp.toString() );

		IOUtils.deleteRecursively( path );
		Files.move( tmp, path );
		logger.log( "GEFF file written.\n" );
	}

	/**
	 * Writes the whole GEFF store (properties, metadata, track sub-file) to
	 * the specified path.
	 */
	private void writeStore( final String path ) throws IOException
	{
		try (final N5Writer n5 = IoUtils.createZarrWriter( path ))
		{
			if ( spots != null )
				spots.writer.write( n5, compression, chunkSize );
			if ( edges != null && edges.writer != null )
				edges.writer.write( n5, compression, chunkSize );
		}

		// Metadata.
		GeffMetadata.writeToZarr( metadata, path );

		// Track sub-GEFF file (geffception), one node per track.
		if ( tracks != null && tracks.writer != null )
		{
			final String trackGeffPath = Paths.get( path, TRACK_GEFF_NAME ).toString();
			try (final N5Writer trackN5 = IoUtils.createZarrWriter( trackGeffPath ))
			{
				tracks.writer.write( trackN5, compression, chunkSize );
			}
			GeffMetadata.writeToZarr( trackMetadata, trackGeffPath );
		}
	}
}
