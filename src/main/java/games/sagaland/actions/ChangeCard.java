package games.sagaland.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.sagaland.SagalandGameState;
import games.sagaland.SagalandPhase;

/**
 * Uses a double to shuffle the draw deck, so that the king may ask for another treasure.
 */
public class ChangeCard extends AbstractAction {

    @Override
    public boolean execute(AbstractGameState gs) {
        SagalandGameState state = (SagalandGameState) gs;
        if (!state.mayChangeCard())
            throw new IllegalStateException("There is no double, or no other card");
        state.useAllDice();
        state.shuffleDrawDeck();
        state.setGamePhase(SagalandPhase.TURN_OVER);
        return true;
    }

    @Override
    public ChangeCard copy() {
        return this;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ChangeCard;
    }

    @Override
    public int hashCode() {
        return 730459;
    }

    @Override
    public String getString(AbstractGameState gameState) {
        return toString();
    }

    @Override
    public String toString() {
        return "Use magic to change the card";
    }
}
