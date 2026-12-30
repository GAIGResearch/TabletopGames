package games.scotlandyard.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;

/**
 * Mr X does not surface after his move.
 */
public class StayHidden extends AbstractAction {

    @Override
    public boolean execute(AbstractGameState gs) {
        return true;
    }

    @Override
    public StayHidden copy() {
        return this;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof StayHidden;
    }

    @Override
    public int hashCode() {
        return 731209;
    }

    @Override
    public String getString(AbstractGameState gameState) {
        return toString();
    }

    @Override
    public String toString() {
        return "Mr X stays hidden";
    }
}
