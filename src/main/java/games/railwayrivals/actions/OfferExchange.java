package games.railwayrivals.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.railwayrivals.RailwayRivalsGameState;
import games.railwayrivals.components.Offer;
import games.railwayrivals.components.Route;

import java.util.Objects;

/**
 * The current player offers to enter the race with a route that costs more than one player can usually be paid. The
 * partner is the player to be paid, who must agree to enter with a route that pays enough in return.
 */
public class OfferExchange extends AbstractAction {

    public final Route route;
    public final int partner;

    public OfferExchange(Route route, int partner) {
        this.route = route;
        this.partner = partner;
    }

    @Override
    public boolean execute(AbstractGameState gs) {
        RailwayRivalsGameState state = (RailwayRivalsGameState) gs;
        int player = state.getCurrentPlayer();
        if (!state.getExchangeOffers(player).contains(this))
            throw new IllegalArgumentException("Player " + player + " cannot make the offer: " + this);
        state.makeOffer(new Offer(player, partner, route, false));
        return true;
    }

    @Override
    public OfferExchange copy() {
        return this;
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof OfferExchange other && partner == other.partner && route.equals(other.route);
    }

    @Override
    public int hashCode() {
        return Objects.hash(70327, route, partner);
    }

    @Override
    public String getString(AbstractGameState gameState) {
        RailwayRivalsGameState state = (RailwayRivalsGameState) gameState;
        return "Offer to exchange running powers with player " + partner + ", with a route of length "
                + state.getParams().getRaceLength(route)
                + ", paying them " + state.getRaceFees(route, state.getCurrentPlayer())[partner];
    }

    @Override
    public String toString() {
        return "Offer to exchange running powers with player " + partner + " by " + route;
    }
}
