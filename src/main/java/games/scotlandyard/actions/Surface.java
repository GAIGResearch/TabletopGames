package games.scotlandyard.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.scotlandyard.ScotlandYardGameState;

/**
 * Mr X shows where he is, though he need not, and then takes a ticket from each detective.
 */
public class Surface extends AbstractAction {

    @Override
    public boolean execute(AbstractGameState gs) {
        ((ScotlandYardGameState) gs).surfaceByChoice();
        return true;
    }

    @Override
    public Surface copy() {
        return this;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Surface;
    }

    @Override
    public int hashCode() {
        return 731207;
    }

    @Override
    public String getString(AbstractGameState gameState) {
        return toString();
    }

    @Override
    public String toString() {
        return "Mr X surfaces";
    }
}
