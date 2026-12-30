package games.scotlandyard;

import games.scotlandyard.components.LogEntry;
import org.junit.Test;

import java.util.List;

import static games.scotlandyard.ScotlandYardTestUtils.*;
import static games.scotlandyard.components.LogEntry.HIDDEN;
import static games.scotlandyard.components.Ticket.*;
import static org.junit.Assert.*;

/**
 * The ways in which the game ends, and who wins.
 */
public class ScotlandYardGameEndTest {

    @Test
    public void detectivesAllWinAtOnceWhenOneOfThemCatchesMrX() {
        // detective 1 is player 2's; detective 2 has still to move
        ScotlandYardGameState state = position(4, 45, 26, 74, 155);
        play(state, mrX(46, TAXI), detective(0, 15, TAXI));
        assertToAct(state, 2);
        assertFalse(state.isMrXCaught());
        play(state, detective(1, 46, UNDERGROUND));
        assertTrue(state.isMrXCaught());
        assertDetectivesWon(state);
        assertTrue(state.isToMove(2));
        assertEquals(0, state.getRoundCounter());
    }

    @Test
    public void stationMrXHasLeftIsEmpty() {
        ScotlandYardGameState state = position(2, 74, 58, 155);
        play(state, mrX(46, UNDERGROUND), detective(0, 74, TAXI));
        assertFalse(state.isMrXCaught());
        assertDetectiveToAct(state, 1, 1);
    }

    @Test
    public void mrXIsCaughtByAnyDetectiveAtHisStation() {
        ScotlandYardGameState state = position(2, 46, 74, 58, 155);
        assertFalse(state.isMrXCaught());
        placePawns(state, 46, 46, 58, 155);
        assertTrue(state.isMrXCaught());
        placePawns(state, 46, 74, 58, 46);
        assertTrue(state.isMrXCaught());
    }

    @Test
    public void lastTicketInTheLastRoundCanCatchMrX() {
        // no detective can move after this, and the rounds are over, but he is caught first
        ScotlandYardGameState state = position(ordinaryParams("maxRounds", 1), 3, 45, 26, 74);
        setDetectiveTickets(state, 0, 1, 0, 0);
        setDetectiveTickets(state, 1, 0, 0, 1);
        play(state, mrX(46, TAXI), detective(0, 15, TAXI), detective(1, 46, UNDERGROUND));
        assertDetectivesWon(state);
    }

    @Test
    public void mrXWinsWhenNoDetectiveHasAUsefulTicket() {
        // detective 0 has only bus tickets left at 8, which has only taxis, and detective 1 has none at all
        ScotlandYardGameState state = position(3, 198, 19, 53);
        setDetectiveTickets(state, 0, 1, 3, 0);
        setDetectiveTickets(state, 1, 0, 0, 0);
        play(state, mrX(199, TAXI), detective(0, 8, TAXI));
        assertMrXWon(state);
        assertEquals(1, state.getRoundCounter());
    }

    @Test
    public void gameGoesOnWhileOneDetectiveCanMove() {
        // as above, but detective 0 has another taxi ticket
        ScotlandYardGameState state = position(3, 198, 19, 53);
        setDetectiveTickets(state, 0, 2, 3, 0);
        setDetectiveTickets(state, 1, 0, 0, 0);
        play(state, mrX(199, TAXI), detective(0, 8, TAXI));
        assertToAct(state, 0);
        assertEquals(1, state.getRoundCounter());
    }

    @Test
    public void mrXWinsWhenTheOnlyDetectiveWithTicketsIsShutIn() {
        // Detective 0 uses their last ticket to go to 10, and detective 1 is at 20 without tickets. Detective 2 has tickets,
        // but is at 2, which has only taxis to 10 and 20.
        ScotlandYardGameState state = position(2, 198, 11, 20, 2);
        setDetectiveTickets(state, 0, 1, 0, 0);
        setDetectiveTickets(state, 1, 0, 0, 0);
        play(state, mrX(199, TAXI), detective(0, 10, TAXI));
        assertMrXWon(state);
    }

