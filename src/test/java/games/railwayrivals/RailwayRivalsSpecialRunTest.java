package games.railwayrivals;

import games.railwayrivals.actions.StayOut;
import games.railwayrivals.components.Run;
import org.junit.Test;

import java.util.*;

import static games.railwayrivals.RailwayRivalsTestUtils.*;
import static org.junit.Assert.*;

/**
 * Draws that go from a town to a special destination: 1 Southern England, 2 East Anglia, 3 and 4 the North, 5 Wales and 6
 * any seaport.
 */
public class RailwayRivalsSpecialRunTest {

    private final RailwayRivalsForwardModel fm = new RailwayRivalsForwardModel();

    private static Set<Integer> specialsUsed(RailwayRivalsGameState state) {
        Set<Integer> used = new TreeSet<>();
        for (int number = 1; number <= 6; number++)
            if (state.isNumberUsed(number)) used.add(number);
        return used;
    }

    private static Set<Integer> townsUsed(RailwayRivalsGameState state) {
        Set<Integer> used = new TreeSet<>();
        state.numbersUsed.stream().filter(number -> number > 6).forEach(used::add);
        return used;
    }

    @Test
    public void specialRunIsFromATownToASpecialDestination() {
        RailwayRivalsGameState state = raceState(3, "nRaces", 1, "specialRaces", "1");
        layTrack(state, 0, "D16", "C16", "B15", "A16");
        leaveNumbers(state, 33);
        leaveSpecials(state, 5);
        endBuilding(fm, state);
        assertEquals(new Run(33, 5), state.getCurrentRun());            // Shrewsbury to Wales
        assertEquals(1, state.getRunsDrawn());
        assertTrue(state.isNumberUsed(33) && state.isNumberUsed(5));
    }

    @Test
    public void everyTownAndSpecialDestinationCanBeDrawn() {
        Set<Integer> towns = new HashSet<>(), specials = new HashSet<>();
        RailwayRivalsParameters params = params("nRaces", 1, "townsLeftOut", 30, "specialRaces", "1");
        for (int seed = 0; seed < 500; seed++) {
            params.setRandomSeed(seed);
            RailwayRivalsGameState state = raceState(3, params);
            endBuilding(fm, state);
            assertEquals(1, townsUsed(state).size());
            assertEquals(1, specialsUsed(state).size());
            towns.addAll(townsUsed(state));
            specials.addAll(specialsUsed(state));
        }
        // each town is drawn about 14 times, and the chance that any is missed is under 0.0001
        assertEquals(36, towns.size());
        assertEquals(Set.of(1, 2, 3, 4, 5, 6), specials);
    }

    @Test
    public void drawsAreCountedToFindTheSpecialOnesAndNotRaces() {
        for (boolean special : new boolean[]{true, false}) {
            // the race held over is the first to be run, but the draw that follows it is still the first
            RailwayRivalsGameState state = raceState(3, "nRaces", 1, "specialRaces", special ? "1" : "2");
            layTrack(state, 0, "A55", "B54", "C54", "D54");
            leaveNumbers(state, 33, 44);
            leaveSpecials(state, 5);
            startRace(fm, state, 41, 42);
            play(fm, state, new StayOut());
            assertGameOver(state);
            assertEquals(1, state.getRunsDrawn());
            assertEquals(special, state.isNumberUsed(5));
            assertEquals(!special, state.isNumberUsed(33) && state.isNumberUsed(44));
        }
    }

    @Test
    public void drawWithNoRunCountsTowardsTheSpecialOnes() {
        // the first draw, between two towns, finds only one and leaves it for the second
        RailwayRivalsGameState state = raceState(3, "nRaces", 2, "specialRaces", "2");
        leaveNumbers(state, 33);
        leaveSpecials(state, 5);
        endBuilding(fm, state);
        assertGameOver(state);
        assertEquals(2, state.getRunsDrawn());
        assertTrue(state.isNumberUsed(33) && state.isNumberUsed(5));
    }

