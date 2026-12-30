package players.mcts;

import core.actions.AbstractAction;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The candidate actions, and the statistics over them, for ONE player at ONE tree node.
 * These five pieces of state co-vary: they are written together as a node is (re)visited in
 * {@link SingleTreeNode#setActionsFromOpenLoopState}, and read together by the tree policy on the
 * way back down. Holding them in one object lets a node hold a set of data for each
 * simultaneously-moving player at a multi-actor node of a decoupled
 * search (or just one at every node of a sequential search).
 * This only has simple queries on the data, and no back-reference to the node.
 */
public class PlayerDecisionStats {

    /** The player whose decision these statistics describe. */
    final int player;

    /** The actions available to that player on the current iteration. Replaced wholesale each visit. */
    List<AbstractAction> actionsFromOpenLoopState = new ArrayList<>();

    /** Visits and values per candidate action. */
    final Map<AbstractAction, ActionStats> actionValues = new LinkedHashMap<>();

    /** Action-heuristic scores, used for move ordering and progressive bias. */
    final Map<AbstractAction, Double> actionValueEstimates = new LinkedHashMap<>();

    /** The pUCT prior. Rebuilt wholesale whenever the pdf is recalculated. */
    Map<AbstractAction, Double> actionPDFEstimates = new LinkedHashMap<>();

    /** The regret-matching average policy. */
    final Map<AbstractAction, Double> regretMatchingAverage = new LinkedHashMap<>();

    PlayerDecisionStats(int player) {
        this.player = player;
    }

    private int visits(AbstractAction action) {
        ActionStats stats = actionValues.get(action);
        return stats == null ? 0 : stats.nVisits;
    }

    /**
     * @return the most-visited of the actions (the first of any tied), or null if none has been visited
     */
    AbstractAction mostVisited(List<AbstractAction> actions) {
        AbstractAction best = null;
        int bestVisits = 0;
        for (AbstractAction action : actions) {
            int visits = visits(action);
            if (visits > bestVisits) {
                bestVisits = visits;
                best = action;
            }
        }
        return best;
    }

    /**
     * @return the visit counts of the most-visited and second-most-visited of the actions (0 if there are none)
     */
    int[] topTwoVisits(List<AbstractAction> actions) {
        int first = 0, second = 0;
        for (AbstractAction action : actions) {
            int visits = visits(action);
            if (visits > first) {
                second = first;
                first = visits;
            } else if (visits > second) {
                second = visits;
            }
        }
        return new int[]{first, second};
    }

    /**
     * @return the visited action with the highest mean value for the player (the first of any tied), or null if none
     * has been visited
     */
    AbstractAction highestValued(List<AbstractAction> actions) {
        AbstractAction best = null;
        double bestValue = Double.NEGATIVE_INFINITY;
        for (AbstractAction action : actions) {
            if (visits(action) == 0) continue;
            double value = actionValues.get(action).valueOf(player);
            if (value > bestValue) {
                bestValue = value;
                best = action;
            }
        }
        return best;
    }
}
