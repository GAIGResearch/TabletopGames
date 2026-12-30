package games.railwayrivals;

import games.railwayrivals.actions.StopBuilding;
import org.junit.Before;
import org.junit.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static games.railwayrivals.RailwayRivalsTestUtils.*;
import static org.junit.Assert.*;

/**
 * The end of a turn and of a round of building.
 */
public class RailwayRivalsTurnTest {

    private final RailwayRivalsForwardModel fm = new RailwayRivalsForwardModel();
    private RailwayRivalsGameState state;

    @Before
    public void setup() {
        state = newState(3, params("averageDie", "4"));
        startAt(state, "A9", "D32", "M47");
    }

    @Test
    public void turnEndsWhenThePlayerStops() {
        beginTurn(state, 0, 0, 3);
        play(fm, state, build(state, "A9-A10"));
        assertEquals(0, state.getCurrentPlayer());
        play(fm, state, new StopBuilding());
        assertEquals(1, state.getCurrentPlayer());
        assertEquals(List.of(2), state.getToAct());
        // the same roll for everyone, whatever the last player used
        assertEquals(3, state.getBuildingRoll());
        assertEquals(3, state.getBuildingPoints());
    }

    @Test
    public void turnEndsByItselfWhenThePointsAreSpent() {
        beginTurn(state, 0, 0, 2);
        playBuilds(fm, state, "A9-A10", "A10-B10");
        assertEquals(1, state.getCurrentPlayer());
        assertEquals(2, state.getBuildingPoints());
        assertEquals(0, state.getSavedPoints(0));
    }

    @Test
    public void turnEndsByItselfWhenThePointsLeftAreTooFew() {
        // K11 and K12 are hills, so every way on from them costs at least 3
        startAt(state, "K11");
        beginTurn(state, 0, 0, 5);
        state.savedPoints[0] = 1;
        play(fm, state, build(state, "K11-K12"));
        assertEquals(1, state.getCurrentPlayer());
        assertEquals(1, state.getSavedPoints(0));                   // 1 + 5 - 5
    }

    @Test
    public void turnGoesOnIfSavingsAllowAnotherBuild() {
        startAt(state, "K11");
        beginTurn(state, 0, 0, 3);
        state.savedPoints[0] = 5;
        play(fm, state, build(state, "K11-L10"));                   // 3, all of the allowance
        assertEquals(0, state.getCurrentPlayer());
        assertEquals(0, state.getBuildingPoints());
        // the ways on from L10 cost 1 or 3, too little to use savings
        assertActions(stopOr(state, "K11-K10", "K11-K12", "K11-J10", "K11-J11", "K11-L11"), state);
    }

    @Test
    public void turnEndsIfSavingsAreTooFewForAnotherBuild() {
        startAt(state, "K11");
        beginTurn(state, 0, 0, 3);
        state.savedPoints[0] = 4;
        play(fm, state, build(state, "K11-L10"));
        assertEquals(1, state.getCurrentPlayer());
        assertEquals(4, state.getSavedPoints(0));
    }

    @Test
    public void playerWhoCanAffordNothingIsStillGivenATurn() {
        startAt(state, "A9", "K11", "M47");
        beginTurn(state, 0, 0, 2);
        play(fm, state, new StopBuilding());
        assertEquals(1, state.getCurrentPlayer());
        assertActions(stopOr(state), state);
        play(fm, state, new StopBuilding());
        assertEquals(2, state.getCurrentPlayer());
        assertArrayEquals(new int[]{2, 2, 0}, state.savedPoints);
    }

    @Test
    public void firstPlayerMovesOnAndTheDieIsRolledWhenARoundEnds() {
        beginTurn(state, 0, 2, 2);
        playBuilds(fm, state, "M47-L47", "L47-K47");
        assertEquals(1, state.getFirstPlayer());
        assertEquals(1, state.getCurrentPlayer());
        assertEquals(List.of(2, 0), state.getToAct());
        // every face of the die is a 4
        assertEquals(4, state.getBuildingRoll());
        assertEquals(4, state.getBuildingPoints());

        // from the last seat, back to player 0
        beginTurn(state, 2, 1, 2);
        state.builtThisRound = true;
        play(fm, state, new StopBuilding());
        assertEquals(0, state.getFirstPlayer());
        assertEquals(0, state.getCurrentPlayer());
        assertEquals(List.of(1, 2), state.getToAct());
    }

    @Test
    public void rollForTheNextRoundIsRandom() {
        state = newState(3, params());
        startAt(state, "A9", "D32", "M47");
        beginTurn(state, 0, 2, 3);
        state.builtThisRound = true;
        Set<Integer> rolls = new HashSet<>();
        // Each copy has its own random number generator, and is otherwise the same. A face on one side in six is missed
        // by all 300 with a chance of (5/6)^300, about 10^-24.
        for (int i = 0; i < 300; i++) {
            RailwayRivalsGameState copy = (RailwayRivalsGameState) state.copy();
            assertEquals(state, copy);
            play(fm, copy, new StopBuilding());
            assertEquals(1, copy.getCurrentPlayer());
            assertEquals(copy.getBuildingRoll(), copy.getBuildingPoints());
            rolls.add(copy.getBuildingRoll());
        }
        assertEquals(Set.of(2, 3, 4, 5), rolls);
    }
}
