package games.railwayrivals;

import games.railwayrivals.actions.StayOut;
import games.railwayrivals.components.Run;
import org.junit.Test;

import java.util.*;

import static games.railwayrivals.RailwayRivalsTestUtils.*;
import static org.junit.Assert.*;

/**
 * Which race is next: a run held over, or one drawn between two towns. Preston is D3 (31), Bolton F6 (24), Manchester H7
 * (25 and 26), Derby A55 (41) and Nottingham D54 (42).
 */
public class RailwayRivalsRaceChoiceTest {

    private final RailwayRivalsForwardModel fm = new RailwayRivalsForwardModel();

    private static void joinDerbyAndNottingham(RailwayRivalsGameState state) {
        layTrack(state, 0, "A55", "B54", "C54", "D54");
    }

    private static void joinPrestonAndBolton(RailwayRivalsGameState state) {
        layTrack(state, 0, "D3", "D4", "D5", "D6", "E7", "F6");
    }

    private static Set<Integer> numbersOf(Run run) {
        return Set.of(run.from(), run.to());
    }

    private static Set<Integer> numbersUsed(RailwayRivalsGameState state) {
        Set<Integer> used = new TreeSet<>();
        state.numbersUsed.stream().forEach(used::add);
        return used;
    }

    private static void assertNoRace(RailwayRivalsGameState state, int runsDrawn) {
        assertGameOver(state);
        assertEquals(runsDrawn, state.getRunsDrawn());
        assertEquals(0, state.getRacesRun());
    }

    // Runs held over

    @Test
    public void firstRunHeldOverThatIsJoinedIsNext() {
        RailwayRivalsGameState state = raceState(3, "nRaces", 5);
        joinDerbyAndNottingham(state);
        joinPrestonAndBolton(state);
        Run leicesterToCoventry = new Run(44, 45);
        state.heldOver.addAll(List.of(leicesterToCoventry, new Run(24, 31), new Run(41, 42)));
        endBuilding(fm, state);
        assertEquals(new Run(24, 31), state.getCurrentRun());
        assertEquals(List.of(leicesterToCoventry, new Run(41, 42)), state.getHeldOver());
        assertEquals(1, state.getRacesRun());
        play(fm, state, new StayOut());
        assertEquals(new Run(41, 42), state.getCurrentRun());
        assertEquals(List.of(leicesterToCoventry), state.getHeldOver());
        assertEquals(2, state.getRacesRun());
        assertEquals(0, state.getRunsDrawn());          // though 5 can be
    }

    @Test
    public void runHeldOverIsNextOnceItIsJoined() {
        RailwayRivalsGameState state = raceState(3);
        joinDerbyAndNottingham(state);
        state.heldOver.add(new Run(24, 31));
        startRace(fm, state, 41, 42);
        assertEquals(List.of(new Run(24, 31)), state.getHeldOver());
        joinPrestonAndBolton(state);
        play(fm, state, new StayOut());
        assertEquals(new Run(24, 31), state.getCurrentRun());
        assertEquals(List.of(), state.getHeldOver());
    }

    @Test
    public void runNobodyCanUseIsOverAtOnce() {
        // the line from Derby has two owners, who may neither pay each other nor run a train together
        RailwayRivalsGameState state = raceState(3, "maxFeesPerRival", 0, "exchangeOfRunningPowers", false, "jointRuns", false);
        layTrack(state, 0, "A55", "B54");
        layTrack(state, 1, "B54", "C54", "D54");
        joinPrestonAndBolton(state);
        state.heldOver.addAll(List.of(new Run(41, 42), new Run(24, 31)));
        endBuilding(fm, state);
        assertEquals(new Run(24, 31), state.getCurrentRun());
        assertEquals(2, state.getRacesRun());
        assertEquals(List.of(), state.getHeldOver());
        assertArrayEquals(new int[]{20, 20, 20}, state.money);
    }

