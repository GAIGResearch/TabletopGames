package games.rummikub;

import core.CoreConstants.GameResult;
import core.Game;
import core.actions.AbstractAction;
import games.rummikub.actions.DrawTile;
import games.rummikub.actions.EndTurn;
import games.rummikub.actions.Pass;
import games.rummikub.components.RummikubSet;
import games.rummikub.components.RummikubTile;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import static core.CoreConstants.GameResult.*;
import static games.rummikub.RummikubTestUtils.*;
import static org.junit.Assert.*;

/**
 * Whole games, played through the forward model.
 */
public class RummikubGameFlowTest {

    private static void draw(RummikubGameState state, RummikubForwardModel fm, int expectedPlayer) {
        assertEquals(expectedPlayer, state.getCurrentPlayer());
        act(state, fm, new DrawTile());
    }

    @Test
    public void aGameFromTheFirstMeldToGoingOut() {
        Game game = newGame(params(), 3, 5);
        RummikubGameState state = (RummikubGameState) game.getGameState();
        RummikubForwardModel fm = (RummikubForwardModel) game.getForwardModel();
        giveFillers(state);
        rack(state, 0, "K10 R10 B10 K1 K2 K3 O7 O8");
        rack(state, 1, "O11 O12 O13 R1");
        rack(state, 2, "B5 R8");
        topOfPool(state, "R6 R5 B6 O6 K13 K9");

        // Player 0's initial meld is 30 points, with the black run kept back; player 1 waits, and player 2 has nothing
        assertActions(state, fm, "K10 R10 B10 K1 K2 K3", new DrawTile());
        playAndEndTurn(state, fm, "K10 R10 B10");
        draw(state, fm, 1);
        assertActions(state, fm, "", new DrawTile());
        draw(state, fm, 2);

        // Player 0 now needs no minimum; player 1's initial meld is 11 + 12 + 13 = 36
        assertEquals(0, state.getCurrentPlayer());
        assertActions(state, fm, "K1 K2 K3", new DrawTile());
        playAndEndTurn(state, fm, "K1 K2 K3");
        assertEquals(1, state.getCurrentPlayer());
        assertActions(state, fm, "O11 O12 O13", new DrawTile());
        playAndEndTurn(state, fm, "O11 O12 O13");
        assertTiles("R1 R6", state.getRack(1).getComponents());
        assertArrayEquals(new boolean[]{true, true, false}, state.initialMeldMade);
        draw(state, fm, 2);

        // Player 0 draws the orange 6 to go with 7 and 8, and goes out next time
        assertActions(state, fm, "", new DrawTile());
        draw(state, fm, 0);
        draw(state, fm, 1);
        draw(state, fm, 2);
        assertTiles("B5 R8 R5 B6 K9", state.getRack(2).getComponents());
        assertEquals(0, state.getCurrentPlayer());
        assertTrue(state.isNotTerminal());
        playAndEndTurn(state, fm, "O6 O7 O8");

        assertFalse(state.isNotTerminal());
        assertArrayEquals(new GameResult[]{WIN_GAME, LOSE_GAME, LOSE_GAME}, state.getPlayerResults());
        assertSets(state.getTable(), "K10 R10 B10", "K1 K2 K3", "O11 O12 O13", "O6 O7 O8");
        assertAllTilesPresent(state);
    }

