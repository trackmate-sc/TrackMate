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
package fiji.plugin.trackmate;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;

import org.jgrapht.Graphs;
import org.jgrapht.graph.DefaultWeightedEdge;
import org.jgrapht.graph.SimpleWeightedGraph;

import fiji.plugin.trackmate.features.FeatureFilter;
import fiji.plugin.trackmate.undo.UndoRedoStack;

/**
 * The model for the data managed by TrackMate.
 * <p>
 * This is a relatively large class, with a lot of public methods. This
 * complexity arose because this class handles data storage and manipulation,
 * through user manual editing and automatic processing. To avoid conflicting
 * accesses to the data, some specialized methods had to be created, hopefully
 * built in coherent sets.
 * </p>
 *
 * @author Jean-Yves Tinevez - 2010-2026
 */
public class Model
{

	/*
	 * CONSTANTS
	 */

	private static final boolean DEBUG = false;

	/*
	 * FIELDS
	 */

	// FEATURES

	private final FeatureModel featureModel;

	// TRACKS

	private final TrackModel trackModel;

	// SPOTS

	/** The spots managed by this model. */
	protected SpotCollection spots = new SpotCollection();

	// TRANSACTION MODEL

	/**
	 * Counter for the depth of nested transactions. Each call to beginUpdate
	 * increments this counter and each call to endUpdate decrements it. When
	 * the counter reaches 0, the transaction is closed and the respective
	 * events are fired. Initial value is 0.
	 */
	private int updateLevel = 0;

	private final HashSet< Spot > spotsAdded = new HashSet<>();

	private final HashSet< Spot > spotsRemoved = new HashSet<>();

	private final HashSet< Spot > spotsMoved = new HashSet<>();

	private final HashSet< Spot > spotsUpdated = new HashSet<>();

	/**
	 * Track IDs whose names were modified during the current transaction.
	 */
	private final HashSet< Integer > tracksNamedModified = new HashSet<>();

	/**
	 * The event cache. During a transaction, some modifications might trigger
	 * the need to fire a model change event. We want to fire these events only
	 * when the transaction closes (when the updateLevel reaches 0), so we store
	 * the event ID in this cache in the meantime. The event cache contains only
	 * the int IDs of the events listed in {@link ModelChangeEvent}, namely
	 * <ul>
	 * <li>{@link ModelChangeEvent#SPOTS_COMPUTED}
	 * <li>{@link ModelChangeEvent#TRACKS_COMPUTED}
	 * <li>{@link ModelChangeEvent#TRACKS_VISIBILITY_CHANGED}
	 * </ul>
	 * The {@link ModelChangeEvent#MODEL_MODIFIED} cannot be cached this way,
	 * for it needs to be configured with modification spot and edge targets, so
	 * it uses a different system (see {@link #flushUpdate()}).
	 */
	private final HashSet< Integer > eventCache = new HashSet<>();

	// OTHERS

	/** The logger to append processes messages. */
	private Logger logger = Logger.DEFAULT_LOGGER;

	private String spaceUnits = "pixels";

	private String timeUnits = "frames";

	// LISTENERS

	/**
	 * The list of listeners listening to model content change.
	 */
	Set< ModelChangeListener > modelChangeListeners = new LinkedHashSet<>();

	private final UndoRedoStack undoRedoStack;

	/*
	 * CONSTRUCTOR
	 */

	public Model()
	{
		this.featureModel = createFeatureModel();
		this.trackModel = createTrackModel();
		this.undoRedoStack = new UndoRedoStack( this ); // TODO
		addModelChangeListener( new SpotMeshSliceCacheInvalidator() );
	}

	/*
	 * HOOKS
	 */

	/**
	 * Instantiates a blank {@link TrackModel} to use whithin this model.
	 * <p>
	 * Subclassers can override this method to have the model work with their
	 * own subclass of {@link TrackModel}.
	 *
	 * @return a new instance of {@link TrackModel}.
	 */
	protected TrackModel createTrackModel()
	{
		return new TrackModel();
	}

