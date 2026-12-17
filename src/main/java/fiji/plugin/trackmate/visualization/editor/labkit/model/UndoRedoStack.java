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

import java.util.ArrayDeque;
import java.util.Deque;

import net.imglib2.Interval;
import net.imglib2.RandomAccessibleInterval;
import net.imglib2.img.Img;
import net.imglib2.type.numeric.integer.UnsignedIntType;
import net.imglib2.util.ImgUtil;
import net.imglib2.util.Intervals;
import net.imglib2.util.Util;
import net.imglib2.view.Views;

/**
 * Manages undo/redo history for label editing operations.
 */
public class UndoRedoStack
{
	private final Deque< UndoableCommand > undoStack = new ArrayDeque<>();

	private final Deque< UndoableCommand > redoStack = new ArrayDeque<>();

	private final int maxSize;

	private final TMImageLabelingModel model;

	/**
	 * Snapshot of the index image before painting, used to store state of the
	 * labeling before an edit.
	 */
	private RandomAccessibleInterval< UnsignedIntType > snapshot;

	private int currentFrame = -1;

	/**
	 * Creates a new UndoRedoStack, set to operate on the specified model, with
	 * the specified maximum size.
	 *
	 * @param model
	 *            the model to operate on.
	 * @param maxSize
	 *            the maximum number of commands to keep in history.
	 */
	public UndoRedoStack( final TMImageLabelingModel model, final int maxSize )
	{
		this.model = model;
		this.maxSize = maxSize;
	}

	/**
	 * Creates a new UndoRedoStack for the specified model, with a default
	 * maximum size of 50 commands.
	 *
	 * @param model
	 *            the model to operate on.
	 */
	public UndoRedoStack( final TMImageLabelingModel model )
	{
		this( model, 50 );
	}

	/**
	 * Starts an undo operation.
	 * <p>
	 * This method <b>must</b> be called before any edit operation is performed,
	 * to capture the state of the labeling before the edit. After the edit is
	 * performed, call {@link #setUndoPoint(Interval)} to record the
	 * edit operation.
	 *
	 * @param frame
	 *            the time point of the labeling on which the edit operation is
	 *            performed.
	 */
	public void startUndo( final int frame )
	{
		if ( currentFrame >= 0 )
			throw new IllegalStateException( "UndoRedoStack: startUndo called before previous undo operation was completed. Call setUndoPoint after performing the edit operation." );
		snapshot( frame );
	}

	/**
	 * Records an undo point after an edit operation is performed.
	 * <p>
	 * This method <b>must</b> be called after an edit operation is performed,
	 * to record the state of the labeling after the edit. The region parameter
	 * specifies the region of the labeling that was affected by the edit.
	 *
	 * @param region
	 *            the region of the labeling that was affected by the edit.
	 */
	public void setUndoPoint( final Interval region )
	{
		final UndoableCommand current = new UndoableCommand( getFrame( currentFrame ), region, currentFrame );
		current.captureBefore( snapshot );
		current.captureAfter( getFrame( currentFrame ) );
		push( current );
		currentFrame = -1;
	}

	private void push( final UndoableCommand command )
	{
		redoStack.clear();
		if ( undoStack.size() >= maxSize )
			undoStack.removeFirst();

		undoStack.addLast( command );
	}

	/**
	 * Undo the last operation.
	 *
	 * @return the region affected by the undo, or <code>null</code> if nothing
	 *         was undone. The last dimension of the returned interval is the
	 *         time point of the labeling on which the undo operation was
	 *         performed.
	 */
	public Interval undo()
	{
		if ( undoStack.isEmpty() )
			return null;

		final UndoableCommand command = undoStack.removeLast();
		command.restoreBefore( getFrame( command.frame ) );
		redoStack.addLast( command );
		model.dataChangedNotifier().notifyListeners( null );
		return Intervals.addDimension( command.region, command.frame, command.frame );
	}

	/**
	 * Redo the last undone operation.
	 *
	 * @return the region affected by the redo, or <code>null</code> if nothing
	 *         was redone. The last dimension of the returned interval is the
	 *         time point of the labeling on which the redo operation was
	 *         performed.
	 */
	public Interval redo()
	{
		if ( redoStack.isEmpty() )
			return null;

		final UndoableCommand command = redoStack.removeLast();
		command.restoreAfter( getFrame( command.frame ) );
		undoStack.addLast( command );
		model.dataChangedNotifier().notifyListeners( null );
		return Intervals.addDimension( command.region, command.frame, command.frame );
	}

	/**
	 * Returns whether undo is possible.
	 *
	 * @return {@code true} if there are commands to undo
	 */
	public boolean canUndo()
	{
		return !undoStack.isEmpty();
	}

	/**
	 * Returns whether redo is possible.
	 *
	 * @return {@code true} if there are commands to redo
	 */
	public boolean canRedo()
	{
		return !redoStack.isEmpty();
	}

	/**
	 * Clears all history.
	 */
	public void clear()
	{
		undoStack.clear();
		redoStack.clear();
	}

	private void snapshot( final int frame )
	{
		this.currentFrame = frame;
		final RandomAccessibleInterval< UnsignedIntType > current = getFrame( frame );
		if ( snapshot == null )
		{
			final Img< UnsignedIntType > img = Util.getArrayOrCellImgFactory( current, new UnsignedIntType() ).create( current );
			this.snapshot = img.view().translate( current.minAsLongArray() );
		}
		ImgUtil.copy( current, snapshot );
	}

	private RandomAccessibleInterval< UnsignedIntType > getFrame( final int frame )
	{
		@SuppressWarnings( "unchecked" )
		final RandomAccessibleInterval< UnsignedIntType > indexImg = ( RandomAccessibleInterval< UnsignedIntType > ) model.labeling().get().getIndexImg();
		if ( model.isTimeSeries() )
			return Views.hyperSlice( indexImg, indexImg.numDimensions() - 1, frame );
		return indexImg;
	}
}
