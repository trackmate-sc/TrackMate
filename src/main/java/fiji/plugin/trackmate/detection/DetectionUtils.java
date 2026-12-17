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
package fiji.plugin.trackmate.detection;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;

import org.scijava.thread.ThreadService;

import fiji.plugin.trackmate.Logger;
import fiji.plugin.trackmate.Model;
import fiji.plugin.trackmate.Settings;
import fiji.plugin.trackmate.Spot;
import fiji.plugin.trackmate.SpotBase;
import fiji.plugin.trackmate.SpotCollection;
import fiji.plugin.trackmate.TrackMate;
import fiji.plugin.trackmate.detection.util.MedianFilter2D;
import fiji.plugin.trackmate.util.TMUtils;
import fiji.plugin.trackmate.util.Threads;
import ij.ImagePlus;
import net.imagej.ImgPlus;
import net.imagej.axis.Axes;
import net.imglib2.Cursor;
import net.imglib2.FinalInterval;
import net.imglib2.Interval;
import net.imglib2.Point;
import net.imglib2.RandomAccess;
import net.imglib2.RandomAccessible;
import net.imglib2.RandomAccessibleInterval;
import net.imglib2.algorithm.localextrema.LocalExtrema;
import net.imglib2.algorithm.localextrema.LocalExtrema.LocalNeighborhoodCheck;
import net.imglib2.algorithm.localextrema.RefinedPeak;
import net.imglib2.algorithm.localextrema.SubpixelLocalization;
import net.imglib2.algorithm.neighborhood.RectangleShape;
import net.imglib2.converter.RealFloatConverter;
import net.imglib2.img.Img;
import net.imglib2.img.ImgFactory;
import net.imglib2.img.array.ArrayCursor;
import net.imglib2.img.array.ArrayImg;
import net.imglib2.img.array.ArrayImgs;
import net.imglib2.img.basictypeaccess.array.FloatArray;
import net.imglib2.img.display.imagej.CalibrationUtils;
import net.imglib2.img.display.imagej.ImageJFunctions;
import net.imglib2.img.display.imagej.ImgPlusViews;
import net.imglib2.type.NativeType;
import net.imglib2.type.Type;
import net.imglib2.type.numeric.IntegerType;
import net.imglib2.type.numeric.RealType;
import net.imglib2.type.numeric.real.FloatType;
import net.imglib2.util.Intervals;
import net.imglib2.view.IntervalView;
import net.imglib2.view.Views;

public class DetectionUtils
{