    @Test
    public void aGameInWhichThePlayersBuildOnEachOthersSets() {
        Game game = newGame(params(), 3, 6);
        RummikubGameState state = (RummikubGameState) game.getGameState();
        RummikubForwardModel fm = (RummikubForwardModel) game.getForwardModel();
        giveFillers(state);
        rack(state, 0, "K10 R10 B10 O9 O5 K7");
        rack(state, 1, "O10 O11 O12 R8");
        rack(state, 2, "B5 R5 O13");
        topOfPool(state, "K13 R9 R2 O10 O13 B8");

        // Two initial melds, of 30 and 33. Player 2's orange 13 fits on the table, but there is no initial meld yet.
        playAndEndTurn(state, fm, "K10 R10 B10");
        assertActions(state, fm, "O10 O11 O12", new DrawTile());
        playAndEndTurn(state, fm, "O10 O11 O12");
        assertActions(state, fm, "", new DrawTile());
        draw(state, fm, 2);

        // Player 0 adds to player 1's run
        assertActions(state, fm, "O9", new DrawTile());
        playAndEndTurn(state, fm, "O9");
        assertSets(state.getTable(), "K10 R10 B10", "O9 O10 O11 O12");
        draw(state, fm, 1);
        draw(state, fm, 2);
        draw(state, fm, 0);

        // Red 8 and 9 need the red 10, but that would leave only two 10s, and the orange 10 cannot leave its run
        assertTiles("R8 R9", state.getRack(1).getComponents());
        assertActions(state, fm, "", new DrawTile());
        draw(state, fm, 1);
        draw(state, fm, 2);

        // Player 0's other orange 10 makes it a group of four, so player 1 can take the red one, and go out
        assertActions(state, fm, "O10", new DrawTile());
        playAndEndTurn(state, fm, "O10");
        assertSets(state.getTable(), "K10 R10 B10 O10", "O9 O10 O11 O12");
        assertActions(state, fm, "R8 R9 O13", new DrawTile());
        play(state, fm, "R8");
        assertActions(state, fm, "R9 O13");
        playAndEndTurn(state, fm, "O13 R9");

        assertSets(state.getTable(), "K10 B10 O10", "O9 O10 O11 O12 O13", "R8 R9 R10");
        assertFalse(state.isNotTerminal());
        assertArrayEquals(new GameResult[]{LOSE_GAME, WIN_GAME, LOSE_GAME}, state.getPlayerResults());
        assertAllTilesPresent(state);
    }

    @Test
    public void aGameInWhichAJokerIsReplacedAndUsedAgain() {
        Game game = newGame(jokerParams(), 3, 7);
        RummikubGameState state = (RummikubGameState) game.getGameState();
        RummikubForwardModel fm = (RummikubForwardModel) game.getForwardModel();
        giveFillers(state);
        rack(state, 0, "B9 B10 J K12 K13 O2");
        rack(state, 1, "O10 O11 O12 B11 R5 R6");
        rack(state, 2, "K1 O6");
        topOfPool(state, "R13 K5");

        // Player 0's joker can make 9 + 10 + 11 = 30 or 11 + 12 + 13 = 36, not both
        assertActions(state, fm, "B9 B10 J K12 K13", new DrawTile());
        play(state, fm, "B9 J");
        assertActions(state, fm, "B10");
        play(state, fm, "B10");
        act(state, fm, new EndTurn());
        assertSets(state.getTable(), "B9 B10 J");

        // Player 1 could replace the joker, but not with the initial meld
        assertActions(state, fm, "O10 O11 O12", new DrawTile());
        playAndEndTurn(state, fm, "O10 O11 O12");
        draw(state, fm, 2);
        // the joker stays a blue 11, so it cannot be used with black 12 and 13
        assertActions(state, fm, "", new DrawTile());
        draw(state, fm, 0);

        // The blue 11 frees the joker, which must go into a new set, with red 5 and 6
        assertActions(state, fm, "B11 R5 R6", new DrawTile());
        play(state, fm, "B11");
        assertActions(state, fm, "R5 R6");
        playAndEndTurn(state, fm, "R5 R6");
        assertEquals(3, state.getTable().size());
        assertTrue(state.getTable().containsAll(sets("B9 B10 B11", "O10 O11 O12")));
        state.getTable().forEach(RummikubTestUtils::assertValid);
        assertFalse(state.isNotTerminal());
        assertArrayEquals(new GameResult[]{LOSE_GAME, WIN_GAME, LOSE_GAME}, state.getPlayerResults());
        assertAllTilesPresent(state);
    }

    @Test
    public void aGameInWhichNobodyPlays() {
        for (int nPlayers = 2; nPlayers <= 4; nPlayers++) {
            Game game = newGame(params(), nPlayers, 8);
            RummikubGameState state = (RummikubGameState) game.getGameState();
            RummikubForwardModel fm = (RummikubForwardModel) game.getForwardModel();
            // 104 tiles, less 14 for each player
            for (int i = 0; i < 104 - 14 * nPlayers; i++)
                act(state, fm, new DrawTile());
            assertEquals(0, state.getPool().getSize());
            for (int i = 0; i < nPlayers; i++) {
                assertTrue(state.isNotTerminal());
                act(state, fm, new Pass());
            }
            assertFalse(state.isNotTerminal());
            assertTrue(state.getTable().isEmpty());
            assertAllTilesPresent(state);
            assertWinners(state);
        }
    }

