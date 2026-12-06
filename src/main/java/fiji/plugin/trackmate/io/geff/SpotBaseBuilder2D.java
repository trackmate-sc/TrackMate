package fiji.plugin.trackmate.io.geff;

import static fiji.plugin.trackmate.io.geff.TmGeffWriter.NAME_PROP;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.RADIUS_PROP_NAME;
import static fiji.plugin.trackmate.io.geff.TmGeffWriter.TRACKMATE_SPOT_ID_PROP;

import java.util.Optional;
import java.util.OptionalInt;

import org.litt.geff.bind.Construction.FromId;
import org.litt.geff.bind.Construction.FromProperty;
import org.litt.geff.bind.Construction.NodeConstructor;
import org.litt.geff.props.Maybe;

import fiji.plugin.trackmate.SpotBase;
import fiji.plugin.trackmate.SpotCollection;

public final class SpotBaseBuilder2D extends AbstractSpotBuilder
{
	SpotBaseBuilder2D( final SpotCollection spots )
	{
		super( spots );
	}

	@NodeConstructor
	public void addNode(
			@FromId final long id,
			@FromProperty( "x" ) final double x,
			@FromProperty( "y" ) final double y,
			@FromProperty( "t" ) final int t,
			@FromProperty( RADIUS_PROP_NAME ) final Maybe.MaybeDouble r,
			@FromProperty( TRACKMATE_SPOT_ID_PROP ) final OptionalInt trackmateId,
			@FromProperty( NAME_PROP ) final Optional< String > name )
	{
		final SpotBase spot = new SpotBase( spotId( trackmateId ) );
		setUp( spot, x, y, 0., t, r, name );
	}
}