	/**
	 * Instantiates a blank {@link FeatureModel} to use whithin this model.
	 * <p>
	 * Subclassers can override this method to have the model work with their
	 * own subclass of {@link FeatureModel}.
	 *
	 * @return a new instance of {@link FeatureModel}.
	 */
	protected FeatureModel createFeatureModel()
	{
		return new FeatureModel( this );
	}

	/*
	 * UTILS METHODS
	 */

	@Override
	public String toString()
	{
		final StringBuilder str = new StringBuilder();

		str.append( '\n' );
		if ( null == spots || spots.keySet().size() == 0 )
		{
			str.append( "No spots.\n" );
		}
		else
		{
			str.append( "Contains " + spots.getNSpots( false ) + " spots in total.\n" );
		}
		if ( spots.getNSpots( true ) == 0 )
		{
			str.append( "No filtered spots.\n" );
		}
		else
		{
			str.append( "Contains " + spots.getNSpots( true ) + " filtered spots.\n" );
		}

		str.append( '\n' );
		if ( trackModel.nTracks( false ) == 0 )
		{
			str.append( "No tracks.\n" );
		}
		else
		{
			str.append( "Contains " + trackModel.nTracks( false ) + " tracks in total.\n" );
		}
		if ( trackModel.nTracks( true ) == 0 )
		{
			str.append( "No filtered tracks.\n" );
		}
		else
		{
			str.append( "Contains " + trackModel.nTracks( true ) + " filtered tracks.\n" );
		}

		str.append( '\n' );
		str.append( "Physical units:\n  space units: " + spaceUnits + "\n  time units: " + timeUnits + '\n' );

		str.append( '\n' );
		str.append( featureModel.toString() );

		return str.toString();
	}

	/*
	 * DEAL WITH MODEL CHANGE LISTENER
	 */

	public void addModelChangeListener( final ModelChangeListener listener )
	{
		modelChangeListeners.add( listener );
	}

	public boolean removeModelChangeListener( final ModelChangeListener listener )
	{
		return modelChangeListeners.remove( listener );
	}

	public Set< ModelChangeListener > getModelChangeListener()
	{
		return modelChangeListeners;
	}

	/*
	 * PHYSICAL UNITS
	 */

	/**
	 * Sets the physical units for the quantities stored in this model.
	 *
	 * @param spaceUnits
	 *            the spatial units (e.g. μm).
	 * @param timeUnits
	 *            the time units (e.g. min).
	 */
	public void setPhysicalUnits( final String spaceUnits, final String timeUnits )
	{
		this.spaceUnits = spaceUnits;
		this.timeUnits = timeUnits;
	}

	/**
	 * Returns the spatial units for the quantities stored in this model.
	 *
	 * @return the spatial units.
	 */
	public String getSpaceUnits()
	{
		return spaceUnits;
	}

	/**
	 * Returns the time units for the quantities stored in this model.
	 *
	 * @return the time units.
	 */
	public String getTimeUnits()
	{
		return timeUnits;
	}

	/*
	 * GRAPH MODIFICATION
	 */

	public synchronized void beginUpdate()
	{
		updateLevel++;
		if ( DEBUG )
			System.out.println( "[TrackMateModel] #beginUpdate: increasing update level to " + updateLevel + "." );
	}

	public synchronized void endUpdate()
	{
		updateLevel--;
		if ( DEBUG )
			System.out.println( "[TrackMateModel] #endUpdate: decreasing update level to " + updateLevel + "." );
		if ( updateLevel == 0 )
		{
			if ( DEBUG )
				System.out.println( "[TrackMateModel] #endUpdate: update level is 0, calling flushUpdate()." );
			flushUpdate();
		}
	}

	/*
	 * TRACK METHODS: WE DELEGATE TO THE TRACK GRAPH MODEL
	 */

