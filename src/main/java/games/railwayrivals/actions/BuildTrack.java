package games.railwayrivals.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.railwayrivals.RailwayRivalsGameState;
import games.railwayrivals.components.Side;

import java.util.Objects;

/**
 * The current player extends their railway from a hex it has reached into an adjacent one.
 */
public class BuildTrack extends AbstractAction {

    public final int from;
    public final int to;

    public BuildTrack(int from, int to) {
        this.from = from;
        this.to = to;
    }

    @Override
    public boolean execute(AbstractGameState gs) {
        RailwayRivalsGameState state = (RailwayRivalsGameState) gs;
        int player = state.getCurrentPlayer();
        Side side = state.getMap().side(from, to);
        if (side == null || state.hasTrack(player, side) || !state.isServedBy(from, player)
                || state.getMap().isForeign(from))
            throw new IllegalArgumentException("Player " + player + " cannot build from hex " + from + " to hex " + to);
        state.spendPoints(state.getParams().buildCost(side));

        int[] fees = state.getBuildingFees(player, from, to);
        for (int p = 0; p < fees.length; p++) {
            state.addMoney(player, -fees[p]);
            state.addMoney(p, fees[p]);
        }
        if (state.getMap().isTown(to) && !state.isServed(to))
            state.addMoney(player, state.getParams().townBonus);
        state.addTrack(player, side);
        return true;
    }

    @Override
    public BuildTrack copy() {
        return this;
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof BuildTrack other && from == other.from && to == other.to;
    }

    @Override
    public int hashCode() {
        return Objects.hash(70322, from, to);
    }

    @Override
    public String getString(AbstractGameState gameState) {
        RailwayRivalsGameState state = (RailwayRivalsGameState) gameState;
        return "Build from " + state.getMap().hexName(from) + " to " + state.getMap().hexName(to);
    }

    @Override
    public String toString() {
        return "Build from hex " + from + " to hex " + to;
    }
}
