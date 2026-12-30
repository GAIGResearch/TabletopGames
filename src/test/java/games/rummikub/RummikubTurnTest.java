package games.rummikub;

import games.rummikub.actions.DrawTile;
import games.rummikub.actions.EndTurn;
import games.rummikub.actions.PlayTile;
import games.rummikub.components.RummikubSet;
import games.rummikub.components.RummikubTile;
import org.junit.Before;
import org.junit.Test;

import java.util.List;

import static games.rummikub.RummikubTestUtils.*;
import static games.rummikub.components.TileColour.*;
import static org.junit.Assert.*;

/**
 * Drawing, playing tiles and ending the turn, for players past their initial meld.
 */
public class RummikubTurnTest {

    RummikubForwardModel fm = new RummikubForwardModel();
    RummikubGameState state;

    @Before
    public void setup() {
        state = arrangedState(3);
        for (int p = 0; p < 3; p++)
            state.initialMeldMade[p] = true;
    }

    // ---- drawing

    @Test
    public void drawingTakesTheTopTileOfThePoolAndEndsTheTurn() {
        rack(state, 0, "K1 R6");
        topOfPool(state, "O9 B2");
        int poolSize = state.getPool().getSize();
        act(state, fm, new DrawTile());

        assertTiles("K1 R6 O9", state.getRack(0).getComponents());
        assertEquals(poolSize - 1, state.getPool().getSize());
        assertEquals(tile(BLUE, 2), state.getPool().peek());
        assertEquals(1, state.getCurrentPlayer());
        assertAllTilesPresent(state);
    }

    @Test
    public void theTurnPassesFromTheLastPlayerToTheFirst() {
        for (int expected : new int[]{1, 2, 0, 1}) {
            fm.next(state, new DrawTile());
            assertEquals(expected, state.getCurrentPlayer());
        }
    }

    @Test
    public void onlyDrawingIsPossibleWithNoSet() {
        // a pair and a gap
        rack(state, 0, "K7 R7 B1 B2 B4");
        assertActions(state, fm, "", new DrawTile());
        // 1 does not follow 13, and a group has different colours
        rack(state, 0, "B12 B13 B1 R7 R7 K7");
        assertActions(state, fm, "", new DrawTile());
    }

    @Test
    public void aPlayerWhoCouldPlayMayStillDraw() {
        rack(state, 0, "K1 K2 K3 O9");
        assertActions(state, fm, "K1 K2 K3", new DrawTile());
        act(state, fm, new DrawTile());
        assertEquals(5, state.getRack(0).getSize());
        assertTrue(state.getTable().isEmpty());
        assertEquals(1, state.getCurrentPlayer());
    }

    @Test
    public void theDescriptionOfADrawDoesNotGiveTheTileAway() {
        topOfPool(state, "O9");
        DrawTile draw = new DrawTile();
        for (int time = 0; time < 2; time++) {
            for (String text : List.of(draw.getString(state), draw.getString(state, 0), draw.getString(state, 1)))
                assertFalse(text, text.contains("9") || text.toUpperCase().contains("ORANGE"));
            // and again after the tile has been drawn
            if (time == 0) fm.next(state, draw);
        }
        assertTrue(state.getRack(0).contains(tile(ORANGE, 9)));
    }

    // ---- playing tiles

    @Test
    public void aPlayedTileLeavesTheRackAndTheTurnGoesOn() {
        rack(state, 0, "K1 K2 K3 O9");
        act(state, fm, new PlayTile(tile(BLACK, 2)));

        assertTiles("K1 K3 O9", state.getRack(0).getComponents());
        assertTiles("K2", state.getPlayedTiles().getComponents());
        assertTrue(state.getTable().isEmpty());
        assertEquals(0, state.getCurrentPlayer());
        assertAllTilesPresent(state);
        // no drawing now, and no ending the turn with one tile
        assertActions(state, fm, "K1 K3");
    }

    @Test
    public void playedTilesAreKeptInTileOrder() {
        rack(state, 0, "K9 R9 B9 O9 R8 R10 K13");
        play(state, fm, "O9 R10 K9 R8 B9 R9");
        // black, red, blue, orange, and by number in each
        assertEquals(tiles("K9 R8 R9 R10 B9 O9"), state.getPlayedTiles().getComponents());
    }

