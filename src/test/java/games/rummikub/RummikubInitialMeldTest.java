package games.rummikub;

import games.rummikub.actions.DrawTile;
import games.rummikub.actions.EndTurn;
import games.rummikub.components.RummikubSet;
import org.junit.Before;
import org.junit.Test;

import java.util.List;

import static games.rummikub.RummikubTestUtils.*;
import static org.junit.Assert.*;

/**
 * The initial meld, with and without jokers.
 */
public class RummikubInitialMeldTest {

    RummikubForwardModel fm = new RummikubForwardModel();
    RummikubGameState state;

    @Before
    public void setup() {
        state = arrangedState(3);
    }

    @Test
    public void twentyNinePointsAreTooFew() {
        // three 1s (3) and orange 5 to 8 (26)
        rack(state, 0, "K1 R1 B1 O5 O6 O7 O8");
        assertActions(state, fm, "", new DrawTile());
    }

    @Test
    public void thirtyPointsAreEnough() {
        // 3 x 10 = 30
        rack(state, 0, "K10 R10 B10 O2");
        assertActions(state, fm, "K10 R10 B10", new DrawTile());
        play(state, fm, "K10 R10 B10");
        assertActions(state, fm, "", new EndTurn());
        fm.next(state, new EndTurn());
        assertSets(state.getTable(), "K10 R10 B10");
        assertTrue(state.hasMadeInitialMeld(0));
        assertFalse(state.hasMadeInitialMeld(1));
        assertFalse(state.hasMadeInitialMeld(2));
        assertEquals(1, state.getCurrentPlayer());
    }

    @Test
    public void severalSetsCanMakeUpThePoints() {
        // three 1s (3) and three 9s (27)
        rack(state, 0, "K1 R1 B1 K9 R9 B9 O13");
        assertActions(state, fm, "K1 R1 B1 K9 R9 B9", new DrawTile());
        play(state, fm, "K9 R9 B9");
        // a complete set, but only 27 points
        assertActions(state, fm, "K1 R1 B1");
        play(state, fm, "K1 R1 B1");
        assertActions(state, fm, "", new EndTurn());
        fm.next(state, new EndTurn());
        assertSets(state.getTable(), "K1 R1 B1", "K9 R9 B9");
        assertTrue(state.hasMadeInitialMeld(0));
    }

    @Test
    public void lowSetsCanBePlayedAlongsideEnoughPoints() {
        rack(state, 0, "K1 K2 K3 K10 R10 B10 R5");
        play(state, fm, "K1 K2 K3");
        // 6 points, and 24 more needed
        assertActions(state, fm, "K10 R10 B10");
        play(state, fm, "K10 R10 B10");
        assertActions(state, fm, "", new EndTurn());
    }

    @Test
    public void aTileIsNotOfferedIfItWouldKeepThePointsTooLow() {
        // The run is 9 + 10 + 11 = 30. The group of 9s would take its blue 9, for 27 points.
        rack(state, 0, "B9 B10 B11 K9 R9");
        assertActions(state, fm, "B9 B10 B11", new DrawTile());
        // that is no obstacle after the initial meld
        state.initialMeldMade[0] = true;
        assertActions(state, fm, "B9 B10 B11 K9 R9", new DrawTile());
    }

    @Test
    public void thePointsNeededAreAParameter() {
        for (int points : new int[]{0, 50}) {
            RummikubParameters params = params();
            params.setParameterValue("initialMeldPoints", points);
            state = arrangedState(params, 3);
            // 6 points
            rack(state, 0, "K1 K2 K3 O13");
            assertActions(state, fm, points == 0 ? "K1 K2 K3" : "", new DrawTile());
            // 40 points
            rack(state, 0, "K10 R10 B10 O10 O1");
            assertActions(state, fm, points == 0 ? "K10 R10 B10 O10" : "", new DrawTile());
        }
        // 50 points are still needed: four 10s and three 3s are 49, and four 10s and three 4s are 52
        rack(state, 0, "K10 R10 B10 O10 K3 R3 B3");
        assertActions(state, fm, "", new DrawTile());
        rack(state, 0, "K10 R10 B10 O10 R4 B4 O4");
        assertActions(state, fm, "K10 R10 B10 O10 R4 B4 O4", new DrawTile());
    }

    @Test
    public void theTableCannotBeUsed() {
        putOnTable(state, "R10 R11 R12");
        putOnTable(state, "K13 B13 O13");
        // another player's initial meld makes no difference
        state.initialMeldMade[1] = true;
        // red 9 and red 13 fit on the table, and so would a group of 10s with the red 10
        rack(state, 0, "R9 K10 B10 R13");
        assertActions(state, fm, "", new DrawTile());
        // on a later turn all four could: the 10s with the red one, and red 11-12-13 left behind
        state.initialMeldMade[0] = true;
        assertActions(state, fm, "R9 K10 B10 R13", new DrawTile());
        state.initialMeldMade[0] = false;
        // nor can they when the rack has its own 30 points
        rack(state, 0, "R9 R13 O10 O11 O12");
        assertActions(state, fm, "O10 O11 O12", new DrawTile());
        play(state, fm, "O10 O11 O12");
        assertActions(state, fm, "", new EndTurn());
    }

