package games.sagaland.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.sagaland.SagalandGameState;
import games.sagaland.SagalandSpace;

/**
 * Uses a double to move the current player's piece by magic.
 */
public class MagicMove extends AbstractAction {

    public final SagalandSpace to;

    public MagicMove(SagalandSpace to) {
        this.to = to;
    }

    @Override
    public boolean execute(AbstractGameState gs) {
        SagalandGameState state = (SagalandGameState) gs;
        if (!state.mayUseMagic())
            throw new IllegalStateException("There is no double to use in " + state.getDice());
        if (!state.getMagicDestinations().contains(to))
            throw new IllegalArgumentException("Magic cannot take player " + state.getCurrentPlayer() + " to " + to);
        state.useAllDice();
        state.movePieceTo(to);
        return true;
    }

    @Override
    public MagicMove copy() {
        return this;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof MagicMove other && other.to.equals(to);
    }

    @Override
    public int hashCode() {
        return to.hashCode() + 730451;
    }

    @Override
    public String getString(AbstractGameState gameState) {
        return toString();
    }

    @Override
    public String toString() {
        return "Use magic to go to " + to;
    }
}
