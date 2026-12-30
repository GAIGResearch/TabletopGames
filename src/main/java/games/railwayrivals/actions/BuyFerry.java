package games.railwayrivals.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.railwayrivals.RailwayRivalsGameState;
import games.railwayrivals.components.Ferry;

import java.util.Objects;

public class BuyFerry extends AbstractAction {

    public final int ferry;

    /**
     * @param ferry the number of the ferry on the map
     */
    public BuyFerry(int ferry) {
        this.ferry = ferry;
    }

    @Override
    public boolean execute(AbstractGameState gs) {
        RailwayRivalsGameState state = (RailwayRivalsGameState) gs;
        int player = state.getCurrentPlayer();
        Ferry bought = state.getMap().ferries().get(ferry);
        if (state.getFerryOwner(bought) != RailwayRivalsGameState.NOT_OWNED || !state.isServedBy(bought.homeHex(), player))
            throw new IllegalArgumentException("Player " + player + " cannot buy " + bought);
        state.addMoney(player, -state.getParams().ferryCost);
        state.setFerryOwner(bought, player);
        return true;
    }

    @Override
    public BuyFerry copy() {
        return this;
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof BuyFerry other && ferry == other.ferry;
    }

    @Override
    public int hashCode() {
        return Objects.hash(70326, ferry);
    }

    @Override
    public String getString(AbstractGameState gameState) {
        Ferry bought = ((RailwayRivalsGameState) gameState).getMap().ferries().get(ferry);
        return "Buy the ferry from " + bought.homePort() + " to " + bought.foreignPort();
    }

    @Override
    public String toString() {
        return "Buy ferry " + ferry;
    }
}
