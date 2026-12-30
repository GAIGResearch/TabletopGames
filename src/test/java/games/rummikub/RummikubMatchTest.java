package games.rummikub;

import core.CoreConstants.GameResult;
import core.Game;
import core.actions.AbstractAction;
import core.components.Deck;
import games.rummikub.actions.DrawTile;
import games.rummikub.actions.EndTurn;
import games.rummikub.actions.Pass;
import games.rummikub.components.RummikubTile;
import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static core.CoreConstants.GameResult.*;
import static games.rummikub.RummikubTestUtils.*;
import static org.junit.Assert.*;

/**
 * Matches of several games: the total scores, the new deal between games, the length of the match and who wins it.
 */
public class RummikubMatchTest {

    RummikubForwardModel fm = new RummikubForwardModel();

    private static void assertScores(RummikubGameState state, int[] gamesWon, int[] scores) {
        assertArrayEquals(gamesWon, state.gamesWon);
        assertArrayEquals(scores, state.playerScores);
    }

    /** Everything is as at the start of a match, apart from the scores and the number of games finished. */
    private static void assertNewGame(RummikubGameState state, int gamesFinished) {
        int n = state.getNPlayers();
        assertTrue(state.isNotTerminal());
        for (GameResult result : state.getPlayerResults())
            assertEquals(GAME_ONGOING, result);
        assertEquals(gamesFinished, state.getRoundCounter());
        assertEquals(0, state.getTurnCounter());
        assertEquals(state.getFirstPlayer(), state.getCurrentPlayer());
        assertTrue(state.table.isEmpty());
        assertEquals(0, state.playedTiles.getSize());
        assertArrayEquals(new boolean[n], state.initialMeldMade);
        assertEquals(0, state.consecutivePasses);
        for (Deck<RummikubTile> rack : state.racks)
            assertEquals(14, rack.getSize());
        assertEquals(104 + state.getParams().nJokers - 14 * n, state.pool.getSize());
        assertAllTilesPresent(state);
    }

    // ---- scores over the match

    @Test
    public void theRulebooksScoreTable() {
        // the default parameters: four games for four players
        Game game = newGame(new RummikubParameters(), 4, 11);
        RummikubGameState state = (RummikubGameState) game.getGameState();
        RummikubForwardModel fm = (RummikubForwardModel) game.getForwardModel();

        // A wins 5 + 16 + 3 = 24
        goOut(state, fm, 0, "B5", "O13 R3", "R3");
        assertScores(state, new int[]{1, 0, 0, 0}, new int[]{24, -5, -16, -3});
        assertNewGame(state, 1);

        // C wins 6 + 11 + 5 = 22
        goOut(state, fm, 2, "R6", "O11", "B5");
        // 24 - 6, -5 - 11, -16 + 22, -3 - 5
        assertScores(state, new int[]{1, 0, 1, 0}, new int[]{18, -16, 6, -8});
        assertNewGame(state, 2);

        // D wins 32 + 13 + 2 = 47; A's 32 is a joker and a 2
        goOut(state, fm, 3, "J R2", "O13", "B2");
        // 18 - 32, -16 - 13, 6 - 2, -8 + 47
        assertScores(state, new int[]{1, 0, 1, 1}, new int[]{-14, -29, 4, 39});
        assertNewGame(state, 3);

        // C wins 10 + 25 + 6 = 41
        goOut(state, fm, 2, "B10", "O12 R13", "R6");
        // -14 - 10, -29 - 25, 4 + 41, 39 - 6
        assertScores(state, new int[]{1, 0, 2, 1}, new int[]{-24, -54, 45, 33});
        assertFalse(state.isNotTerminal());
        assertArrayEquals(new GameResult[]{LOSE_GAME, LOSE_GAME, WIN_GAME, LOSE_GAME}, state.getPlayerResults());
        // A and D have won one game each, and D has more points
        int[] places = {3, 4, 1, 2};
        for (int p = 0; p < 4; p++) {
            assertEquals(state.gamesWon[p], state.getGameScore(p), 0.0);
            assertEquals(state.playerScores[p], state.getTiebreak(p, 1), 0.0);
            assertEquals(places[p], state.getOrdinalPosition(p));
        }
    }

    @Test
    public void aSharedWinCountsForEachTiedPlayerInTheMatch() {
        RummikubGameState state = arrangedState(roundParams(), 3);
        // 5, 14 and 5 points: 14 - 5 = 9, shared by two, is 4 each
        everyonePasses(state, fm, "K5", "O13 O1", "R2 B3");
        assertScores(state, new int[]{1, 0, 1}, new int[]{4, -9, 4});
        // the tiles that the test removed from the pool are back too
        assertNewGame(state, 1);

        goOut(state, fm, 1, "R7", "B1");
        // 4 - 7, -9 + 7 + 1, 4 - 1
        assertScores(state, new int[]{1, 1, 1}, new int[]{-3, -1, 3});
        assertNewGame(state, 2);

        // 9, 3 and 10 points: 9 - 3 = 6, 10 - 3 = 7
        everyonePasses(state, fm, "K9", "R3", "B10");
        // -3 - 6, -1 + 6 + 7, 3 - 7
        assertScores(state, new int[]{1, 2, 1}, new int[]{-9, 12, -4});
        assertArrayEquals(new GameResult[]{LOSE_GAME, WIN_GAME, LOSE_GAME}, state.getPlayerResults());
    }