    @Test
    public void runsStillHeldOverAtTheEndAreLost() {
        RailwayRivalsGameState state = raceState(3, "nRaces", 1);
        joinDerbyAndNottingham(state);
        state.heldOver.add(new Run(24, 31));
        leaveNumbers(state, 41, 42);
        endBuilding(fm, state);
        assertEquals(Set.of(41, 42), numbersOf(state.getCurrentRun()));
        play(fm, state, new StayOut());
        assertGameOver(state);
        assertEquals(1, state.getRacesRun());
    }

    // Draws

    @Test
    public void runIsDrawnFromTheNumbersNotUsed() {
        Set<Run> runs = new HashSet<>();
        RailwayRivalsParameters params = params("nRaces", 1, "townsLeftOut", 30, "specialRaces", "");
        for (int seed = 0; seed < 300; seed++) {
            params.setRandomSeed(seed);
            RailwayRivalsGameState state = raceState(3, params);
            joinDerbyAndNottingham(state);
            leaveNumbers(state, 41, 42);
            endBuilding(fm, state);
            runs.add(state.getCurrentRun());
            assertEquals(1, state.getRunsDrawn());
            assertEquals(1, state.getRacesRun());
            assertTrue(state.isNumberUsed(41) && state.isNumberUsed(42));
        }
        // 42 is first only when it is the number rolled, 1 time in 36
        assertEquals(Set.of(new Run(41, 42), new Run(42, 41)), runs);
    }

    @Test
    public void everyTownNumberCanBeDrawn() {
        Set<Integer> drawn = new HashSet<>();
        RailwayRivalsParameters params = params("nRaces", 1, "townsLeftOut", 30, "specialRaces", "");
        for (int seed = 0; seed < 500; seed++) {
            params.setRandomSeed(seed);
            RailwayRivalsGameState state = raceState(3, params);
            endBuilding(fm, state);
            // no track, so there is no race; but the numbers are used
            assertNoRace(state, 1);
            assertEquals(2, numbersUsed(state).size());
            drawn.addAll(numbersUsed(state));
        }
        // 1000 numbers drawn, so about 28 times each
        assertEquals(36, drawn.size());
    }

    @Test
    public void numberRolledLeadsToTheNextOneFree() {
        // Free are 41, 42 and 66 (Oxford). Of the 36 rolls for the first number, 42 comes from one, 66 from the twelve
        // from 51 up, and 41 from the other 23.
        Map<Integer, Integer> count = new HashMap<>();
        RailwayRivalsParameters params = params("nRaces", 1, "townsLeftOut", 30, "specialRaces", "");
        for (int seed = 0; seed < 360; seed++) {
            params.setRandomSeed(seed);
            RailwayRivalsGameState state = raceState(3, params);
            joinDerbyAndNottingham(state);
            layTrack(state, 0, "D54", "D55", "D56", "D57", "D58", "D59", "D60", "D61", "D62", "D63", "D64", "D65", "D66",
                    "D67", "D68", "C69", "B69");
            leaveNumbers(state, 41, 42, 66);
            endBuilding(fm, state);
            count.merge(state.getCurrentRun().from(), 1, Integer::sum);
        }
        // expected 230, 10 and 120; equal chances would give 120 of each
        assertEquals(230, count.getOrDefault(41, 0), 50);
        assertEquals(10, count.getOrDefault(42, 0), 20);
        assertEquals(120, count.getOrDefault(66, 0), 50);
    }

    @Test
    public void secondNumberTooNearIsRejectedAndStaysFree() {
        Set<Integer> partners = new HashSet<>();
        RailwayRivalsParameters params = params("nRaces", 1, "townsLeftOut", 30, "specialRaces", "");
        for (int seed = 0; seed < 200; seed++) {
            params.setRandomSeed(seed);
            RailwayRivalsGameState state = raceState(3, params);
            joinPrestonAndBolton(state);
            layTrack(state, 0, "F6", "G7", "H7");
            // Bolton to Manchester is only 2 steps, so the run is from or to Preston
            leaveNumbers(state, 24, 26, 31);
            endBuilding(fm, state);
            Set<Integer> numbers = numbersOf(state.getCurrentRun());
            int partner = numbers.contains(24) ? 24 : 26;
            assertEquals(Set.of(31, partner), numbers);
            assertTrue(state.isNumberUsed(31) && state.isNumberUsed(partner));
            assertFalse(state.isNumberUsed(partner == 24 ? 26 : 24));
            partners.add(partner);
        }
        assertEquals(Set.of(24, 26), partners);
    }

