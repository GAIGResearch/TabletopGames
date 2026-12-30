package games.rummikub.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.rummikub.RummikubGameState;

/**
 * Takes a tile from the pool instead of playing, which ends the turn.
 */
public class DrawTile extends AbstractAction {

    @Override
    public boolean execute(AbstractGameState gs) {
        RummikubGameState state = (RummikubGameState) gs;
        if (state.getPool().getSize() == 0)
            throw new IllegalStateException("The pool is empty");
        state.getRack(state.getCurrentPlayer()).add(state.getPool().draw());
        return true;
    }

    @Override
    public DrawTile copy() {
        return this; // immutable
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof DrawTile;
    }

    @Override
    public int hashCode() {
        return 727121;
    }

    @Override
    public String toString() {
        return "Draw a tile";
    }

    @Override
    public String getString(AbstractGameState gameState) {
        return toString();
    }
}