	/**
	 * Creates a new {@link SpotCollection} from the specified label image.
	 * <p>
	 * This method is typically useful as a post-processing step after running a
	 * segmentation algorithm that returns a label image. The method requires
	 * more than just the label image, because it might be cropped or taken from
	 * a subset of frames of the original image. So the label image must be
	 * returned as a ImgPlus, to access info on the calibration and axes. This
	 * process can be multi-threaded, and can be canceled by the caller.
	 *
	 * @param <R>
	 *            the type of the label image.
	 * @param labels
	 *            the label image, where pixel values are object indices. Its
	 *            ImgPlus axes must be set properly, as the method uses them to
	 *            identify the X, Y, Z, channel and time axes, and to retrieve
	 *            the calibration: the scale of the X, Y and Z axes and the
	 *            frame interval give the spots their physical coordinates.
	 * @param interval
	 *            the interval of the original image the labels were computed
	 *            on, or null for the whole image. It must have one dimension
	 *            per axis of the label image, in the same order.
	 * @param simplifyContours
	 *            whether to simplify spot contours.
	 * @param smoothingScale
	 *            the smoothing scale for spot detection.
	 * @param numThreads
	 *            the number of threads to use for detection: frames are
	 *            processed in parallel, one thread per frame.
	 * @param isCanceled
	 *            a supplier polled before processing each frame: when it
	 *            returns true, the remaining frames are skipped and the spots
	 *            found so far are returned. May be null.
	 * @param logger
	 *            the logger to report detection progress to. May be null.
	 * @return a new SpotCollection with the spots found in the label image,
	 *         shifted to the coordinates of the original image. If the
	 *         detection was canceled, only the spots of the frames processed so
	 *         far are returned.
	 * @throws IllegalStateException
	 *             if the detection failed.
	 */
	public static < R extends IntegerType< R > & NativeType< R > > SpotCollection fromLabels(
			final ImgPlus< R > labels,
			final Interval interval,
			final boolean simplifyContours,
			final double smoothingScale,
			final int numThreads,
			final BooleanSupplier isCanceled,
			final Logger logger )
	{
		if ( interval != null && interval.numDimensions() != labels.numDimensions() )
			throw new IllegalArgumentException( "The interval has " + interval.numDimensions()
					+ " dimensions, but the label image has " + labels.numDimensions() + "." );

		final int xAxis = labels.dimensionIndex( Axes.X );
		final int yAxis = labels.dimensionIndex( Axes.Y );
		final int zAxis = labels.dimensionIndex( Axes.Z );
		final int tAxis = labels.dimensionIndex( Axes.TIME );
		final int numFrames = ( tAxis < 0 ) ? 1 : ( int ) labels.dimension( tAxis );
		final int t0 = ( interval != null && tAxis >= 0 ) ? ( int ) interval.min( tAxis ) : 0;

		final double[] calibration = TMUtils.getSpatialCalibration( labels );
		final double dt = ( tAxis < 0 ) ? 1. : labels.averageScale( tAxis );

		final double[] origin;
		if ( interval == null )
		{
			origin = null;
		}
		else
		{
			origin = new double[ 3 ];
			if ( xAxis >= 0 )
				origin[ 0 ] = interval.min( xAxis ) * calibration[ 0 ];
			if ( yAxis >= 0 )
				origin[ 1 ] = interval.min( yAxis ) * calibration[ 1 ];
			if ( zAxis >= 0 )
				origin[ 2 ] = interval.min( zAxis ) * calibration[ 2 ];
		}

		final int nSimultaneousFrames = Math.max( 1, Math.min( numThreads, numFrames ) );
		final ExecutorService executorService = Threads.newFixedThreadPool( nSimultaneousFrames );
		final List< Future< List< Spot > > > tasks = new ArrayList<>( numFrames );
		for ( int i = 0; i < numFrames; i++ )
		{
			final int it = i;
			final Callable< List< Spot > > callable = () -> {
				if ( isCanceled != null && isCanceled.getAsBoolean() )
					return null;
				return detectOneFrame( labels, it, calibration, simplifyContours, smoothingScale, origin );
			};
			tasks.add( executorService.submit( callable ) );
		}

		// Collect the results, in frame order, so that progress is monotonic.
		final SpotCollection spots = new SpotCollection();
		try
		{
			for ( int i = 0; i < numFrames; i++ )
			{
				final int frame = t0 + i;
				final List< Spot > spotsThisFrame = tasks.get( i ).get();
				if ( spotsThisFrame == null )
					continue; // Frame skipped: detection was canceled.
				spots.put( frame, spotsThisFrame );
				for ( final Spot spot : spotsThisFrame )
					spot.putFeature( Spot.POSITION_T, frame * dt );
				if ( logger != null )
					logger.setProgress( ( i + 1 ) / ( double ) numFrames );
			}
		}
		catch ( final InterruptedException e )
		{
			Thread.currentThread().interrupt();
			throw new IllegalStateException( "Detection of spots from the label image was interrupted.", e );
		}
		catch ( final ExecutionException e )
		{
			throw new IllegalStateException( "Failed to detect spots from the label image: " + e.getCause().getMessage(), e.getCause() );
		}
		finally
		{
			executorService.shutdown();
		}
		return spots;
	}

