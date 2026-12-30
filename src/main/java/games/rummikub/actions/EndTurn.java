package games.rummikub.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.rummikub.RummikubGameState;

/**
 * Ends the turn, forming the tiles played and those on the table into sets.
 */
public class EndTurn extends AbstractAction {

    @Override
    public boolean execute(AbstractGameState gs) {
        ((RummikubGameState) gs).layPlayedTiles();
        return true;
    }

    @Override
    public EndTurn copy() {
        return this; // immutable
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof EndTurn;
    }

    @Override
    public int hashCode() {
        return 727127;
    }

    @Override
    public String toString() {
        return "End turn";
    }

    @Override
    public String getString(AbstractGameState gameState) {
        return toString();
    }
}
