package games.railwayrivals.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.railwayrivals.RailwayRivalsGameState;

public class ChooseStart extends AbstractAction {

    public final int hex;

    public ChooseStart(int hex) {
        this.hex = hex;
    }

    @Override
    public boolean execute(AbstractGameState gs) {
        RailwayRivalsGameState state = (RailwayRivalsGameState) gs;
        int player = state.getCurrentPlayer();
        if (state.getStartHex(player) != RailwayRivalsGameState.NOT_STARTED || !state.getParams().getStartHexes().contains(hex))
            throw new IllegalArgumentException("Player " + player + " cannot start at hex " + hex);
        state.setStartHex(player, hex);
        return true;
    }

    @Override
    public ChooseStart copy() {
        return this;
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof ChooseStart other && hex == other.hex;
    }

    @Override
    public int hashCode() {
        return 70321 + 31 * hex;
    }

    @Override
    public String getString(AbstractGameState gameState) {
        return "Start at " + ((RailwayRivalsGameState) gameState).getMap().hexName(hex);
    }

    @Override
    public String toString() {
        return "Start at hex " + hex;
    }
}
