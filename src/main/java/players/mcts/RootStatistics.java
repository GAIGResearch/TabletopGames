package players.mcts;

import core.actions.AbstractAction;
import utilities.Utils;

import java.util.List;

/**
 * The statistics of the actions at the root of a search, as used by MCTSTimeManager to decide when to stop.
 */
class RootStatistics {

    private final SingleTreeNode root;
    // those that bestAction() chooses between (when the tree policy is not EXP3 or regret matching)
    private final List<AbstractAction> actions;

    RootStatistics(SingleTreeNode searchRoot) {
        root = searchRoot.decisionRoot();
        actions = root.actionsToConsider(root.getActionsFromOpenLoopState());
    }

    List<AbstractAction> actions() {
        return actions;
    }

    /**
     * Unlike bestAction(), this is the most-visited action whatever the selection policy, with no noise to break
     * ties, as UNST compares it with the highest-valued action
     *
     * @return the most-visited action (the first of any tied), or null if none has been visited
     */
    AbstractAction mostVisited() {
        AbstractAction best = null;
        int bestVisits = 0;
        for (AbstractAction action : actions) {
            int visits = root.actionVisits(action);
            if (visits > bestVisits) {
                bestVisits = visits;
                best = action;
            }
        }
        return best;
    }

    /**
     * @return the visit counts of the most-visited and second-most-visited actions (0 if there are none)
     */
    int[] topTwoVisits() {
        int first = 0, second = 0;
        for (AbstractAction action : actions) {
            int visits = root.actionVisits(action);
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
     * @return the visited action with the highest mean value, or null if none has been visited
     */
    AbstractAction highestValued() {
        AbstractAction best = null;
        double bestValue = Double.NEGATIVE_INFINITY;
        for (AbstractAction action : actions) {
            double value = meanValue(action);
            if (value > bestValue) {
                bestValue = value;
                best = action;
            }
        }
        return best;
    }

    /**
     * @return the mean value to the decision player of the action, or NaN if it has not been visited
     */
    private double meanValue(AbstractAction action) {
        ActionStats stats = root.getActionStats(action);
        if (stats == null || stats.nVisits == 0)
            return Double.NaN;
        return stats.totValue[root.decisionPlayer] / stats.nVisits;
    }

    /**
     * The mean value of the action that would be played now, rescaled to [0, 1]. So with rewards of -1, 0 and 1 a
     * draw counts as half a win.
     */
    double winRate() {
        // the range of rewards seen in the search (as used to normalise UCB), or else the heuristic's range
        double min = root.lowReward, max = root.highReward;
        if (!(max > min)) {
            min = root.params.heuristic.minValue();
            max = root.params.heuristic.maxValue();
        }
        return (meanValue(root.bestAction()) - min) / (max - min);
    }

    /**
     * For SIMPLE: whether the highest-valued action stays ahead of every other visited action after horizon more
     * iterations, with the given confidence (1 - alpha). Each action is projected to keep its share of the visits.
     * With an infinite horizon this is the confidence that the highest-valued action is truly the best.
     * <p>
     * Each other action is compared with a z-test on the difference of the means, with the Sidak correction for
     * the number of comparisons. Unvisited actions are not considered. A difference with no variance (for example
     * between two actions with one visit each) is settled if the highest-valued action is strictly ahead.
     */
    boolean leaderSettled(double horizon, double confidence) {
        List<AbstractAction> visited = actions.stream().filter(a -> root.actionVisits(a) > 0).toList();
        if (visited.size() < 2)
            return true;
        AbstractAction leader = highestValued();
        int totalVisits = visited.stream().mapToInt(root::actionVisits).sum();
        double z = Utils.standardZScore(1.0 - confidence, visited.size() - 1);
        double leaderMean = meanValue(leader);
        double leaderVariance = meanVariance(leader, horizon, totalVisits);
        for (AbstractAction action : visited) {
            if (action.equals(leader))
                continue;
            double gap = leaderMean - meanValue(action);
            double se = Math.sqrt(leaderVariance + meanVariance(action, horizon, totalVisits));
            if (se == 0.0 ? gap <= 0.0 : gap < z * se)
                return false;
        }
        return true;
    }

    /**
     * The variance of the change in a visited action's mean after its share of horizon more iterations, which is
     * s^2.r / (n.(n + r)) for r more visits. With an infinite horizon this is the variance of the mean, s^2 / n.
     */
    double meanVariance(AbstractAction action, double horizon, int totalVisits) {
        ActionStats stats = root.getActionStats(action);
        int n = stats.nVisits;
        double mean = stats.totValue[root.decisionPlayer] / n;
        double variance = Math.max(0.0, stats.squaredTotValue[root.decisionPlayer] / n - mean * mean);
        if (Double.isInfinite(horizon))
            return variance / n;
        double r = horizon * n / totalVisits;
        return variance * r / (n * (n + r));
    }
}
