package games.scotlandyard;

import core.actions.AbstractAction;
import org.junit.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Random;

import static games.scotlandyard.ScotlandYardTestUtils.*;
import static games.scotlandyard.components.Ticket.*;
import static org.junit.Assert.*;

/**
 * The rule of ScotlandYardParameters.freeDetectiveOrder. Station 2 has only taxis, to 10 and 20, so two other detectives
 * can shut a detective in there. Mr X is out of the way at 198, next to 199.
 */
public class ScotlandYardFreeOrderTest {

    private static ScotlandYardGameState freeOrder(int nPlayers, int... detectives) {
        return position(ordinaryParams("freeDetectiveOrder", true), nPlayers, 198, detectives);
    }

    @Test
    public void playerMovesTheirDetectivesInAnyOrder() {
        // player 1 has detectives 0 to 2, and player 2 has 3 and 4; they have only taxi tickets
        ScotlandYardGameState state = freeOrder(3, 26, 53, 91, 138, 155);
        for (int d = 0; d < 5; d++)
            setDetectiveTickets(state, d, 5, 0, 0);
        play(state, mrX(199, TAXI));
        assertToAct(state, 1);
        assertActions(state, detectiveMoves(0, TAXI, 15, 27, 39), detectiveMoves(1, TAXI, 40, 54, 69),
                detectiveMoves(2, TAXI, 56, 72, 90, 105, 107));

        play(state, detective(2, 72, TAXI));
        assertToAct(state, 1);
        assertActions(state, detectiveMoves(0, TAXI, 15, 27, 39), detectiveMoves(1, TAXI, 40, 54, 69));
        play(state, detective(0, 15, TAXI));
        assertToAct(state, 1);
        assertActions(state, detectiveMoves(1, TAXI, 40, 54, 69));
        play(state, detective(1, 40, TAXI));

        assertToAct(state, 2);
        assertArrayEquals(new boolean[]{false, false, false, true, true}, state.toMove);
        assertActions(state, detectiveMoves(3, TAXI, 124, 150, 152), detectiveMoves(4, TAXI, 154, 156, 167, 168));
        play(state, detective(4, 154, TAXI));
        assertToAct(state, 2);
        assertEquals(0, state.getRoundCounter());
        assertActions(state, detectiveMoves(3, TAXI, 124, 150, 152));
        play(state, detective(3, 124, TAXI));
        assertNewRound(state);
    }

    private static void assertNewRound(ScotlandYardGameState state) {
        assertToAct(state, 0);
        assertEquals(1, state.getRoundCounter());
        for (int d = 0; d < state.getNDetectives(); d++)
            assertTrue("detective " + d, state.isToMove(d));
    }

    @Test
    public void detectiveLetOutByAnotherCanStillMove() {
        ScotlandYardGameState state = freeOrder(2, 2, 10, 20);
        play(state, mrX(199, TAXI));
        // detective 0 is shut in for now
        assertActions(state, detectiveMoves(1, TAXI, 11, 21, 34), detectiveMoves(2, TAXI, 9, 33));
        play(state, detective(1, 11, TAXI));
        assertActions(state, detectiveMoves(0, TAXI, 10), detectiveMoves(2, TAXI, 9, 33));
        play(state, detective(2, 9, TAXI));
        assertToAct(state, 1);
        assertActions(state, detectiveMoves(0, TAXI, 10, 20));
        play(state, detective(0, 20, TAXI));
        assertNewRound(state);
    }

    @Test
    public void detectiveShutInWhenTheOthersHaveMovedMissesTheRound() {
        // player 1 has detectives 0 and 1, and player 2 has detective 2
        ScotlandYardGameState state = freeOrder(3, 2, 11, 20);
        play(state, mrX(199, TAXI));
        assertActions(state, detectiveMoves(0, TAXI, 10), detectiveMoves(1, TAXI, 3, 10, 22));
        // this takes the only way out for detective 0
        play(state, detective(1, 10, TAXI));
        assertToAct(state, 2);
        assertArrayEquals(new boolean[]{false, false, true}, state.toMove);
        assertActions(state, detectiveMoves(2, TAXI, 9, 33));

        // detective 0 could now go to 20, but player 1 has had their turn
        play(state, detective(2, 9, TAXI));
        assertNewRound(state);
        assertEquals(2, state.getDetectiveStation(0));
        assertTickets(state.detectiveTickets[0], 10, 8, 4, 0);

        play(state, mrX(198, TAXI));
        assertToAct(state, 1);
        assertActions(state, detectiveMoves(0, TAXI, 20), detectiveMoves(1, TAXI, 11, 21, 34));
    }

    @Test
    public void playerWithNobodyWhoCanMoveIsPassedOver() {
        // player 1 has detectives 0 and 1; player 2 has 2, and player 3 has 3
        ScotlandYardGameState state = freeOrder(4, 11, 53, 2, 20);
        play(state, mrX(199, TAXI), detective(1, 40, TAXI), detective(0, 10, TAXI));
        assertDetectiveToAct(state, 3, 3);
        assertArrayEquals(new boolean[]{false, false, false, true}, state.toMove);
        // this lets detective 2 out, but too late for this round
        play(state, detective(3, 9, TAXI));
        assertNewRound(state);
        assertEquals(2, state.getDetectiveStation(2));
    }

    // with one detective each, players have no order to choose
    @Test(timeout = 20000)
    public void sixPlayersMoveAsInTheFixedOrder() {
        for (long seed = 1; seed <= 3; seed++) {
            Random rnd = new Random(seed);
            ScotlandYardGameState fixed = (ScotlandYardGameState) newGame(6, seed).getGameState();
            ScotlandYardGameState free = (ScotlandYardGameState)
                    newGame(6, seed, params("freeDetectiveOrder", true)).getGameState();
            assertArrayEquals(fixed.detectiveStations, free.detectiveStations);
            while (fixed.isNotTerminal()) {
                assertToAct(free, fixed.getCurrentPlayer());
                assertArrayEquals(fixed.toMove, free.toMove);
                List<AbstractAction> actions = actions(fixed);
                assertEquals(new HashSet<>(actions), new HashSet<>(actions(free)));
                AbstractAction action = actions.get(rnd.nextInt(actions.size()));
                play(fixed, action);
                play(free, action);
            }
            assertArrayEquals(fixed.getPlayerResults(), free.getPlayerResults());
        }
    }
}
