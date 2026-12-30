package games.rummikub;

import core.actions.AbstractAction;
import games.rummikub.RummikubJokerOracle.Rules;
import games.rummikub.actions.DrawTile;
import games.rummikub.actions.EndTurn;
import games.rummikub.components.RummikubSet;
import games.rummikub.components.RummikubTile;
import org.junit.Before;
import org.junit.Test;

import java.util.List;

import static games.rummikub.RummikubTestUtils.*;
import static org.junit.Assert.*;

/**
 * Turns with jokers, for players past their initial meld.
 */
public class RummikubJokerTest {

    RummikubForwardModel fm = new RummikubForwardModel();
    RummikubGameState state;

    @Before
    public void setup() {
        arrange();
    }

    /** Player 0 to play with these sets on the table, after everyone's initial meld. */
    private void arrange(String... sets) {
        state = arrangedState(jokerParams(), 3);
        for (int p = 0; p < 3; p++)
            state.initialMeldMade[p] = true;
        for (String set : sets)
            putOnTable(state, set);
    }

    /** Checks the legal actions, and that an exhaustive search agrees with the tiles expected. */
    private void assertOffered(String playable, AbstractAction... others) {
        assertEquals("the exhaustive search", sorted(tiles(playable)), RummikubJokerOracle.playableTiles(state.table,
                state.playedTiles.getComponents(), state.racks.get(0).getComponents(), Rules.FULL));
        assertActions(state, fm, playable, others);
    }

    private void assertCannotPlay(String rack) {
        rack(state, 0, rack);
        assertOffered("", new DrawTile());
    }

    private void endTurnLegally() {
        List<RummikubSet> table = List.copyOf(state.table);
        List<RummikubTile> played = List.copyOf(state.playedTiles.getComponents());
        act(state, fm, new EndTurn());
        assertTrue(table + " became " + state.table, RummikubJokerOracle.isLegalResult(table, played, state.table));
        assertEquals(0, state.getPlayedTiles().getSize());
        assertAllTilesPresent(state);
    }

    /** For a turn that can end in only one way. */
    private void endTurn(String rackLeft, String... expectedSets) {
        endTurnLegally();
        assertSets(state.getTable(), expectedSets);
        assertTiles(rackLeft, state.getRack(0).getComponents());
    }

    // ---- jokers from the rack

    @Test
    public void aJokerFillsARun() {
        rack(state, 0, "B5 B7 J K12");
        assertOffered("B5 B7 J", new DrawTile());
        play(state, fm, "J");
        // black 12 has nothing to go with
        assertOffered("B5 B7");
        play(state, fm, "B7");
        assertOffered("B5");
        play(state, fm, "B5");
        assertOffered("", new EndTurn());
        endTurn("K12", "B5 J B7");
    }

    @Test
    public void aJokerFillsAGroup() {
        rack(state, 0, "K7 R7 J O2");
        assertOffered("K7 R7 J", new DrawTile());
        play(state, fm, "K7 R7");
        assertOffered("J");
        play(state, fm, "J");
        endTurn("O2", "K7 R7 J");
    }

    @Test
    public void twoJokersCanBeInOneSet() {
        rack(state, 0, "J B5 J K12");
        // either tile goes with both jokers; a joker is offered once, though there are two
        assertOffered("B5 K12 J", new DrawTile());
        play(state, fm, "J J");
        // a set needs a numbered tile
        assertOffered("B5 K12");
        play(state, fm, "B5");
        assertOffered("", new EndTurn());
        endTurnLegally();
        assertEquals(1, state.getTable().size());
        assertTiles("K12", state.getRack(0).getComponents());

        arrange();
        rack(state, 0, "K7 J R7 J O2");
        play(state, fm, "K7 R7 J J");
        endTurn("O2", "K7 R7 J J");
    }

    @Test
    public void aGroupHasNoRoomForAFifthTile() {
        arrange("K7 R7 B7");
        rack(state, 0, "J J");
        assertOffered("J", new DrawTile());
        play(state, fm, "J");
        // the second joker would make five
        assertOffered("", new EndTurn());
        endTurn("J", "K7 R7 B7 J");
    }

