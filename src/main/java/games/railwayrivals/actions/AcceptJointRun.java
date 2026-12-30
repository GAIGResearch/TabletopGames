package games.railwayrivals.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.railwayrivals.RailwayRivalsGameState;
import games.railwayrivals.components.Route;

import java.util.Objects;

public class AcceptJointRun extends AbstractAction {

    public final Route route;
    public final int partner;

    public AcceptJointRun(Route route, int partner) {
        this.route = route;
        this.partner = partner;
    }

    @Override
    public boolean execute(AbstractGameState gs) {
        RailwayRivalsGameState state = (RailwayRivalsGameState) gs;
        if (!state.getReplies().contains(this))
            throw new IllegalArgumentException("There is no such offer: " + this);
        state.acceptJointRun();
        return true;
    }

    @Override
    public AcceptJointRun copy() {
        return this;
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof AcceptJointRun other && partner == other.partner && route.equals(other.route);
    }

    @Override
    public int hashCode() {
        return Objects.hash(70329, route, partner);
    }

    @Override
    public String getString(AbstractGameState gameState) {
        return toString();
    }

    @Override
    public String toString() {
        return "Accept the joint run with player " + partner;
    }
}
