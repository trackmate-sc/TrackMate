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
package fiji.plugin.trackmate.visualization.table;

import static fiji.plugin.trackmate.gui.Icons.CSV_ICON;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Window;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JToggleButton;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.filechooser.FileNameExtensionFilter;

import org.scijava.ui.config.utils.FileChooser;
import org.scijava.ui.config.utils.FileChooser.DialogType;
import org.scijava.ui.config.utils.FileChooser.SelectionMode;

import fiji.plugin.trackmate.Dimension;
import fiji.plugin.trackmate.Model;
import fiji.plugin.trackmate.ModelChangeEvent;
import fiji.plugin.trackmate.SelectionChangeEvent;
import fiji.plugin.trackmate.SelectionModel;
import fiji.plugin.trackmate.Spot;
import fiji.plugin.trackmate.features.FeatureUtils;
import fiji.plugin.trackmate.features.manual.ManualSpotColorAnalyzerFactory;
import fiji.plugin.trackmate.gui.GuiModel;
import fiji.plugin.trackmate.gui.Icons;
import fiji.plugin.trackmate.gui.displaysettings.DisplaySettings;
import fiji.plugin.trackmate.visualization.AbstractTrackMateModelJFrameView;
import fiji.plugin.trackmate.visualization.FeatureColorGenerator;
import fiji.plugin.trackmate.visualization.trackscheme.utils.SearchBar;

public class AllSpotsTableView extends AbstractTrackMateModelJFrameView
{

	private static final String KEY = "SPOT_TABLE";

	private String selectedFile;

	private final TablePanel< Spot > spotTable;

	private final AtomicBoolean ignoreSelectionChange = new AtomicBoolean( false );

	private final JFrame frame;

	public AllSpotsTableView( final GuiModel guiModel, final String imageFileName )
	{
		super( guiModel );
		this.selectedFile = imageFileName + "_allspots.csv";

		/*
		 * GUI.
		 */

		// Frame.
		this.frame = new JFrame( "All Spots Table" );
		frame.setIconImage( Icons.TRACKMATE_ICON.getImage() );

		setWindow( frame );

		// Main panel.
		final JPanel mainPanel = new JPanel();
		mainPanel.setLayout( new BorderLayout() );
		frame.getContentPane().add( mainPanel );

		// Table.
		final Model model = guiModel.getModel();
		final DisplaySettings ds = guiModel.getDisplaySettings();
		this.spotTable = createSpotTable( model, ds );
		mainPanel.add( spotTable.getPanel(), BorderLayout.CENTER );

		// Tool bar.
		final JPanel toolbar = new JPanel();
		final BoxLayout layout = new BoxLayout( toolbar, BoxLayout.LINE_AXIS );
		toolbar.setLayout( layout );
		final JButton exportBtn = new JButton( "Export to CSV", CSV_ICON );
		exportBtn.addActionListener( e -> exportToCsv() );
		toolbar.add( exportBtn );
		toolbar.add( Box.createHorizontalGlue() );
		final SearchBar searchBar = new SearchBar( model, this );
		searchBar.setMaximumSize( new java.awt.Dimension( 160, 30 ) );
		toolbar.add( searchBar );
		final JToggleButton tglColoring = new JToggleButton( "coloring" );
		tglColoring.addActionListener( e -> {
			spotTable.setUseColoring( tglColoring.isSelected() );
			refresh();
		} );
		toolbar.add( tglColoring );
		mainPanel.add( toolbar, BorderLayout.NORTH );
		frame.pack();

		// Listeners.
		spotTable.getTable().getSelectionModel().addListSelectionListener( new SpotTableSelectionListener() );

		// Actions
		actions.runnableAction( () -> System.out.println( "TROLOLO" ), "trololo", "R" ); // DEBUG
	}

	public void exportToCsv()
	{

		final File file = FileChooser.chooseFile(
				frame,
				selectedFile,
				new FileNameExtensionFilter( "CSV files", "csv" ),
				"Export table to CSV",
				DialogType.SAVE,
				SelectionMode.FILES_ONLY );
		if ( null == file )
			return;

		selectedFile = file.getAbsolutePath();
		exportToCsv( selectedFile );
	}

	public void exportToCsv( final String csvFile )
	{
		try
		{
			spotTable.exportToCsv( new File( csvFile ) );
		}
		catch ( final IOException e )
		{
			guiModel.getModel().getLogger().error( "Problem exporting to file "
					+ csvFile + "\n" + e.getMessage() );
		}
	}

