package games.sagaland.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import evaluation.metrics.Event;
import games.sagaland.SagalandGameState;
import games.sagaland.SagalandPhase;
import games.sagaland.SagalandSpace;
import games.sagaland.components.Treasure;

import java.util.Objects;

/**
 * Tells the king that the treasure he asks for is under the tree.
 */
public class NameTree extends AbstractAction {

    public final Treasure treasure;
    public final SagalandSpace tree;

    public NameTree(Treasure treasure, SagalandSpace tree) {
        this.treasure = treasure;
        this.tree = tree;
    }

    @Override
    public boolean execute(AbstractGameState gs) {
        SagalandGameState state = (SagalandGameState) gs;
        int player = state.getCurrentPlayer();
        if (!state.mayNameTree())
            throw new IllegalStateException("Player " + player + " may not name a tree");
        if (treasure != state.getWantedTreasure())
            throw new IllegalArgumentException("The king asks for " + state.getWantedTreasure() + ", not " + treasure);
        if (!state.mayHide(player, tree, treasure))
            throw new IllegalArgumentException("Player " + player + " knows that " + tree + " is wrong for " + treasure);
        boolean right = state.isUnder(treasure, tree);
        state.logEvent(Event.GameEvent.GAME_EVENT, () -> "Player " + player + " is " + (right ? "right" : "wrong") + ": "
                + treasure + " is " + (right ? "" : "not ") + "under " + tree);
        if (right) {
            state.winCard();
            for (int p = 0; p < state.getNPlayers(); p++)
                state.lookUnder(p, tree);
        } else {
            state.ruleOut(treasure, tree);
            state.lookUnder(player, tree);
            state.returnToVillage(player);
        }
        state.setGamePhase(SagalandPhase.TURN_OVER);
        return true;
    }

    @Override
    public NameTree copy() {
        return this;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof NameTree other && other.treasure == treasure && other.tree.equals(tree);
    }

    @Override
    public int hashCode() {
        return Objects.hash(treasure.ordinal(), tree) + 730447;
    }

    @Override
    public String getString(AbstractGameState gameState) {
        return toString();
    }

    @Override
    public String toString() {
        return "Name " + tree + " for " + treasure;
    }
}
