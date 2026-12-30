package games.fokus;

import core.actions.AbstractAction;
import org.junit.Test;

import static games.fokus.FokusTestUtils.*;
import static org.junit.Assert.*;

/**
 * What moving a stack and placing a reserve piece do to the board, and to the pieces over the limit.
 */
public class FokusStackingTest {

    private static final int[] NONE = {0, 0};

    private final FokusForwardModel fm = new FokusForwardModel();

    // the board after the action, from the row of the rulebook's examples of moves
    private void assertExample(AbstractAction action, String... expectedBoard) {
        FokusGameState state = position("0,3 GR", "2,3 G", "3,3 RRG", "5,3 GR", "6,3 R");
        fm.next(state, action);
        assertBoard(state, expectedBoard);
        assertOffBoard(state, NONE, NONE, NONE);
    }

    @Test
    public void wholeStackOfThreeMovesThreeSquares() {
        // 3 + 2 = 5, which is the most a stack may have, so nothing comes off
        assertExample(move("3,3", "0,3"), "0,3 GRRRG", "2,3 G", "5,3 GR", "6,3 R");
        assertExample(move("3,3", "6,3"), "0,3 GR", "2,3 G", "5,3 GR", "6,3 RRRG");
    }

    @Test
    public void topTwoOfThreeMoveTwoSquaresAndUncoverRed() {
        assertExample(move("3,3", "1,3"), "0,3 GR", "1,3 RG", "2,3 G", "3,3 R", "5,3 GR", "6,3 R");
        assertExample(move("3,3", "5,3"), "0,3 GR", "2,3 G", "3,3 R", "5,3 GRRG", "6,3 R");
    }

    @Test
    public void topOneOfThreeMovesOneSquareAndUncoversRed() {
        assertExample(move("3,3", "2,3"), "0,3 GR", "2,3 GG", "3,3 RR", "5,3 GR", "6,3 R");
        assertExample(move("3,3", "4,3"), "0,3 GR", "2,3 G", "3,3 RR", "4,3 G", "5,3 GR", "6,3 R");
    }

    @Test
    public void ownExcessGoesToTheReserveAndTheOpponentsIsCaptured() {
        // Figure 3 of the rulebook: 4 onto 3 is 7, so the bottom two, one of each colour, come off
        FokusGameState state = position("1,3 GRR", "5,3 RGRG", "0,2 R");
        fm.next(state, move("5,3", "1,3"));
        // GRR + RGRG = GRRRGRG, less the G and R at the bottom
        assertBoard(state, "1,3 RRGRG", "0,2 R");
        assertOffBoard(state, new int[]{1, 0}, new int[]{1, 1}, NONE);
    }

    @Test
    public void redKeepsRedExcessAndCapturesGreen() {
        FokusGameState state = position("3,3 RGGGG", "5,3 GR", "0,2 G");
        fm.next(state, move("0,2", "0,3"));
        fm.next(state, move("5,3", "3,3"));
        // RGGGG + GR = 7, less the R and G at the bottom
        assertBoard(state, "3,3 GGGGR", "0,3 G");
        assertOffBoard(state, new int[]{0, 1}, NONE, new int[]{1, 1});
    }

    @Test
    public void fiveOntoFiveTakesTheWholeStackUnderneath() {
        FokusGameState state = position("1,3 RGRRG", "6,3 GRGRG", "0,2 R");
        fm.next(state, move("6,3", "1,3"));
        assertBoard(state, "1,3 GRGRG", "0,2 R");
        // RGRRG has two green pieces and three red
        assertOffBoard(state, new int[]{2, 0}, new int[]{2, 3}, NONE);
    }

    @Test
    public void piecesTakenAddToThoseTakenBefore() {
        FokusGameState state = position("3,3 GRGRG", "3,4 G", "0,2 R");
        state.reserves[0] = 2;
        state.captures[0] = new int[]{3, 4};
        fm.next(state, move("3,4", "3,3"));
        assertBoard(state, "3,3 RGRGG", "0,2 R");
        assertOffBoard(state, new int[]{3, 0}, new int[]{4, 4}, NONE);
    }

    @Test
    public void reservePieceIsPlacedOnAnEmptySquareOrOnTopOfAStack() {
        FokusGameState state = position("0,2 G", "7,5 R");
        state.reserves = new int[]{2, 3};
        fm.next(state, place("4,4"));
        assertBoard(state, "0,2 G", "7,5 R", "4,4 G");
        fm.next(state, place("4,4"));
        assertBoard(state, "0,2 G", "7,5 R", "4,4 GR");
        assertOffBoard(state, new int[]{1, 2}, NONE, NONE);
    }

    @Test
    public void reservePieceOnAFullStackWithOwnPieceAtTheBottomIsReturned() {
        // strategy hint 6 of the rulebook
        FokusGameState state = position("3,3 GRRRR", "0,2 R");
        state.reserves[0] = 1;
        fm.next(state, place("3,3"));
        assertBoard(state, "3,3 RRRRG", "0,2 R");
        // 1 - 1 placed + 1 from the bottom
        assertOffBoard(state, new int[]{1, 0}, new int[]{1, 0}, NONE);
    }

    @Test
    public void reservePieceOnAFullStackWithAnOpponentsPieceAtTheBottomCapturesIt() {
        FokusGameState state = position("3,3 RGRRR", "0,2 R");
        state.reserves[0] = 1;
        fm.next(state, place("3,3"));
        assertBoard(state, "3,3 GRRRG", "0,2 R");
        assertOffBoard(state, NONE, new int[]{0, 1}, NONE);
    }

    @Test
    public void stackLimitIsAParameter() {
        String[] start = {"3,3 GG", "5,3 RG", "0,2 R"};
        FokusGameState standard = position(start);
        fm.next(standard, move("5,3", "3,3"));
        assertBoard(standard, "3,3 GGRG", "0,2 R");

        FokusParameters params = new FokusParameters();
        params.setParameterValue("maxStackSize", 3);
        FokusGameState low = position(params, start);
        fm.next(low, move("5,3", "3,3"));
        assertBoard(low, "3,3 GRG", "0,2 R");
        assertOffBoard(low, new int[]{1, 0}, new int[]{1, 0}, NONE);
    }

    @Test
    public void illegalActionsAreRefused() {
        String[] stacks = {"3,3 RG", "5,5 GR"};
        // Red's stack
        assertRefused(move("5,5", "5,4"), stacks);
        // three pieces from a stack of two
        assertRefused(move("3,3", "6,3"), stacks);
        // two squares away, but round a corner
        assertRefused(move("3,3", "4,4"), stacks);
        // no reserve
        assertRefused(place("2,2"), stacks);
        // the corner is not part of the board
        assertRefused(move("1,1", "0,1"), "1,1 G", "5,5 R");
    }

    private void assertRefused(AbstractAction action, String... stacks) {
        FokusGameState state = position(stacks);
        // the opponent's reserve is no help
        state.reserves[1] = 1;
        RuntimeException e = assertThrows(action.toString(), RuntimeException.class, () -> action.execute(state));
        assertTrue(action + " threw " + e, e instanceof IllegalStateException || e instanceof IllegalArgumentException);
    }
}