	/**
	 * Detects the spots of a single frame of the label image.
	 *
	 * @param <R>
	 *            the type of the label image.
	 * @param labels
	 *            the label image.
	 * @param t
	 *            the frame index, in the coordinate system of the label image.
	 * @param calibration
	 *            the spatial calibration as a double array of 3 elements (X, Y
	 *            and Z scale).
	 * @param simplifyContours
	 *            whether to simplify spot contours.
	 * @param smoothingScale
	 *            the smoothing scale for spot detection.
	 * @param origin
	 *            the physical origin of the labels in the original image, on
	 *            the spatial axes, or null for no shift.
	 * @return the spots found in this frame.
	 */
	private static < R extends IntegerType< R > & NativeType< R > > List< Spot > detectOneFrame(
			final ImgPlus< R > labels,
			final int t,
			final double[] calibration,
			final boolean simplifyContours,
			final double smoothingScale,
			final double[] origin )
	{
		// Label image for this frame.
		final RandomAccessibleInterval< R > frameImg = Views.zeroMin( DetectionUtils.prepareFrameImg( labels, 0, t ) );

		final LabelImageDetector< R > detector = new LabelImageDetector<>(
				frameImg,
				new FinalInterval( frameImg ),
				calibration,
				simplifyContours,
				smoothingScale );
		if ( !detector.checkInput() || !detector.process() )
			throw new IllegalStateException( "Failed to detect spots from the label image: " + detector.getErrorMessage() );
		final List< Spot > spotsThisFrame = detector.getResult();

		// Shift the spots.
		if ( origin != null )
			for ( final Spot spot : spotsThisFrame )
				spot.move( origin );
		return spotsThisFrame;
	}

	/**
	 * Preview a detection results.
	 * <p>
	 * This method returns immediately and execute the detection in a separate
	 * thread. It executes the detection in one frame only and writes the
	 * results in the specified model object.
	 *
	 * @param model
	 *            the model to write detection results in.
	 * @param settings
	 *            the settings to use for the image input and the ROI input.
	 * @param detectorFactory
	 *            the detector factory to use for detection.
	 * @param detectorSettings
	 *            the settings for the detection, specific to the detector
	 *            factory/
	 * @param frame
	 *            the frame (0-based) to execute the detection in.
	 * @param logger
	 *            a logger to write results and error messages to.
	 * @param buttonEnabler
	 *            a consumer that will receive <code>false</code> at the
	 *            beginning of the preview, and <code>true</code> at its end.
	 *            Can be used to disable GUI elements.
	 */
	public static final void preview(
			final Model model,
			final Settings settings,
			final SpotDetectorFactoryBase< ? > detectorFactory,
			final Map< String, Object > detectorSettings,
			final int frame,
			final Logger logger,
			final Consumer< Boolean > buttonEnabler )
	{
		buttonEnabler.accept( false );
		Threads.run("TrackMate preview detection thread", () ->
		{
			try
			{

				final Settings lSettings = new Settings( settings.imp );
				lSettings.tstart = frame;
				lSettings.tend = frame;
				settings.setRoi( settings.imp.getRoi() );

				lSettings.detectorFactory = detectorFactory;
				lSettings.detectorSettings = detectorSettings;

				final TrackMate trackmate = new TrackMate( lSettings );
				trackmate.getModel().setLogger( logger );

				final boolean detectionOk = trackmate.execDetection();
				if ( !detectionOk )
				{
					logger.error( trackmate.getErrorMessage() );
					return;
				}
				logger.log( "Found " + trackmate.getModel().getSpots().getNSpots( false ) + " spots." );

				// Wrap new spots in a list.
				final SpotCollection newspots = trackmate.getModel().getSpots();
				final Iterator< Spot > it = newspots.iterator( frame, false );
				final ArrayList< Spot > spotsToCopy = new ArrayList<>( newspots.getNSpots( frame, false ) );
				while ( it.hasNext() )
					spotsToCopy.add( it.next() );

				// Pass new spot list to model.
				model.getSpots().put( frame, spotsToCopy );
				// Make them visible
				for ( final Spot spot : spotsToCopy )
					spot.putFeature( SpotCollection.VISIBILITY, SpotCollection.ONE );

				// Generate event for listener to reflect changes.
				model.setSpots( model.getSpots(), true );
			}
			catch ( final Exception e )
			{
				logger.error( e.getMessage() );
				e.printStackTrace();
			}
			finally
			{
				buttonEnabler.accept( true );
			}
		} );
	}

	/**
	 * Returns <code>true</code> if the specified image is 2D. It can have
	 * multiple channels and multiple time-points; this method only looks at
	 * whether several Z-slices can be found.
	 *
	 * @param img
	 *            the image.
	 * @return <code>true</code> if the image is 2D, regardless of time and
	 *         channel.
	 */
	public static final boolean is2D( final ImgPlus< ? > img )
	{
		return img.dimensionIndex( Axes.Z ) < 0
				|| img.dimension( img.dimensionIndex( Axes.Z ) ) <= 1;
	}