	public static final TablePanel< Spot > createSpotTable( final Model model, final DisplaySettings ds )
	{
		final List< String > features = new ArrayList<>( model.getFeatureModel().getSpotFeatures() );
		final Map< String, String > featureNames = model.getFeatureModel().getSpotFeatureNames();
		final Map< String, String > featureShortNames = model.getFeatureModel().getSpotFeatureShortNames();
		final Map< String, String > featureUnits = new HashMap<>();
		for ( final String feature : features )
		{
			final Dimension dimension = model.getFeatureModel().getSpotFeatureDimensions().get( feature );
			final String units = dimension.units( model.getSpaceUnits(), model.getTimeUnits() );
			featureUnits.put( feature, units );
		}
		final Map< String, Boolean > isInts = model.getFeatureModel().getSpotFeatureIsInt();
		final Map< String, String > infoTexts = new HashMap<>();
		final Function< Spot, String > labelGenerator = spot -> spot.getName();
		final BiConsumer< Spot, String > labelSetter = ( spot, label ) -> {
			model.beginUpdate();
			try
			{
				model.beforeEdit( spot ); // to make name change undoable
				spot.setName( label );
			}
			finally
			{
				model.endUpdate();
			}
		};

		/*
		 * Feature provider. We add a fake one to show the spot ID.
		 */
		final String SPOT_ID = "ID";
		features.add( 0, SPOT_ID );
		featureNames.put( SPOT_ID, "Spot ID" );
		featureShortNames.put( SPOT_ID, "Spot ID" );
		featureUnits.put( SPOT_ID, "" );
		isInts.put( SPOT_ID, Boolean.TRUE );
		infoTexts.put( SPOT_ID, "The id of the spot." );

		/*
		 * Feature provider. We add a fake one to show the spot *track* ID.
		 */
		final String TRACK_ID = "TRACK_ID";
		features.add( 1, TRACK_ID );
		featureNames.put( TRACK_ID, "Track ID" );
		featureShortNames.put( TRACK_ID, "Track ID" );
		featureUnits.put( TRACK_ID, "" );
		isInts.put( TRACK_ID, Boolean.TRUE );
		infoTexts.put( TRACK_ID, "The id of the track this spot belongs to." );

		final BiFunction< Spot, String, Double > featureFun = ( spot, feature ) -> {
			if ( feature.equals( TRACK_ID ) )
			{
				final Integer trackID = model.getTrackModel().trackIDOf( spot );
				return trackID == null ? null : trackID.doubleValue();
			}
			else if ( feature.equals( SPOT_ID ) )
				return ( double ) spot.ID();

			return spot.getFeature( feature );
		};

		final Supplier< FeatureColorGenerator< Spot > > coloring =
				() -> FeatureUtils.createSpotColorGenerator( model, ds );

		final BiConsumer< Spot, Color > colorSetter =
				( spot, color ) -> spot.putFeature( ManualSpotColorAnalyzerFactory.FEATURE, Double.valueOf( color.getRGB() ) );

		final TablePanel< Spot > table =
				new TablePanel<>(
						model.getSpots().iterable( true ),
						features,
						featureFun,
						featureNames,
						featureShortNames,
						featureUnits,
						isInts,
						infoTexts,
						coloring,
						labelGenerator,
						labelSetter,
						ManualSpotColorAnalyzerFactory.FEATURE,
						colorSetter );
		return table;
	}

	@Override
	public void render()
	{
		frame.setLocationRelativeTo( null );
		frame.setVisible( true );
	}

	@Override
	public void refresh()
	{
		frame.repaint();
	}

	@Override
	public void modelChanged( final ModelChangeEvent event )
	{
		if ( event.getEventID() == ModelChangeEvent.FEATURES_COMPUTED )
		{
			refresh();
			return;
		}

		final List< Spot > spots = new ArrayList<>();
		for ( final Spot spot : guiModel.getModel().getSpots().iterable( true ) )
			spots.add( spot );
		spotTable.setObjects( spots );

		refresh();
	}

	/*
	 * Forward selection model changes to the tables.
	 */
	@Override
	public void selectionChanged( final SelectionChangeEvent event )
	{
		if ( ignoreSelectionChange.get() )
			return;
		ignoreSelectionChange.set( true );

		// Vertices table.
		final Set< Spot > selectedVertices = guiModel.getSelectionModel().getSpotSelection();
		final JTable vt = spotTable.getTable();
		vt.getSelectionModel().clearSelection();
		for ( final Spot spot : selectedVertices )
		{
			final int row = spotTable.getViewRowForObject( spot );
			vt.getSelectionModel().addSelectionInterval( row, row );
		}

		// Center on selection if we added one spot exactly
		final Map< Spot, Boolean > spotsAdded = event.getSpots();
		if ( spotsAdded != null && spotsAdded.size() == 1 )
		{
			final boolean added = spotsAdded.values().iterator().next();
			if ( added )
			{
				final Spot spot = spotsAdded.keySet().iterator().next();
				centerViewOn( spot );
			}
		}

		refresh();
		ignoreSelectionChange.set( false );
	}

	@Override
	public void centerViewOn( final Spot spot )
	{
		spotTable.scrollToObject( spot );
	}

	@Override
	public String getKey()
	{
		return KEY;
	}

	/**
	 * Forward spot table selection to selection model.
	 */
	private final class SpotTableSelectionListener implements ListSelectionListener
	{

		@Override
		public void valueChanged( final ListSelectionEvent event )
		{
			if ( event.getValueIsAdjusting() || ignoreSelectionChange.get() )
				return;

			ignoreSelectionChange.set( true );

			final int[] selectedRows = spotTable.getTable().getSelectedRows();
			final List< Spot > toSelect = new ArrayList<>( selectedRows.length );
			for ( final int row : selectedRows )
				toSelect.add( spotTable.getObjectForViewRow( row ) );

			final SelectionModel selectionModel = guiModel.getSelectionModel();
			selectionModel.clearSelection();
			selectionModel.addSpotToSelection( toSelect );
			refresh();

			ignoreSelectionChange.set( false );
		}
	}

	@Override
	public void clear()
	{}

	@Override
	public Window getWindow()
	{
		return frame;
	}
}
