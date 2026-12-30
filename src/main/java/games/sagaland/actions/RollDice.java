package games.sagaland.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.sagaland.SagalandGameState;
import games.sagaland.SagalandPhase;

public class RollDice extends AbstractAction {

    @Override
    public boolean execute(AbstractGameState gs) {
        SagalandGameState state = (SagalandGameState) gs;
        if (state.getGamePhase() != SagalandPhase.AT_KEY)
            throw new IllegalStateException("The dice have already been rolled");
        state.rollDice();
        return true;
    }

    @Override
    public RollDice copy() {
        return this;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof RollDice;
    }

    @Override
    public int hashCode() {
        return 730423;
    }

    @Override
    public String getString(AbstractGameState gameState) {
        return toString();
    }

    @Override
    public String toString() {
        return "Roll the dice";
    }
}