	public static final boolean is2D( final ImagePlus imp )
	{
		return ( imp == null ) ? true : imp.getNSlices() <= 1;
	}

	public static final boolean is2D( final Model model )
	{
		final AtomicBoolean is2dFlag = new AtomicBoolean( true );
		// All spots, visible or not: a hidden 3D spot still makes the model 3D.
		model.getSpots().iterable( false ).forEach( spot -> {
			final double z = spot.getDoublePosition( 2 );
			// check with tolerance
			if ( Math.abs( z ) > 1e-10 )
			{
				is2dFlag.set( false );
				return;
			}
		} );
		return is2dFlag.get();
	}

	public static final boolean is2D( final TrackMate trackmate )
	{
		final ImagePlus imp = trackmate.getSettings().imp;
		if ( null == imp )
			return is2D( trackmate.getModel() );
		else
			return is2D( imp );
	}

	/**
	 * Creates a laplacian of gaussian (LoG) kernel tuned for blobs with a
	 * radius specified <b>using calibrated units</b>. The specified calibration
	 * is used to determine the dimensionality of the kernel and to map it on a
	 * pixel grid.
	 *
	 * @param radius
	 *            the blob radius (in image unit).
	 * @param nDims
	 *            the dimensionality of the desired kernel. Must be 1, 2 or 3.
	 * @param calibration
	 *            the pixel sizes, specified as <code>double[]</code> array.
	 * @return a new image containing the LoG kernel.
	 */
	public static final Img< FloatType > createLoGKernel( final double radius, final int nDims, final double[] calibration )
	{
		// Optimal sigma for LoG approach and dimensionality.
		final double sigma = radius / Math.sqrt( nDims );
		final double[] sigmaPixels = new double[ nDims ];
		for ( int i = 0; i < sigmaPixels.length; i++ )
		{
			sigmaPixels[ i ] = sigma / calibration[ i ];
		}

		final int n = sigmaPixels.length;
		final long[] sizes = new long[ n ];
		final long[] middle = new long[ n ];
		for ( int d = 0; d < n; ++d )
		{
			// From Tobias Gauss3
			final int hksizes = Math.max( 2, ( int ) ( 3 * sigmaPixels[ d ] + 0.5 ) + 1 );
			sizes[ d ] = 3 + 2 * hksizes;
			middle[ d ] = 1 + hksizes;

		}
		final ArrayImg< FloatType, FloatArray > kernel = ArrayImgs.floats( sizes );

		final ArrayCursor< FloatType > c = kernel.cursor();
		final long[] coords = new long[ nDims ];

		// Work in image coordinates
		while ( c.hasNext() )
		{
			c.fwd();
			c.localize( coords );

			double sumx2 = 0.;
			double mantissa = 0.;
			for ( int d = 0; d < coords.length; d++ )
			{
				final double x = calibration[ d ] * ( coords[ d ] - middle[ d ] );
				sumx2 += ( x * x );
				mantissa += 1. / sigmaPixels[ d ] / sigmaPixels[ d ] * ( x * x / sigma / sigma - 1 );
			}
			final double exponent = -sumx2 / 2. / sigma / sigma;

			/*
			 * LoG normalization factor, so that the filtered peak have the
			 * maximal value for spots that have the size this kernel is tuned
			 * to. With this value, the peak value will be of the same order of
			 * magnitude than the raw spot (if it has the right size). This
			 * value also ensures that if the image has its calibration changed,
			 * one will retrieve the same peak value than before scaling.
			 * However, I (JYT) could not derive the exact formula if the image
			 * is scaled differently across X, Y and Z.
			 */
			final double C = 1. / Math.PI / sigmaPixels[ 0 ] / sigmaPixels[ 0 ];

			c.get().setReal( -C * mantissa * Math.exp( exponent ) );
		}

		return kernel;
	}

