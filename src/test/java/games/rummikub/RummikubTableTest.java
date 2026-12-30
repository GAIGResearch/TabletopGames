package games.rummikub;

import core.actions.AbstractAction;
import games.rummikub.actions.DrawTile;
import games.rummikub.actions.EndTurn;
import games.rummikub.actions.Pass;
import games.rummikub.actions.PlayTile;
import games.rummikub.components.RummikubSet;
import games.rummikub.components.RummikubTile;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static games.rummikub.RummikubSolverTest.exhaustiveBestTotal;
import static games.rummikub.RummikubTestUtils.*;
import static org.junit.Assert.*;

/**
 * Adding to the sets on the table and rearranging them, for players past their initial meld.
 */
public class RummikubTableTest {

    RummikubForwardModel fm = new RummikubForwardModel();
    RummikubGameState state;

    @Before
    public void setup() {
        state = arrangedState(3);
        for (int p = 0; p < 3; p++)
            state.initialMeldMade[p] = true;
    }

    /** Ends player 0's turn, and checks that only the table and the played tiles have changed. */
    private void endTurn(String rackLeft, String... expectedSets) {
        act(state, fm, new EndTurn());
        assertSets(state.getTable(), expectedSets);
        assertTiles(rackLeft, state.getRack(0).getComponents());
        assertEquals(0, state.getPlayedTiles().getSize());
        assertEquals(1, state.getCurrentPlayer());
        assertAllTilesPresent(state);
    }

    // ---- the rulebook's examples; each has only one possible table at the end

    @Test
    public void aRunIsExtendedAtBothEnds() {
        RummikubSet run = putOnTable(state, "B4 B5 B6");
        rack(state, 0, "B3 B7 K12");
        assertActions(state, fm, "B3 B7", new DrawTile());
        play(state, fm, "B3");
        assertActions(state, fm, "B7", new EndTurn());
        play(state, fm, "B7");
        assertActions(state, fm, "", new EndTurn());
        // the table does not change until the turn ends
        assertEquals(List.of(run), state.getTable());
        // five tiles are too few for two sets
        endTurn("K12", "B3 B4 B5 B6 B7");
    }

    @Test
    public void theFourthTileOfAGroupIsUsedInARun() {
        RummikubSet group = putOnTable(state, "K4 R4 B4 O4");
        rack(state, 0, "B3 B5 B6 K12");
        assertActions(state, fm, "B3 B5 B6", new DrawTile());
        play(state, fm, "B3");
        assertActions(state, fm, "B5 B6");
        play(state, fm, "B6");
        assertActions(state, fm, "B5");
        play(state, fm, "B5");
        assertEquals(List.of(group), state.getTable());
        endTurn("K12", "B3 B4 B5 B6", "K4 R4 O4");
    }

    @Test
    public void aTileAddedToARunFreesTheOneAtItsOtherEnd() {
        putOnTable(state, "B8 B9 B10");
        rack(state, 0, "B11 K8 O8 K12");
        assertActions(state, fm, "B11 K8 O8", new DrawTile());
        play(state, fm, "K8 O8");
        // the blue 8 completes the group, but blue 9 and 10 need the 11
        assertActions(state, fm, "B11");
        play(state, fm, "B11");
        endTurn("K12", "B9 B10 B11", "K8 B8 O8");
    }

    @Test
    public void aRunIsSplitByASecondCopyOfItsMiddleTile() {
        putOnTable(state, "R4 R5 R6 R7 R8");
        rack(state, 0, "R6 K12");
        assertActions(state, fm, "R6", new DrawTile());
        play(state, fm, "R6");
        assertActions(state, fm, "", new EndTurn());
        endTurn("K12", "R4 R5 R6", "R6 R7 R8");
    }

    @Test
    public void oneTileMakesAGroupWithTilesFromARunAndAnotherGroup() {
        putOnTable(state, "O1 O2 O3 O4");
        putOnTable(state, "K1 R1 B1 O1");
        rack(state, 0, "B1 K12");
        assertActions(state, fm, "B1", new DrawTile());
        play(state, fm, "B1");
        // two blue 1s need two groups, so six 1s: both blue, both orange, black and red
        endTurn("K12", "O2 O3 O4", "K1 B1 O1", "R1 B1 O1");
    }