    // ---- the winner of the match

    @Test
    public void moreGamesWonBeatsMorePoints() {
        RummikubGameState state = arrangedState(roundParams(), 3);
        goOut(state, fm, 0, "R1", "B1");
        goOut(state, fm, 0, "R1", "B1");
        goOut(state, fm, 1, "O13 R12", "B1");
        // 2 + 2 - 25, -1 - 1 + 26, -1 - 1 - 1
        assertScores(state, new int[]{2, 1, 0}, new int[]{-21, 24, -3});
        assertArrayEquals(new GameResult[]{WIN_GAME, LOSE_GAME, LOSE_GAME}, state.getPlayerResults());
    }

    @Test
    public void pointsDecideBetweenEqualGamesWon() {
        RummikubGameState state = arrangedState(roundParams(), 2);
        goOut(state, fm, 0, "R10");
        goOut(state, fm, 1, "R11");
        // 10 - 11, -10 + 11
        assertScores(state, new int[]{1, 1}, new int[]{-1, 1});
        assertArrayEquals(new GameResult[]{LOSE_GAME, WIN_GAME}, state.getPlayerResults());

        state = arrangedState(roundParams(), 2);
        goOut(state, fm, 0, "R11");
        goOut(state, fm, 1, "R10");
        // 11 - 10, -11 + 10
        assertScores(state, new int[]{1, 1}, new int[]{1, -1});
        assertArrayEquals(new GameResult[]{WIN_GAME, LOSE_GAME}, state.getPlayerResults());
    }

    @Test
    public void equalGamesWonAndPointsAreADraw() {
        RummikubGameState state = arrangedState(roundParams(), 2);
        goOut(state, fm, 0, "R10");
        assertNewGame(state, 1);
        goOut(state, fm, 1, "R10");
        assertScores(state, new int[]{1, 1}, new int[]{0, 0});
        assertArrayEquals(new GameResult[]{DRAW_GAME, DRAW_GAME}, state.getPlayerResults());
    }

    // ---- the length of the match

    private void assertNumberOfGames(RummikubParameters params, int nPlayers, int expected) {
        RummikubGameState state = dealtState(params, nPlayers, 3);
        for (int finished = 1; finished < expected; finished++) {
            goOut(state, fm, 0);
            assertNewGame(state, finished);
        }
        goOut(state, fm, 0);
        assertFalse("more than " + expected + " games", state.isNotTerminal());
        assertEquals(expected, state.getGamesWon(0));
    }

    @Test
    public void aRoundHasOneGameForEachPlayer() {
        for (int nPlayers = 2; nPlayers <= 4; nPlayers++)
            assertNumberOfGames(new RummikubParameters(), nPlayers, nPlayers);
    }

    @Test
    public void theNumberOfRoundsAndTheGamesInEachCanBeChanged() {
        for (int nPlayers = 2; nPlayers <= 4; nPlayers++) {
            RummikubParameters twoRounds = new RummikubParameters();
            twoRounds.setParameterValue("nRounds", 2);
            assertNumberOfGames(twoRounds, nPlayers, 2 * nPlayers);

            RummikubParameters oneGame = new RummikubParameters();
            oneGame.setParameterValue("gamesPerRound", 1);
            assertNumberOfGames(oneGame, nPlayers, 1);

            RummikubParameters twoRoundsOfOneGame = new RummikubParameters();
            twoRoundsOfOneGame.setParameterValue("nRounds", 2);
            twoRoundsOfOneGame.setParameterValue("gamesPerRound", 1);
            assertNumberOfGames(twoRoundsOfOneGame, nPlayers, 2);
        }
    }

    @Test
    public void theLastGameIsLeftAsItEnded() {
        RummikubGameState state = arrangedState(roundParams(), 2);
        goOut(state, fm, 0, "R10");
        goOut(state, fm, 1, "R11 O5");
        assertFalse(state.isNotTerminal());
        assertTiles("R11 O5", state.getRack(0).getComponents());
        assertEquals(0, state.getRack(1).getSize());
        assertSets(state.getTable(), "K1 K2 K3");
        // one framework round was over before this game
        assertEquals(1, state.getRoundCounter());
        assertAllTilesPresent(state);
    }

    // ---- the next game

