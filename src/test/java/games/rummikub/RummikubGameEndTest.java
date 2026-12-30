package games.rummikub;

import core.CoreConstants.GameResult;
import games.rummikub.actions.DrawTile;
import games.rummikub.actions.EndTurn;
import games.rummikub.actions.Pass;
import org.junit.Before;
import org.junit.Test;

import static core.CoreConstants.GameResult.*;
import static games.rummikub.RummikubTestUtils.*;
import static org.junit.Assert.*;

/**
 * Going out, passing until nobody plays, and the scores for each. The match is a single game.
 */
public class RummikubGameEndTest {

    RummikubForwardModel fm = new RummikubForwardModel();
    RummikubGameState state;

    @Before
    public void setup() {
        state = arrangedState(3);
    }

    private void assertGameOver(int[] gamesWon, int[] scores, GameResult... results) {
        assertFalse(state.isNotTerminal());
        assertArrayEquals(gamesWon, state.gamesWon);
        assertArrayEquals(scores, state.playerScores);
        assertArrayEquals(results, state.getPlayerResults());
    }

    // ---- going out

    @Test
    public void endingTheTurnWithAnEmptyRackWins() {
        rack(state, 1, "K1 K2 K3");
        state.initialMeldMade[1] = true;
        state.setTurnOwner(1);
        play(state, fm, "K1 K2 K3");
        // the rack is empty, but the turn is not over
        assertEquals(0, state.getRack(1).getSize());
        assertTrue(state.isNotTerminal());
        assertActions(state, fm, "", new EndTurn());

        fm.next(state, new EndTurn());
        // the others have 4 + 13 = 17 points each
        assertGameOver(new int[]{0, 1, 0}, new int[]{-17, 34, -17}, LOSE_GAME, WIN_GAME, LOSE_GAME);
        assertSets(state.getTable(), "K1 K2 K3");
        assertEquals(0, state.getPlayedTiles().getSize());
        assertAllTilesPresent(state);
    }

    @Test
    public void aPlayerCanGoOutWithTheInitialMeld() {
        rack(state, 0, "K10 R10 B10");
        playAndEndTurn(state, fm, "K10 R10 B10");
        // the others have 4 + 12 = 16 and 4 + 13 = 17 points
        assertGameOver(new int[]{1, 0, 0}, new int[]{33, -16, -17}, WIN_GAME, LOSE_GAME, LOSE_GAME);
    }

    @Test
    public void aPlayerCanGoOutByAddingTheLastTileToASetOnTheTable() {
        putOnTable(state, "B4 B5 B6");
        rack(state, 0, "B7");
        state.initialMeldMade[0] = true;
        playAndEndTurn(state, fm, "B7");
        assertSets(state.getTable(), "B4 B5 B6 B7");
        assertGameOver(new int[]{1, 0, 0}, new int[]{33, -16, -17}, WIN_GAME, LOSE_GAME, LOSE_GAME);
    }

    @Test
    public void oneTileLeftIsNotGoingOut() {
        rack(state, 0, "K10 R10 B10 K1");
        playAndEndTurn(state, fm, "K10 R10 B10");
        assertTrue(state.isNotTerminal());
        assertArrayEquals(new int[]{0, 0, 0}, state.gamesWon);
        assertArrayEquals(new int[]{0, 0, 0}, state.playerScores);
        assertEquals(1, state.getCurrentPlayer());
    }

    @Test
    public void aJokerLeftOnTheRackCostsItsPenaltyWhenAnotherGoesOut() {
        for (int penalty : new int[]{30, 25}) {
            RummikubParameters params = jokerParams();
            params.setParameterValue("jokerPenalty", penalty);
            state = arrangedState(params, 3);
            goOut(state, fm, 0, "J R2", "O5");
            // 30 + 2 = 32, or 25 + 2 = 27, from player 1, and 5 from player 2
            assertGameOver(new int[]{1, 0, 0}, penalty == 30 ? new int[]{37, -32, -5} : new int[]{32, -27, -5},
                    WIN_GAME, LOSE_GAME, LOSE_GAME);
        }
    }

    // ---- passing

    @Test
    public void passingReplacesDrawingWhenThePoolIsEmpty() {
        rack(state, 0, "K7 R7");
        assertActions(state, fm, "", new DrawTile());
        emptyPool(state);
        assertActions(state, fm, "", new Pass());
    }

    @Test
    public void aPlayerWhoCouldPlayMayStillPassButNotAfterPlaying() {
        rack(state, 0, "K10 R10 B10 K1");
        emptyPool(state);
        assertActions(state, fm, "K10 R10 B10", new Pass());
        play(state, fm, "K10");
        assertActions(state, fm, "R10 B10");
        play(state, fm, "R10 B10");
        assertActions(state, fm, "", new EndTurn());
    }

