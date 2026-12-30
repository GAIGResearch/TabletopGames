package games.fokus;

import core.AbstractPlayer;
import core.Game;
import org.junit.Test;

import java.util.List;
import java.util.function.Consumer;

import static games.fokus.FokusTestUtils.*;
import static org.junit.Assert.*;

/**
 * The starting position, copies, equality and reset.
 */
public class FokusStateTest {

    private static final String[] TWO_PLAYER_START = {
            "##....##",
            "#RRGGRR#",
            ".GGRRGG.",
            ".RRGGRR.",
            ".GGRRGG.",
            ".RRGGRR.",
            "#GGRRGG#",
            "##....##"};

    // the board has exactly the single pieces of the starting position
    private static void assertStart(FokusGameState state) {
        for (int y = 0; y < 8; y++)
            for (int x = 0; x < 8; x++) {
                String square = x + "," + y;
                char c = TWO_PLAYER_START[y].charAt(x);
                assertEquals(square, c == '#' || c == '.' ? "" : String.valueOf(c), stackAt(state, square));
                assertEquals(square, c != '#', state.getSetup().squares().contains(sq(square)));
            }
        assertOffBoard(state, new int[2], new int[2], new int[2]);
        assertAllPiecesPresent(state);
        assertEquals(0, state.getCurrentPlayer());
        assertEquals(0, state.getRoundCounter());
        assertEquals(0, state.getTurnCounter());
        assertTrue(state.isNotTerminal());
    }

    @Test
    public void twoPlayersStartWithEighteenPiecesOnTheBoard() {
        assertStart((FokusGameState) newGame(2, 1).getGameState());
    }

    @Test
    public void threePlayersStartWithTwelvePiecesOnTheBoardAndOneInReserve() {
        FokusGameState state = (FokusGameState) newGame(3, 1).getGameState();
        // 3 x 12 pieces
        assertEquals(36, state.board.asMap().size());
        assertOffBoard(state, new int[]{1, 1, 1}, new int[3], new int[3], new int[3]);
        assertAllPiecesPresent(state);
    }

    @Test
    public void fourPlayersStartWithThirteenPiecesOnAFullBoard() {
        FokusGameState state = (FokusGameState) newGame(4, 1).getGameState();
        // 4 x 13 pieces on 52 squares
        assertEquals(52, state.board.asMap().size());
        assertOffBoard(state, new int[4], new int[4], new int[4], new int[4], new int[4]);
        assertAllPiecesPresent(state);
    }

    @Test
    public void playingOnACopyLeavesTheOriginalAlone() {
        FokusGameState state = position("3,3 GRGRG", "3,4 G", "0,2 R");
        FokusGameState copy = (FokusGameState) state.copy();
        assertEquals(state, copy);
        assertEquals(state.hashCode(), copy.hashCode());

        // changes the board, the reserves and the captures of the copy
        new FokusForwardModel().next(copy, move("3,4", "3,3"));
        assertBoard(copy, "3,3 RGRGG", "0,2 R");
        assertBoard(state, "3,3 GRGRG", "3,4 G", "0,2 R");
        assertOffBoard(state, new int[2], new int[2], new int[2]);
        assertNotEquals(state, copy);
    }

    @Test
    public void statesThatDifferInAnyFieldAreNotEqual() {
        assertDifferent(s -> s.board.set(sq("3,3"), s.board.get(sq("3,3")).bottom(1)));
        assertDifferent(s -> s.reserves[1]++);
        assertDifferent(s -> s.captures[0][1]++);
    }

    private static void assertDifferent(Consumer<FokusGameState> change) {
        FokusGameState state = position("3,3 GR", "3,4 G");
        FokusGameState changed = (FokusGameState) state.copy();
        change.accept(changed);
        assertNotEquals(state, changed);
        assertNotEquals(state.hashCode(), changed.hashCode());
    }

    @Test(timeout = 20000)
    public void resetGameStartsAsAFreshOne() {
        List<AbstractPlayer> players = randomPlayers(2, 1);
        Game game = newGame(2, 1);
        game.run();
        FokusGameState state = (FokusGameState) game.getGameState();
        assertFalse(state.isNotTerminal());
        // make every field different from its value at the start, whatever that game left behind
        arrange(state, "0,2 GR");
        state.reserves = new int[]{3, 4};
        state.captures = new int[][]{{1, 2}, {3, 4}};

        game.reset(players, 2);
        assertStart((FokusGameState) game.getGameState());
    }
}
