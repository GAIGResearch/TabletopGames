package games.euchre;

import core.AbstractGameState;
import core.actions.AbstractAction;
import core.interfaces.IPlayerDecorator;

import java.util.List;

/**
 * <p>Sets what an agent in Euchre knows of the cards it cannot see: the suits other players are known to be void in,
 * and where the up-card went. Before the agent decides, the decorator makes the agent's
 * observation forget what it does not know and redeterminises it, so that the agent's search, and every perspective
 * copy it makes from the observation, works only from what the agent knows. It changes no actions, and does nothing
 * in any other game.</p>
 *
 * <p>In a player's JSON (the args are voids, up-card):</p>
 * <pre>
 * "actionRestriction" : {
 *     "class" : "games.euchre.EuchreKnowledgeDecorator",
 *     "args" : [true, false]
 * }
 * </pre>
 */
public class EuchreKnowledgeDecorator implements IPlayerDecorator {

    public final boolean voids;
    public final boolean upCard;

    public EuchreKnowledgeDecorator(boolean voids, boolean upCard) {
        this.voids = voids;
        this.upCard = upCard;
    }

    @Override
    public List<AbstractAction> actionFilter(AbstractGameState state, List<AbstractAction> possibleActions) {
        // within a search the states are already restricted, so this does nothing
        if (state instanceof EuchreGameState euchreState)
            euchreState.restrictKnowledge(voids, upCard, state.getCurrentPlayer());
        return possibleActions;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof EuchreKnowledgeDecorator that && voids == that.voids && upCard == that.upCard;
    }

    @Override
    public int hashCode() {
        return (voids ? 1 : 0) + (upCard ? 2 : 0) + 7207;
    }

    @Override
    public String toString() {
        return "EuchreKnowledge[voids=" + voids + ", upCard=" + upCard + "]";
    }
}
