package games.rummikub.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.rummikub.RummikubGameState;

/**
 * Ends the turn without playing, when the pool is empty.
 */
public class Pass extends AbstractAction {

    @Override
    public boolean execute(AbstractGameState gs) {
        ((RummikubGameState) gs).recordPass();
        return true;
    }

    @Override
    public Pass copy() {
        return this; // immutable
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Pass;
    }

    @Override
    public int hashCode() {
        return 727123;
    }

    @Override
    public String toString() {
        return "Pass";
    }

    @Override
    public String getString(AbstractGameState gameState) {
        return toString();
    }
}