    @Test
    public void severalRunsBecomeGroups() {
        putOnTable(state, "O5 O6 O7");
        putOnTable(state, "R5 R6 R7");
        putOnTable(state, "K5 K6 K7 K8 K9");
        rack(state, 0, "K10 B5 R12");
        assertActions(state, fm, "K10 B5", new DrawTile());
        play(state, fm, "B5");
        // The blue 5 takes two other 5s. Those leave a 6 and a 7 to go into groups too, and three of each are needed,
        // so all the runs give up 5, 6 and 7. Black 8 and 9 need the 10.
        assertActions(state, fm, "K10");
        play(state, fm, "K10");
        endTurn("R12", "K5 R5 B5 O5", "K6 R6 O6", "K7 R7 O7", "K8 K9 K10");
    }

    // ---- what may be played

    @Test
    public void aTileThatFitsNowhereIsNotOffered() {
        putOnTable(state, "B4 B5 B6");
        putOnTable(state, "K9 R9 O9");
        // blue 8 leaves a gap, a group has one red 9, and nothing goes with the others
        rack(state, 0, "B8 R9 K6 O12");
        assertActions(state, fm, "", new DrawTile());
        // blue 7 fills the gap, and makes the run 4 to 9 with the fourth 9
        rack(state, 0, "B8 B7 B9 R9 O12");
        assertActions(state, fm, "B7 B8 B9", new DrawTile());
        play(state, fm, "B8 B9");
        assertActions(state, fm, "B7");
    }

    @Test
    public void aSetOnTheTableCannotBeLeftWithTwoTiles() {
        // an end of a run of three
        putOnTable(state, "B4 B5 B6");
        rack(state, 0, "K6 R6 O12");
        assertActions(state, fm, "", new DrawTile());
        // it can be taken if blue 3 replaces it
        rack(state, 0, "K6 R6 B3 O12");
        assertActions(state, fm, "K6 R6 B3", new DrawTile());
        play(state, fm, "K6 R6");
        assertActions(state, fm, "B3");
        play(state, fm, "B3");
        endTurn("O12", "B3 B4 B5", "K6 R6 B6");
    }

    @Test
    public void theMiddleOfARunCanBeTakenIfBothPartsAreLongEnough() {
        putOnTable(state, "B4 B5 B6 B7 B8 B9");
        // blue 7 would leave 4-5-6 and 8-9
        rack(state, 0, "K7 R7 O12");
        assertActions(state, fm, "", new DrawTile());
        // with the blue 10 it leaves 4-5-6 and 8-9-10
        rack(state, 0, "K7 R7 B10 O12");
        assertActions(state, fm, "K7 R7 B10", new DrawTile());
        play(state, fm, "K7 R7 B10");
        endTurn("O12", "B4 B5 B6", "B8 B9 B10", "K7 R7 B7");
    }

    @Test
    public void aTileCannotBeTakenFromAGroupOfThree() {
        putOnTable(state, "K4 R4 B4");
        rack(state, 0, "B5 B6 O12");
        assertActions(state, fm, "", new DrawTile());
    }

    @Test
    public void aTurnNeedsATileFromTheRack() {
        // the three runs could be three groups instead
        List<RummikubSet> table = List.of(putOnTable(state, "K1 K2 K3"), putOnTable(state, "R1 R2 R3"),
                putOnTable(state, "B1 B2 B3"));
        rack(state, 0, "O9 O10");
        assertActions(state, fm, "", new DrawTile());
        act(state, fm, new DrawTile());
        assertEquals(table, state.getTable());

        rack(state, 1, "O9 O10");
        emptyPool(state);
        assertActions(state, fm, "", new Pass());
        act(state, fm, new Pass());
        assertEquals(table, state.getTable());
    }

    @Test
    public void oneLowTileIsEnoughForATurn() {
        // 1 point, with no minimum after the initial meld
        putOnTable(state, "O2 O3 O4");
        rack(state, 0, "O1 K12");
        play(state, fm, "O1");
        endTurn("K12", "O1 O2 O3 O4");
    }