    /**
     * Ends the stage with one run to be drawn, which can only be between Bolton and Manchester, joined by this track.
     */
    private RailwayRivalsGameState drawBoltonAndManchester(int minRunLength, String... track) {
        RailwayRivalsGameState state = raceState(3, "nRaces", 1, "minRunLength", minRunLength);
        layTrack(state, 0, track);
        leaveNumbers(state, 24, 25);
        endBuilding(fm, state);
        return state;
    }

    @Test
    public void runIsAtLeastThreeStepsByTheTrackBuilt() {
        assertNoRace(drawBoltonAndManchester(3, "F6", "G7", "H7"), 1);
        assertEquals(Set.of(24, 25), numbersOf(drawBoltonAndManchester(3, "F6", "G6", "H6", "H7").getCurrentRun()));
    }

    @Test
    public void minimumLengthIsAParameter() {
        assertEquals(Set.of(24, 25), numbersOf(drawBoltonAndManchester(2, "F6", "G7", "H7").getCurrentRun()));
        assertNoRace(drawBoltonAndManchester(4, "F6", "G6", "H6", "H7"), 1);
    }

    @Test
    public void drawWithNoLegalRunStillCounts() {
        // Liverpool twice, and Birkenhead next to it
        RailwayRivalsGameState state = raceState(3, "nRaces", 3);
        leaveNumbers(state, 34, 35, 36);
        endBuilding(fm, state);
        assertNoRace(state, 3);
        for (int number : new int[]{34, 35, 36})
            assertFalse(number + " was not used for a run", state.isNumberUsed(number));

        state = raceState(3, "nRaces", 3);
        leaveNumbers(state);
        endBuilding(fm, state);
        assertNoRace(state, 3);
    }

    @Test
    public void runDrawnBeforeItsTownsAreJoinedIsHeldOver() {
        // Only Preston (31) and Bolton (24) are joined, not York (14) and Newport (54). With two draws there is a race
        // between them at once, or after 14 and 54 are held over, or not at all.
        Set<Integer> draws = new HashSet<>();
        RailwayRivalsParameters params = params("nRaces", 2, "townsLeftOut", 30, "specialRaces", "");
        for (int seed = 0; seed < 150; seed++) {
            params.setRandomSeed(seed);
            RailwayRivalsGameState state = raceState(3, params);
            joinPrestonAndBolton(state);
            state.heldOver.add(new Run(44, 45));
            leaveNumbers(state, 14, 24, 31, 54);
            endBuilding(fm, state);
            if (!state.isNotTerminal()) {
                assertNoRace(state, 2);
                continue;
            }
            draws.add(state.getRunsDrawn());
            assertEquals(Set.of(24, 31), numbersOf(state.getCurrentRun()));
            assertEquals(1, state.getRacesRun());
            assertEquals(new Run(44, 45), state.getHeldOver().get(0));
            // that one, and any that was drawn before this race
            assertEquals(state.getRunsDrawn(), state.getHeldOver().size());
            if (state.getRunsDrawn() == 2)
                assertEquals(Set.of(14, 54), numbersOf(state.getHeldOver().get(1)));
        }
        assertEquals(Set.of(1, 2), draws);
    }

    @Test
    public void gameEndsAfterTheLastDraw() {
        RailwayRivalsGameState state = raceState(3, "nRaces", 2);
        joinDerbyAndNottingham(state);
        leaveNumbers(state, 41, 42);
        endBuilding(fm, state);
        play(fm, state, new StayOut());
        // the second draw finds no numbers
        assertGameOver(state);
        assertEquals(2, state.getRunsDrawn());
        assertEquals(1, state.getRacesRun());
    }
}
