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

package fiji.plugin.trackmate.util;

import java.awt.event.WindowEvent;
import java.awt.event.WindowListener;
import java.util.function.BooleanSupplier;

import ij.gui.ImageWindow;

/**
 * Intercepts the ImageJ window closing event and prevents the image from being
 * closed when the user clicks on the close button. Then asks for confirmation.
 */
public class ImpCloseWindowListener implements WindowListener
{
	
	/**
	 * Adds a listener to the given ImageWindow that intercepts the close event
	 * and asks for confirmation before closing the window. If the user
	 * confirms, the window is closed and the onClosed runnable is executed.
	 * 
	 * @param window
	 *            the ImageWindow to wrap.
	 * @param confirmClose
	 *            a BooleanSupplier that returns true if the window should be
	 *            closed, false otherwise. It can be build from a JOptionPane or
	 *            any other confirmation dialog.
	 * @param onClosed
	 *            what to do when the window is closed. Can be null.
	 */
	public static void wrap( final ImageWindow window, final BooleanSupplier confirmClose, final Runnable onClosed )
	{
		new ImpCloseWindowListener( window, confirmClose, onClosed );
	}

	private final WindowListener nativeListener;

	private final Runnable onClosed;

	private final BooleanSupplier confirmClose;

	private ImpCloseWindowListener(
			final ImageWindow win,
			final BooleanSupplier confirmClose,
			final Runnable onClosed )
	{
		this.confirmClose = confirmClose;
		this.onClosed = onClosed;
		// Identify and remove IJ close listener
		WindowListener tmp = null;
		final WindowListener[] listeners = win.getWindowListeners();
		for ( final WindowListener listener : listeners )
		{
			if ( ImageWindow.class.isAssignableFrom( listener.getClass() ) )
			{
				tmp = listener;
				win.removeWindowListener( tmp );
				break;
			}
		}
		if ( tmp == null )
			throw new IllegalStateException( "Could not find native ImageWindow listener." );
		this.nativeListener = tmp;
		win.addWindowListener( this );
	}

	@Override
	public void windowOpened( final WindowEvent e )
	{
		nativeListener.windowOpened( e );
	}

	@Override
	public void windowClosing( final WindowEvent e )
	{
		if ( confirmClose.getAsBoolean() )
			nativeListener.windowClosing( e );
	}

	@Override
	public void windowClosed( final WindowEvent e )
	{
		nativeListener.windowClosed( e );
		if ( onClosed != null )
			onClosed.run();
	}

	@Override
	public void windowIconified( final WindowEvent e )
	{
		nativeListener.windowIconified( e );
	}

	@Override
	public void windowDeiconified( final WindowEvent e )
	{
		nativeListener.windowDeiconified( e );
	}

	@Override
	public void windowActivated( final WindowEvent e )
	{
		nativeListener.windowActivated( e );
	}

	@Override
	public void windowDeactivated( final WindowEvent e )
	{
		nativeListener.windowDeactivated( e );
	}
}