    @Test
    public void eachTileIsOfferedOnce() {
        rack(state, 0, "K8 K8 R8 B8 O2");
        assertActions(state, fm, "K8 R8 B8", new DrawTile());
        play(state, fm, "K8");
        // one black 8 is still on the rack, but two in play would need two groups
        assertTiles("K8 R8 B8 O2", state.getRack(0).getComponents());
        assertActions(state, fm, "R8 B8");
    }

    @Test
    public void bothCopiesOfATileCanBePlayedInDifferentSets() {
        rack(state, 0, "B5 B5 B6 B7 K5 R5 O13");
        play(state, fm, "B5");
        assertActions(state, fm, "B5 B6 B7 K5 R5");
        play(state, fm, "B5");
        assertTiles("B5 B5", state.getPlayedTiles().getComponents());
        // six tiles of the seven are needed: a run 5-6-7 and a group of 5s
        assertActions(state, fm, "B6 B7 K5 R5");
        playAndEndTurn(state, fm, "B6 B7 K5 R5");
        assertSets(state.getTable(), "B5 B6 B7", "K5 R5 B5");
        assertTiles("O13", state.getRack(0).getComponents());
    }

    @Test
    public void aTileIsOnlyOfferedIfAllThePlayedTilesCanStillBeUsed() {
        // the blue 9 can be in a run or a group, but not both
        rack(state, 0, "B9 B10 B11 K9 R9");
        assertActions(state, fm, "B9 B10 B11 K9 R9", new DrawTile());
        play(state, fm, "B10");
        assertActions(state, fm, "B9 B11");
        // and the other way round
        rack(state, 1, "B9 B10 B11 K9 R9 O1");
        state.playedTiles.clear();
        state.setTurnOwner(1);
        play(state, fm, "K9");
        assertActions(state, fm, "R9 B9");
    }

    @Test
    public void playingATileThatIsNotOnTheRackIsAnError() {
        rack(state, 0, "K1 K2 K3");
        // player 1 has it
        rack(state, 1, "O9 R2");
        assertThrows(IllegalStateException.class, () -> new PlayTile(tile(ORANGE, 9)).execute(state));
        assertTiles("K1 K2 K3", state.getRack(0).getComponents());
        assertTiles("O9 R2", state.getRack(1).getComponents());
        assertEquals(0, state.getPlayedTiles().getSize());
    }

    // ---- ending the turn

    @Test
    public void theTurnCanEndOnlyWhenEveryPlayedTileIsInASet() {
        rack(state, 0, "K8 R8 B8 O8 K1 K2 K3 O13");
        play(state, fm, "K8 R8");
        assertActions(state, fm, "B8 O8 K1 K2 K3");
        play(state, fm, "B8");
        assertActions(state, fm, "O8 K1 K2 K3", new EndTurn());
        play(state, fm, "O8");
        assertActions(state, fm, "K1 K2 K3", new EndTurn());
        play(state, fm, "K1");
        assertActions(state, fm, "K2 K3");
        play(state, fm, "K3 K2");
        assertActions(state, fm, "", new EndTurn());
    }

    @Test
    public void endingTheTurnPutsTheSetsOnTheTable() {
        // the red run shares nothing with the tiles played
        RummikubSet earlier = putOnTable(state, "R1 R2 R3");
        rack(state, 0, "K11 K12 K13 O8");
        int poolSize = state.getPool().getSize();
        playAndEndTurn(state, fm, "K13 K11 K12");

        assertSets(state.getTable(), "R1 R2 R3", "K11 K12 K13");
        assertTrue(state.getTable().contains(earlier));
        assertEquals(0, state.getPlayedTiles().getSize());
        assertTiles("O8", state.getRack(0).getComponents());
        assertEquals(poolSize, state.getPool().getSize());
        assertEquals(1, state.getCurrentPlayer());
        assertTrue(state.isNotTerminal());
        assertAllTilesPresent(state);
        // the next player starts afresh, and may draw
        assertTrue(fm.computeAvailableActions(state).contains(new DrawTile()));
    }

    @Test
    public void aRunOfAnyLengthCanBePlayed() {
        rack(state, 0, "O1 O2 O3 O4 O5 O6 O7 O8 O9 O10 O11 O12 O13 K1");
        List<RummikubTile> run = tiles("O1 O2 O3 O4 O5 O6 O7 O8 O9 O10 O11 O12 O13");
        // in an order that leaves gaps until the end
        playAndEndTurn(state, fm, "O7 O1 O13 O6 O8 O2 O12 O3 O11 O4 O10 O5 O9");
        assertDivides(run, state.getTable());
        assertTiles("K1", state.getRack(0).getComponents());
    }
}