	/**
	 * Removes all the tracks from this model.
	 *
	 * @param doNotify
	 *            if <code>true</code>, model listeners will be notified with a
	 *            {@link ModelChangeEvent#TRACKS_COMPUTED} event.
	 */
	public void clearTracks( final boolean doNotify )
	{
		trackModel.clear();
		if ( doNotify )
		{
			final ModelChangeEvent event = new ModelChangeEvent( this, ModelChangeEvent.TRACKS_COMPUTED );
			for ( final ModelChangeListener listener : modelChangeListeners )
				listener.modelChanged( event );
		}
	}

	/**
	 * Returns the {@link TrackModel} that manages the tracks for this model.
	 *
	 * @return the track model.
	 */
	public TrackModel getTrackModel()
	{
		return trackModel;
	}

	/**
	 * Sets the tracks stored in this model in bulk.
	 * <p>
	 * Clears the tracks of this model and replace it by the tracks found by
	 * inspecting the specified graph. All new tracks found will be made visible
	 * and will be given a default name.
	 * <p>
	 *
	 * @param graph
	 *            the graph to parse for tracks.
	 * @param doNotify
	 *            if <code>true</code>, model listeners will be notified with a
	 *            {@link ModelChangeEvent#TRACKS_COMPUTED} event.
	 */
	public void setTracks( final SimpleWeightedGraph< Spot, DefaultWeightedEdge > graph, final boolean doNotify )
	{
		trackModel.setGraph( graph );
		if ( doNotify )
		{
			final ModelChangeEvent event = new ModelChangeEvent( this, ModelChangeEvent.TRACKS_COMPUTED );
			for ( final ModelChangeListener listener : modelChangeListeners )
				listener.modelChanged( event );
		}
	}

	/*
	 * GETTERS / SETTERS FOR SPOTS
	 */

	/**
	 * Returns the spot collection managed by this model.
	 *
	 * @return the spot collection managed by this model.
	 */
	public SpotCollection getSpots()
	{
		return spots;
	}

	/**
	 * Removes all the spots from this model.
	 *
	 * @param doNotify
	 *            if <code>true</code>, model listeners will be notified with a
	 *            {@link ModelChangeEvent#SPOTS_COMPUTED} event.
	 */
	public void clearSpots( final boolean doNotify )
	{
		spots.clear();
		if ( doNotify )
		{
			final ModelChangeEvent event = new ModelChangeEvent( this, ModelChangeEvent.SPOTS_COMPUTED );
			for ( final ModelChangeListener listener : modelChangeListeners )
				listener.modelChanged( event );
		}
	}

	/**
	 * Set the {@link SpotCollection} managed by this model.
	 *
	 * @param doNotify
	 *            if true, will file a {@link ModelChangeEvent#SPOTS_COMPUTED}
	 *            event.
	 * @param spots
	 *            the {@link SpotCollection} to set.
	 */
	public void setSpots( final SpotCollection spots, final boolean doNotify )
	{
		this.spots = spots;
		if ( doNotify )
		{
			final ModelChangeEvent event = new ModelChangeEvent( this, ModelChangeEvent.SPOTS_COMPUTED );
			for ( final ModelChangeListener listener : modelChangeListeners )
				listener.modelChanged( event );
		}
	}

	/**
	 * Filters the {@link SpotCollection} managed by this model with the
	 * {@link FeatureFilter}s specified.
	 *
	 * @param spotFilters
	 *            the {@link FeatureFilter} collection to use for filtering.
	 * @param doNotify
	 *            if true, will file a {@link ModelChangeEvent#SPOTS_FILTERED}
	 *            event.
	 */
	public void filterSpots( final Collection< FeatureFilter > spotFilters, final boolean doNotify )
	{
		spots.filter( spotFilters );
		if ( doNotify )
		{
			final ModelChangeEvent event = new ModelChangeEvent( this, ModelChangeEvent.SPOTS_FILTERED );
			for ( final ModelChangeListener listener : modelChangeListeners )
				listener.modelChanged( event );
		}

	}

	/**
	 * Notify the {@link ModelChangeListener}s of this model that feature values
	 * have been computed. This method serves as a manual trigger for this
	 * event.
	 */
	public void notifyFeaturesComputed()
	{
		final ModelChangeEvent event = new ModelChangeEvent( this, ModelChangeEvent.FEATURES_COMPUTED );
		for ( final ModelChangeListener listener : modelChangeListeners )
			listener.modelChanged( event );
	}

