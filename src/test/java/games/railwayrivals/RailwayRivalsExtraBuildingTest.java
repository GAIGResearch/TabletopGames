package games.railwayrivals;

import games.railwayrivals.actions.StayOut;
import games.railwayrivals.actions.StopBuilding;
import games.railwayrivals.components.Run;
import org.junit.Test;

import java.util.List;

import static games.railwayrivals.RailwayRivalsTestUtils.*;
import static org.junit.Assert.*;

/**
 * Building between races: when it comes, who builds and in what order, and what it costs. The races are from Derby to
 * Nottingham and back, by the track of the last player only, who stays out. The run from York to Newport is held over and
 * never joined, but as long as it is there another run may follow.
 */
public class RailwayRivalsExtraBuildingTest {

    private static final Run DERBY_TO_NOTTINGHAM = new Run(41, 42), NOTTINGHAM_TO_DERBY = new Run(42, 41);
    private static final Run PRESTON_TO_BOLTON = new Run(31, 24);
    private static final Run YORK_TO_NEWPORT = new Run(14, 54);
    private static final int N_PLAYERS = 4;

    private final RailwayRivalsForwardModel fm = new RailwayRivalsForwardModel();

    /**
     * A state with these runs held over, and extra building after every race unless the parameters change that.
     */
    private static RailwayRivalsGameState withRuns(List<Run> runs, Object... namesAndValues) {
        RailwayRivalsParameters params = params("nRaces", 0, "townsLeftOut", 30, "specialRaces", "", "racesBetweenBuilding", 1);
        for (int i = 0; i < namesAndValues.length; i += 2)
            params.setParameterValue((String) namesAndValues[i], namesAndValues[i + 1]);
        RailwayRivalsGameState state = raceState(N_PLAYERS, params);
        layTrack(state, N_PLAYERS - 1, "A55", "B54", "C54", "D54");
        state.heldOver.addAll(runs);
        return state;
    }

    /**
     * A state for one race, and then extra building.
     */
    private static RailwayRivalsGameState oneRace(Object... namesAndValues) {
        return withRuns(List.of(DERBY_TO_NOTTINGHAM, YORK_TO_NEWPORT), namesAndValues);
    }

    /**
     * Ends the Building Stage, and goes through the first race to the extra building.
     */
    private void startExtraBuilding(RailwayRivalsGameState state) {
        endBuilding(fm, state);
        play(fm, state, new StayOut());
        assertExtraBuilding(state);
    }

    private static void assertExtraBuilding(RailwayRivalsGameState state) {
        assertTrue(state.isNotTerminal());
        assertEquals(RailwayRivalsPhase.EXTRA_BUILDING, state.getGamePhase());
        assertNull(state.getCurrentRun());
    }

    private static void assertRace(RailwayRivalsGameState state, Run run, int racesRun) {
        assertEquals(RailwayRivalsPhase.ENTER_RACE, state.getGamePhase());
        assertEquals(run, state.getCurrentRun());
        assertEquals(racesRun, state.getRacesRun());
    }

    // When it comes

    @Test
    public void extraBuildingComesAfterEverySecondRace() {
        RailwayRivalsGameState state = withRuns(List.of(DERBY_TO_NOTTINGHAM, NOTTINGHAM_TO_DERBY, DERBY_TO_NOTTINGHAM,
                NOTTINGHAM_TO_DERBY, YORK_TO_NEWPORT), "racesBetweenBuilding", 2);
        endBuilding(fm, state);
        for (int racesRun = 1; racesRun <= 3; racesRun += 2) {
            assertRace(state, DERBY_TO_NOTTINGHAM, racesRun);
            play(fm, state, new StayOut());
            assertRace(state, NOTTINGHAM_TO_DERBY, racesRun + 1);
            play(fm, state, new StayOut());
            assertExtraBuilding(state);
            everyoneStops(fm, state);
        }
        assertGameOver(state);
        assertEquals(4, state.getRacesRun());
    }