    @Test(timeout = 20000)
    public void randomGamesWithoutJokersReachAnEnd() {
        playRandomGames(params());
    }

    @Test(timeout = 20000)
    public void randomGamesWithJokersReachAnEnd() {
        int jokersOnTable = playRandomGames(jokerParams());
        assertTrue("no joker was ever played", jokersOnTable > 0);
    }

    /** Checks every step of some games, and returns how many jokers were on the table at the end of them. */
    private static int playRandomGames(RummikubParameters params) {
        int jokersOnTable = 0;
        int rearrangements = 0;
        for (int nPlayers = 2; nPlayers <= 4; nPlayers++)
            for (long seed = 1; seed <= 2; seed++) {
                Game game = newGame((RummikubParameters) params.copy(), nPlayers, seed);
                RummikubGameState state = (RummikubGameState) game.getGameState();
                RummikubForwardModel fm = (RummikubForwardModel) game.getForwardModel();
                Random rnd = new Random(seed);
                int steps = 0;
                while (state.isNotTerminal() && steps++ < 2000) {
                    List<AbstractAction> actions = fm.computeAvailableActions(state);
                    assertFalse("no actions at step " + steps, actions.isEmpty());
                    boolean played = state.getPlayedTiles().getSize() > 0;
                    boolean poolEmpty = state.getPool().getSize() == 0;
                    assertEquals(!played && !poolEmpty, actions.contains(new DrawTile()));
                    assertEquals(!played && poolEmpty, actions.contains(new Pass()));
                    if (!played) assertFalse(actions.contains(new EndTurn()));
                    AbstractAction action = actions.get(rnd.nextInt(actions.size()));
                    List<RummikubSet> table = new ArrayList<>(state.getTable());
                    List<RummikubTile> playedTiles = new ArrayList<>(state.getPlayedTiles().getComponents());
                    boolean melded = state.hasMadeInitialMeld(state.getCurrentPlayer());
                    fm.next(state, action);
                    assertAllTilesPresent(state);
                    state.getTable().forEach(RummikubTestUtils::assertValid);
                    if (action instanceof EndTurn) {
                        // no tile has left the table
                        List<RummikubTile> tilesNow = tilesOf(state.getTable());
                        for (RummikubTile tile : tilesOf(table))
                            assertTrue(tile + " has left the table", tilesNow.remove(tile));
                        assertFalse(tilesNow.isEmpty());
                        boolean setsKept = state.getTable().size() > table.size()
                                && state.getTable().subList(0, table.size()).equals(table);
                        if (!melded) assertTrue("the initial meld changed the table", setsKept);
                        else assertTrue("jokers used wrongly: " + playedTiles + " turned " + table + " into " + state.getTable(),
                                RummikubJokerOracle.isLegalResult(table, playedTiles, state.getTable()));
                        if (!setsKept) rearrangements++;
                    } else {
                        assertEquals(table, state.getTable());
                    }
                }
                assertFalse("the game did not end in 2000 actions", state.isNotTerminal());
                assertEquals(0, state.getPlayedTiles().getSize());
                assertWinners(state);
                jokersOnTable += (int) tilesOf(state.getTable()).stream().filter(RummikubTile::isJoker).count();
            }
        assertTrue("no set on the table was ever changed", rearrangements > 0);
        return jokersOnTable;
    }

    private static List<RummikubTile> tilesOf(List<RummikubSet> sets) {
        return new ArrayList<>(sets.stream().flatMap(set -> set.getComponents().stream()).toList());
    }

    /** Checks the games won, the scores and the results of a match of one game against the racks at its end. */
    private static void assertWinners(RummikubGameState state) {
        int[][] outcome = gameOutcome(state);
        assertArrayEquals(outcome[0], state.gamesWon);
        assertArrayEquals(outcome[1], state.playerScores);
        int nWinners = Arrays.stream(outcome[0]).sum();
        for (int p = 0; p < state.getNPlayers(); p++)
            assertEquals(outcome[0][p] == 0 ? LOSE_GAME : nWinners > 1 ? DRAW_GAME : WIN_GAME, state.getPlayerResults()[p]);
    }
}