	/*
	 * LOGGER
	 */

	/**
	 * Set the logger that will receive the messages from the processes
	 * occurring within this trackmate.
	 *
	 * @param logger
	 *            the {@link Logger} to use.
	 */
	public void setLogger( final Logger logger )
	{
		this.logger = logger;
	}

	/**
	 * Return the logger currently set for this model.
	 *
	 * @return the {@link Logger} used.
	 */
	public Logger getLogger()
	{
		return logger;
	}

	/*
	 * FEATURES
	 */

	public FeatureModel getFeatureModel()
	{
		return featureModel;
	}

	/*
	 * MODEL CHANGE METHODS
	 */

	/**
	 * Moves a single spot from a frame to another, make it visible if it was
	 * not, then mark it for feature update. If the source spot could not be
	 * found in the source frame, nothing is done and <code>null</code> is
	 * returned.
	 * <p>
	 * For the model update to happen correctly and listeners to be notified
	 * properly, a call to this method must happen within a transaction, as in:
	 *
	 * <pre>
	 * model.beginUpdate();
	 * try {
	 * 	... // model modifications here
	 * } finally {
	 * 	model.endUpdate();
	 * }
	 * </pre>
	 *
	 * @param spotToMove
	 *            the spot to move
	 * @param fromFrame
	 *            the frame the spot originated from
	 * @param toFrame
	 *            the destination frame
	 * @return the spot that was moved, or <code>null</code> if it could not be
	 *         found in the source frame
	 */
	public synchronized Spot moveSpotFrom( final Spot spotToMove, final Integer fromFrame, final Integer toFrame )
	{
		final boolean ok = spots.remove( spotToMove, fromFrame );
		if ( !ok )
		{
			if ( DEBUG )
			{
				System.err.println( "[TrackMateModel] Could not find spot " + spotToMove + " in frame " + fromFrame );
			}
			return null;
		}
		spots.add( spotToMove, toFrame );
		if ( DEBUG )
		{
			System.out.println( "[TrackMateModel] Moving " + spotToMove + " from frame " + fromFrame + " to frame " + toFrame );
		}

		// Mark for update spot and edges
		trackModel.edgesModified.addAll( trackModel.edgesOf( spotToMove ) );
		spotsMoved.add( spotToMove );
		return spotToMove;
	}

	/**
	 * Adds a single spot to the collections managed by this model, mark it as
	 * visible, then update its features.
	 * <p>
	 * For the model update to happen correctly and listeners to be notified
	 * properly, a call to this method must happen within a transaction, as in:
	 *
	 * <pre>
	 * model.beginUpdate();
	 * try {
	 * 	... // model modifications here
	 * } finally {
	 * 	model.endUpdate();
	 * }
	 * </pre>
	 *
	 * @param spotToAdd
	 *            the spot to add.
	 * @param toFrame
	 *            the frame to add it to.
	 *
	 * @return the spot just added.
	 */
	public synchronized Spot addSpotTo( final Spot spotToAdd, final Integer toFrame )
	{
		spots.add( spotToAdd, toFrame );
		spotsAdded.add( spotToAdd ); // TRANSACTION
		if ( DEBUG )
		{
			System.out.println( "[TrackMateModel] Adding spot " + spotToAdd + " to frame " + toFrame );
		}
		trackModel.addSpot( spotToAdd );
		return spotToAdd;
	}