    @Test
    public void theNextGameHasARandomFirstPlayerAndANewDeal() {
        Set<Integer> firstPlayers = new HashSet<>();
        Set<List<RummikubTile>> racks = new HashSet<>();
        for (long seed = 1; seed <= 30; seed++) {
            RummikubGameState state = dealtState(roundParams(), 3, seed);
            List<RummikubTile> firstRack = sorted(state.getRack(0).getComponents());
            // player 0 is the first player of this game, and wins it
            goOut(state, fm, 0);
            assertNewGame(state, 1);
            firstPlayers.add(state.getFirstPlayer());
            racks.add(sorted(state.getRack(0).getComponents()));
            assertNotEquals("the same tiles again", firstRack, sorted(state.getRack(0).getComponents()));
        }
        assertEquals(Set.of(0, 1, 2), firstPlayers);
        assertEquals("different seeds give different racks", 30, racks.size());
    }

    @Test
    public void copiesAreConsistentAfterANewDeal() {
        RummikubParameters params = new RummikubParameters();
        RummikubGameState state = arrangedState(params, 3);
        goOut(state, fm, 1, "R7", "B1");
        RummikubGameState before = (RummikubGameState) state.copy();
        for (int observer = 0; observer < 3; observer++) {
            RummikubGameState copy = (RummikubGameState) state.copy(observer);
            assertNewGame(copy, 1);
            assertScores(copy, new int[]{0, 1, 0}, new int[]{-7, 8, -1});
            assertEquals(state.getFirstPlayer(), copy.getFirstPlayer());
            assertEquals(state.getRack(observer).getComponents(), copy.getRack(observer).getComponents());
            int other = (observer + 1) % 3;
            assertNotEquals(state.getRack(other).getComponents(), copy.getRack(other).getComponents());

            // the copy plays on into the third game, and the original stays in the second
            act(copy, fm, new DrawTile());
            goOut(copy, fm, 0, "R7", "B1");
            assertNewGame(copy, 2);
            // -7 + 8, 8 - 7, -1 - 1
            assertScores(copy, new int[]{1, 1, 0}, new int[]{1, 1, -2});
            assertEquals(before, state);
        }
    }

    // ---- whole matches

    @Test(timeout = 20000)
    public void randomMatchesHaveOneGameForEachPlayer() {
        int matchesWithoutTies = 0;
        for (int nPlayers = 2; nPlayers <= 4; nPlayers++)
            for (long seed = 1; seed <= 2; seed++) {
                Game game = newGame(new RummikubParameters(), nPlayers, seed);
                RummikubGameState state = (RummikubGameState) game.getGameState();
                RummikubForwardModel fm = (RummikubForwardModel) game.getForwardModel();
                Random rnd = new Random(seed);
                int[] gamesWon = new int[nPlayers], scores = new int[nPlayers];
                int gamesFinished = 0, steps = 0;
                while (state.isNotTerminal() && steps++ < 2000 * nPlayers) {
                    List<AbstractAction> actions = fm.computeAvailableActions(state);
                    AbstractAction action = actions.get(rnd.nextInt(actions.size()));
                    boolean lastAction = action instanceof EndTurn
                            && state.getRack(state.getCurrentPlayer()).getSize() == 0
                            || action instanceof Pass && state.getConsecutivePasses() == nPlayers - 1;
                    if (lastAction) {
                        // neither action changes a rack
                        int[][] outcome = gameOutcome(state);
                        for (int p = 0; p < nPlayers; p++) {
                            gamesWon[p] += outcome[0][p];
                            scores[p] += outcome[1][p];
                        }
                        gamesFinished++;
                    }
                    fm.next(state, action);
                    assertScores(state, gamesWon, scores);
                    assertAllTilesPresent(state);
                    if (lastAction && gamesFinished < nPlayers) assertNewGame(state, gamesFinished);
                    else assertEquals(gamesFinished < nPlayers, state.isNotTerminal());
                }
                assertFalse("the match did not end", state.isNotTerminal());
                assertEquals(nPlayers, gamesFinished);
                // one win in each game, unless some were tied
                if (Arrays.stream(gamesWon).sum() == nPlayers) {
                    matchesWithoutTies++;
                    assertEquals(0, Arrays.stream(state.playerScores).sum());
                }
                assertMatchWinners(state);
            }
        assertTrue("every match had a tie", matchesWithoutTies > 0);
    }

    private static void assertMatchWinners(RummikubGameState state) {
        // most games won, then most points; a draw if several players are equal on both
        int mostWon = Arrays.stream(state.gamesWon).max().orElseThrow();
        int mostPoints = Integer.MIN_VALUE, nBest = 0;
        for (int p = 0; p < state.getNPlayers(); p++)
            if (state.gamesWon[p] == mostWon) mostPoints = Math.max(mostPoints, state.playerScores[p]);
        for (int p = 0; p < state.getNPlayers(); p++)
            if (state.gamesWon[p] == mostWon && state.playerScores[p] == mostPoints) nBest++;
        for (int p = 0; p < state.getNPlayers(); p++) {
            boolean best = state.gamesWon[p] == mostWon && state.playerScores[p] == mostPoints;
            assertEquals(!best ? LOSE_GAME : nBest > 1 ? DRAW_GAME : WIN_GAME, state.getPlayerResults()[p]);
        }
    }
}