    @Test
    public void aJokerCanBeKept() {
        arrange("B4 B5 B6");
        rack(state, 0, "B7 J K12");
        assertOffered("B7 J", new DrawTile());
        play(state, fm, "B7");
        assertOffered("J", new EndTurn());
        endTurn("J K12", "B4 B5 B6 B7");
        assertEquals(42, state.rackPoints(0));
    }

    @Test
    public void aJokerFromTheRackCanExtendASet() {
        arrange("B11 B12 B13");
        rack(state, 0, "J K6");
        play(state, fm, "J");
        // only below: nothing follows 13
        endTurn("K6", "J B11 B12 B13");
    }

    // ---- jokers that keep their tile

    @Test
    public void aJokerDoesNotMoveToTheOtherEndOfItsRun() {
        // the joker is blue 3
        arrange("J B4 B5");
        // if it could move to be blue 6, the run could take the 7, or the 3
        assertCannotPlay("B7 K12");
        assertCannotPlay("B3 K12");
        rack(state, 0, "B6 K12");
        assertOffered("B6", new DrawTile());
        play(state, fm, "B6");
        endTurn("K12", "J B4 B5 B6");
    }

    @Test
    public void aSetWithAJokerCanBeSplitWithTheJokerUsedAsItsTile() {
        arrange("J B4 B5 B6");
        // the joker is blue 3, so there is no 7
        assertCannotPlay("K7 R7 O12");
        rack(state, 0, "K3 R3 O12");
        assertOffered("K3 R3", new DrawTile());
        play(state, fm, "K3 R3");
        endTurn("O12", "K3 R3 J", "B4 B5 B6");
    }

    @Test
    public void aJokerInAFullGroupIsTheMissingColour() {
        // the joker is orange 7
        arrange("K7 R7 B7 J");
        assertCannotPlay("B1 B2 K12");
        rack(state, 0, "O5 O6 K12");
        assertOffered("O5 O6", new DrawTile());
        play(state, fm, "O5 O6");
        endTurn("K12", "K7 R7 B7", "O5 O6 J");
    }

    @Test
    public void aJokerInAGroupOfThreeStaysWhenEitherColourIsAdded() {
        for (String colour : List.of("B", "O")) {
            arrange("K7 R7 J");
            rack(state, 0, colour + "7 R7");
            // the red 7 is there already
            assertOffered(colour + "7", new DrawTile());
            play(state, fm, colour + "7");
            endTurn("R7", "K7 R7 " + colour + "7 J");
        }
    }

    @Test
    public void aJokerAndItsRealTileCanBothBeUsed() {
        // the joker is blue 7, and the other one makes a run with 8 and 9
        arrange("B5 B6 J");
        RummikubSet run = state.table.get(0);
        rack(state, 0, "B7 B8 B9 K12");
        assertOffered("B7 B8 B9", new DrawTile());
        play(state, fm, "B7");
        // 5-6-7-J and 5-6-7-8-J are the old set with more tiles
        assertOffered("B8 B9");
        play(state, fm, "B8");
        assertOffered("B9");
        play(state, fm, "B9");
        endTurnLegally();
        // the played tiles are a set by themselves
        assertEquals(List.of(run, set("B7 B8 B9")), state.getTable());
    }

    // ---- retrieving jokers

    @Test
    public void aTileFromTheRackReplacesAJoker() {
        arrange("B5 B6 J");
        // the joker goes with black 12 and 13; without the blue 7 it stays
        assertCannotPlay("K12 K13 R2");
        rack(state, 0, "B7 K12 K13 R2");
        assertOffered("B7 K12 K13", new DrawTile());
        play(state, fm, "B7");
        // the joker needs a new set
        assertOffered("K12 K13");
        play(state, fm, "K13 K12");
        endTurn("R2", "B5 B6 B7", "J K12 K13");
    }