	/**
	 * Removes a single spot from the collections managed by this model. If the
	 * spot cannot be found, nothing is done and <code>null</code> is returned.
	 * <p>
	 * For the model update to happen correctly and listeners to be notified
	 * properly, a call to this method must happen within a transaction, as in:
	 *
	 * <pre>
	 * model.beginUpdate();
	 * try {
	 * 	... // model modifications here
	 * } finally {
	 * 	model.endUpdate();
	 * }
	 * </pre>
	 *
	 * @param spotToRemove
	 *            the spot to remove.
	 * @return the spot removed, or <code>null</code> if it could not be found.
	 */
	public synchronized Spot removeSpot( final Spot spotToRemove )
	{
		final int fromFrame = spotToRemove.getFeature( Spot.FRAME ).intValue();
		if ( spots.remove( spotToRemove, fromFrame ) )
		{
			spotsRemoved.add( spotToRemove ); // TRANSACTION
			if ( DEBUG )
				System.out.println( "[TrackMateModel] Removing spot " + spotToRemove + " from frame " + fromFrame );

			// Flag all tracks for undo before removing spot (may split tracks)
			undoRedoStack.flagAllTracksForUndo();
			trackModel.removeSpot( spotToRemove );
			// changes to edges will be caught automatically by the
			// TrackGraphModel
			return spotToRemove;
		}
		if ( DEBUG )
			System.err.println( "[TrackMateModel] The spot " + spotToRemove + " cannot be found in frame " + fromFrame );

		return null;
	}

	/**
	 * Creates a new edge between two spots, with the specified weight.
	 * <p>
	 * For the model update to happen correctly and listeners to be notified
	 * properly, a call to this method must happen within a transaction, as in:
	 *
	 * <pre>
	 * model.beginUpdate();
	 * try {
	 * 	... // model modifications here
	 * } finally {
	 * 	model.endUpdate();
	 * }
	 * </pre>
	 *
	 * @param source
	 *            the source spot.
	 * @param target
	 *            the target spot.
	 * @param weight
	 *            the weight of the edge.
	 * @return the edge created.
	 */
	public synchronized DefaultWeightedEdge addEdge( final Spot source, final Spot target, final double weight )
	{
		// Check if this edge will merge two tracks
		final Integer sourceTrackId = trackModel.trackIDOf( source );
		final Integer targetTrackId = trackModel.trackIDOf( target );
		if ( sourceTrackId != null && targetTrackId != null && !sourceTrackId.equals( targetTrackId ) )
		{
			// Flag both tracks for undo before merging
			undoRedoStack.flagTrackForUndo( sourceTrackId );
			undoRedoStack.flagTrackForUndo( targetTrackId );
		}
		return trackModel.addEdge( source, target, weight );
	}

	/**
	 * Removes an edge between two spots and returns it. Returns
	 * <code>null</code> and do nothing to the tracks if the edge did not exist.
	 *
	 * @param source
	 *            the source spot.
	 * @param target
	 *            the target spot.
	 * @return the edge between the two spots, if it existed.
	 */
	public synchronized DefaultWeightedEdge removeEdge( final Spot source, final Spot target )
	{
		// Flag all tracks for undo before removing edge (may split tracks)
		undoRedoStack.flagAllTracksForUndo();
		return trackModel.removeEdge( source, target );
	}

	/**
	 * Removes an existing edge from the model.
	 * <p>
	 * For the model update to happen correctly and listeners to be notified
	 * properly, a call to this method must happen within a transaction, as in:
	 *
	 * <pre>
	 * model.beginUpdate();
	 * try {
	 * 	... // model modifications here
	 * } finally {
	 * 	model.endUpdate();
	 * }
	 * </pre>
	 *
	 * @param edge
	 *            the edge to remove.
	 * @return <code>true</code> if the edge existed in the model and was
	 *         successfully, <code>false</code> otherwise.
	 */
	public synchronized boolean removeEdge( final DefaultWeightedEdge edge )
	{
		// Flag all tracks for undo before removing edge (may split tracks)
		undoRedoStack.flagAllTracksForUndo();
		return trackModel.removeEdge( edge );
	}

	/**
	 * Sets the weight of the specified edge.
	 * <p>
	 * For the model update to happen correctly and listeners to be notified
	 * properly, a call to this method must happen within a transaction, as in:
	 *
	 * <pre>
	 * model.beginUpdate();
	 * try {
	 * 	... // model modifications here
	 * } finally {
	 * 	model.endUpdate();
	 * }
	 * </pre>
	 *
	 * @param edge
	 *            the edge.
	 * @param weight
	 *            the weight to set.
	 */
	public synchronized void setEdgeWeight( final DefaultWeightedEdge edge, final double weight )
	{
		trackModel.setEdgeWeight( edge, weight );
	}

