package games.railwayrivals;

import games.railwayrivals.actions.BuildTrack;
import games.railwayrivals.actions.EnterRace;
import games.railwayrivals.actions.StayOut;
import games.railwayrivals.actions.StopBuilding;
import games.railwayrivals.components.Run;
import org.junit.Test;

import java.util.Set;

import static games.railwayrivals.RailwayRivalsTestUtils.*;
import static org.junit.Assert.*;

/**
 * When the Building Stage ends.
 */
public class RailwayRivalsBuildingStageEndTest {

    private final RailwayRivalsForwardModel fm = new RailwayRivalsForwardModel();

    /**
     * Player 0 is about to build with 4 points from G6, next to Bolton (F6). Of the towns only these have no railway.
     */
    private static RailwayRivalsGameState besideBolton(RailwayRivalsParameters params, String... townsNotServed) {
        RailwayRivalsGameState state = newState(3, params);
        // Grimsby and Hull have a railway only because players started there
        startAt(state, "G6", "M47", "K44");
        serveTownsExcept(state, 1, townsNotServed);
        assertEquals("arrangement", townsNotServed.length, countTownsNotReached(state));
        beginTurn(state, 0, 0, 4);
        return state;
    }

    @Test
    public void stageEndsAtOnceWhenOnlyThreeTownsAreLeft() {
        RailwayRivalsGameState state = besideBolton(params(), "F6", "H7", "H3", "M5");
        play(fm, state, build(state, "G6-F5"));
        assertBuildingStageGoesOn(state);
        // with 2 points left, and two players still to act
        play(fm, state, build(state, "G6-F6"));
        assertBuildingStageOver(state);
        assertEquals(26, state.getMoney(0));             // the bonus is still paid: 20 + 6
    }

    @Test
    public void stageGoesOnWithMoreThanThreeTownsLeft() {
        RailwayRivalsGameState state = besideBolton(params(), "F6", "H7", "H3", "M5", "M3");
        play(fm, state, build(state, "G6-F6"));
        assertBuildingStageGoesOn(state);
        assertEquals(0, state.getCurrentPlayer());
        assertEquals(3, state.getBuildingPoints());
    }

    @Test
    public void numberOfTownsLeftOutIsAParameter() {
        // the build leaves 4 towns without a railway
        RailwayRivalsGameState state = besideBolton(params("townsLeftOut", 4), "F6", "H7", "H3", "M5", "M3");
        play(fm, state, build(state, "G6-F6"));
        assertBuildingStageOver(state);
    }

    @Test
    public void stageEndsAfterARoundInWhichNobodyBuilds() {
        RailwayRivalsGameState state = newState(3, params());
        startAt(state, "D3", "M47", "K44");
        beginTurn(state, 1, 1, 3);
        play(fm, state, new StopBuilding());
        play(fm, state, new StopBuilding());
        assertBuildingStageGoesOn(state);
        play(fm, state, new StopBuilding());
        assertBuildingStageOver(state);
    }

    @Test
    public void stageGoesOnIfAnyoneBuiltInTheRound() {
        RailwayRivalsGameState state = newState(3, params());
        startAt(state, "D3", "M47", "K44");
        beginTurn(state, 0, 0, 3);
        play(fm, state, build(state, "D3-D4"));
        for (int i = 0; i < 3; i++)
            play(fm, state, new StopBuilding());
        assertBuildingStageGoesOn(state);
        assertEquals(1, state.getCurrentPlayer());
        // but track built in one round does not count in the next
        for (int i = 0; i < 3; i++) {
            assertBuildingStageGoesOn(state);
            play(fm, state, new StopBuilding());
        }
        assertBuildingStageOver(state);
    }

    /**
     * Plays a round in which player 0 makes one build and the others none.
     */
    private void playRound(RailwayRivalsGameState state) {
        for (int i = 0; i < 3; i++) {
            assertBuildingStageGoesOn(state);
            int player = state.getCurrentPlayer();
            if (player == 0) {
                fm.next(state, fm.computeAvailableActions(state).stream()
                        .filter(a -> a instanceof BuildTrack).findFirst().orElseThrow());
                // the turn may have ended by itself, and the stage with it
                if (state.getCurrentPlayer() != player || state.getGamePhase() != RailwayRivalsPhase.BUILDING) continue;
            }
            play(fm, state, new StopBuilding());
        }
    }

    private static RailwayRivalsGameState firstRound(RailwayRivalsParameters params) {
        RailwayRivalsGameState state = newState(3, params);
        startAt(state, "D3", "M47", "K44");
        beginTurn(state, 0, 0, 3);
        return state;
    }

    @Test
    public void stageEndsAfterTheLastRoundAllowed() {
        RailwayRivalsGameState state = firstRound(params("maxBuildingRounds", 2, "averageDie", "3"));
        playRound(state);
        assertBuildingStageGoesOn(state);
        assertEquals(1, state.getFirstPlayer());
        // playRound checks that the stage goes on until the last player of this round has acted
        playRound(state);
        assertBuildingStageOver(state);
        assertTrue(countTownsNotReached(state) > 3);
    }

    @Test
    public void fiftyRoundsAreAllowed() {
        RailwayRivalsGameState state = firstRound(params("averageDie", "3"));
        for (int round = 1; round <= 50; round++)
            playRound(state);
        assertBuildingStageOver(state);
        assertTrue(countTownsNotReached(state) > 3);
    }

    @Test
    public void racesFollowTheLastRoundAllowed() {
        RailwayRivalsGameState state = firstRound(params("maxBuildingRounds", 1, "averageDie", "3", "nRaces", 0));
        layTrack(state, 2, "A55", "B54", "C54", "D54");
        state.heldOver.add(new Run(41, 42));
        playRound(state);
        assertBuildingStageOver(state);
        assertEquals(new Run(41, 42), state.getCurrentRun());
        assertEquals(2, state.getCurrentPlayer());
        assertActions(Set.of(new EnterRace(route(state, "A55 B54 C54 D54", 2, 2, 2)), new StayOut()), state);
    }
}
