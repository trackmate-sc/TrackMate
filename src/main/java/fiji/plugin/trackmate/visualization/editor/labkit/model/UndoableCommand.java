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
package fiji.plugin.trackmate.visualization.editor.labkit.model;

import net.imglib2.Cursor;
import net.imglib2.Interval;
import net.imglib2.RandomAccessible;
import net.imglib2.RandomAccessibleInterval;
import net.imglib2.type.numeric.integer.UnsignedIntType;
import net.imglib2.util.Intervals;
import net.imglib2.view.Views;

/**
 * A command that stores before/after snapshots of label indices.
 * <p>
 * The command captures the pixel values in a region before and after an edit
 * operation (brush stroke or flood fill). Undo restores the before state, redo
 * restores the after state.
 */
public class UndoableCommand
{
	final Interval region;

	final int frame;

	private final int[] beforeValues;

	private final int[] afterValues;

	/**
	 * Creates a new LabelEditCommand for the specified region.
	 *
	 * @param indexImg
	 *            the live index image that will be modified by undo/redo
	 * @param region
	 *            the interval affected by the edit
	 * @param frame
	 */
	UndoableCommand( final RandomAccessible< UnsignedIntType > indexImg, final Interval region, final int frame )
	{
		this.region = region;
		this.frame = frame;
		this.beforeValues = new int[ ( int ) Intervals.numElements( region ) ];
		this.afterValues = new int[ beforeValues.length ];
	}

	/**
	 * Captures the current state of the index image as the "before" state. Must
	 * be called BEFORE applying the edit operation.
	 */
	void captureBefore( final RandomAccessible< UnsignedIntType > before )
	{
		captureState( before, beforeValues );
	}

	/**
	 * Captures the current state of the index image as the "after" state. Must
	 * be called AFTER applying the edit operation.
	 */
	void captureAfter( final RandomAccessible< UnsignedIntType > after )
	{
		captureState( after, afterValues );
	}

	/**
	 * Restores the before state to the specified index image.
	 *
	 * @param to
	 *            the index image to restore to
	 */
	void restoreBefore( final RandomAccessible< UnsignedIntType > to )
	{
		restoreState( to, beforeValues );
	}

	/**
	 * Restores the after state to the specified index image.
	 *
	 * @param to
	 *            the index image to restore to
	 */
	void restoreAfter( final RandomAccessible< UnsignedIntType > to )
	{
		restoreState( to, afterValues );
	}

	private final void captureState( final RandomAccessible< UnsignedIntType > from, final int[] values )
	{
		final RandomAccessibleInterval< UnsignedIntType > view = Views.interval( from, region );
		final Cursor< UnsignedIntType > cursor = Views.flatIterable( view ).cursor();
		int i = 0;
		while ( cursor.hasNext() )
			values[ i++ ] = cursor.next().getInteger();
	}

	private final void restoreState( final RandomAccessible< UnsignedIntType > to, final int[] values )
	{
		final RandomAccessibleInterval< UnsignedIntType > view = Views.interval( to, region );
		final Cursor< UnsignedIntType > cursor = Views.flatIterable( view ).cursor();
		int i = 0;
		while ( cursor.hasNext() )
			cursor.next().setInt( values[ i++ ] );
	}
}
