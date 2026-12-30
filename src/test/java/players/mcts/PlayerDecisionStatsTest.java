package players.mcts;

import core.actions.AbstractAction;
import core.actions.SetGridValueAction;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.*;

public class PlayerDecisionStatsTest {

    private final PlayerDecisionStats pds = new PlayerDecisionStats(1);
    private final AbstractAction a = new SetGridValueAction(1, 0, 0, 1);
    private final AbstractAction b = new SetGridValueAction(1, 0, 1, 1);
    private final AbstractAction c = new SetGridValueAction(1, 0, 2, 1);

    /**
     * The results are for player 1; player 0 always gets the opposite
     */
    private void visit(AbstractAction action, double... results) {
        ActionStats stats = pds.actionValues.computeIfAbsent(action, k -> new ActionStats(2));
        for (double r : results)
            stats.update(new double[]{-r, r});
    }

    @Test
    public void mostVisitedAndHighestValuedAreIndependent() {
        visit(a, 1);
        visit(b, 0, 0, 0);
        visit(c, 0.5, 0.5);
        assertEquals(b, pds.mostVisited(List.of(a, b, c)));
        assertEquals(a, pds.highestValued(List.of(a, b, c)));
        assertArrayEquals(new int[]{3, 2}, pds.topTwoVisits(List.of(a, b, c)));
    }

    @Test
    public void onlyTheGivenActionsAreConsidered() {
        visit(a, 1);
        visit(b, 0, 0, 0);
        visit(c, 0.5, 0.5);
        assertEquals(c, pds.mostVisited(List.of(a, c)));
        assertEquals(c, pds.highestValued(List.of(b, c)));
        assertArrayEquals(new int[]{2, 1}, pds.topTwoVisits(List.of(a, c)));
    }

    @Test
    public void unvisitedActionIsNotPreferredToANegativeValue() {
        visit(a);
        visit(b, -1);
        // and c has no statistics at all
        assertEquals(b, pds.highestValued(List.of(a, b, c)));
        assertEquals(b, pds.mostVisited(List.of(a, b, c)));
        assertArrayEquals(new int[]{1, 0}, pds.topTwoVisits(List.of(a, b, c)));
    }

    @Test
    public void noActionIsBestIfNoneHasBeenVisited() {
        visit(a);
        assertNull(pds.mostVisited(List.of(a, b)));
        assertNull(pds.highestValued(List.of(a, b)));
        assertArrayEquals(new int[]{0, 0}, pds.topTwoVisits(List.of(a, b)));
    }

    @Test
    public void varianceIsOfTheResultsForThePlayer() {
        visit(a, 0, 1, 0, 1);
        assertEquals(0.25, pds.actionValues.get(a).varianceOf(1), 1e-12);
        assertEquals(0.5, pds.actionValues.get(a).valueOf(1), 1e-12);
        visit(b, 3);
        assertEquals(0.0, pds.actionValues.get(b).varianceOf(1), 1e-12);
        visit(c);
        assertEquals(0.0, pds.actionValues.get(c).varianceOf(1), 1e-12);
    }
}
