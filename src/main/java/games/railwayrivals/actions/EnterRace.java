package games.railwayrivals.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.railwayrivals.RailwayRivalsGameState;
import games.railwayrivals.components.Route;

import java.util.Objects;

public class EnterRace extends AbstractAction {

    public final Route route;

    public EnterRace(Route route) {
        this.route = route;
    }

    @Override
    public boolean execute(AbstractGameState gs) {
        RailwayRivalsGameState state = (RailwayRivalsGameState) gs;
        int player = state.getCurrentPlayer();
        boolean isAllowed = state.getOffer() == null ? state.getRouteOptions(player).contains(route)
                : state.getReplies().contains(this);
        if (!isAllowed)
            throw new IllegalArgumentException("Player " + player + " cannot use " + route);
        // the forward model runs the race, once every player has declared
        state.setEntry(player, route);
        // as the reply to an offer, this accepts it
        if (state.getOffer() != null) state.acceptExchange();
        return true;
    }

    @Override
    public EnterRace copy() {
        return this;
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof EnterRace other && route.equals(other.route);
    }

    @Override
    public int hashCode() {
        return Objects.hash(70324, route);
    }

    @Override
    public String getString(AbstractGameState gameState) {
        RailwayRivalsGameState state = (RailwayRivalsGameState) gameState;
        StringBuilder text = new StringBuilder("Enter with a route of length " + state.getParams().getRaceLength(route));
        int[] fees = state.getRaceFees(route, state.getCurrentPlayer());
        for (int p = 0; p < fees.length; p++)
            if (fees[p] > 0) text.append(", paying ").append(fees[p]).append(" to player ").append(p);
        return text.toString();
    }

    @Override
    public String toString() {
        return "Enter by " + route;
    }
}
