package games.fokus;

import core.Game;
import core.actions.AbstractAction;
import org.junit.Test;

import static games.fokus.FokusTestUtils.*;
import static org.junit.Assert.*;

/**
 * Real games, driven through the forward model.
 */
public class FokusGameFlowTest {

    // plays a legal action for the player, and checks the stack it makes, and the turn and round after it
    private static void takeTurn(Game game, int player, AbstractAction action, String square, String stack,
                                 int roundAfter) {
        FokusGameState state = (FokusGameState) game.getGameState();
        assertEquals(player, state.getCurrentPlayer());
        assertTrue(action.toString(), game.getForwardModel().computeAvailableActions(state).contains(action));
        game.getForwardModel().next(state, action);
        assertEquals(stack, stackAt(state, square));
        assertToAct(state, (player + 1) % state.getNPlayers());
        assertEquals(roundAfter, state.getRoundCounter());
        assertAllPiecesPresent(state);
    }

    @Test
    public void openingTurnsOfARealGame() {
        Game game = newGame(2, 3);
        FokusGameState state = (FokusGameState) game.getGameState();
        int[] none = {0, 0};

        takeTurn(game, 0, move("3,1", "3,2"), "3,2", "RG", 0);
        takeTurn(game, 1, move("4,2", "4,3"), "4,3", "GR", 1);
        // two pieces jump the green piece on (3,3)
        takeTurn(game, 0, move("3,2", "3,4"), "3,4", "RRG", 1);
        assertEquals("", stackAt(state, "3,2"));
        assertEquals("G", stackAt(state, "3,3"));
        takeTurn(game, 1, move("4,3", "4,5"), "4,5", "GGR", 2);
        takeTurn(game, 0, move("3,4", "6,4"), "6,4", "GRRG", 2);
        takeTurn(game, 1, move("4,5", "1,5"), "1,5", "RGGR", 3);
        takeTurn(game, 0, move("6,4", "2,4"), "2,4", "GGRRG", 3);
        assertOffBoard(state, none, none, none);
        // GGRRG + R is six: Red captures the G at the bottom
        takeTurn(game, 1, move("2,5", "2,4"), "2,4", "GRRGR", 4);
        assertOffBoard(state, none, none, new int[]{1, 0});
        // GRRGR + G is six: Green takes the G at the bottom into reserve
        takeTurn(game, 0, move("1,4", "2,4"), "2,4", "RRGRG", 4);
        assertOffBoard(state, new int[]{1, 0}, new int[]{1, 0}, new int[]{1, 0});
        takeTurn(game, 1, move("1,5", "1,1"), "1,1", "RRGGR", 5);
        takeTurn(game, 0, place("0,3"), "0,3", "G", 5);
        assertOffBoard(state, none, new int[]{1, 0}, new int[]{1, 0});
    }

    @Test
    public void openingTurnsOfAThreePlayerGame() {
        Game game = newGame(3, 3);
        FokusGameState state = (FokusGameState) game.getGameState();
        int[] none = {0, 0, 0};

        takeTurn(game, 0, place("3,0"), "3,0", "G", 0);
        takeTurn(game, 1, place("0,3"), "0,3", "B", 0);
        takeTurn(game, 2, place("7,4"), "7,4", "R", 1);
        assertOffBoard(state, none, none, none, none);
        takeTurn(game, 0, move("3,0", "3,1"), "3,1", "RG", 1);
        takeTurn(game, 1, move("0,3", "1,3"), "1,3", "RB", 1);
        takeTurn(game, 2, move("7,4", "6,4"), "6,4", "GR", 2);
        // two stacks of two land on the green piece in turn: G + RG + RB
        takeTurn(game, 0, move("3,1", "3,3"), "3,3", "GRG", 2);
        takeTurn(game, 1, move("1,3", "3,3"), "3,3", "GRGRB", 2);
        // each piece added from now on is a sixth, and the one at the bottom comes off
        takeTurn(game, 2, move("3,4", "3,3"), "3,3", "RGRBR", 3);
        assertOffBoard(state, none, none, none, new int[]{1, 0, 0});
        takeTurn(game, 0, move("4,3", "3,3"), "3,3", "GRBRG", 3);
        assertOffBoard(state, none, new int[]{0, 0, 1}, none, new int[]{1, 0, 0});
        takeTurn(game, 1, move("3,2", "3,3"), "3,3", "RBRGB", 3);
        assertOffBoard(state, none, new int[]{0, 0, 1}, new int[]{1, 0, 0}, new int[]{1, 0, 0});
        // Red's own piece comes off, into reserve
        takeTurn(game, 2, move("2,3", "3,3"), "3,3", "BRGBR", 4);
        assertOffBoard(state, new int[]{0, 0, 1}, new int[]{0, 0, 1}, new int[]{1, 0, 0}, new int[]{1, 0, 1});
        takeTurn(game, 0, move("2,2", "3,2"), "3,2", "G", 4);
        takeTurn(game, 1, move("2,4", "2,5"), "2,5", "GB", 4);
        takeTurn(game, 2, place("0,5"), "0,5", "R", 5);
        assertOffBoard(state, none, new int[]{0, 0, 1}, new int[]{1, 0, 0}, new int[]{1, 0, 1});
    }

    @Test(timeout = 20000)
    public void randomTwoPlayerGamesEndWithTheRightResult() {
        assertRandomGamesEndWithTheRightResult(2, params(), "3,3 G", "4,4 R", "2,5 GR");
    }

    @Test(timeout = 20000)
    public void randomThreePlayerGamesEndWithTheRightResult() {
        assertRandomGamesEndWithTheRightResult(3, params(), "3,3 G", "3,4 B", "4,3 R");
    }

    @Test(timeout = 20000)
    public void randomPartnersGamesEndWithTheRightResult() {
        assertRandomGamesEndWithTheRightResult(4, params(), "3,3 G", "3,4 B", "4,4 Y", "4,3 R");
    }

    @Test(timeout = 20000)
    public void randomGamesOfFourIndividualsEndWithTheRightResult() {
        assertRandomGamesEndWithTheRightResult(4, params("partners", false), "3,3 G", "3,4 B", "4,4 Y", "4,3 R");
    }
}
