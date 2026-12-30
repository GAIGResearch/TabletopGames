package games.fokus;

import org.junit.Test;

import static games.fokus.FokusTestUtils.*;
import static org.junit.Assert.*;

/**
 * Winning by leaving the opponents unable to act, and the draw at the round limit.
 */
public class FokusGameEndTest {

    private final FokusForwardModel fm = new FokusForwardModel();

    @Test
    public void greenWinsByCoveringTheLastRedStack() {
        FokusGameState state = position("3,3 G", "3,4 R");
        fm.next(state, move("3,3", "3,4"));
        assertBoard(state, "3,4 RG");
        assertWon(state, 0);
    }

    @Test
    public void redWinsByCoveringTheLastGreenStack() {
        FokusGameState state = position("3,3 G", "3,5 R", "6,3 R");
        fm.next(state, move("3,3", "3,4"));
        assertTrue(state.isNotTerminal());
        fm.next(state, move("3,5", "3,4"));
        assertWon(state, 1);
    }

    @Test
    public void gameGoesOnIfTheMoveUncoversTheOpponent() {
        // Green covers one red stack, but the piece left behind is red
        FokusGameState state = position("3,3 RG", "3,4 R");
        fm.next(state, move("3,3", "3,4"));
        assertTrue(state.isNotTerminal());
        assertEquals(1, state.getCurrentPlayer());
        assertActions(state, moves("3,3", "4,3", "2,3", "3,4", "3,2"));
    }

    @Test
    public void playerWithOnlyAReserveMustPlaceIt() {
        FokusGameState state = position("3,3 G", "3,4 R");
        state.reserves[1] = 1;
        fm.next(state, move("3,3", "3,4"));
        assertTrue(state.isNotTerminal());
        assertEquals(1, state.getCurrentPlayer());
        assertActions(state, placementsEverywhere());
        // Red covers the last green stack in turn
        fm.next(state, place("3,4"));
        assertBoard(state, "3,4 RGR");
        assertWon(state, 1);
    }

    @Test
    public void everyoneDrawsWhenTheRoundsRunOut() {
        // Green is well ahead, which makes no difference
        FokusGameState state = position(params("maxRounds", 2), "3,3 G", "2,0 G", "3,0 G", "0,5 R");
        state.reserves[0] = 2;
        fm.next(state, move("3,3", "3,4"));
        fm.next(state, move("0,5", "0,4"));
        fm.next(state, move("3,4", "3,3"));
        assertTrue(state.isNotTerminal());
        fm.next(state, move("0,4", "0,5"));
        assertDrawn(state);
    }

    @Test
    public void winOnTheLastTurnIsNotADraw() {
        FokusGameState state = position(params("maxRounds", 1), "3,3 G", "3,5 R");
        fm.next(state, move("3,3", "3,4"));
        assertTrue(state.isNotTerminal());
        fm.next(state, move("3,5", "3,4"));
        assertWon(state, 1);
    }

    @Test
    public void threePlayersPlayOnUntilOnlyOneCanAct() {
        FokusGameState state = position(3, "3,3 G", "3,4 B", "3,7 R");
        // Blue has nothing left, but Red still has a stack
        fm.next(state, move("3,3", "3,4"));
        assertToAct(state, 2);
        fm.next(state, move("3,7", "3,6"));
        assertToAct(state, 0);
        fm.next(state, move("3,4", "3,6"));
        assertBoard(state, "3,6 RBG");
        assertWon(state, 0);
    }

    // Green covers the last blue stack, when Red has none either; Green and Yellow are left
    private FokusGameState greenAndYellowLeft(FokusParameters params) {
        FokusGameState state = position(params, 4, "3,3 G", "3,4 B", "5,4 RY");
        fm.next(state, move("3,3", "3,4"));
        assertBoard(state, "3,4 BG", "5,4 RY");
        return state;
    }

    @Test
    public void partnersWinTogetherWhenNeitherOpponentCanAct() {
        assertWon(greenAndYellowLeft(params()), 0, 2);
    }

    @Test
    public void withoutPartnersTheLastTwoOfFourPlayOn() {
        FokusGameState state = greenAndYellowLeft(params("partners", false));
        assertToAct(state, 2);
        fm.next(state, move("5,4", "3,4"));
        assertBoard(state, "3,4 BGRY");
        assertWon(state, 2);
    }

    @Test
    public void partnerWithNoStackWinsToo() {
        // Yellow never has a stack, and Blue has lost theirs by the time their partner wins
        FokusGameState state = position(4, "3,3 G", "3,4 B", "3,5 R");
        fm.next(state, move("3,3", "3,4"));
        assertToAct(state, 3);
        fm.next(state, move("3,5", "3,4"));
        assertBoard(state, "3,4 BGR");
        assertWon(state, 1, 3);
    }
}