	/**
	 * Copy an interval of the specified source image on a float image.
	 *
	 * @param img
	 *            the source image.
	 * @param interval
	 *            the interval in the source image to copy.
	 * @param factory
	 *            a factory used to build the float image.
	 * @return a new float Img. Careful: even if the specified interval does not
	 *         start at (0, 0), the new image will have its first pixel at
	 *         coordinates (0, 0).
	 * @param <T>
	 *            the pixel type of the input image.
	 */
	public static final < T extends RealType< T > > Img< FloatType > copyToFloatImg( final RandomAccessible< T > img, final Interval interval, final ImgFactory< FloatType > factory )
	{
		final Img< FloatType > output = factory.create( interval );
		final RandomAccess< T > in = Views.zeroMin( Views.interval( img, interval ) ).randomAccess();
		final Cursor< FloatType > out = output.cursor();
		final RealFloatConverter< T > c = new RealFloatConverter<>();

		while ( out.hasNext() )
		{
			out.fwd();
			in.setPosition( out );
			c.convert( in.get(), out.get() );
		}
		return output;
	}

	/**
	 * Returns a new {@link Interval}, built by squeezing out singleton
	 * dimensions from the specified interval.
	 *
	 * @param interval
	 *            the interval to squeeze.
	 * @return a new interval.
	 */
	public static final Interval squeeze( final Interval interval )
	{
		int nNonSingletonDimensions = 0;
		for ( int d = nNonSingletonDimensions; d < interval.numDimensions(); d++ )
		{
			if ( interval.dimension( d ) > 1 )
			{
				nNonSingletonDimensions++;
			}
		}

		final long[] min = new long[ nNonSingletonDimensions ];
		final long[] max = new long[ nNonSingletonDimensions ];
		int index = 0;
		for ( int d = 0; d < interval.numDimensions(); d++ )
		{
			if ( interval.dimension( d ) > 1 )
			{
				min[ index ] = interval.min( d );
				max[ index ] = interval.max( d );
				index++;
			}
		}
		return new FinalInterval( min, max );
	}

	/**
	 * Applies a simple 3x3 median filter to the target image.
	 *
	 * @param <R>
	 *            the pixel type in the image.
	 * @param image
	 *            the image to filter.
	 * @return the filtered image, as a new image, or <code>null</code> if there
	 *         was a problem during processing.
	 */
	public static final < R extends RealType< R > & NativeType< R > > Img< R > applyMedianFilter( final RandomAccessibleInterval< R > image )
	{
		final MedianFilter2D< R > medFilt = new MedianFilter2D<>( image, 1 );
		if ( !medFilt.checkInput() || !medFilt.process() )
		{ return null; }
		return medFilt.getResult();
	}