    @Test
    public void theTablesPointsDoNotCount() {
        // 33 points on the table, and 6 from the rack
        putOnTable(state, "R10 R11 R12");
        rack(state, 0, "K1 K2 K3 O8");
        assertActions(state, fm, "", new DrawTile());
        state.initialMeldMade[0] = true;
        assertActions(state, fm, "K1 K2 K3", new DrawTile());
    }

    @Test
    public void theSetsAlreadyOnTheTableAreLeftAlone() {
        // the tiles played could be added to both sets
        RummikubSet run = putOnTable(state, "O7 O8 O9");
        RummikubSet group = putOnTable(state, "K11 R11 B11");
        rack(state, 0, "O10 O11 O12 K2");
        playAndEndTurn(state, fm, "O10 O11 O12");
        assertSets(state.getTable(), "O7 O8 O9", "K11 R11 B11", "O10 O11 O12");
        assertEquals(List.of(run, group), state.getTable().subList(0, 2));
        assertAllTilesPresent(state);
    }

    // ---- jokers

    private void assertMeld(String rack, String playable, String played, String expectedSet) {
        state = arrangedState(jokerParams(), 3);
        rack(state, 0, rack);
        assertActions(state, fm, playable, new DrawTile());
        if (played.isEmpty()) return;
        playAndEndTurn(state, fm, played);
        assertSets(state.getTable(), expectedSet);
        assertAllTilesPresent(state);
    }

    @Test
    public void aJokerCountsAsTheHighestTileItCanRepresent() {
        // 9 + 10 + 11 = 30; as an 8 it would be 27
        assertMeld("B9 B10 J K2", "B9 B10 J", "B9 B10 J", "B9 B10 J");
        // nothing follows 13: 11 + 12 + 13 = 36
        assertMeld("B12 B13 J K2", "B12 B13 J", "J B13 B12", "J B12 B13");
        // 9 + 10 + 11 = 30, inside the run
        assertMeld("B9 B11 J K2", "B9 B11 J", "B11 B9 J", "B9 J B11");
        // 8 + 9 + 10 = 27
        assertMeld("B8 B9 J K2", "", "", "");
    }

    @Test
    public void aJokerInAGroupCountsAsTheGroupsNumber() {
        // 3 x 10 = 30
        assertMeld("K10 R10 J O2", "K10 R10 J", "K10 R10 J", "K10 R10 J");
        // 3 x 9 = 27
        assertMeld("K9 R9 J O2", "", "", "");
        // 4 x 9 = 36, but 27 without the joker
        assertMeld("K9 R9 B9 J O2", "K9 R9 B9 J", "K9 R9 B9 J", "K9 R9 B9 J");
    }

    @Test
    public void twoJokersCountAsTheHighestTilesTheyCanRepresent() {
        // 9 + 10 + 11 = 30, where three 9s are 27. The 2 makes 9 at most.
        assertMeld("K9 J J K2", "K9 J", "K9 J J", "K9 J J");
        // 8 + 9 + 10 = 27
        assertMeld("K8 J J K2", "", "", "");
        // 3 x 13 = 39, where 11 + 12 + 13 = 36
        assertMeld("K13 J J K2", "K13 J", "K13 J J", "group K13 J J");
    }

    @Test
    public void aJokerIsOfferedOnlyWithTheTilesItMakesWorthEnough() {
        // blue 9-10-J is 30, black 1-2-J only 6
        assertMeld("K1 K2 B9 B10 J", "B9 B10 J", "J B9 B10", "B9 B10 J");
    }

    @Test
    public void aJokerOnTheTableCannotBeUsed() {
        state = arrangedState(jokerParams(), 3);
        RummikubSet run = putOnTable(state, "B5 B6 J");
        // Black J-12-13 would be 36, with the joker replaced by the blue 7
        rack(state, 0, "B7 K12 K13 R2");
        assertActions(state, fm, "", new DrawTile());
        state.initialMeldMade[0] = true;
        assertActions(state, fm, "B7 K12 K13", new DrawTile());
        state.initialMeldMade[0] = false;
        // nor can it when the rack has its own 30 points
        rack(state, 0, "B7 K12 K13 O10 O11 O12");
        assertActions(state, fm, "O10 O11 O12", new DrawTile());
        play(state, fm, "O10 O11 O12");
        assertActions(state, fm, "", new EndTurn());
        act(state, fm, new EndTurn());
        assertEquals(List.of(run, set("O10 O11 O12")), state.getTable());
    }

    // ---- later turns

    @Test
    public void thereIsNoMinimumOnLaterTurns() {
        rack(state, 0, "K10 R10 B10 O1 O2 O3 K6");
        playAndEndTurn(state, fm, "K10 R10 B10");
        fm.next(state, new DrawTile());
        // each player needs their own initial meld: these are only 6 points
        rack(state, 2, "R1 R2 R3 K8");
        assertActions(state, fm, "", new DrawTile());
        fm.next(state, new DrawTile());

        assertEquals(0, state.getCurrentPlayer());
        assertActions(state, fm, "O1 O2 O3", new DrawTile());
        playAndEndTurn(state, fm, "O1 O2 O3");
        assertSets(state.getTable(), "K10 R10 B10", "O1 O2 O3");
        assertTiles("K6", state.getRack(0).getComponents());
    }
}
