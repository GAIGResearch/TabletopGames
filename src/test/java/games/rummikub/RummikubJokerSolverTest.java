package games.rummikub;

import games.rummikub.RummikubJokerOracle.Rules;
import games.rummikub.components.RummikubSet;
import games.rummikub.components.RummikubTile;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static games.rummikub.RummikubTestUtils.*;
import static org.junit.Assert.*;

/**
 * The solver on tiles with jokers, and the tiles that the jokers in a set represent.
 */
public class RummikubJokerSolverTest {

    // ---- what a joker in a set represents

    @Test
    public void aJokerInARunRepresentsTheTileOfItsPlace() {
        assertEquals(tiles("B3"), set("J B4 B5").representedBy(0));
        assertEquals(tiles("B6"), set("B5 J B7").representedBy(1));
        assertEquals(tiles("K13"), set("K11 K12 J").representedBy(2));
        assertEquals(tiles("O6"), set("O5 J J O8").representedBy(1));
        assertEquals(tiles("O7"), set("O5 J J O8").representedBy(2));
    }

    @Test
    public void aJokerInAGroupRepresentsAMissingColour() {
        assertTiles("B7 O7", set("K7 R7 J").representedBy(2));
        assertTiles("K7", set("R7 B7 O7 J").representedBy(3));
    }

    @Test
    public void twoJokersInAGroupRepresentDifferentTilesIfItIsFull() {
        assertTiles("R7 B7 O7", set("group K7 J J").representedBy(1));
        assertTiles("R7 B7 O7", set("group K7 J J").representedBy(2));
        RummikubSet full = set("K7 B7 J J");
        assertEquals(1, full.representedBy(2).size());
        assertEquals(1, full.representedBy(3).size());
        assertTiles("R7 O7", List.of(full.representedBy(2).get(0), full.representedBy(3).get(0)));
    }

    // ---- divisions; a joker counts as the tile it represents

    private static void assertDivision(String tiles, int total, String... expectedSets) {
        assertEquals("the exhaustive search", total, RummikubJokerOracle.bestTotal(tiles(tiles)));
        assertSets(RummikubSolver.arrange(tiles(tiles)), expectedSets);
        assertEquals(total, RummikubSolver.bestTotal(tiles(tiles), List.of()));
    }

    private static void assertNoDivision(String tiles) {
        assertEquals("the exhaustive search", -1, RummikubJokerOracle.bestTotal(tiles(tiles)));
        assertNull(tiles, RummikubSolver.arrange(tiles(tiles)));
        assertEquals(tiles, -1, RummikubSolver.bestTotal(tiles(tiles), List.of()));
    }

    private static int bestTotal(String required, String optional) {
        return RummikubSolver.bestTotal(tiles(required), tiles(optional));
    }

    @Test
    public void aJokerFillsAGapInARun() {
        // 5 + 6 + 7
        assertDivision("B5 J B7", 18, "B5 J B7");
        // 4 + 5 + 6 + 7
        assertDivision("B4 B7 J J", 22, "B4 J J B7");
        // three are missing
        assertNoDivision("B4 B8 J J");
    }

    @Test
    public void aJokerGoesAtTheHighEndOfARunIfThereIsRoom() {
        assertDivision("B9 B10 J", 9 + 10 + 11, "B9 B10 J");
        assertDivision("B12 B13 J", 11 + 12 + 13, "J B12 B13");
        assertDivision("K1 K2 J", 1 + 2 + 3, "K1 K2 J");
        assertDivision("B5 J J", 5 + 6 + 7, "B5 J J");
        assertNoDivision("B12 B13 B1 J");
    }

    @Test
    public void aJokerInAGroupIsLast() {
        assertDivision("K10 J R10", 30, "K10 R10 J");
        assertDivision("K10 R10 J O10", 40, "K10 R10 O10 J");
        assertDivision("J K13 J R13", 52, "K13 R13 J J");
        // three 13s (39) beat 11 + 12 + 13 (36)
        assertDivision("B13 J J", 39, "group B13 J J");
    }