    @Test
    public void eachSpecialDestinationIsUsedOnce() {
        // all of these seven towns are 3 steps or more from all the special destinations
        RailwayRivalsGameState state = raceState(3, "nRaces", 7, "specialRaces", "1,2,3,4,5,6,7");
        leaveNumbers(state, 41, 42, 43, 44, 45, 46, 51);
        int towns = townsUsed(state).size();
        endBuilding(fm, state);
        assertGameOver(state);
        assertEquals(7, state.getRunsDrawn());
        assertEquals(Set.of(1, 2, 3, 4, 5, 6), specialsUsed(state));
        assertEquals(towns + 6, townsUsed(state).size());              // the seventh draw found no destination
    }

    @Test
    public void numberRolledLeadsToTheNextSpecialOneFree() {
        // With 1 and 5 free a roll of 2 to 5 leads to 5, and 6 or 1 to 1
        int fives = 0;
        RailwayRivalsParameters params = params("nRaces", 1, "townsLeftOut", 30, "specialRaces", "1");
        for (int seed = 0; seed < 360; seed++) {
            params.setRandomSeed(seed);
            RailwayRivalsGameState state = raceState(3, params);
            leaveNumbers(state, 41);
            leaveSpecials(state, 1, 5);
            endBuilding(fm, state);
            if (state.isNumberUsed(5)) fives++;
            assertEquals(state.isNumberUsed(5), !state.isNumberUsed(1));
        }
        // equal chances would give 180
        assertEquals(240, fives, 40);
    }

    /**
     * Makes one special draw from the town, with these special destinations free and no track.
     */
    private RailwayRivalsGameState drawFrom(int seed, int town, Integer... specials) {
        RailwayRivalsParameters params = params("nRaces", 1, "townsLeftOut", 30, "specialRaces", "1");
        params.setRandomSeed(seed);
        RailwayRivalsGameState state = raceState(3, params);
        leaveNumbers(state, town);
        leaveSpecials(state, specials);
        endBuilding(fm, state);
        assertGameOver(state);
        assertEquals(1, state.getRunsDrawn());
        return state;
    }

    @Test
    public void specialDestinationTooNearIsRejectedAndStaysFree() {
        for (int seed = 0; seed < 25; seed++) {
            // London is in Southern England and East Anglia, and a seaport, so only Wales is left
            RailwayRivalsGameState state = drawFrom(seed, 61, 1, 2, 5, 6);
            assertEquals(Set.of(3, 4, 5), specialsUsed(state));
            assertTrue(state.isNumberUsed(61));
            // Leeds is 2 steps from the top of the map
            state = drawFrom(seed, 13, 3, 5);
            assertEquals(Set.of(1, 2, 4, 5, 6), specialsUsed(state));
            assertTrue(state.isNumberUsed(13));
        }
    }

    @Test
    public void townStaysFreeIfNoSpecialDestinationIsFarEnough() {
        RailwayRivalsGameState state = drawFrom(1, 61, 1, 2, 6);
        assertEquals(Set.of(3, 4, 5), specialsUsed(state));
        assertFalse(state.isNumberUsed(61));
        assertEquals(0, state.getRacesRun());
        // York is in the North, and Leeds too near it
        for (int town : new int[]{14, 13})
            assertFalse(drawFrom(1, town, 3, 4).isNumberUsed(town));
        // Burnley is 3 steps from it, which is enough
        assertTrue(drawFrom(1, 23, 3, 4).isNumberUsed(23));
    }

    @Test
    public void trainsRaceToDifferentHexesOfTheDestination() {
        // Shrewsbury to Wales, in 3 steps each, so both finish in the first turn and share 20 + 10
        RailwayRivalsGameState state = raceState(3, "averageDie", "3");
        layTrack(state, 0, "D16", "C16", "B15", "A16");
        layTrack(state, 1, "D16", "C17", "B17", "A18");
        startRace(fm, state, 33, 5);
        assertEquals(List.of(1), state.getToAct());
        everyoneEnters(fm, state);
        assertArrayEquals(new int[]{35, 35, 20}, state.money);
        assertGameOver(state);
    }
}