    // ---- the sets that need not change

    @Test
    public void setsFromTheRackGoAfterTheTablesSets() {
        // the run played could join the first, or give its 11 to the group
        RummikubSet run = putOnTable(state, "O7 O8 O9");
        RummikubSet group = putOnTable(state, "B11 K11 R11");
        rack(state, 0, "O10 O11 O12 K2");
        playAndEndTurn(state, fm, "O10 O11 O12");
        assertEquals(List.of(run, group, set("O10 O11 O12")), state.getTable());
    }

    @Test
    public void theOtherSetsStayWhenOneIsExtended() {
        RummikubSet group = putOnTable(state, "O11 K11 R11");
        putOnTable(state, "B4 B5 B6");
        RummikubSet run = putOnTable(state, "O1 O2 O3");
        rack(state, 0, "B7 K2");
        playAndEndTurn(state, fm, "B7");
        assertEquals(List.of(group, run, set("B4 B5 B6 B7")), state.getTable());
    }

    // ---- against an exhaustive search

    /**
     * The legal actions according to the exhaustive search.
     *
     * @param inPlay the tiles on the table and those played this turn
     */
    private Set<AbstractAction> expectedActions(List<RummikubTile> inPlay, List<RummikubTile> rack, boolean played) {
        Set<AbstractAction> expected = new HashSet<>();
        if (!played)
            expected.add(new DrawTile());
        else if (exhaustiveBestTotal(inPlay, List.of()) >= 0)
            expected.add(new EndTurn());
        for (RummikubTile tile : rack) {
            // the tile must fit into sets with everything in play, helped by any of the other tiles on the rack
            List<RummikubTile> required = new ArrayList<>(inPlay), optional = new ArrayList<>(rack);
            required.add(tile);
            optional.remove(tile);
            if (exhaustiveBestTotal(required, optional) >= 0)
                expected.add(new PlayTile(tile));
        }
        return expected;
    }

    @Test
    public void wholeTurnsMatchAnExhaustiveSearch() {
        Random rnd = new Random(14);
        int turns = 0, blocked = 0, incomplete = 0;
        for (int trial = 0; trial < 300; trial++) {
            // the tiles are not taken from the pool, so they are not conserved
            List<RummikubTile> tilesLeft = new ArrayList<>();
            state.table = new ArrayList<>(randomTable(rnd, 1 + rnd.nextInt(3), tilesLeft));
            List<RummikubTile> rack = new ArrayList<>(tilesLeft.subList(0, 4));
            state.racks.get(0).clear();
            rack.forEach(state.racks.get(0)::add);
            // a tile that never fits (all the others are within four numbers), so that nobody goes out
            state.racks.get(0).add(tile(rack.get(0).number > 6 ? "K1" : "K13"));
            state.setTurnOwner(0);

            List<RummikubTile> inPlay = new ArrayList<>();
            state.table.forEach(set -> inPlay.addAll(set.getComponents()));
            String start = state.table + " with rack " + rack;
            boolean played = false;
            while (state.getCurrentPlayer() == 0) {
                List<AbstractAction> actions = fm.computeAvailableActions(state);
                assertEquals(start + ", now in play " + inPlay, expectedActions(inPlay, rack, played), new HashSet<>(actions));
                if (played && !actions.contains(new EndTurn())) incomplete++;
                List<AbstractAction> plays = actions.stream().filter(a -> a instanceof PlayTile).toList();
                if (!played && plays.isEmpty()) {
                    blocked++;
                    break;
                }
                AbstractAction action = plays.isEmpty() ? new EndTurn() : plays.get(rnd.nextInt(plays.size()));
                if (action instanceof PlayTile play) {
                    inPlay.add(play.tile);
                    rack.remove(play.tile);
                    played = true;
                }
                fm.next(state, action);
            }
            if (played) {
                assertDivides(inPlay, state.getTable());
                turns++;
            }
        }
        assertTrue(turns + " turns, " + blocked + " with nothing to play, " + incomplete + " times unable to end",
                turns > 50 && blocked > 50 && incomplete > 20);
    }
}