    @Test
    public void aGroupHasFourTilesAtMost() {
        assertNoDivision("K7 R7 B7 O7 J");
        assertNoDivision("K7 R7 B7 J J");
        // a colour cannot be repeated
        assertNoDivision("K7 K7 J");
        assertNoDivision("K7 K7 J J");
    }

    @Test
    public void jokersNeedNumberedTiles() {
        assertNoDivision("J");
        assertNoDivision("J J");
        assertNoDivision("B5 J");
        assertNoDivision("B5 R9 J J");
    }

    @Test
    public void jokersAreSharedOutForTheHighestTotal() {
        // two runs of 9 + 10 + 11 (60) beat groups of 9s and 10s (57)
        assertDivision("B9 B10 K9 K10 J J", 60, "B9 B10 J", "K9 K10 J");
    }

    @Test
    public void aJokerSplitsAWholeColour() {
        // no single run has 14 tiles. The highest place for the joker is a second 11: 1 to 11 and 11 to 13, 91 + 11.
        List<RummikubTile> tiles = tiles("B1 B2 B3 B4 B5 B6 B7 B8 B9 B10 B11 B12 B13 J");
        assertEquals("the exhaustive search", 102, RummikubJokerOracle.bestTotal(tiles));
        assertDivides(tiles, RummikubSolver.arrange(tiles));
        assertEquals(102, RummikubSolver.bestTotal(tiles, List.of()));
    }

    @Test
    public void optionalJokersAreUsedWhereTheyHelp() {
        // black 1, 2, 3; the 12 and 13 are left without a joker
        assertEquals(6, bestTotal("K1 K2", "J B12 B13"));
        assertEquals(36, bestTotal("J", "K1 K2 B12 B13"));
        assertEquals(6 + 36, bestTotal("K1 K2", "J J B12 B13"));
        assertEquals(9 + 10 + 11 + 12, bestTotal("B9 B10 B11", "J"));
        assertEquals(10 + 11 + 12 + 13, bestTotal("B11 B12 B13", "J"));
        assertEquals(-1, bestTotal("J", "B5"));
        // the joker has no place, so it stays out: the group of four is full
        assertEquals(28, bestTotal("K7 R7 B7 O7", "J"));
        assertEquals(-1, bestTotal("K7 R7 B7 O7 J", ""));
    }

    @Test
    public void onlyJokersAndTilesThatReachTheMinimumArePlayable() {
        List<RummikubTile> rack = tiles("J B9 K1 B10 K2");
        // blue 9-10-J is 30, black 1-2-J is 6
        assertEquals(tiles("B9 B10 J"), RummikubSolver.playableTiles(List.of(), rack, 30));
        assertEquals(List.of(), RummikubSolver.playableTiles(List.of(), rack, 31));
        assertEquals(tiles("K1 K2 B9 B10 J"), RummikubSolver.playableTiles(List.of(), rack, 0));
        // two jokers are offered once
        assertEquals(tiles("B9 J"), RummikubSolver.playableTiles(List.of(), tiles("J J B9"), 30));
    }

    // ---- rearranging the table

    @Test
    public void theSetsOfBoundJokersStayIfTheyNeedNotChange() {
        // blue 7 could also join the group of 7s, but only one set has to change
        List<RummikubSet> table = sets("K9 R9 J", "B4 B5 B6", "R1 J R3");
        assertEquals(sets("K9 R9 J", "R1 J R3", "B4 B5 B6 B7"), RummikubSolver.rearrange(table, tiles("B7")));
        // black 12 and 13 need the joker from the rack
        List<RummikubSet> result = RummikubSolver.rearrange(sets("K9 R9 J", "B4 B5 B6"), tiles("K12 J K13"));
        assertEquals(sets("K9 R9 J", "B4 B5 B6", "J K12 K13"), result);
    }

