package players.mcts;

import core.actions.AbstractAction;
import org.junit.Test;

import static org.junit.Assert.*;
import static players.mcts.MCTSTimeManagerTest.treeWithStats;

public class RootStatisticsTest {

    private static boolean settled(SingleTreeNode root, double horizon, double confidence) {
        return new RootStatistics(root).leaderSettled(horizon, confidence);
    }

    @Test
    public void meanVarianceShrinksWithShorterHorizon() {
        SingleTreeNode root = treeWithStats(new double[]{100, 0.5, 0.25});
        RootStatistics statistics = new RootStatistics(root);
        AbstractAction action = statistics.actions().get(0);
        // s^2 / n with an infinite horizon; s^2.r / (n.(n + r)) with r = 100 of the 700 more iterations
        assertEquals(0.0025, statistics.meanVariance(action, Double.POSITIVE_INFINITY, 700), 1e-12);
        assertEquals(0.00125, statistics.meanVariance(action, 700, 700), 1e-12);
        assertEquals(0.0, statistics.meanVariance(action, 0, 700), 1e-12);
    }

    @Test
    public void clearLeaderIsSettledAndNearTieIsNot() {
        // a gap of 0.5 is about 7 standard errors, and one of 0.02 is about 0.3
        assertTrue(settled(treeWithStats(new double[]{100, 0.5, 0.25}, new double[]{100, 0.0, 0.25}),
                Double.POSITIVE_INFINITY, 0.95));
        assertFalse(settled(treeWithStats(new double[]{100, 0.5, 0.25}, new double[]{100, 0.48, 0.25}),
                Double.POSITIVE_INFINITY, 0.95));
        // and one close challenger is enough to unsettle a leader that is well clear of the others
        assertFalse(settled(treeWithStats(new double[]{100, 0.5, 0.25}, new double[]{100, 0.48, 0.25},
                new double[]{100, 0.0, 0.25}), Double.POSITIVE_INFINITY, 0.95));
    }

    @Test
    public void higherConfidenceNeedsBiggerGap() {
        // a gap of 0.25 is about 3.5 standard errors: enough for 95% over six comparisons, but not for 99.99%
        SingleTreeNode root = treeWithStats(new double[]{100, 0.5, 0.25}, new double[]{100, 0.25, 0.25});
        assertTrue(settled(root, Double.POSITIVE_INFINITY, 0.95));
        assertFalse(settled(root, Double.POSITIVE_INFINITY, 0.9999));
    }

    @Test
    public void shorterHorizonSettlesSooner() {
        // a gap of 0.1 is 1.4 standard errors of the true means, but 4.7 of the change in 10 more visits each
        SingleTreeNode root = treeWithStats(new double[]{100, 0.5, 0.25}, new double[]{100, 0.4, 0.25});
        assertFalse(settled(root, Double.POSITIVE_INFINITY, 0.95));
        assertFalse(settled(root, 7000, 0.95));
        assertTrue(settled(root, 70, 0.95));
        assertTrue(settled(root, 0, 0.95));
    }

    @Test
    public void unvisitedActionsAreNotConsidered() {
        // the near-tie is unvisited (with its value left in place)
        SingleTreeNode root = treeWithStats(new double[]{100, 0.5, 0.25}, new double[]{100, 0.0, 0.25});
        AbstractAction action = new RootStatistics(root).actions().get(1);
        root.getActionStats(action).totValue[root.decisionPlayer] = 0.0;
        root.getActionStats(action).nVisits = 0;
        assertTrue(settled(root, Double.POSITIVE_INFINITY, 0.95));
        // and a leader with no visited challenger is settled
        assertTrue(settled(treeWithStats(new double[]{10, 0.5, 0.25}, new double[]{0, 0.0, 0.0}),
                Double.POSITIVE_INFINITY, 0.95));
    }

    @Test
    public void zeroVarianceIsSettledOnlyIfStrictlyAhead() {
        assertTrue(settled(treeWithStats(new double[]{1, 1.0, 0.0}, new double[]{1, -1.0, 0.0}),
                Double.POSITIVE_INFINITY, 0.95));
        assertFalse(settled(treeWithStats(new double[]{1, 1.0, 0.0}), Double.POSITIVE_INFINITY, 0.95));
        // the variance of one action is enough to make it a test
        assertFalse(settled(treeWithStats(new double[]{1, 1.0, 0.0}, new double[]{2, 0.0, 1.0},
                new double[]{1, -1.0, 0.0}), Double.POSITIVE_INFINITY, 0.95));
    }

    @Test
    public void mostVisitedAndHighestValuedAreIndependent() {
        SingleTreeNode root = treeWithStats(new double[]{10, 0.5, 0.25}, new double[]{40, 0.2, 0.25},
                new double[]{20, 0.1, 0.25});
        RootStatistics statistics = new RootStatistics(root);
        assertEquals(statistics.actions().get(0), statistics.highestValued());
        assertEquals(statistics.actions().get(1), statistics.mostVisited());
        assertArrayEquals(new int[]{40, 20}, statistics.topTwoVisits());
    }

    @Test
    public void noActionIsBestIfNoneHasBeenVisited() {
        RootStatistics statistics = new RootStatistics(treeWithStats(new double[]{0, 0.0, 0.0}));
        assertNull(statistics.mostVisited());
        assertNull(statistics.highestValued());
        assertArrayEquals(new int[]{0, 0}, statistics.topTwoVisits());
    }
}
