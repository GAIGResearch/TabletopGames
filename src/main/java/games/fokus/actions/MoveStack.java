package games.fokus.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import core.components.grid.SquareCoord;
import games.fokus.FokusGameState;
import games.fokus.FokusUtils;

import java.util.Objects;

/**
 * Moves as many pieces from the top of the stack on one square as there are squares to the other.
 */
public class MoveStack extends AbstractAction {

    public final SquareCoord from, to;

    public MoveStack(SquareCoord from, SquareCoord to) {
        this.from = from;
        this.to = to;
    }

    @Override
    public boolean execute(AbstractGameState gs) {
        if (from.equals(to) || from.x() != to.x() && from.y() != to.y())
            throw new IllegalArgumentException(from + " to " + to + " is not a straight line");
        FokusGameState state = (FokusGameState) gs;
        state.addToSquare(to, state.takeFromSquare(from, nPieces()));
        return true;
    }

    public int nPieces() {
        return from.distance(to);
    }

    @Override
    public MoveStack copy() {
        return this;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof MoveStack other && from.equals(other.from) && to.equals(other.to);
    }

    @Override
    public int hashCode() {
        return Objects.hash(from, to) + 640117;
    }

    @Override
    public String getString(AbstractGameState gameState) {
        return toString();
    }

    @Override
    public String toString() {
        return "Move " + nPieces() + " from " + FokusUtils.squareName(from) + " to " + FokusUtils.squareName(to);
    }
}
