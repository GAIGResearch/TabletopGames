package games.railwayrivals.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;

public class StayOut extends AbstractAction {

    @Override
    public boolean execute(AbstractGameState gs) {
        // players have no entry unless they choose one
        return true;
    }

    @Override
    public StayOut copy() {
        return this;
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof StayOut;
    }

    @Override
    public int hashCode() {
        return 70325;
    }

    @Override
    public String getString(AbstractGameState gameState) {
        return toString();
    }

    @Override
    public String toString() {
        return "Stay out of the race";
    }
}
