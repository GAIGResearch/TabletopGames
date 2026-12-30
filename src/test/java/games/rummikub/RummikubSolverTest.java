package games.rummikub;

import games.rummikub.components.RummikubSet;
import games.rummikub.components.RummikubTile;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static games.rummikub.RummikubTestUtils.*;
import static games.rummikub.components.TileColour.BLUE;
import static org.junit.Assert.*;

/**
 * The solver on tiles without jokers.
 */
public class RummikubSolverTest {

    private static void assertDivision(String tiles, String... expectedSets) {
        assertSets(RummikubSolver.arrange(tiles(tiles)), expectedSets);
        assertEquals(total(tiles(tiles)), RummikubSolver.bestTotal(tiles(tiles), List.of()));
    }

    private static void assertNoDivision(String tiles) {
        assertNull(tiles, RummikubSolver.arrange(tiles(tiles)));
        assertEquals(tiles, -1, RummikubSolver.bestTotal(tiles(tiles), List.of()));
    }

    private static int bestTotal(String required, String optional) {
        return RummikubSolver.bestTotal(tiles(required), tiles(optional));
    }

    // ---- one set

    @Test
    public void threeOrFourColoursOfANumberMakeAGroup() {
        assertDivision("K7 R7 B7", "K7 R7 B7");
        assertDivision("O13 R13 B13 K13", "K13 R13 B13 O13");
    }

    @Test
    public void threeOrMoreConsecutiveNumbersOfAColourMakeARunInAscendingOrder() {
        assertEquals(List.of(RummikubSet.run(BLUE, 4, tiles("B4 B5 B6"))), RummikubSolver.arrange(tiles("B6 B4 B5")));
        assertDivision("O1 O2 O3", "O1 O2 O3");
        // five tiles are too few for two sets
        assertEquals(List.of(RummikubSet.run(BLUE, 9, tiles("B9 B10 B11 B12 B13"))),
                RummikubSolver.arrange(tiles("B13 B11 B9 B10 B12")));
    }

    @Test
    public void twoTilesAreTooFew() {
        assertNoDivision("K7");
        assertNoDivision("K7 R7");
        assertNoDivision("B4 B5");
    }

    @Test
    public void nothingFollowsThirteen() {
        assertNoDivision("B12 B13 B1");
        assertNoDivision("B13 B1 B2");
    }

    @Test
    public void aRunHasNoGapsAndOneColour() {
        assertNoDivision("B4 B5 B7");
        assertNoDivision("B4 R5 B6");
        assertNoDivision("B4 B5 B5 B6");
    }

    @Test
    public void aGroupDoesNotRepeatAColour() {
        assertNoDivision("R7 R7 B7");
        assertNoDivision("R7 R7 B7 O7");
    }

    // ---- several sets

    @Test
    public void copiesOfATileAreUsedInDifferentSets() {
        assertDivision("B4 B4 B5 B5 B6 B6", "B4 B5 B6", "B4 B5 B6");
        assertDivision("K7 K7 R7 R7 B7 B7", "K7 R7 B7", "K7 R7 B7");
    }

    @Test
    public void sixTilesOfANumberMakeTwoGroupsOfThree() {
        // black and red are both there twice, so must be in each group: a first group of four would leave two over
        assertDivision("K7 R7 B7 O7 K7 R7", "K7 R7 B7", "K7 R7 O7");
    }

    @Test
    public void fiveTilesOfANumberMakeNoGroups() {
        // a group of four leaves one, and a group of three leaves two
        assertNoDivision("K7 R7 B7 O7 K7");
    }

    @Test
    public void theLongestRunIsNotAlwaysRight() {
        // 3 to 7 would leave a 5
        assertDivision("B3 B4 B5 B5 B6 B7", "B3 B4 B5", "B5 B6 B7");
        // 5 to 8 would leave red 8 and orange 8
        assertDivision("B5 B6 B7 B8 R8 O8", "B5 B6 B7", "B8 R8 O8");
    }

    @Test
    public void aRunCanStartBesideALongerOne() {
        // the run from 1 to 6 already has three tiles when the second run starts at 4
        List<RummikubTile> tiles = tiles("B1 B2 B3 B4 B4 B5 B5 B6 B6");
        assertDivides(tiles, RummikubSolver.arrange(tiles));
    }