    @Test
    public void onlyTheSetOfTheRetrievedJokerChanges() {
        List<RummikubSet> table = sets("O1 O2 O3", "B5 B6 J", "K9 R9 B9");
        List<RummikubSet> result = RummikubSolver.rearrange(table, tiles("B7 K12 K13"));
        assertSets(result, "O1 O2 O3", "K9 R9 B9", "B5 B6 B7", "J K12 K13");
        assertEquals(sets("O1 O2 O3", "K9 R9 B9"), result.subList(0, 2));
    }

    @Test
    public void thereIsNoRearrangementIfARetrievedJokerWouldOnlyExtendASet() {
        List<RummikubSet> table = sets("B5 B6 J", "R1 R2 R3");
        // blue 5-6-7-J and red 1-2-3-J are not new
        assertNull(RummikubSolver.rearrange(table, tiles("B7")));
        assertFalse(RummikubSolver.canRearrange(table, tiles("B7")));
        assertEquals(List.of(), RummikubSolver.playableTiles(table, List.of(), tiles("B7 K9")));
        // blue 8 leaves the joker as the 7
        assertEquals(sets("R1 R2 R3", "B5 B6 J B8"), RummikubSolver.rearrange(table, tiles("B8")));
        // the 7 and 8 together have no room for it either
        assertFalse(RummikubSolver.canRearrange(table, tiles("B7 B8")));
    }

    @Test
    public void aSetThatStaysAsItIsStillCountsAsOld() {
        // Blue 10 replaces the joker of the longer run, and the 12s can take blue 12. The joker may not then join the
        // blue 9, 10 and 11 left: with its joker read as blue 11, the run of three that stays is also 9-10-11.
        List<RummikubSet> table = sets("B9 B10 J", "B9 J B11 B12", "K12 R12 O12");
        List<RummikubSet> result = RummikubSolver.rearrange(table, tiles("B10"));
        assertNotNull(result);
        assertTrue(result + " is not legal", RummikubJokerOracle.isLegalResult(table, tiles("B10"), result));
    }

    // ---- against an exhaustive search

    @Test(timeout = 20000)
    public void rearrangementsMatchAnExhaustiveSearch() {
        Random rnd = new Random(15);
        int legalPlays = 0, onlyByRetrieval = 0, refusedAsNotNew = 0, results = 0, nothing = 0;
        for (int trial = 0; trial < 800; trial++) {
            int nJokers = 1 + rnd.nextInt(2);
            // the tiles that the jokers replaced come first
            List<RummikubTile> tilesLeft = new ArrayList<>();
            List<RummikubSet> table = randomTableWithJokers(rnd, 1 + rnd.nextInt(3), nJokers, tilesLeft);
            int from = rnd.nextInt(3) == 0 ? nJokers : 0;
            List<RummikubTile> rack = new ArrayList<>(tilesLeft.subList(from, from + 3));
            if (nJokers == 1 && rnd.nextInt(3) == 0) rack.set(2, tile("J"));
            Collections.shuffle(rack, rnd);
            String position = table + " with rack " + rack;

            // whole turns, for every choice of tiles from the rack
            for (List<RummikubTile> played : RummikubJokerOracle.subsets(rack)) {
                if (played.isEmpty()) continue;
                boolean possible = RummikubJokerOracle.canRearrange(table, played, Rules.FULL);
                assertEquals(position + ", playing " + played, possible, RummikubSolver.canRearrange(table, played));
                List<RummikubSet> result = RummikubSolver.rearrange(table, played);
                if (possible && !RummikubJokerOracle.canRearrange(table, played, Rules.NO_RETRIEVAL)) onlyByRetrieval++;
                if (!possible) {
                    if (RummikubJokerOracle.canRearrange(table, played, Rules.NO_NEW_SET_RULE)) refusedAsNotNew++;
                    assertNull(position + ", playing " + played, result);
                    continue;
                }
                assertTrue(position + ", playing " + played + " gave " + result,
                        RummikubJokerOracle.isLegalResult(table, played, result));
                if (RummikubJokerOracle.bestTotal(played) >= 0)
                    assertEquals(position + ", playing " + played, table, result.subList(0, table.size()));
                results++;
            }

            // what is offered, at the start of the turn and after playing one tile
            List<RummikubTile> expected = RummikubJokerOracle.playableTiles(table, List.of(), rack, Rules.FULL);
            assertEquals(position, expected, RummikubSolver.playableTiles(table, List.of(), rack));
            List<RummikubTile> first = rack.subList(0, 1), others = rack.subList(1, 3);
            assertEquals(position + ", after playing the first",
                    RummikubJokerOracle.playableTiles(table, first, others, Rules.FULL),
                    RummikubSolver.playableTiles(table, first, others));

            if (expected.isEmpty()) nothing++;
            else legalPlays++;
        }
        String counts = legalPlays + " racks with a legal play and " + nothing + " without; " + results
                + " possible turns, " + onlyByRetrieval + " of them only by retrieval; " + refusedAsNotNew
                + " turns refused only by the new-set rule";
        assertTrue(counts, legalPlays > 200 && nothing > 100 && onlyByRetrieval > 100 && refusedAsNotNew > 50);
    }

