package games.sagaland.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.sagaland.SagalandGameState;
import games.sagaland.SagalandSpace;

import java.util.Objects;

/**
 * Moves the current player's piece with one of the numbers rolled.
 */
public class MovePiece extends AbstractAction {

    public final int die;
    public final SagalandSpace to;

    public MovePiece(int die, SagalandSpace to) {
        this.die = die;
        this.to = to;
    }

    @Override
    public boolean execute(AbstractGameState gs) {
        SagalandGameState state = (SagalandGameState) gs;
        SagalandSpace from = state.getPosition(state.getCurrentPlayer());
        if (!state.getBoard().destinations(from, die).contains(to))
            throw new IllegalArgumentException(to + " is not " + die + " spaces from " + from);
        state.useDie(die);
        state.movePieceTo(to);
        return true;
    }

    @Override
    public MovePiece copy() {
        return this;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof MovePiece other && other.die == die && other.to.equals(to);
    }

    @Override
    public int hashCode() {
        return Objects.hash(die, to) + 730433;
    }

    @Override
    public String getString(AbstractGameState gameState) {
        return toString();
    }

    @Override
    public String toString() {
        return "Move " + die + " to " + to;
    }
}