    @Test
    public void mrXWinsAfter22Rounds() {
        // Mr X and a detective with enough tickets each go back and forth, and Mr X gets back each taxi ticket he uses
        ScotlandYardGameState state = position(2, 198, 26);
        setDetectiveTickets(state, 0, 30, 0, 0);
        List<LogEntry> log = hiddenLog(22);
        // the odd moves take him to 199, and the even ones back to 198
        log.set(2, new LogEntry(TAXI, 199));
        log.set(7, new LogEntry(TAXI, 198));
        log.set(12, new LogEntry(TAXI, 199));
        log.set(17, new LogEntry(TAXI, 198));
        for (int round = 0; round < 22; round++) {
            assertToAct(state, 0);
            assertEquals(round, state.getRoundCounter());
            play(state, mrX(round % 2 == 0 ? 199 : 198, TAXI), detective(0, round % 2 == 0 ? 15 : 26, TAXI));
        }
        assertMrXWon(state);
        assertEquals(log, state.getTravelLog());
        assertTickets(state.mrXTickets, 4, 3, 3, 0);
    }

    @Test
    public void parameterSetsTheNumberOfRounds() {
        ScotlandYardGameState state = position(ordinaryParams("maxRounds", 2), 2, 198, 26);
        play(state, mrX(199, TAXI), detective(0, 15, TAXI));
        assertToAct(state, 0);
        play(state, mrX(198, TAXI), detective(0, 26, TAXI));
        assertMrXWon(state);
    }

    @Test
    public void mrXLosesWithNoUsefulTicket() {
        // he uses his last taxi ticket to go to 8, which has only taxis, and the detectives give him two bus tickets
        ScotlandYardGameState state = position(3, 19, 1, 94);
        setMrXTickets(state, 1, 0, 0);
        play(state, mrX(8, TAXI), detective(0, 58, BUS), detective(1, 77, BUS));
        assertDetectivesWon(state);
        assertFalse(state.isMrXCaught());
        assertTickets(state.mrXTickets, 0, 2, 0, 0);
        assertEquals(List.of(new LogEntry(TAXI, HIDDEN)), state.getTravelLog());
    }

    @Test
    public void ticketFromADetectiveLetsMrXGoOn() {
        // as above, but detective 1 gives him a taxi ticket
        ScotlandYardGameState state = position(3, 19, 1, 94);
        setMrXTickets(state, 1, 0, 0);
        play(state, mrX(8, TAXI), detective(0, 58, BUS), detective(1, 93, TAXI));
        assertToAct(state, 0);
        assertActions(state, mrXMoves(TAXI, 1, 18, 19));
    }

    @Test
    public void mrXLosesWhenDetectivesShutHimIn() {
        // 2 has only taxis, to 10 and 20
        ScotlandYardGameState state = position(3, 10, 11, 9);
        play(state, mrX(2, TAXI), detective(0, 10, TAXI), detective(1, 20, TAXI));
        assertDetectivesWon(state);
        assertFalse(state.isMrXCaught());
    }

    @Test
    public void mrXGoesOnWithOneWayOut() {
        // as above, but detective 1 leaves 20 free
        ScotlandYardGameState state = position(3, 10, 11, 9);
        play(state, mrX(2, TAXI), detective(0, 10, TAXI), detective(1, 19, TAXI));
        assertToAct(state, 0);
        assertActions(state, mrXMoves(TAXI, 20));
    }

    @Test
    public void mrXCanMoveWithATicketToAStationWithoutADetective() {
        ScotlandYardGameState state = position(2, 2, 10, 9);
        assertTrue(state.canMrXMove());
        setMrXTickets(state, 0, 3, 3);
        assertFalse(state.canMrXMove());
        setMrXTickets(state, 1, 0, 0);
        assertTrue(state.canMrXMove());
        placePawns(state, 2, 10, 20);
        assertFalse(state.canMrXMove());
    }

    @Test
    public void endOfARoundComesBeforeMrXIsFoundToBeStuck() {
        // Mr X is stuck at 8 with one bus ticket, as in mrXLosesWithNoUsefulTicket, but the detectives are stuck too
        ScotlandYardGameState state = position(3, 19, 1, 94);
        setMrXTickets(state, 1, 0, 0);
        setDetectiveTickets(state, 0, 0, 1, 0);
        setDetectiveTickets(state, 1, 0, 0, 0);
        play(state, mrX(8, TAXI), detective(0, 58, BUS));
        assertFalse(state.canMrXMove());
        assertMrXWon(state);

        // or the detectives have tickets, but it was the last round
        state = position(ordinaryParams("maxRounds", 1), 3, 19, 1, 94);
        setMrXTickets(state, 1, 0, 0);
        play(state, mrX(8, TAXI), detective(0, 58, BUS), detective(1, 77, BUS));
        assertFalse(state.canMrXMove());
        assertMrXWon(state);
    }
}