	/**
	 * Sets the visibility of the specified track. Throws a
	 * {@link NullPointerException} if the track ID is unknown to the model.
	 * <p>
	 * For the model update to happen correctly and listeners to be notified
	 * properly, a call to this method must happen within a transaction, as in:
	 *
	 * <pre>
	 * model.beginUpdate();
	 * try {
	 * 	... // model modifications here
	 * } finally {
	 * 	model.endUpdate();
	 * }
	 * </pre>
	 *
	 * @param trackID
	 *            the track ID.
	 * @param visible
	 *            the desired visibility.
	 * @return the specified track visibility prior to calling this method.
	 */
	public synchronized boolean setTrackVisibility( final Integer trackID, final boolean visible )
	{
		final boolean oldvis = trackModel.setVisibility( trackID, visible );
		final boolean modified = oldvis != visible;
		if ( modified )
		{
			eventCache.add( ModelChangeEvent.TRACKS_VISIBILITY_CHANGED );
		}
		return oldvis;
	}

	/**
	 * Sets the name of the track with the specified ID.
	 * <p>
	 * This method captures the current track state for undo support before
	 * changing the name. For the model update to happen correctly and listeners
	 * to be notified properly, a call to this method must happen within a
	 * transaction, as in:
	 *
	 * <pre>
	 * model.beginUpdate();
	 * try {
	 * 	model.setTrackName( trackId, "MyTrackName" );
	 * } finally {
	 * 	model.endUpdate();
	 * }
	 * </pre>
	 *
	 * @param trackID
	 *            the track ID.
	 * @param name
	 *            the name for the track.
	 */
	public synchronized void setTrackName( final Integer trackID, final String name )
	{
		// Capture current track state for undo
		undoRedoStack.flagTrackForUndo( trackID );
		trackModel.setName( trackID, name );
		// Mark track as having its name modified for the event system
		tracksNamedModified.add( trackID );
	}

	/**
	 * Returns a copy of this model.
	 * <p>
	 * The copy is made of the same spot objects but on a different graph, that
	 * can be safely edited. The copy does not include the feature values for
	 * edges and tracks, but the features are declared.
	 *
	 * @return a new model.
	 */
	public Model copy()
	{
		final Model copy = new Model();

		// Physical units.
		copy.setPhysicalUnits( spaceUnits, timeUnits );

		// Spots.
		final SpotCollection spots2 = SpotCollection.fromCollection( spots.iterable( true ) );
		copy.setSpots( spots2, false );

		// Track model.
		final SimpleWeightedGraph< Spot, DefaultWeightedEdge > graphCopy = new SimpleWeightedGraph<>( DefaultWeightedEdge.class );
		Graphs.addGraph( graphCopy, trackModel.graph );
		copy.getTrackModel().from(
				graphCopy,
				new HashMap<>( trackModel.connectedVertexSets ),
				new HashMap<>( trackModel.connectedEdgeSets ),
				new HashMap<>( trackModel.visibility ),
				new HashMap<>( trackModel.names ) );

		// Feature model.
		final FeatureModel fm2 = copy.getFeatureModel();
		fm2.declareSpotFeatures(
				featureModel.getSpotFeatures(),
				featureModel.getSpotFeatureNames(),
				featureModel.getSpotFeatureShortNames(),
				featureModel.getSpotFeatureDimensions(),
				featureModel.getSpotFeatureIsInt() );
		fm2.declareEdgeFeatures(
				featureModel.getEdgeFeatures(),
				featureModel.getEdgeFeatureNames(),
				featureModel.getEdgeFeatureShortNames(),
				featureModel.getEdgeFeatureDimensions(),
				featureModel.getEdgeFeatureIsInt() );
		fm2.declareTrackFeatures(
				featureModel.getTrackFeatures(),
				featureModel.getTrackFeatureNames(),
				featureModel.getTrackFeatureShortNames(),
				featureModel.getTrackFeatureDimensions(),
				featureModel.getTrackFeatureIsInt() );

		// Feature values are not copied.
		return copy;
	}