    @Test
    public void passingOnlyEndsTheTurn() {
        rack(state, 0, "K7 R7");
        emptyPool(state);
        act(state, fm, new Pass());
        assertEquals(1, state.getConsecutivePasses());
        assertEquals(1, state.getCurrentPlayer());
        assertTiles("K7 R7", state.getRack(0).getComponents());
        assertTrue(state.isNotTerminal());
    }

    @Test
    public void theNextPlayerPassesOnceTheLastTileIsDrawn() {
        rack(state, 0, "K7 R7");
        rack(state, 1, "K8 R8");
        emptyPool(state);
        state.pool.add(tile("O1"));
        act(state, fm, new DrawTile());
        assertTiles("K7 R7 O1", state.getRack(0).getComponents());
        assertEquals(0, state.getConsecutivePasses());
        assertActions(state, fm, "", new Pass());
    }

    @Test
    public void theGameEndsWhenEveryPlayerPassesAndTheLowestRackWins() {
        // 9, 2 + 3 = 5 and 13 points: the lowest is neither the fewest tiles nor the last to pass
        rack(state, 0, "B9");
        rack(state, 1, "K2 R3");
        rack(state, 2, "O13");
        emptyPool(state);
        act(state, fm, new Pass());
        act(state, fm, new Pass());
        assertTrue(state.isNotTerminal());
        act(state, fm, new Pass());
        // only the differences from the lowest count: 9 - 5 = 4 and 13 - 5 = 8
        assertGameOver(new int[]{0, 1, 0}, new int[]{-4, 12, -8}, LOSE_GAME, WIN_GAME, LOSE_GAME);
    }

    @Test
    public void playersWithEqualLowestRacksShareTheWin() {
        // 5, 13 and 2 + 3 = 5 points
        everyonePasses(state, fm, "K5", "O13", "R2 B3");
        // 13 - 5 = 8, shared by two
        assertGameOver(new int[]{1, 0, 1}, new int[]{4, -8, 4}, DRAW_GAME, LOSE_GAME, DRAW_GAME);
    }

    @Test
    public void pointsSharedByTiedPlayersAreRoundedDown() {
        // 5, 13 + 1 = 14 and 5 points: 14 - 5 = 9, shared by two, is 4 each
        everyonePasses(state, fm, "K5", "O13 O1", "R2 B3");
        assertGameOver(new int[]{1, 0, 1}, new int[]{4, -9, 4}, DRAW_GAME, LOSE_GAME, DRAW_GAME);

        // 5, 5, 12 and 5 points: 12 - 5 = 7, shared by three, is 2 each
        state = arrangedState(4);
        everyonePasses(state, fm, "K5", "R5", "O12", "R2 B3");
        assertGameOver(new int[]{1, 1, 0, 1}, new int[]{2, 2, -7, 2}, DRAW_GAME, DRAW_GAME, LOSE_GAME, DRAW_GAME);
    }

    @Test
    public void nobodyScoresWhenAllTheRacksAreEqual() {
        everyonePasses(state, fm, "K5", "R5", "R2 B3");
        assertGameOver(new int[]{1, 1, 1}, new int[]{0, 0, 0}, DRAW_GAME, DRAW_GAME, DRAW_GAME);
    }

    @Test
    public void playingStartsTheCountOfPassesAgain() {
        rack(state, 0, "K7 R7");
        rack(state, 1, "O7 R7");
        rack(state, 2, "K10 R10 B10 K1");
        emptyPool(state);
        act(state, fm, new Pass());
        act(state, fm, new Pass());
        assertEquals(2, state.getConsecutivePasses());
        playAndEndTurn(state, fm, "K10 R10 B10");
        assertEquals(0, state.getConsecutivePasses());

        // three more are needed, although two have already passed
        act(state, fm, new Pass());
        act(state, fm, new Pass());
        assertEquals(2, state.getConsecutivePasses());
        assertTrue(state.isNotTerminal());
        assertEquals(2, state.getCurrentPlayer());
        act(state, fm, new Pass());
        // player 2 has 1 point left, the others 14 each: a difference of 13
        assertGameOver(new int[]{0, 0, 1}, new int[]{-13, -13, 26}, LOSE_GAME, LOSE_GAME, WIN_GAME);
    }

    @Test
    public void aJokerLeftOnTheRackCanLoseABlockedGame() {
        for (int penalty : new int[]{30, 25}) {
            RummikubParameters params = jokerParams();
            params.setParameterValue("jokerPenalty", penalty);
            state = arrangedState(params, 3);
            // the joker against 13 + 13 = 26 and 13 + 12 + 10 = 35
            everyonePasses(state, fm, "J", "K13 O13", "K13 R12 B10");
            if (penalty == 30) // 30 - 26 = 4 and 35 - 26 = 9
                assertGameOver(new int[]{0, 1, 0}, new int[]{-4, 13, -9}, LOSE_GAME, WIN_GAME, LOSE_GAME);
            else // 26 - 25 = 1 and 35 - 25 = 10
                assertGameOver(new int[]{1, 0, 0}, new int[]{11, -1, -10}, WIN_GAME, LOSE_GAME, LOSE_GAME);
        }
    }
}
