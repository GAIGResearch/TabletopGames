package games.sagaland;

import games.sagaland.actions.StayAtKey;
import org.junit.Test;

import static core.CoreConstants.GameResult.*;
import static games.sagaland.SagalandTestUtils.*;
import static games.sagaland.components.Treasure.*;
import static org.junit.Assert.*;

/**
 * Winning with enough cards, and the round limit.
 */
public class SagalandGameEndTest {

    // a one-step move that ends the turn of the player, whose piece is on Road 2
    private static void endTurn(SagalandGameState state) {
        roll(state, 1);
        FM.next(state, move(1, "Road 3"));
    }

    @Test
    public void thirdCardWinsAtOnce() {
        SagalandGameState state = position(3, "Key");
        giveCards(state, 0, LAMP, GOOSE);
        giveCards(state, 1, TABLE, BELT);
        FM.next(state, name(SPINDLE, "Tree A"));
        assertWon(state, 0);
        assertCards(state, 0, LAMP, GOOSE, SPINDLE);
        // two cards for player 1 and none for player 2
        assertEquals(2, state.getOrdinalPosition(1));
        assertEquals(3, state.getOrdinalPosition(2));
    }

    @Test
    public void wrongTreeWithTwoCardsDoesNotWin() {
        SagalandGameState state = position(3, "Key");
        giveCards(state, 0, LAMP, GOOSE);
        FM.next(state, name(SPINDLE, "Tree B"));
        assertStartOfTurn(state, 1);
    }

    @Test
    public void numberOfCardsToWinIsAParameter() {
        SagalandGameState state = position(params("cardsToWin", 1), 2, "Key");
        FM.next(state, name(SPINDLE, "Tree A"));
        assertWon(state, 0);

        state = position(params("cardsToWin", 4), 2, "Key");
        giveCards(state, 0, LAMP, GOOSE);
        FM.next(state, name(SPINDLE, "Tree A"));
        assertStartOfTurn(state, 1);
        assertCards(state, 0, LAMP, GOOSE, SPINDLE);
    }

    @Test
    public void mostCardsWinsAtTheRoundLimit() {
        SagalandGameState state = position(params("maxRounds", 2), 3, "Road 2", "Road 2", "Road 2");
        giveCards(state, 1, LAMP);
        // 2 rounds of 3 turns: the game goes on after the first 5
        for (int turn = 0; turn < 5; turn++) {
            assertEquals(turn / 3, state.getRoundCounter());
            endTurn(state);
            assertStartOfTurn(state, (turn + 1) % 3);
            // back for the next round
            state.positions[turn % 3] = space("Road 2");
        }
        endTurn(state);
        assertWon(state, 1);
        assertEquals(2, state.getOrdinalPosition(0));
        assertEquals(2, state.getOrdinalPosition(2));
    }

    @Test
    public void equalMostCardsAtTheRoundLimitIsADraw() {
        SagalandGameState state = position(params("maxRounds", 1), 3, "Key", "Road 2", "Road 2");
        giveCards(state, 1, LAMP);
        giveCards(state, 2, GOOSE);
        roll(state);
        FM.next(state, new StayAtKey());
        endTurn(state);
        endTurn(state);
        assertFalse(state.isNotTerminal());
        assertArrayEquals(new Object[]{LOSE_GAME, DRAW_GAME, DRAW_GAME}, state.getPlayerResults());
        assertEquals(3, state.getOrdinalPosition(0));
        assertEquals(1, state.getOrdinalPosition(1));
        assertEquals(1, state.getOrdinalPosition(2));
    }

    @Test
    public void mostCardsWinsIfTheCardsRunOut() {
        SagalandGameState state = position(params("cardsToWin", 5), 4, "Key");
        giveCards(state, 0, LAMP, GOLDEN_KEY);
        giveCards(state, 1, TABLE, GOOSE, BELT, BOOTS);
        giveCards(state, 2, FEATHER_BED, GOLDEN_BALL, CROWN);
        giveCards(state, 3, DOVES, SLIPPERS, MIRROR);
        // 2 + 1, 4, 3 and 3: nobody has five
        FM.next(state, name(SPINDLE, "Tree A"));
        assertWon(state, 1);
        assertNull(state.getWantedTreasure());
    }

    @Test
    public void heuristicIsTheShareOfTheCardsNeeded() {
        SagalandGameState state = position(3);
        giveCards(state, 1, LAMP, GOOSE);
        giveCards(state, 2, BELT);
        double[] expected = {0, 2 / 3.0, 1 / 3.0};
        for (int p = 0; p < 3; p++) {
            assertEquals(expected[p], state.getHeuristicScore(p), 1e-9);
            assertEquals(new int[]{0, 2, 1}[p], state.getGameScore(p), 0);
        }
    }
}
