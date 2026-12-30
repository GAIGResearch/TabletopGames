package games.scotlandyard.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.scotlandyard.ScotlandYardGameState;

/**
 * Mr X plays a double move card, and then makes two moves this turn.
 */
public class PlayDoubleMove extends AbstractAction {

    @Override
    public boolean execute(AbstractGameState gs) {
        ((ScotlandYardGameState) gs).startDoubleMove();
        return true;
    }

    @Override
    public PlayDoubleMove copy() {
        return this;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof PlayDoubleMove;
    }

    @Override
    public int hashCode() {
        return 731205;
    }

    @Override
    public String getString(AbstractGameState gameState) {
        return toString();
    }

    @Override
    public String toString() {
        return "Mr X plays a double move";
    }
}