	/*
	 * PRIVATE METHODS
	 */

	/**
	 * Fire events. Regenerate fields derived from the filtered graph.
	 */
	private void flushUpdate()
	{
		if ( DEBUG )
		{
			System.out.println( "[TrackMateModel] #flushUpdate()." );
			System.out.println( "[TrackMateModel] #flushUpdate(): Event cache is :" + eventCache );
//			System.out.println( "[TrackMateModel] #flushUpdate(): Track content is:\n" + trackModel.echo() );
		}

		/*
		 * We recompute tracks only if some edges have been added or removed,
		 * (if some spots have been removed that causes edges to be removes, we
		 * already know about it). We do NOT recompute tracks if spots have been
		 * added: they will not result in new tracks made of single spots.
		 */
		final int nEdgesToSignal = trackModel.edgesAdded.size() + trackModel.edgesRemoved.size() + trackModel.edgesModified.size();

		// Do we have tracks to update?
		final HashSet< Integer > tracksToUpdate = new HashSet<>( trackModel.tracksUpdated );

		// We also want to update the tracks that have edges that were modified
		for ( final DefaultWeightedEdge modifiedEdge : trackModel.edgesModified )
		{
			tracksToUpdate.add( trackModel.trackIDOf( modifiedEdge ) );
		}

		// Add tracks whose names were modified
		tracksToUpdate.addAll( tracksNamedModified );

		// Deal with new or moved spots: we need to update their features.
		final int nSpotsToUpdate = spotsAdded.size() + spotsMoved.size() + spotsUpdated.size();
		if ( nSpotsToUpdate > 0 )
		{
			final HashSet< Spot > spotsToUpdate = new HashSet<>( nSpotsToUpdate );
			spotsToUpdate.addAll( spotsAdded );
			spotsToUpdate.addAll( spotsMoved );
			spotsToUpdate.addAll( spotsUpdated );
		}

		// Initialize event
		final ModelChangeEvent event = new ModelChangeEvent( this, ModelChangeEvent.MODEL_MODIFIED );

		// Configure it with spots to signal.
		final int nSpotsToSignal = nSpotsToUpdate + spotsRemoved.size();
		if ( nSpotsToSignal > 0 )
		{
			event.addAllSpots( spotsAdded );
			event.addAllSpots( spotsRemoved );
			event.addAllSpots( spotsMoved );
			event.addAllSpots( spotsUpdated );

			for ( final Spot spot : spotsAdded )
			{
				event.putSpotFlag( spot, ModelChangeEvent.FLAG_SPOT_ADDED );
			}
			for ( final Spot spot : spotsRemoved )
			{
				// Skip spots that were both added and removed in the same transaction
				// (they are transient and should not be flagged as removed)
				if ( !spotsAdded.contains( spot ) )
					event.putSpotFlag( spot, ModelChangeEvent.FLAG_SPOT_REMOVED );
			}
			for ( final Spot spot : spotsMoved )
			{
				event.putSpotFlag( spot, ModelChangeEvent.FLAG_SPOT_FRAME_CHANGED );
			}
			for ( final Spot spot : spotsUpdated )
			{
				event.putSpotFlag( spot, ModelChangeEvent.FLAG_SPOT_MODIFIED );
			}
		}

		// Configure it with edges to signal.
		if ( nEdgesToSignal > 0 )
		{
			event.addAllEdges( trackModel.edgesAdded );
			event.addAllEdges( trackModel.edgesRemoved );
			event.addAllEdges( trackModel.edgesModified );

			for ( final DefaultWeightedEdge edge : trackModel.edgesAdded )
			{
				event.putEdgeFlag( edge, ModelChangeEvent.FLAG_EDGE_ADDED );
			}
			for ( final DefaultWeightedEdge edge : trackModel.edgesRemoved )
			{
				event.putEdgeFlag( edge, ModelChangeEvent.FLAG_EDGE_REMOVED );
			}
			for ( final DefaultWeightedEdge edge : trackModel.edgesModified )
			{
				event.putEdgeFlag( edge, ModelChangeEvent.FLAG_EDGE_MODIFIED );
			}
		}

		// Configure it with the tracks we found need updating
		event.setTracksUpdated( tracksToUpdate );

		// Fire the event if there are any changes to signal
		final boolean hasChanges = nEdgesToSignal + nSpotsToSignal > 0 || !tracksNamedModified.isEmpty();

		try
		{
			if ( hasChanges )
			{
				if ( DEBUG )
				{
					System.out.println( "[TrackMateModel] #flushUpdate(): firing model modified event" );
					System.out.println( "[TrackMateModel] to " + modelChangeListeners );

				}
				for ( final ModelChangeListener listener : modelChangeListeners )
				{
					listener.modelChanged( event );
				}
			}

			// Fire events stored in the event cache
			for ( final int eventID : eventCache )
			{
				if ( DEBUG )
				{
					System.out.println( "[TrackMateModel] #flushUpdate(): firing event with ID " + eventID );
				}
				final ModelChangeEvent cachedEvent = new ModelChangeEvent( this, eventID );
				for ( final ModelChangeListener listener : modelChangeListeners )
				{
					listener.modelChanged( cachedEvent );
				}
			}

		}
		finally
		{
			spotsAdded.clear();
			spotsRemoved.clear();
			spotsMoved.clear();
			spotsUpdated.clear();
			tracksNamedModified.clear();
			trackModel.edgesAdded.clear();
			trackModel.edgesRemoved.clear();
			trackModel.edgesModified.clear();
			trackModel.tracksUpdated.clear();
			eventCache.clear();
		}
	}