    @Test
    public void racesBetweenBuildingIsAParameter() {
        RailwayRivalsGameState state = withRuns(List.of(DERBY_TO_NOTTINGHAM, NOTTINGHAM_TO_DERBY, DERBY_TO_NOTTINGHAM,
                YORK_TO_NEWPORT), "racesBetweenBuilding", 3);
        endBuilding(fm, state);
        play(fm, state, new StayOut());
        play(fm, state, new StayOut());
        assertRace(state, DERBY_TO_NOTTINGHAM, 3);
        play(fm, state, new StayOut());
        assertExtraBuilding(state);
    }

    @Test
    public void runNobodyCouldUseCountsAsARace() {
        // the line from Preston has two owners, who may neither pay each other nor run a train together
        Object[] params = {"racesBetweenBuilding", 2, "maxFeesPerRival", 0, "exchangeOfRunningPowers", false, "jointRuns", false};
        RailwayRivalsGameState first = withRuns(List.of(PRESTON_TO_BOLTON, DERBY_TO_NOTTINGHAM, YORK_TO_NEWPORT), params);
        RailwayRivalsGameState second = withRuns(List.of(DERBY_TO_NOTTINGHAM, PRESTON_TO_BOLTON, YORK_TO_NEWPORT), params);
        for (RailwayRivalsGameState state : List.of(first, second)) {
            layTrack(state, 0, "D3", "D4", "D5", "D6");
            layTrack(state, 1, "D6", "E7", "F6");
            endBuilding(fm, state);
            assertRace(state, DERBY_TO_NOTTINGHAM, state == first ? 2 : 1);
            play(fm, state, new StayOut());
            assertExtraBuilding(state);
            assertEquals(2, state.getRacesRun());
        }
    }

    @Test
    public void thereIsNoExtraBuildingIfNoRunCanFollow() {
        // no run is held over after the race, and all 5 are drawn
        RailwayRivalsGameState state = withRuns(List.of(DERBY_TO_NOTTINGHAM), "nRaces", 5);
        state.runsDrawn = 5;
        endBuilding(fm, state);
        play(fm, state, new StayOut());
        assertGameOver(state);

        // the same with one left to draw
        state = withRuns(List.of(DERBY_TO_NOTTINGHAM), "nRaces", 5);
        state.runsDrawn = 4;
        startExtraBuilding(state);
        assertEquals(4, state.getRunsDrawn());
    }

    @Test
    public void drawsThatGiveNoRaceAreNotFollowedByMoreBuilding() {
        RailwayRivalsGameState state = oneRace("nRaces", 3);
        leaveNumbers(state);
        startExtraBuilding(state);
        everyoneStops(fm, state);
        assertGameOver(state);
        assertEquals(3, state.getRunsDrawn());
        assertEquals(1, state.getRacesRun());
    }

    @Test
    public void thereIsNoExtraBuildingWithoutPoints() {
        RailwayRivalsGameState state = withRuns(List.of(DERBY_TO_NOTTINGHAM, NOTTINGHAM_TO_DERBY), "extraBuildingPoints", 0);
        endBuilding(fm, state);
        play(fm, state, new StayOut());
        assertRace(state, NOTTINGHAM_TO_DERBY, 2);
    }

    @Test
    public void runJoinedByTheBuildingIsRacedNext() {
        // after the last draw, and with more to come
        for (int nRaces : new int[]{1, 5}) {
            // the Building Stage's limit on rounds has no part in this
            RailwayRivalsGameState state = withRuns(List.of(PRESTON_TO_BOLTON, DERBY_TO_NOTTINGHAM), "nRaces", nRaces,
                    "maxBuildingRounds", 1);
            state.runsDrawn = 1;
            layTrack(state, 0, "D3", "D4", "D5", "D6", "E7");
            startExtraBuilding(state);
            assertEquals(List.of(PRESTON_TO_BOLTON), state.getHeldOver());
            play(fm, state, build(state, "E7-F6"));
            // everyone else still has a turn
            for (int player = 0; player < N_PLAYERS; player++) {
                assertExtraBuilding(state);
                assertEquals(player, state.getCurrentPlayer());
                play(fm, state, new StopBuilding());
            }
            assertRace(state, PRESTON_TO_BOLTON, 2);
            assertEquals(0, state.getCurrentPlayer());
            assertEquals(1, state.getRunsDrawn());
            assertEquals(List.of(), state.getHeldOver());
        }
    }

