package games.railwayrivals;

import games.railwayrivals.actions.EnterRace;
import games.railwayrivals.actions.StayOut;
import org.junit.Test;

import java.util.*;

import static games.railwayrivals.RailwayRivalsTestUtils.*;
import static org.junit.Assert.*;

/**
 * The running of a race, from Derby (A55) to Nottingham (D54), and its prizes. The die has one face, so that the lengths
 * of the routes decide the order.
 */
public class RailwayRivalsRaceTest {

    // Lines with no hex in common but the two towns, unless noted. None has a hill but WITH_HILL.
    private static final String[] THREE = {"A55", "B54", "C54", "D54"};
    private static final String[] FOUR = {"A55", "B55", "C56", "D55", "D54"};
    private static final String[] SIX = {"A55", "A54", "A53", "B52", "C53", "D53", "D54"};
    // these two have hexes in common with FOUR
    private static final String[] FIVE = {"A55", "A56", "B56", "C56", "D55", "D54"};
    private static final String[] SIX_BY_THE_SOUTH = {"A55", "A56", "B56", "C57", "D56", "D55", "D54"};
    // 5 steps, the third of them into the hill at B53; it has hexes in common with THREE and SIX
    private static final String[] WITH_HILL = {"A55", "A54", "A53", "B53", "C54", "D54"};

    private final RailwayRivalsForwardModel fm = new RailwayRivalsForwardModel();

    /**
     * Runs the race with players from 0 each on their own line, and checks what every player receives.
     */
    private void assertPrizes(RailwayRivalsGameState state, String[][] lines, int... expected) {
        for (int p = 0; p < lines.length; p++)
            layTrack(state, p, lines[p]);
        int[] before = state.money.clone();
        startRace(fm, state, 41, 42);
        assertEquals("arrangement: players in the race", lines.length, 1 + state.getToAct().size());
        everyoneEnters(fm, state);
        int[] prizes = new int[before.length];
        for (int p = 0; p < prizes.length; p++)
            prizes[p] = state.money[p] - before[p];
        assertArrayEquals(Arrays.toString(prizes), expected, prizes);
        assertGameOver(state);
    }

    private void assertPrizes(String die, String[][] lines, int... expected) {
        assertPrizes(raceState(expected.length, "averageDie", die), lines, expected);
    }

    // The order of the trains

    @Test
    public void trainThatFinishesInAnEarlierTurnIsAhead() {
        // THREE finishes in the first turn. In the second FOUR is 2 past the post, and SIX is just at it.
        assertPrizes("3", new String[][]{SIX, FOUR, THREE}, 0, 10, 20);
    }

    @Test
    public void furthestPastThePostIsAheadInTheSameTurn() {
        // 6 less 6, 4 and 3
        assertPrizes("6", new String[][]{SIX, FOUR, THREE}, 0, 10, 20);
    }

    @Test
    public void hillCountsAsASecondStep() {
        // 5 steps and a hill, against 5 steps: a roll of 6 takes them 0 and 1 past the post
        assertPrizes("6", new String[][]{WITH_HILL, FIVE}, 10, 20, 0);
        // the same without the delay
        assertPrizes(raceState(3, "averageDie", "6", "hillDelay", 0), new String[][]{WITH_HILL, FIVE}, 15, 15, 0);
    }

    @Test
    public void trainStoppedBesideAHillIsNotDelayedAgain() {
        // After the first roll of 3 the train is 2 steps on, at the side of B53. The second takes it into B53 for 1 and on
        // for the 2 steps left. So it draws with a train that has 6 open steps.
        assertPrizes("3", new String[][]{WITH_HILL, SIX_BY_THE_SOUTH}, 15, 15, 0);
    }

    @Test
    public void eachTrainHasItsOwnRolls() {
        Set<List<Integer>> prizes = new HashSet<>();
        RailwayRivalsParameters params = params("nRaces", 0, "townsLeftOut", 30, "specialRaces", "");
        for (int seed = 0; seed < 60; seed++) {
            params.setRandomSeed(seed);
            RailwayRivalsGameState state = raceState(3, params);
            layTrack(state, 0, THREE);
            layTrack(state, 1, THREE);
            startRace(fm, state, 41, 42);
            everyoneEnters(fm, state);
            prizes.add(List.of(state.money[0] - 20, state.money[1] - 20));
        }
        assertEquals(Set.of(List.of(20, 10), List.of(15, 15), List.of(10, 20)), prizes);
    }