	public static final < T extends RealType< T > > List< Spot > findLocalMaxima(
			final RandomAccessibleInterval< T > source,
			final double threshold,
			final double[] calibration,
			final double radius,
			final boolean doSubPixelLocalization,
			final int nTasks )
	{
		/*
		 * Find maxima.
		 */

		final T val = source.getType().createVariable();
		val.setReal( threshold );
		final LocalNeighborhoodCheck< Point, T > localNeighborhoodCheck = new LocalExtrema.MaximumCheck<>( val );
		final IntervalView< T > dogWithBorder = Views.interval( Views.extendMirrorSingle( source ), Intervals.expand( source, 1 ) );
		final ThreadService threadService = TMUtils.getContext().getService( ThreadService.class );
		final ExecutorService es;
		if ( threadService == null )
			es = Threads.newCachedThreadPool();
		else
			es = threadService.getExecutorService();
		List< Point > peaks;
		try
		{
			peaks = LocalExtrema.findLocalExtrema(
					dogWithBorder,
					localNeighborhoodCheck,
					new RectangleShape( 1, true ),
					es,
					nTasks );
		}
		catch ( InterruptedException | ExecutionException e )
		{
			e.printStackTrace();
			peaks = Collections.emptyList();
		}

		if ( peaks.isEmpty() )
			return Collections.emptyList();

		final List< Spot > spots;
		if ( doSubPixelLocalization )
		{

			/*
			 * Sub-pixel localize them.
			 */

			final SubpixelLocalization< Point, T > spl = new SubpixelLocalization<>( source.numDimensions() );
			spl.setNumThreads( nTasks );
			spl.setReturnInvalidPeaks( true );
			spl.setCanMoveOutside( true );
			spl.setAllowMaximaTolerance( true );
			spl.setMaxNumMoves( 10 );
			final ArrayList< RefinedPeak< Point > > refined = spl.process( peaks, dogWithBorder, source );

			spots = new ArrayList<>( refined.size() );
			final RandomAccess< T > ra = source.randomAccess();

			/*
			 * Deal with different dimensionality manually. Profound comment:
			 * this is the proof that this part of the code is sloppy. ImgLib2
			 * is supposed to be dimension-generic. I just did not use properly
			 * here.
			 */

			if ( source.numDimensions() > 2 )
			{ // 3D
				for ( final RefinedPeak< Point > refinedPeak : refined )
				{
					ra.setPosition( refinedPeak.getOriginalPeak() );
					final double quality = ra.get().getRealDouble();
					final double x = refinedPeak.getDoublePosition( 0 ) * calibration[ 0 ];
					final double y = refinedPeak.getDoublePosition( 1 ) * calibration[ 1 ];
					final double z = refinedPeak.getDoublePosition( 2 ) * calibration[ 2 ];
					final Spot spot = new SpotBase( x, y, z, radius, quality );
					spots.add( spot );
				}
			}
			else if ( source.numDimensions() > 1 )
			{ // 2D
				final double z = 0;
				for ( final RefinedPeak< Point > refinedPeak : refined )
				{
					ra.setPosition( refinedPeak.getOriginalPeak() );
					final double quality = ra.get().getRealDouble();
					final double x = refinedPeak.getDoublePosition( 0 ) * calibration[ 0 ];
					final double y = refinedPeak.getDoublePosition( 1 ) * calibration[ 1 ];
					final Spot spot = new SpotBase( x, y, z, radius, quality );
					spots.add( spot );
				}
			}
			else
			{ // 1D
				final double z = 0;
				final double y = 0;
				for ( final RefinedPeak< Point > refinedPeak : refined )
				{
					ra.setPosition( refinedPeak.getOriginalPeak() );
					final double quality = ra.get().getRealDouble();
					final double x = refinedPeak.getDoublePosition( 0 ) * calibration[ 0 ];
					final Spot spot = new SpotBase( x, y, z, radius, quality );
					spots.add( spot );
				}

			}
		}
		else
		{
			spots = new ArrayList<>( peaks.size() );
			final RandomAccess< T > ra = source.randomAccess();
			if ( source.numDimensions() > 2 )
			{ // 3D
				for ( final Point peak : peaks )
				{
					ra.setPosition( peak );
					final double quality = ra.get().getRealDouble();
					final double x = peak.getDoublePosition( 0 ) * calibration[ 0 ];
					final double y = peak.getDoublePosition( 1 ) * calibration[ 1 ];
					final double z = peak.getDoublePosition( 2 ) * calibration[ 2 ];
					final Spot spot = new SpotBase( x, y, z, radius, quality );
					spots.add( spot );
				}
			}
			else if ( source.numDimensions() > 1 )
			{ // 2D
				final double z = 0;
				for ( final Point peak : peaks )
				{
					ra.setPosition( peak );
					final double quality = ra.get().getRealDouble();
					final double x = peak.getDoublePosition( 0 ) * calibration[ 0 ];
					final double y = peak.getDoublePosition( 1 ) * calibration[ 1 ];
					final Spot spot = new SpotBase( x, y, z, radius, quality );
					spots.add( spot );
				}
			}
			else
			{ // 1D
				final double z = 0;
				final double y = 0;
				for ( final Point peak : peaks )
				{
					ra.setPosition( peak );
					final double quality = ra.get().getRealDouble();
					final double x = peak.getDoublePosition( 0 ) * calibration[ 0 ];
					final Spot spot = new SpotBase( x, y, z, radius, quality );
					spots.add( spot );
				}
			}
		}

		return spots;
	}