    @Test(timeout = 20000)
    public void setsFromTheRackMatchAnExhaustiveSearch() {
        Random rnd = new Random(16);
        int possible = 0, impossible = 0, someBelowTheMinimum = 0;
        for (int trial = 0; trial < 500; trial++) {
            int nJokers = 1 + rnd.nextInt(2);
            // low numbers too, so that some totals are below 30
            int lowest = 1 + rnd.nextInt(10);
            List<RummikubTile> tiles = new ArrayList<>(fullSet(0).stream()
                    .filter(t -> t.number >= lowest && t.number < lowest + 4).toList());
            Collections.shuffle(tiles, rnd);
            tiles = new ArrayList<>(tiles.subList(0, 8 - nJokers));
            for (int i = 0; i < nJokers; i++)
                tiles.add(rnd.nextInt(tiles.size() + 1), tile("J"));
            List<RummikubTile> required = tiles.subList(0, 2), optional = tiles.subList(2, 8);

            int best = -1;
            List<RummikubTile> playable = new ArrayList<>(), playableFor30 = new ArrayList<>();
            for (List<RummikubTile> subset : RummikubJokerOracle.subsets(optional)) {
                List<RummikubTile> used = new ArrayList<>(required);
                used.addAll(subset);
                int total = RummikubJokerOracle.bestTotal(used);
                best = Math.max(best, total);
                if (total >= 0) playable.addAll(subset);
                if (total >= 30) playableFor30.addAll(subset);

                List<RummikubSet> sets = RummikubSolver.arrange(used);
                if (total >= 0) {
                    assertDivides(used, sets);
                    assertEquals(used + " as " + sets, total, totalRepresented(sets));
                } else {
                    assertNull(used + " cannot be divided", sets);
                }
            }
            String position = "required " + required + ", optional " + optional;
            assertEquals(position, best, RummikubSolver.bestTotal(required, optional));
            assertEquals(position, distinct(playable), RummikubSolver.playableTiles(required, optional, 0));
            assertEquals(position, distinct(playableFor30), RummikubSolver.playableTiles(required, optional, 30));
            if (best >= 0) possible++;
            else impossible++;
            if (!distinct(playable).equals(distinct(playableFor30))) someBelowTheMinimum++;
        }
        assertTrue(possible + " possible (" + someBelowTheMinimum + " with tiles that keep the total below 30), "
                + impossible + " impossible", possible > 100 && someBelowTheMinimum > 20 && impossible > 50);
    }

    private static List<RummikubTile> distinct(List<RummikubTile> tiles) {
        return tiles.stream().distinct().sorted().toList();
    }

    /** The total of the sets, each joker counting as the tile it represents. */
    private static int totalRepresented(List<RummikubSet> sets) {
        int total = 0;
        for (RummikubSet set : sets)
            for (int i = 0; i < set.getComponents().size(); i++)
                total += set.isRun() ? set.number + i : set.number;
        return total;
    }
}
