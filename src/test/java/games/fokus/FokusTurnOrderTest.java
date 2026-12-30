package games.fokus;

import core.actions.AbstractAction;
import games.fokus.actions.MoveStack;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static games.fokus.FokusTestUtils.*;
import static org.junit.Assert.*;

/**
 * The first round of a three-player game, players who cannot act, and the end of a round.
 */
public class FokusTurnOrderTest {

    private final FokusForwardModel fm = new FokusForwardModel();

    @Test
    public void threePlayersFirstPlaceTheirReservePieceOnAnEmptySquare() {
        FokusGameState state = (FokusGameState) newGame(3, 1).getGameState();
        // the edges of the board, 4 squares on each side, start empty
        List<AbstractAction> empty = new ArrayList<>();
        for (int i = 2; i <= 5; i++)
            for (String square : List.of(i + ",0", i + ",7", "0," + i, "7," + i))
                empty.add(place(square));

        for (String square : List.of("2,0", "7,5", "0,3")) {
            assertActions(state, empty);
            fm.next(state, place(square));
            empty.remove(place(square));
        }
        // the second round is normal play
        assertToAct(state, 0);
        assertEquals(1, state.getRoundCounter());
        List<AbstractAction> actions = fm.computeAvailableActions(state);
        assertTrue(actions.contains(move("2,0", "2,1")));
        assertTrue(actions.stream().allMatch(a -> a instanceof MoveStack));
    }

    @Test
    public void reservePieceMayGoOnAnyStackAfterTheFirstRound() {
        FokusGameState state = position(3, "3,3 G", "3,4 B", "6,3 R");
        state.reserves[0] = 1;
        assertActions(state, moves("3,3", "4,3", "2,3", "3,4", "3,2"), placementsEverywhere());
    }

    @Test
    public void playerWhoCannotActIsSkippedUntilAStackIsUncovered() {
        FokusGameState state = position(3, "3,3 G", "3,4 B", "6,3 BR");
        // covers the only blue stack
        fm.next(state, move("3,3", "3,4"));
        assertToAct(state, 2);
        // Red's top piece leaves a blue one behind
        fm.next(state, move("6,3", "6,4"));
        assertToAct(state, 0);
        fm.next(state, move("3,4", "5,4"));
        assertBoard(state, "5,4 BG", "6,3 B", "6,4 R");
        assertToAct(state, 1);
        assertActions(state, moves("6,3", "7,3", "5,3", "6,4", "6,2"));
    }

    @Test
    public void roundEndsWhenTheTurnPassesAPlayerZeroWhoCannotAct() {
        FokusGameState state = position(params("maxRounds", 2), 4, "3,3 G", "3,5 B", "6,3 Y", "6,6 R");
        fm.next(state, move("3,3", "3,4"));
        // covers the only green stack
        fm.next(state, move("3,5", "3,4"));
        fm.next(state, move("6,3", "6,2"));
        assertToAct(state, 3);
        assertEquals(0, state.getRoundCounter());
        fm.next(state, move("6,6", "6,5"));
        assertToAct(state, 1);
        assertEquals(1, state.getRoundCounter());
        // Blue's stack of two moves whole, so Green stays covered
        fm.next(state, move("3,4", "1,4"));
        fm.next(state, move("6,2", "6,3"));
        assertToAct(state, 3);
        assertEquals(1, state.getRoundCounter());
        fm.next(state, move("6,5", "6,6"));
        assertDrawn(state);
    }
}