    @Test
    public void aRetrievedJokerCannotOnlyExtendASet() {
        arrange("B5 B6 J", "R1 R2 R3");
        assertCannotPlay("B7 K9");
        // four red tiles give up one, not two
        arrange("B5 B6 J", "R1 R2 R3 R4");
        assertCannotPlay("B7 K9");
        // nor may it join another joker's set, which counts as red 1-2-3
        arrange("B5 B6 J", "R1 J R3");
        assertCannotPlay("B7 K9");
    }

    @Test
    public void aNewSetCanBeMadeWithTilesFromTheTable() {
        arrange("B5 B6 J", "R1 R2 R3 R4 R5");
        rack(state, 0, "B7 K9");
        assertOffered("B7", new DrawTile());
        play(state, fm, "B7");
        assertOffered("", new EndTurn());
        endTurnLegally();
        // the joker is with two of the red tiles
        assertEquals(3, state.getTable().size());
        assertTrue(state.getTable().contains(set("B5 B6 B7")));
        assertTiles("K9", state.getRack(0).getComponents());
    }

    @Test
    public void aTileFromTheTableReplacesAJoker() {
        // the blue 7 can leave a group of four, but not of three
        arrange("B5 B6 J", "K7 R7 B7");
        assertCannotPlay("K1 K2 O12");
        arrange("B5 B6 J", "K7 R7 B7 O7");
        rack(state, 0, "K1 K2 O12");
        assertOffered("K1 K2", new DrawTile());
        play(state, fm, "K1 K2");
        endTurn("O12", "B5 B6 B7", "K7 R7 O7", "K1 K2 J");
    }

    @Test
    public void theLastTileOfARunReplacesAJokerInAGroup() {
        arrange("K7 R7 J", "O4 O5 O6 O7");
        rack(state, 0, "K1 K2 B12");
        assertOffered("K1 K2", new DrawTile());
        play(state, fm, "K1 K2");
        endTurn("B12", "K7 R7 O7", "O4 O5 O6", "K1 K2 J");
    }

    @Test
    public void eitherMissingColourReplacesAJokerInAGroupOfThree() {
        for (String colour : List.of("B", "O")) {
            arrange("K7 R7 J");
            rack(state, 0, colour + "7 K1 K2 R12");
            assertOffered(colour + "7 K1 K2", new DrawTile());
            play(state, fm, "K1 K2");
            assertOffered(colour + "7");
            play(state, fm, colour + "7");
            endTurn("R12", "K7 R7 " + colour + "7", "K1 K2 J");
        }
        // another red 7 does not
        arrange("K7 R7 J");
        assertCannotPlay("R7 K1 K2 R12");
    }

    @Test
    public void onlyTheMissingColourReplacesAJokerInAGroupOfFour() {
        arrange("K7 R7 B7 J");
        assertCannotPlay("B7 K1 K2 R12");
        rack(state, 0, "O7 K1 K2 R12");
        assertOffered("O7 K1 K2", new DrawTile());
        play(state, fm, "O7");
        assertOffered("K1 K2");
        play(state, fm, "K1 K2");
        endTurn("R12", "K7 R7 B7 O7", "K1 K2 J");
    }

    @Test
    public void oneOfTwoJokersInASetCanBeReplaced() {
        // the jokers are blue 6 and 7
        arrange("B5 J J B8");
        rack(state, 0, "B6 K1 K2 R12");
        assertOffered("B6 K1 K2", new DrawTile());
        play(state, fm, "B6");
        assertOffered("K1 K2");
        play(state, fm, "K1 K2");
        endTurn("R12", "B5 B6 J B8", "K1 K2 J");
    }

    @Test
    public void bothJokersOnTheTableCanBeRetrievedInOneTurn() {
        arrange("B5 B6 J", "K9 R9 J");
        // red 1 needs both jokers
        rack(state, 0, "B7 O9 R1");
        assertOffered("B7 O9 R1", new DrawTile());
        play(state, fm, "R1");
        assertOffered("B7 O9");
        play(state, fm, "B7");
        assertOffered("O9");
        play(state, fm, "O9");
        endTurnLegally();
        assertEquals(3, state.getTable().size());
        assertTrue(state.getTable().contains(set("B5 B6 B7")));
        assertTrue(state.getTable().contains(set("K9 R9 O9")));
    }
}
