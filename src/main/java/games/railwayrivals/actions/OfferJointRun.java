package games.railwayrivals.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.railwayrivals.RailwayRivalsGameState;
import games.railwayrivals.components.Offer;
import games.railwayrivals.components.Route;

import java.util.Objects;

/**
 * The current player offers to run one train together with the partner.
 */
public class OfferJointRun extends AbstractAction {

    public final Route route;
    public final int partner;

    public OfferJointRun(Route route, int partner) {
        this.route = route;
        this.partner = partner;
    }

    @Override
    public boolean execute(AbstractGameState gs) {
        RailwayRivalsGameState state = (RailwayRivalsGameState) gs;
        int player = state.getCurrentPlayer();
        if (!state.getJointRunOffers(player).contains(this))
            throw new IllegalArgumentException("Player " + player + " cannot make the offer: " + this);
        state.makeOffer(new Offer(player, partner, route, true));
        return true;
    }

    @Override
    public OfferJointRun copy() {
        return this;
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof OfferJointRun other && partner == other.partner && route.equals(other.route);
    }

    @Override
    public int hashCode() {
        return Objects.hash(70328, route, partner);
    }

    @Override
    public String getString(AbstractGameState gameState) {
        RailwayRivalsGameState state = (RailwayRivalsGameState) gameState;
        return "Offer a joint run to player " + partner + ", with a route of length " + state.getParams().getRaceLength(route);
    }

    @Override
    public String toString() {
        return "Offer a joint run to player " + partner + " by " + route;
    }
}