    // The order of the players

    @Test
    public void poorestPlayerBuildsFirstAndTiesGoBySeat() {
        RailwayRivalsGameState state = withRuns(List.of(DERBY_TO_NOTTINGHAM, NOTTINGHAM_TO_DERBY));
        state.money = new int[]{30, 10, 20, 10};
        endBuilding(fm, state);
        int round = state.getRoundCounter();
        play(fm, state, new StayOut());
        assertExtraBuilding(state);
        assertEquals(1, state.getFirstPlayer());
        assertEquals(List.of(3, 2, 0), state.getToAct());
        assertEquals(round + 1, state.getRoundCounter());
        for (int player : new int[]{1, 3, 2, 0}) {
            assertExtraBuilding(state);
            assertEquals(player, state.getCurrentPlayer());
            play(fm, state, new StopBuilding());
        }
        assertRace(state, NOTTINGHAM_TO_DERBY, 2);
        assertEquals(round + 2, state.getRoundCounter());
        assertArrayEquals(new int[]{30, 10, 20, 10}, state.money);
    }

    @Test
    public void orderDoesNotChangeWithTheMoneyPaid() {
        RailwayRivalsGameState state = oneRace();
        startAt(state, "M47", "D3");
        layTrack(state, 2, "D3", "D4");
        state.money = new int[]{12, 10, 11, 30};
        startExtraBuilding(state);
        assertEquals(1, state.getCurrentPlayer());
        // 1 for the junction in D4 and 2 for the half of the track in it, so player 2 is now richer than player 0
        play(fm, state, build(state, "D3-D4"));
        assertArrayEquals(new int[]{12, 6, 14, 30}, state.money);
        for (int player : new int[]{1, 2, 0, 3}) {
            assertEquals(player, state.getCurrentPlayer());
            play(fm, state, new StopBuilding());
        }
        assertGameOver(state);
    }

    // Points and money. K11 is a hill, and so are all its neighbours but L10: builds from it cost 5, or 3 to L10. Player 0
    // is the first to build, as everyone has the same.

    @Test
    public void eachPlayerHasTenPointsAndPaysForThemFromTheirAccount() {
        RailwayRivalsGameState state = oneRace();
        startAt(state, "K11", "K11");
        startExtraBuilding(state);
        assertEquals(10, state.getBuildingPoints());
        assertActions(stopOr(state, "K11-K10", "K11-K12", "K11-J10", "K11-J11", "K11-L10", "K11-L11"), state);
        play(fm, state, build(state, "K11-L10"));
        assertEquals(0, state.getCurrentPlayer());
        assertEquals(7, state.getBuildingPoints());                     // 10 - 3
        assertArrayEquals(new int[]{17, 20, 20, 20}, state.money);
        play(fm, state, build(state, "L10-M10"));
        assertEquals(6, state.getBuildingPoints());
        assertArrayEquals(new int[]{16, 20, 20, 20}, state.money);
        play(fm, state, new StopBuilding());
        // what is not used costs nothing
        assertArrayEquals(new int[]{16, 20, 20, 20}, state.money);
        assertEquals(1, state.getCurrentPlayer());
        assertEquals(10, state.getBuildingPoints());
    }

    @Test
    public void lackOfMoneyDoesNotPreventABuild() {
        RailwayRivalsGameState state = oneRace();
        startAt(state, "K11");
        state.money[0] = 2;
        startExtraBuilding(state);
        assertActions(stopOr(state, "K11-K10", "K11-K12", "K11-J10", "K11-J11", "K11-L10", "K11-L11"), state);
        playBuilds(fm, state, "K11-K12", "K12-K13");                    // 5 each
        assertEquals(-8, state.getMoney(0));
        // all 10 points are spent
        assertExtraBuilding(state);
        assertEquals(1, state.getCurrentPlayer());
    }

