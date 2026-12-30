package games.railwayrivals;

import games.railwayrivals.actions.StopBuilding;
import org.junit.Before;
import org.junit.Test;

import static games.railwayrivals.RailwayRivalsTestUtils.*;
import static org.junit.Assert.*;

/**
 * Building points saved from earlier rounds. K11 is a hill, and so are all its neighbours but L10: builds from it cost 5,
 * or 3 to L10.
 */
public class RailwayRivalsSavingsTest {

    private final RailwayRivalsForwardModel fm = new RailwayRivalsForwardModel();
    private RailwayRivalsGameState state;

    @Before
    public void setup() {
        state = newState(3, params());
        startAt(state, "K11", "M47", "M47");
    }

    @Test
    public void unusedPointsAreAddedToSavingsWhenATurnEnds() {
        startAt(state, "D3");
        beginTurn(state, 0, 0, 4);
        state.savedPoints = new int[]{30, 1, 2};
        play(fm, state, build(state, "D3-D4"));
        assertArrayEquals(new int[]{30, 1, 2}, state.savedPoints);
        play(fm, state, new StopBuilding());
        assertArrayEquals(new int[]{33, 1, 2}, state.savedPoints);     // 30 + (4 - 1), with no limit
        play(fm, state, new StopBuilding());
        assertArrayEquals(new int[]{33, 5, 2}, state.savedPoints);     // 1 + 4
    }

    @Test
    public void savingsCountOnlyTowardsBuildsOfFiveOrMore() {
        beginTurn(state, 0, 0, 3);
        state.savedPoints = new int[]{4, 9, 9};
        assertEquals(3, state.getPointsFor(1));
        assertEquals(3, state.getPointsFor(4));
        assertEquals(7, state.getPointsFor(5));                         // 3 + 4
        assertEquals(7, state.getPointsFor(6));
    }

    @Test
    public void savingsMakeOnlyTheDearestBuildsPossible() {
        beginTurn(state, 0, 0, 2);
        state.savedPoints[0] = 3;
        // 2 + 3 = 5 for the hills, but only 2 for L10, which costs 3
        assertActions(stopOr(state, "K11-K10", "K11-K12", "K11-J10", "K11-J11", "K11-L11"), state);
        // 2 + 2 = 4 is not enough for anything
        state.savedPoints[0] = 2;
        assertActions(stopOr(state), state);
    }

    @Test
    public void savingsCanPayForTheMerseyTunnel() {
        startAt(state, "A9");
        beginTurn(state, 0, 0, 4);
        assertActions(stopOr(state, "A9-A10"), state);
        state.savedPoints[0] = 1;
        assertActions(stopOr(state, "A9-A10", "A9-B8"), state);
    }

    @Test
    public void savingsAreSpentBeforeTheAllowance() {
        beginTurn(state, 0, 0, 5);
        state.savedPoints[0] = 3;
        play(fm, state, build(state, "K11-K12"));
        assertEquals(0, state.getSavedPoints(0));                       // 3 of the 5
        assertEquals(3, state.getBuildingPoints());                     // the other 2, from 5
    }

    @Test
    public void allowanceIsNotTouchedWhenSavingsCoverTheCost() {
        beginTurn(state, 0, 0, 3);
        state.savedPoints[0] = 6;
        play(fm, state, build(state, "K11-K12"));
        assertEquals(1, state.getSavedPoints(0));                       // 6 - 5
        assertEquals(3, state.getBuildingPoints());
    }

    @Test
    public void savingsAreNotSpentOnCheaperBuilds() {
        beginTurn(state, 0, 0, 4);
        state.savedPoints[0] = 6;
        play(fm, state, build(state, "K11-L10"));
        assertEquals(6, state.getSavedPoints(0));
        assertEquals(1, state.getBuildingPoints());                     // 4 - 3
    }

    @Test
    public void savingsAreLostWhenTheBuildingStageEnds() {
        // ended by a round in which nobody builds
        beginTurn(state, 0, 0, 4);
        state.savedPoints = new int[]{3, 1, 2};
        for (int i = 0; i < 3; i++) {
            assertBuildingStageGoesOn(state);
            play(fm, state, new StopBuilding());
        }
        assertBuildingStageOver(state);
        assertArrayEquals(new int[3], state.savedPoints);

        // ended in mid-round by the number of towns reached
        state = raceState(3);
        state.savedPoints = new int[]{3, 1, 2};
        endBuilding(fm, state);
        assertArrayEquals(new int[3], state.savedPoints);
    }

    @Test
    public void leastCostForSavingsIsAParameter() {
        state = newState(3, params("minCostForSavings", 3));
        startAt(state, "K11", "M47", "M47");
        beginTurn(state, 0, 0, 2);
        state.savedPoints[0] = 1;
        assertEquals(2, state.getPointsFor(2));
        assertEquals(3, state.getPointsFor(3));                         // 2 + 1
        assertActions(stopOr(state, "K11-L10"), state);
        play(fm, state, build(state, "K11-L10"));
        assertEquals(0, state.getSavedPoints(0));
    }
}