    // Prizes

    @Test
    public void twoEqualFirstShareBothPrizes() {
        assertPrizes("5", new String[][]{THREE, FOUR, THREE, FOUR}, 15, 0, 15, 0);
    }

    @Test
    public void threeEqualFirstShareBothPrizes() {
        assertPrizes("5", new String[][]{THREE, THREE, FOUR, THREE}, 10, 10, 0, 10);
    }

    @Test
    public void equalSecondsShareTheSecondPrize() {
        assertPrizes("5", new String[][]{FOUR, THREE, FOUR}, 5, 20, 5);
    }

    @Test
    public void pointsThatDoNotDivideGoToThePoorest() {
        // 10 between three: 3 each, and 1 to player 2
        RailwayRivalsGameState state = raceState(4, "averageDie", "5");
        state.money = new int[]{5, 30, 10, 20};
        assertPrizes(state, new String[][]{THREE, FOUR, FOUR, FOUR}, 20, 3, 4, 3);
        // 10 between four: 2 each, and 1 to players 4 and 2
        state = raceState(5, "averageDie", "5");
        state.money = new int[]{5, 30, 10, 20, -2};
        assertPrizes(state, new String[][]{THREE, FOUR, FOUR, FOUR, FOUR}, 20, 2, 3, 2, 3);
    }

    @Test
    public void equallyPoorPlayersGetTheOddPointsBySeat() {
        assertPrizes("5", new String[][]{FOUR, FOUR, THREE, FOUR}, 4, 3, 20, 3);
    }

    @Test
    public void prizesAreParameters() {
        RailwayRivalsGameState state = raceState(3, "averageDie", "5", "firstPrize", 26, "secondPrize", 7);
        assertPrizes(state, new String[][]{THREE, FOUR}, 26, 7, 0);
        state = raceState(3, "averageDie", "5", "firstPrize", 26, "secondPrize", 7);
        assertPrizes(state, new String[][]{THREE, THREE}, 17, 16, 0);           // 33 between two
    }

    @Test
    public void trainRacingAloneWinsTheFirstPrize() {
        assertPrizes(raceState(3), new String[][]{THREE}, 20, 0, 0);
    }

    @Test
    public void nothingIsWonIfNobodyEnters() {
        RailwayRivalsGameState state = raceState(3);
        layTrack(state, 0, THREE);
        layTrack(state, 1, THREE);
        startRace(fm, state, 41, 42);
        play(fm, state, new StayOut());
        play(fm, state, new StayOut());
        assertGameOver(state);
        assertArrayEquals(new int[]{20, 20, 20}, state.money);
        assertEquals(1, state.getRacesRun());
    }

    // Payments

    @Test
    public void accountCanGoBelowZero() {
        RailwayRivalsGameState state = raceState(3, "averageDie", "6");
        layTrack(state, 0, THREE);
        layTrack(state, 1, FOUR);
        // player 2 has the first 2 steps of SIX, and player 0 the other 4
        layTrack(state, 2, "A55", "A54", "A53");
        layTrack(state, 0, "A53", "B52", "C53", "D53", "D54");
        state.money = new int[]{20, 20, 0};
        startRace(fm, state, 41, 42);
        everyoneEnters(fm, state);
        assertArrayEquals(new int[]{44, 30, -4}, state.money);          // 20 + 4 + 20, 20 + 10, 0 - 4
    }

    @Test
    public void poorestIsJudgedAfterThePayments() {
        RailwayRivalsGameState state = raceState(4, "averageDie", "5");
        layTrack(state, 0, THREE);
        layTrack(state, 1, "A55", "B55");
        layTrack(state, 2, FOUR);
        layTrack(state, 3, FOUR);
        state.money = new int[]{50, 12, 10, 11};
        startRace(fm, state, 41, 42);
        enter(fm, state);                                               // player 0
        play(fm, state, new EnterRace(route(state, "A55 B55 C56 D55 D54", 1, 2, 2, 2)));
        enter(fm, state);                                               // player 3
        enter(fm, state);                                               // player 2
        // After the payment of 3 they have 50, 9, 13 and 11. The prizes are 20, 4, 3 and 3.
        assertArrayEquals(new int[]{70, 13, 16, 14}, state.money);
    }
}