    @Test
    public void paymentsToRivalsDoNotUsePoints() {
        RailwayRivalsGameState state = oneRace("extraBuildingPoints", 2);
        startAt(state, "D3");
        layTrack(state, 1, "D3", "D4", "D5");
        startExtraBuilding(state);
        play(fm, state, build(state, "D3-D4"));
        // cost 1; and 3 to player 1, for the junction in D4 and the half of the track there
        assertEquals(1, state.getBuildingPoints());
        assertArrayEquals(new int[]{16, 23, 20, 20}, state.money);
        play(fm, state, build(state, "D4-D5"));
        // cost 1; and 5 to player 1, for the junction in D5 and both halves of the track
        assertArrayEquals(new int[]{10, 28, 20, 20}, state.money);
        assertEquals(1, state.getCurrentPlayer());
    }

    @Test
    public void firstRailwayToATownStillGetsTheBonus() {
        RailwayRivalsGameState state = oneRace();
        startAt(state, "G6", "F7");                                     // both beside Bolton, F6
        startExtraBuilding(state);
        play(fm, state, build(state, "G6-F6"));
        assertArrayEquals(new int[]{25, 20, 20, 20}, state.money);      // 20 - 1 + 6
        play(fm, state, new StopBuilding());
        play(fm, state, build(state, "F7-F6"));
        assertArrayEquals(new int[]{25, 19, 20, 20}, state.money);
    }

    @Test
    public void pointsAreNotSavedForTheNextTime() {
        RailwayRivalsGameState state = withRuns(List.of(DERBY_TO_NOTTINGHAM, NOTTINGHAM_TO_DERBY, YORK_TO_NEWPORT));
        startAt(state, "D3");
        startExtraBuilding(state);
        play(fm, state, build(state, "D3-D4"));
        everyoneStops(fm, state);
        assertArrayEquals(new int[N_PLAYERS], state.savedPoints);
        play(fm, state, new StayOut());
        assertExtraBuilding(state);
        assertEquals(0, state.getCurrentPlayer());                      // with 19, the poorest
        assertEquals(10, state.getBuildingPoints());
        assertEquals(10, state.getPointsFor(5));
    }

    // The end of a turn

    @Test
    public void turnEndsByItselfWhenThePointsLeftAreTooFew() {
        // K11 and K12 are hills, so every way on from them costs at least 3
        RailwayRivalsGameState state = oneRace("extraBuildingPoints", 7);
        startAt(state, "K11");
        startExtraBuilding(state);
        assertEquals(7, state.getBuildingPoints());
        play(fm, state, build(state, "K11-K12"));
        assertEquals(1, state.getCurrentPlayer());
        assertEquals(7, state.getBuildingPoints());
        assertArrayEquals(new int[]{15, 20, 20, 20}, state.money);      // the 2 left over are not charged
        assertArrayEquals(new int[N_PLAYERS], state.savedPoints);
    }

    @Test
    public void playerWhoCanAffordNothingIsStillGivenATurn() {
        RailwayRivalsGameState state = oneRace("extraBuildingPoints", 2);
        startAt(state, "K11", "K11");
        startExtraBuilding(state);
        for (int player = 0; player < 2; player++) {
            assertEquals(player, state.getCurrentPlayer());
            assertActions(stopOr(state), state);
            play(fm, state, new StopBuilding());
        }
    }

    @Test
    public void nextRaceStartsWhenTheLastPlayersPointsAreSpent() {
        RailwayRivalsGameState state = withRuns(List.of(DERBY_TO_NOTTINGHAM, NOTTINGHAM_TO_DERBY), "extraBuildingPoints", 1);
        startAt(state, "M47", "M47", "D3", "M47");
        state.money = new int[]{10, 10, 30, 25};
        startExtraBuilding(state);
        for (int i = 0; i < 3; i++)
            play(fm, state, new StopBuilding());
        assertEquals(2, state.getCurrentPlayer());
        play(fm, state, build(state, "D3-D4"));
        assertRace(state, NOTTINGHAM_TO_DERBY, 2);
        assertArrayEquals(new int[]{10, 10, 29, 25}, state.money);
    }
}