    @Test
    public void theBiggestGroupIsNotAlwaysRight() {
        // all four 8s would leave blue 9 and 10
        assertDivision("K8 R8 B8 O8 B9 B10", "K8 R8 O8", "B8 B9 B10");
    }

    @Test
    public void runsAndGroupsCompeteForTheSameTiles() {
        // Blue 5 needs a group. If it leaves out any colour, that colour's 5 needs a run, which takes the 6 and 7 of that
        // colour and leaves too few others for the red or orange 6. So all four 5s are together, which leaves two
        // red and two orange tiles, needing the groups of 6s and 7s.
        assertDivision("K5 K6 K7 K8 K9 K10 B5 O5 O6 O7 R5 R6 R7",
                "K5 R5 B5 O5", "K6 R6 O6", "K7 R7 O7", "K8 K9 K10");
        // without the black 10, black 8 and 9 have no set
        assertNoDivision("K5 K6 K7 K8 K9 B5 O5 O6 O7 R5 R6 R7");
    }

    @Test
    public void aWholeColourCanBeUsed() {
        // may be split in several ways
        List<RummikubTile> blue = tiles("B1 B2 B3 B4 B5 B6 B7 B8 B9 B10 B11 B12 B13");
        assertDivides(blue, RummikubSolver.arrange(blue));
        // 13 x 14 / 2
        assertEquals(91, RummikubSolver.bestTotal(blue, List.of()));
    }

    @Test
    public void allTheTilesCanBeUsed() {
        List<RummikubTile> all = fullSet(0);
        assertDivides(all, RummikubSolver.arrange(all));
        // 2 copies x 4 colours x 91
        assertEquals(728, RummikubSolver.bestTotal(all, List.of()));
    }

    // ---- optional tiles

    @Test
    public void optionalTilesCompleteTheRequiredOnes() {
        assertEquals(4 + 5 + 6, bestTotal("B4 B5", "B6 O9"));
        assertEquals(-1, bestTotal("B4 B5", "B7 O9"));
        assertEquals(-1, bestTotal("B5", "B6 R5"));
        // one of the required tiles is left over
        assertEquals(-1, bestTotal("B4 B5 O9", "B6"));
    }

    @Test
    public void optionalTilesNeedNotBeUsed() {
        assertEquals(1 + 2 + 3, bestTotal("K1 K2 K3", "R9 K5"));
    }

    @Test
    public void optionalTilesMayMakeSetsOfTheirOwn() {
        assertEquals(3 * 1 + 9 + 10 + 11, bestTotal("K1 R1 B1", "O9 O10 O11"));
    }

    @Test
    public void theHighestTotalIsFound() {
        // the run is 18, the group 15
        assertEquals(5 + 6 + 7, bestTotal("B5", "B6 B7 R5 O5"));
        // the run is 12, the group 15
        assertEquals(3 * 5, bestTotal("B5", "B3 B4 K5 R5"));
        // a run of red 10-11-12 (33) and a group of the other 10s (30) beat a group of four 10s (40)
        assertEquals(33 + 30, bestTotal("R10 B10", "O10 K10 R11 R12"));
    }

    @Test
    public void anOptionalCopyOfARequiredTileIsASeparateTile() {
        // blue 4 to 7 is 22; the other 5 has no set
        assertEquals(22, bestTotal("B5", "B4 B5 B6 B7"));
        // unless there is a group for it
        assertEquals(22 + 15, bestTotal("B5", "B4 B5 B6 B7 R5 O5"));
        assertEquals(-1, bestTotal("B5 B5", "B4 B6 B7"));
    }

    @Test
    public void totalsAroundThirty() {
        // three 1s (3) and orange 5 to 8 (26)
        assertEquals(29, bestTotal("K1", "R1 B1 O5 O6 O7 O8"));
        // three 1s (3) and three 9s (27)
        assertEquals(30, bestTotal("K1", "R1 B1 K9 R9 B9"));
        // four 1s (4) and three 9s (27)
        assertEquals(31, bestTotal("K1", "R1 B1 O1 K9 R9 B9"));
    }

    // ---- rearranging the table

