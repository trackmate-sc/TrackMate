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

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Base class for GEFF tests. Sets up the native library path for blosc before
 * any test code runs, covering all platforms and environments (Eclipse, Maven,
 * CI) without requiring manual run configuration.
 * <p>
 * NB: JNA resolves (and caches the failure of) a native library at its first
 * use in the JVM, so this base class only guarantees correct setup for tests
 * running after its static initializer. Should another test class use blosc
 * before any GEFF test is loaded, the path fix would come too late.
 */
public abstract class GeffTestBase
{
	static
	{
		setupJnaLibraryPath();
	}

	/**
	 * Appends common blosc installation directories to
	 * {@code jna.library.path} so JNA can find {@code libblosc} regardless of
	 * the execution environment.
	 * <p>
	 * Priority order matters: more specific paths (Apple Silicon Homebrew) come
	 * before more generic ones so the correct architecture is always preferred.
	 */
	private static void setupJnaLibraryPath()
	{
		final String[] candidates = {
				"/opt/homebrew/lib", // macOS Apple Silicon (Homebrew)
				"/usr/local/lib", // macOS Intel (Homebrew) or manual install
				"/usr/lib", // Linux generic
				"/usr/lib/x86_64-linux-gnu", // Ubuntu / Debian x86_64
				"/usr/lib/aarch64-linux-gnu", // Ubuntu / Debian ARM64
		};

		// Start from whatever is already set (e.g. by Maven Surefire -D flags)
		final String existing = System.getProperty( "jna.library.path", "" );
		final List< String > paths = new ArrayList<>(
				Arrays.asList( existing.split( File.pathSeparator ) ) );
		paths.removeIf( String::isEmpty );

		for ( final String candidate : candidates )
		{
			final File dir = new File( candidate );
			if ( dir.isDirectory() && !paths.contains( candidate ) )
				paths.add( candidate );
		}

		System.setProperty( "jna.library.path", String.join( File.pathSeparator, paths ) );
	}
}
