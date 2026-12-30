package games.railwayrivals.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;

public class StopBuilding extends AbstractAction {

    @Override
    public boolean execute(AbstractGameState gs) {
        // the forward model ends the turn
        return true;
    }

    @Override
    public StopBuilding copy() {
        return this;
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof StopBuilding;
    }

    @Override
    public int hashCode() {
        return 70323;
    }

    @Override
    public String getString(AbstractGameState gameState) {
        return toString();
    }

    @Override
    public String toString() {
        return "Stop building";
    }
}