    @Test
    public void tilesThatMakeSetsByThemselvesLeaveTheWholeTableAsItIs() {
        // the new run could be joined to the orange 7-8-9, or give its 11 to the group; two sets are the same;
        // and the three runs of 1-2-3 could be groups
        List<RummikubSet> table = sets("O7 O8 O9", "B11 K11 R11", "R1 R2 R3", "K1 K2 K3", "R1 R2 R3", "B1 B2 B3");
        List<RummikubSet> result = RummikubSolver.rearrange(table, tiles("O12 O10 O11"));
        assertEquals(7, result.size());
        assertEquals(table, result.subList(0, 6));
        assertEquals(set("O10 O11 O12"), result.get(6));

        // two sets
        result = RummikubSolver.rearrange(table, tiles("K13 O5 R13 O4 B13 O6"));
        assertEquals(table, result.subList(0, 6));
        assertSets(result.subList(6, result.size()), "O4 O5 O6", "K13 R13 B13");
    }

    @Test
    public void onlyTheSetThatIsExtendedChanges() {
        // blue 7 needs blue 5 and 6. The three runs of 4-5-6 could be groups, but the other two need not change.
        List<RummikubSet> table = sets("O11 K11 B11", "K4 K5 K6", "B4 B5 B6", "R4 R5 R6", "O1 O2 O3");
        assertEquals(sets("O11 K11 B11", "K4 K5 K6", "R4 R5 R6", "O1 O2 O3", "B4 B5 B6 B7"),
                RummikubSolver.rearrange(table, tiles("B7")));
    }

    @Test
    public void severalSetsCanChangeWithTheOthersKept() {
        // The runs from 5 all have to change (see RummikubTableTest.severalRunsBecomeGroups), but not the 13s or the
        // blue run
        List<RummikubSet> table = sets("O13 K13 R13", "O5 O6 O7", "R5 R6 R7", "B9 B10 B11", "K5 K6 K7 K8 K9");
        List<RummikubSet> result = RummikubSolver.rearrange(table, tiles("K10 B5"));
        assertEquals(sets("O13 K13 R13", "B9 B10 B11"), result.subList(0, 2));
        assertSets(result.subList(2, result.size()), "K5 R5 B5 O5", "K6 R6 O6", "K7 R7 O7", "K8 K9 K10");
    }

    @Test
    public void rearrangingWithNoSetsOnTheTableFormsThePlayedTiles() {
        assertEquals(sets("B4 B5 B6"), RummikubSolver.rearrange(List.of(), tiles("B6 B4 B5")));
    }

    @Test
    public void thereIsNoRearrangementIfATileIsLeftOver() {
        assertNull(RummikubSolver.rearrange(sets("B4 B5 B6"), tiles("B8")));
        // two blue tiles would be left
        assertNull(RummikubSolver.rearrange(sets("B4 B5 B6"), tiles("K6 R6")));
        // a table that could be rearranged does not help
        assertNull(RummikubSolver.rearrange(sets("K4 K5 K6", "R4 R5 R6", "B4 B5 B6"), tiles("O9")));
        assertNull(RummikubSolver.rearrange(List.of(), tiles("B8 B9")));
    }

    @Test
    public void aRearrangementIsFoundWheneverAnExhaustiveSearchFindsOne() {
        Random rnd = new Random(13);
        int possible = 0, impossible = 0, alone = 0;
        for (int trial = 0; trial < 1000; trial++) {
            List<RummikubTile> tilesLeft = new ArrayList<>();
            List<RummikubSet> table = randomTable(rnd, 2 + rnd.nextInt(4), tilesLeft);
            List<RummikubTile> played = tilesLeft.subList(0, 1 + rnd.nextInt(4));
            List<RummikubTile> all = new ArrayList<>(played);
            table.forEach(set -> all.addAll(set.getComponents()));

            List<RummikubSet> result = RummikubSolver.rearrange(table, played);
            if (exhaustiveBestTotal(all, List.of()) >= 0) {
                assertDivides(all, result);
                possible++;
                if (exhaustiveBestTotal(played, List.of()) >= 0) {
                    assertEquals(table, result.subList(0, table.size()));
                    alone++;
                }
            } else {
                assertNull(table + " and " + played, result);
                impossible++;
            }
        }
        assertTrue(possible + " possible (" + alone + " without the table), " + impossible + " impossible",
                possible > 100 && impossible > 100 && alone > 5);
    }

    // ---- against an exhaustive search

