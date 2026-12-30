package games.scotlandyard;

import org.junit.Test;

import static games.scotlandyard.ScotlandYardTestUtils.*;
import static games.scotlandyard.components.Ticket.*;
import static org.junit.Assert.*;

/**
 * The order of turns in a round, and the detectives who cannot take theirs. Station 2 has only taxis, to 10 and 20, so two
 * other detectives can shut a detective in there. Mr X is out of the way at 198, next to 199.
 */
public class ScotlandYardTurnOrderTest {

    @Test
    public void mrXMovesFirstAndThenEachDetectiveInOrder() {
        // the player who has each of the five detectives, for 2 to 6 players
        int[][] owners = {{1, 1, 1, 1, 1}, {1, 1, 1, 2, 2}, {1, 1, 2, 2, 3}, {1, 1, 2, 3, 4}, {1, 2, 3, 4, 5}};
        int[] to = {15, 40, 72, 124, 154};
        for (int nPlayers = 2; nPlayers <= 6; nPlayers++) {
            ScotlandYardGameState state = position(nPlayers, 198, 26, 53, 91, 138, 155);
            assertToAct(state, 0);
            play(state, mrX(199, TAXI));
            for (int d = 0; d < 5; d++) {
                assertDetectiveToAct(state, owners[nPlayers - 2][d], d);
                for (int other = 0; other < 5; other++)
                    assertEquals("detective " + other, other >= d, state.isToMove(other));
                assertEquals(0, state.getRoundCounter());
                play(state, detective(d, to[d], TAXI));
            }
            assertArrayEquals(to, state.detectiveStations);
            assertNewRound(state, 1);
        }
    }

    private static void assertNewRound(ScotlandYardGameState state, int round) {
        assertToAct(state, 0);
        assertEquals(round, state.getRoundCounter());
        for (int d = 0; d < state.getNDetectives(); d++)
            assertTrue("detective " + d, state.isToMove(d));
    }

    @Test
    public void detectiveWithNoTicketsMissesTheirTurn() {
        // three players have a detective each: the first, the second and then the last has no tickets
        int[] to = {15, 40, 72};
        for (int stuck = 0; stuck < 3; stuck++) {
            ScotlandYardGameState state = position(4, 198, 26, 53, 91);
            setDetectiveTickets(state, stuck, 0, 0, 0);
            play(state, mrX(199, TAXI));
            for (int d = 0; d < 3; d++) {
                if (d == stuck) continue;
                assertDetectiveToAct(state, d + 1, d);
                assertEquals("missed", d < stuck, state.isToMove(stuck));
                play(state, detective(d, to[d], TAXI));
            }
            assertNewRound(state, 1);
        }
    }

    @Test
    public void detectiveWhoseTicketsAreOfNoUseHereMissesTheirTurn() {
        // detective 0 has bus and underground tickets, and is at 8, which has only taxis
        ScotlandYardGameState state = position(3, 198, 8, 53);
        setDetectiveTickets(state, 0, 0, 8, 4);
        play(state, mrX(199, TAXI));
        assertDetectiveToAct(state, 2, 1);
    }

    @Test
    public void detectiveShutInByOthersMissesOnlyThatTurn() {
        ScotlandYardGameState state = position(2, 198, 2, 10, 20);
        play(state, mrX(199, TAXI));
        assertArrayEquals(new boolean[]{false, true, true}, state.toMove);
        assertDetectiveToAct(state, 1, 1);
        // this lets detective 0 out, but too late for this round
        play(state, detective(1, 11, TAXI));
        assertDetectiveToAct(state, 1, 2);
        play(state, detective(2, 9, TAXI));
        assertNewRound(state, 1);
        assertEquals(2, state.getDetectiveStation(0));
        assertTickets(state.detectiveTickets[0], 10, 8, 4, 0);

        play(state, mrX(198, TAXI));
        assertActions(state, detectiveMoves(0, TAXI, 10, 20));
    }

    @Test
    public void detectiveLetOutByAnEarlierOneCanMove() {
        ScotlandYardGameState state = position(2, 198, 10, 2, 20);
        assertFalse(state.canMove(1));
        play(state, mrX(199, TAXI), detective(0, 11, TAXI));
        assertActions(state, detectiveMoves(1, TAXI, 10));
    }

    @Test
    public void detectiveShutInByAnEarlierOneMissesTheirTurn() {
        ScotlandYardGameState state = position(2, 198, 9, 2, 10);
        assertTrue(state.canMove(1));
        play(state, mrX(199, TAXI), detective(0, 20, TAXI));
        assertArrayEquals(new boolean[]{false, false, true}, state.toMove);
        // from 10, a taxi also goes to 2, where detective 1 is
        assertActions(state, detectiveMoves(2, TAXI, 11, 21, 34));
    }

    @Test
    public void detectiveCanMoveWithATicketToAStationWithoutAnotherDetective() {
        ScotlandYardGameState state = position(2, 198, 2, 10, 53);
        assertTrue(state.canMove(0));
        placePawns(state, 198, 2, 10, 20);
        assertFalse(state.canMove(0));
        // Mr X does not block a detective
        placePawns(state, 20, 2, 10, 53);
        assertTrue(state.canMove(0));
        setDetectiveTickets(state, 0, 0, 8, 4);
        assertFalse(state.canMove(0));
        // it is their own tickets that count
        assertTrue(state.canMove(1));
    }
}