	/**
	 * Return a view of the specified input image, at the specified channel
	 * (0-based) and the specified frame (0-based too).
	 *
	 * @param <T>
	 *            the type of the input image.
	 * @param img
	 *            the input image.
	 * @param channel
	 *            the channel to extract.
	 * @param frame
	 *            the frame to extract.
	 * @return a view of the input image.
	 */
	public static final < T extends Type< T > > RandomAccessibleInterval< T > prepareFrameImg(
			final ImgPlus< T > img,
			final int channel,
			final int frame )
	{
		final int tDim = img.dimensionIndex( Axes.TIME );
		final ImgPlus< T > singleTimePoint;
		if ( tDim < 0 )
			singleTimePoint = img;
		else
			singleTimePoint = ImgPlusViews.hyperSlice( img, tDim, frame );

		final int cDim = singleTimePoint.dimensionIndex( Axes.CHANNEL );
		final ImgPlus< T > singleChannel;
		if ( cDim < 0 )
			singleChannel = singleTimePoint;
		else
			singleChannel = ImgPlusViews.hyperSlice( singleTimePoint, cDim, channel );
		return singleChannel;
	}

	/**
	 * Normalize the pixel value of an image between 0 and 1.
	 *
	 * @param <T>
	 *            the type of pixels in the image. Must extend {@link RealType}.
	 * @param input
	 *            the input image (iterable).
	 */
	public static final < T extends RealType< T > > void normalize( final Iterable< T > input )
	{
		// Min & Max.
		double max = Double.NEGATIVE_INFINITY;
		double min = Double.POSITIVE_INFINITY;
		for ( final T d : input )
		{
			final double val = d.getRealDouble();
			if ( val > max )
				max = val;
			if ( val < min )
				min = val;
		}
		for ( final T d : input )
		{
			final double val = d.getRealDouble();
			d.setReal( ( val - min ) / ( max - min ) );
		}
	}

	/**
	 * Properly wraps an {@link ImgPlus} in a {@link ImagePlus}, ensuring that
	 * the dimensionality and the calibration of the output matches the input.
	 *
	 * @param img
	 *            the image to wrap.
	 * @return a new ImagePlus.
	 * @param <T>
	 *            the type of pixels in the image. Must extend {@link RealType}
	 *            and {@link NativeType}.
	 */
	public static < T extends RealType< T > & NativeType< T > > ImagePlus wrap( final ImgPlus< T > img )
	{
		final ImagePlus imp2 = ImageJFunctions.wrap( img, img.getName() );
		CalibrationUtils.copyCalibrationToImagePlus( img, imp2 );

		// Fix dimensionality
		final int zIndex = img.dimensionIndex( Axes.Z );
		final int cIndex = img.dimensionIndex( Axes.CHANNEL );
		final int tIndex = img.dimensionIndex( Axes.TIME );
		imp2.setDimensions(
				cIndex < 0 ? 1 : ( int ) img.dimension( cIndex ),
				zIndex < 0 ? 1 : ( int ) img.dimension( zIndex ),
				tIndex < 0 ? 1 : ( int ) img.dimension( tIndex ) );
		return imp2;
	}

