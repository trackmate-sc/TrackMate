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
package fiji.plugin.trackmate.util.config;

import static org.scijava.ui.config.utils.GuiUtils.isLikelyUrl;

import java.awt.BorderLayout;
import java.awt.Font;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JEditorPane;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.UIManager;

import org.scijava.ui.config.Configurator;
import org.scijava.ui.config.visitors.Maps;
import org.scijava.ui.config.visitors.gui.GuiBuilder;
import org.scijava.ui.config.visitors.gui.GuiBuilder.ConfigPanel;

import fiji.plugin.trackmate.gui.GuiUtils;
import fiji.plugin.trackmate.gui.components.ConfigurationPanel;

public class GenericConfigPanel extends ConfigurationPanel
{

	private static final long serialVersionUID = 1L;

	public static Font FONT = UIManager.getFont( "Label.font" );

	protected final Configurator config;

	protected final ConfigPanel mainPanel;

	public GenericConfigPanel( final Configurator config )
	{
		this.config = config;

		final BorderLayout borderLayout = new BorderLayout();
		setLayout( borderLayout );

		/*
		 * HEADER
		 */

		final JPanel header = new JPanel();
		header.setBorder( BorderFactory.createEmptyBorder( 5, 5, 5, 5 ) );
		header.setLayout( new BoxLayout( header, BoxLayout.Y_AXIS ) );

		final ImageIcon icon = ( config.getIcon() != null )
				? GuiUtils.scaleImage( config.getIcon(), 64, 64 )
				: null;
		final JLabel lblDetector = new JLabel( config.getName(), icon, JLabel.RIGHT );
		lblDetector.setFont( FONT.deriveFont( Font.BOLD ) );
		lblDetector.setHorizontalAlignment( SwingConstants.CENTER );
		lblDetector.setAlignmentX( JLabel.CENTER_ALIGNMENT );
		header.add( lblDetector );

		final String help = config.getHelp();
		final String text = help.trim();
		final JEditorPane infoDisplay;
		if ( isLikelyUrl( text ) )
			infoDisplay = GuiUtils.infoDisplay( "<a href=\"" + text + "\">" + text + "</a>", false );
		else
			infoDisplay = GuiUtils.infoDisplay( help, true );
		header.add( Box.createVerticalStrut( 5 ) );
		header.add( infoDisplay );
		add( header, BorderLayout.NORTH );

		/*
		 * CONFIG
		 */

		this.mainPanel = GuiBuilder.build( config );
		final JScrollPane scrollPane = new JScrollPane( mainPanel, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER );
		scrollPane.setBorder( null );
		scrollPane.getVerticalScrollBar().setUnitIncrement( 16 );
		add( scrollPane, BorderLayout.CENTER );
	}

	@Override
	public void setSettings( final Map< String, Object > settings )
	{
		Maps.fromMap( settings, config );
		mainPanel.refresh();
	}

	@Override
	public Map< String, Object > getSettings()
	{
		return Maps.toMap( config );
	}

	@Override
	public void clean()
	{}
}