	private static class SpotMeshSliceCacheInvalidator implements ModelChangeListener
	{

		@Override
		public void modelChanged( final ModelChangeEvent event )
		{
			if ( event.getEventID() != ModelChangeEvent.MODEL_MODIFIED )
				return;

			event.getSpots()
					.stream()
					.filter( s -> event.getSpotFlag( s ) == ModelChangeEvent.FLAG_SPOT_MODIFIED )
					.filter( s -> ( s instanceof SpotMesh ) )
					.forEach( s -> ( ( SpotMesh ) s ).resetZSliceCache() );
		}
	}

	/**
	 * Pauses the undo recording.
	 * <p>
	 * This is useful when a process is going to make a lot of changes to the
	 * model that we don't want to be recorded in the undo stack.
	 */
	public void pauseUndo()
	{
		undoRedoStack.pauseUndo();
	}

	/**
	 * Resumes the undo recording.
	 */
	public void resumeUndo()
	{
		undoRedoStack.resumeUndo();
	}

	/**
	 * Undo the last action.
	 */
	public void undo()
	{
		undoRedoStack.undo();
	}

	/**
	 * Redo the last undone action.
	 */
	public void redo()
	{
		undoRedoStack.redo();
	}

	/**
	 * Starts the edition of a spot.
	 * <p>
	 * This method must be called <i>before</i> a spot is modified (moving it,
	 * changing a feature value, editing its name, ...), so that the undo stack
	 * can record its current state. For the model update to happen correctly
	 * and listeners to be notified properly, a call to this method must happen
	 * within a transaction, as in:
	 *
	 * <pre>
	 * model.beginUpdate();
	 * try {
	 * 	model.beforeEdit( spot );
	 * 	... // model modifications here
	 * } finally {
	 * 	model.endUpdate();
	 * }
	 * </pre>
	 *
	 * @param spot
	 *            the spot to mark for update
	 */
	public void beforeEdit( final Spot spot )
	{
		// Capture current state of the spot for undo
		undoRedoStack.flagForUndo( spot );
		// Enlist for feature update when transaction is marked as finished
		spotsUpdated.add( spot );
		final Set< DefaultWeightedEdge > touchingEdges = trackModel.edgesOf( spot );
		if ( null != touchingEdges )
			trackModel.edgesModified.addAll( touchingEdges );
	}
}