	/**
	 * Splits the input image in a list of {@link ImagePlus}, one per
	 * time-point, including only one channel (or all channels if <code>c</code>
	 * is negative). If the input includes several channels, they are all
	 * included in the new image, and put as the last dimension.
	 *
	 * @param <T>
	 *            the type of the pixel in the input image.
	 * @param img
	 *            the input image.
	 * @param interval
	 *            the interval to crop the output in the input image. Must not
	 *            have a dimension for channels. Can be 2D or 3D to accommodate
	 *            the input image. If the interval contains time (min T and max
	 *            T to export), it must be in the last dimension of the
	 *            interval.
	 * @param c
	 *            the channel to extract (0-based). If negative, all channels
	 *            are included.
	 * @param namegen
	 *            a generator for the name of the output ImagePlus.
	 * @return a new list of ImagePlus.
	 */
	public static < T extends RealType< T > & NativeType< T > > List< ImagePlus > splitSingleTimePoints( final ImgPlus< T > img, final Interval interval, final int c, final Function< Long, String > namegen )
	{
		final int zIndex = img.dimensionIndex( Axes.Z );
		final int cIndex = img.dimensionIndex( Axes.CHANNEL );
		final Interval cropInterval;
		if ( zIndex < 0 )
		{
			// 2D
			if ( cIndex < 0 )
			{
				cropInterval = Intervals.createMinMax(
						interval.min( 0 ), interval.min( 1 ),
						interval.max( 0 ), interval.max( 1 ) );
			}
			else // 2D + C
			{
				if ( c < 0 )
				{
					// Include all channels
					cropInterval = Intervals.createMinMax(
							interval.min( 0 ), interval.min( 1 ), img.min( cIndex ),
							interval.max( 0 ), interval.max( 1 ), img.max( cIndex ) );
				}
				else
				{
					// Include specified channel only
					cropInterval = Intervals.createMinMax(
							interval.min( 0 ), interval.min( 1 ), c,
							interval.max( 0 ), interval.max( 1 ), c );
				}
			}
		}
		else
		{
			if ( cIndex < 0 )
			{
				cropInterval = Intervals.createMinMax(
						interval.min( 0 ), interval.min( 1 ), interval.min( 2 ),
						interval.max( 0 ), interval.max( 1 ), interval.max( 2 ) );
			}
			else
			{
				if ( c < 0 )
				{
					cropInterval = Intervals.createMinMax(
							interval.min( 0 ), interval.min( 1 ), interval.min( 2 ), img.min( cIndex ),
							interval.max( 0 ), interval.max( 1 ), interval.max( 2 ), img.max( cIndex ) );
				}
				else
				{
					cropInterval = Intervals.createMinMax(
							interval.min( 0 ), interval.min( 1 ), interval.min( 2 ), c,
							interval.max( 0 ), interval.max( 1 ), interval.max( 2 ), c );
				}
			}
		}

		final List< ImagePlus > imps = new ArrayList<>();
		final int timeIndex = img.dimensionIndex( Axes.TIME );
		if ( timeIndex < 0 )
		{
			// No time.
			final IntervalView< T > crop = Views.interval( img, cropInterval );
			final String name = nameGen.apply( 0l ) + ".tif";
			imps.add( ImageJFunctions.wrap( crop, name ) );
		}
		else
		{
			// In the interval, time is always the last.
			final long minT = interval.min( interval.numDimensions() - 1 );
			final long maxT = interval.max( interval.numDimensions() - 1 );
			for ( long t = minT; t <= maxT; t++ )
			{
				final ImgPlus< T > tpTCZ = ImgPlusViews.hyperSlice( img, timeIndex, t );

				// Put if necessary the channel axis as the last one (cellpose format)
				final int chanDim = tpTCZ.dimensionIndex( Axes.CHANNEL );
				ImgPlus< T > tp = tpTCZ;
				if ( chanDim > 1 )
				{
					tp = ImgPlusViews.moveAxis( tpTCZ, chanDim, tpTCZ.numDimensions() - 1 );
				}
				// possibly 2D or 3D with or without channel.
				final IntervalView< T > crop = Views.interval( tp, cropInterval );
				final String name = nameGen.apply( t ) + ".tif";
				imps.add( ImageJFunctions.wrap( crop, name ) );
			}
		}
		return imps;
	}

	/**
	 * Splits the input image in a list of {@link ImagePlus}, one per
	 * time-point. If the input includes several channels, they are all included
	 * in the new image, and put as the last dimension.
	 *
	 * @param <T>
	 *            the type of the pixel in the input image.
	 * @param img
	 *            the input image.
	 * @param interval
	 *            the interval to crop the output in the input image. Must not
	 *            have a dimension for channels. Can be 2D or 3D to accommodate
	 *            the input image. If the interval contains time (min T and max
	 *            T to export), it must be in the last dimension of the
	 *            interval.
	 * @param nameGen
	 *            a generator for the name of the output ImagePlus.
	 * @return a new list of ImagePlus.
	 */
	public static final < T extends RealType< T > & NativeType< T > > List< ImagePlus > splitSingleTimePoints(
			final ImgPlus< T > img,
			final Interval interval,
			final Function< Long, String > nameGen )
	{
		return splitSingleTimePoints( img, interval, -1, nameGen );
	}

	public static final Function< Long, String > nameGen = ( frame ) -> String.format( "img-t%d", frame );

}
