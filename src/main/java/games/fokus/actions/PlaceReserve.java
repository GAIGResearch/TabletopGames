package games.fokus.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import core.components.grid.SquareCoord;
import games.fokus.FokusGameState;
import games.fokus.FokusUtils;

/**
 * Places a piece from the current player's reserve on top of whatever is on the square.
 */
public class PlaceReserve extends AbstractAction {

    public final SquareCoord to;

    public PlaceReserve(SquareCoord to) {
        this.to = to;
    }

    @Override
    public boolean execute(AbstractGameState gs) {
        FokusGameState state = (FokusGameState) gs;
        state.addToSquare(to, state.takeFromReserve());
        return true;
    }

    @Override
    public PlaceReserve copy() {
        return this;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof PlaceReserve other && to.equals(other.to);
    }

    @Override
    public int hashCode() {
        return to.hashCode() + 640121;
    }

    @Override
    public String getString(AbstractGameState gameState) {
        return toString();
    }

    @Override
    public String toString() {
        return "Place a reserve piece on " + FokusUtils.squareName(to);
    }
}