    /**
     * The best total of the sets that these tiles can make, or -1 if a required tile would be left over.
     *
     * @param tiles    sorted by colour, then number
     * @param required whether the tile at each index must be used; of two copies, the required one comes first
     */
    private static int exhaustiveBest(List<RummikubTile> tiles, List<Boolean> required) {
        if (tiles.isEmpty()) return 0;
        RummikubTile first = tiles.get(0);
        int best = required.get(0) ? -1 : exhaustiveBest(tiles.subList(1, tiles.size()), required.subList(1, tiles.size()));
        // every set with the first tile, which is the lowest of its run, or the first colour of its group
        List<List<RummikubTile>> candidates = new ArrayList<>();
        for (int last = first.number + 2; last <= 13; last++) {
            List<RummikubTile> run = new ArrayList<>();
            for (int number = first.number; number <= last; number++)
                run.add(tile(first.colour, number));
            candidates.add(run);
        }
        for (String others : List.of("KRB", "KRO", "KBO", "RBO", "KRBO"))
            candidates.add(others.chars().mapToObj(c -> tile("" + (char) c + first.number)).toList());
        for (List<RummikubTile> set : candidates) {
            if (!set.contains(first)) continue;
            List<RummikubTile> tilesLeft = new ArrayList<>(tiles);
            List<Boolean> requiredLeft = new ArrayList<>(required);
            boolean possible = true;
            for (RummikubTile tile : set) {
                int index = tilesLeft.indexOf(tile);
                possible &= index >= 0;
                if (index >= 0) {
                    tilesLeft.remove(index);
                    requiredLeft.remove(index);
                }
            }
            int rest = possible ? exhaustiveBest(tilesLeft, requiredLeft) : -1;
            if (rest >= 0) best = Math.max(best, total(set) + rest);
        }
        return best;
    }

    static int exhaustiveBestTotal(List<RummikubTile> required, List<RummikubTile> optional) {
        List<RummikubTile> tiles = new ArrayList<>(required);
        tiles.addAll(optional);
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < tiles.size(); i++) order.add(i);
        // stable, so the required copy of a tile stays ahead of the optional one
        order.sort((i, j) -> tiles.get(i).compareTo(tiles.get(j)));
        return exhaustiveBest(order.stream().map(tiles::get).toList(), order.stream().map(i -> i < required.size()).toList());
    }

    /** Both copies of the tiles of four adjacent numbers, shuffled. */
    private static List<RummikubTile> shuffledTiles(Random rnd, int trial) {
        // every third trial the numbers are 12, 13, 1 and 2
        int lowest = trial % 3 == 0 ? 12 : 1 + rnd.nextInt(10);
        List<RummikubTile> tiles = new ArrayList<>(fullSet(0).stream()
                .filter(t -> (t.number - lowest + 13) % 13 < 4).toList());
        Collections.shuffle(tiles, rnd);
        return tiles;
    }

    @Test
    public void theBestTotalMatchesAnExhaustiveSearch() {
        Random rnd = new Random(11);
        int possible = 0, impossible = 0;
        for (int trial = 0; trial < 1000; trial++) {
            List<RummikubTile> tiles = shuffledTiles(rnd, trial);
            int nRequired = 1 + rnd.nextInt(4);
            List<RummikubTile> required = tiles.subList(0, nRequired), optional = tiles.subList(nRequired, 13);
            int expected = exhaustiveBestTotal(required, optional);
            assertEquals("required " + required + ", optional " + optional,
                    expected, RummikubSolver.bestTotal(required, optional));
            if (expected >= 0) possible++;
            else impossible++;
        }
        assertTrue(possible + " possible, " + impossible + " impossible", possible > 100 && impossible > 100);
    }

    @Test
    public void aDivisionIsFoundWheneverAnExhaustiveSearchFindsOne() {
        Random rnd = new Random(12);
        int possible = 0, impossible = 0;
        for (int trial = 0; trial < 800; trial++) {
            // 20 to 25 of the 32 tiles: with fewer, hardly any can be divided completely
            List<RummikubTile> tiles = shuffledTiles(rnd, trial).subList(0, 20 + rnd.nextInt(6));
            List<RummikubSet> sets = RummikubSolver.arrange(tiles);
            if (exhaustiveBestTotal(tiles, List.of()) >= 0) {
                assertDivides(tiles, sets);
                possible++;
            } else {
                assertNull(tiles + " cannot be divided", sets);
                impossible++;
            }
        }
        assertTrue(possible + " possible, " + impossible + " impossible", possible > 100 && impossible > 100);
    }
}
