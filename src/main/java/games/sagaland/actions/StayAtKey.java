package games.sagaland.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.sagaland.SagalandGameState;
import games.sagaland.SagalandPhase;

/**
 * Ends the turn on the key space.
 */
public class StayAtKey extends AbstractAction {

    @Override
    public boolean execute(AbstractGameState gs) {
        SagalandGameState state = (SagalandGameState) gs;
        if (!state.mayNameTree() || state.getGamePhase() == SagalandPhase.AT_KEY)
            throw new IllegalStateException("Player " + state.getCurrentPlayer() + " has not just moved to the key");
        state.setGamePhase(SagalandPhase.TURN_OVER);
        return true;
    }

    @Override
    public StayAtKey copy() {
        return this;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof StayAtKey;
    }

    @Override
    public int hashCode() {
        return 730427;
    }

    @Override
    public String getString(AbstractGameState gameState) {
        return toString();
    }

    @Override
    public String toString() {
        return "Stay without naming a tree";
    }
}
