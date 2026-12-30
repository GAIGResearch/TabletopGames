package games.scotlandyard;

import games.scotlandyard.components.LogEntry;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static games.scotlandyard.ScotlandYardTestUtils.*;
import static games.scotlandyard.components.LogEntry.HIDDEN;
import static games.scotlandyard.components.Ticket.*;
import static org.junit.Assert.*;

/**
 * Mr X's double moves. He starts with two double move cards and no black tickets, unless a test says otherwise.
 */
public class ScotlandYardDoubleMoveTest {

    private static ScotlandYardGameState doublePosition(int nPlayers, int mrX, int... detectives) {
        return position(params("blackTickets", 0), nPlayers, mrX, detectives);
    }

    @Test
    public void doubleMoveIsOfferedBesideTheOrdinaryMoves() {
        assertActions(doublePosition(2, 74, 155, 198), List.of(DOUBLE_MOVE),
                mrXMoves(TAXI, 58, 73, 75, 92), mrXMoves(BUS, 58, 94), mrXMoves(UNDERGROUND, 46));
    }

    @Test
    public void playingTheCardLeavesMrXToMakeHisMoves() {
        ScotlandYardGameState state = doublePosition(2, 74, 155, 198);
        play(state, DOUBLE_MOVE);
        assertToAct(state, 0);
        assertEquals(1, state.getDoubleMoves());
        assertEquals(2, state.getDoubleMoveLegs());
        // he has not moved yet, and cannot play the other card during this double move
        assertEquals(74, state.getMrXStation());
        assertEquals(List.of(), state.getTravelLog());
        assertTickets(state.mrXTickets, 4, 3, 3, 0);
        assertActions(state, mrXMoves(TAXI, 58, 73, 75, 92), mrXMoves(BUS, 58, 94), mrXMoves(UNDERGROUND, 46));
    }

    @Test
    public void detectivesMoveAfterTheSecondMove() {
        ScotlandYardGameState state = doublePosition(3, 74, 45, 155);
        play(state, DOUBLE_MOVE, mrX(46, UNDERGROUND));
        assertToAct(state, 0);
        assertEquals(1, state.getDoubleMoveLegs());
        // the moves from 46, but not by taxi to 45, where detective 0 is
        assertActions(state, mrXMoves(TAXI, 33, 47, 61), mrXMoves(BUS, 1, 34, 58, 78),
                mrXMoves(UNDERGROUND, 1, 13, 74, 79));

        play(state, mrX(13, UNDERGROUND));
        assertDetectiveToAct(state, 1, 0);
        assertEquals(0, state.getDoubleMoveLegs());
        assertEquals(0, state.getRoundCounter());
        assertEquals(13, state.getMrXStation());
        // both moves are paid for and logged
        assertTickets(state.mrXTickets, 4, 3, 1, 0);
        assertEquals(List.of(new LogEntry(UNDERGROUND, HIDDEN), new LogEntry(UNDERGROUND, HIDDEN)),
                state.getTravelLog());

        play(state, detective(0, 32, TAXI));
        assertDetectiveToAct(state, 2, 1);
        play(state, detective(1, 154, TAXI));
        // a new round, in which he can play his other card
        assertToAct(state, 0);
        assertEquals(1, state.getRoundCounter());
        assertActions(state, List.of(DOUBLE_MOVE), mrXMoves(TAXI, 4, 14, 23, 24), mrXMoves(BUS, 14, 23, 52),
                mrXMoves(UNDERGROUND, 46, 67, 89));
    }

    @Test
    public void ordinaryMoveKeepsTheCards() {
        ScotlandYardGameState state = doublePosition(2, 74, 155, 26);
        play(state, mrX(46, UNDERGROUND));
        assertDetectiveToAct(state, 1, 0);
        assertEquals(2, state.getDoubleMoves());
    }

    @Test
    public void doubleMoveIsNotOfferedOnceTheCardsAreSpent() {
        ScotlandYardGameState state = position(params("blackTickets", 0, "doubleMoves", 1), 2, 74, 26);
        play(state, DOUBLE_MOVE, mrX(73, TAXI), mrX(74, TAXI), detective(0, 15, TAXI));
        assertToAct(state, 0);
        assertEquals(0, state.getDoubleMoves());
        // he is back at the station he left
        assertActions(state, mrXMoves(TAXI, 58, 73, 75, 92), mrXMoves(BUS, 58, 94), mrXMoves(UNDERGROUND, 46));
    }

    @Test
    public void eachMoveNeedsItsOwnTicket() {
        // he has one taxi ticket, and uses it for the first move; from 58, buses go to 1, 46, 74 and 77
        ScotlandYardGameState state = doublePosition(2, 74, 155, 198);
        setMrXTickets(state, 1, 1, 0);
        play(state, DOUBLE_MOVE, mrX(58, TAXI));
        assertActions(state, mrXMoves(BUS, 1, 46, 74, 77));

        // with a black ticket he can also take a taxi, to 44, 45, 57, 59, 74 or 75
        state = doublePosition(2, 74, 155, 198);
        setMrXTickets(state, 1, 1, 0, 1);
        play(state, DOUBLE_MOVE, mrX(58, TAXI));
        assertActions(state, mrXMoves(BUS, 1, 46, 74, 77), mrXMoves(BLACK, 1, 44, 45, 46, 57, 59, 74, 75, 77));
        play(state, mrX(45, BLACK));
        assertDetectiveToAct(state, 1, 0);
        assertTickets(state.mrXTickets, 0, 1, 0, 0);
    }

    @Test
    public void mrXSurfacesOnWhicheverMoveHasTheNumber() {
        // moves 3 and 4
        assertEntries(2, 46, HIDDEN);
        // moves 2 and 3
        assertEntries(1, HIDDEN, 13);
        // moves 4 and 5
        assertEntries(3, HIDDEN, HIDDEN);
    }

    // Mr X goes from 74 to 46 to 13 in a double move, having made this many moves before
    private static void assertEntries(int movesBefore, int firstStation, int secondStation) {
        ScotlandYardGameState state = doublePosition(2, 74, 155, 198);
        state.travelLog = hiddenLog(movesBefore);
        play(state, DOUBLE_MOVE, mrX(46, UNDERGROUND), mrX(13, UNDERGROUND));
        List<LogEntry> expected = hiddenLog(movesBefore);
        expected.add(new LogEntry(UNDERGROUND, firstStation));
        expected.add(new LogEntry(UNDERGROUND, secondStation));
        assertEquals("after " + movesBefore + " moves", expected, state.getTravelLog());
    }

    @Test
    public void doubleMoveEndsWhenThereIsNoSecondMove() {
        // his last ticket takes him to 8, which has only taxis
        ScotlandYardGameState state = lastTaxiTo8InADoubleMove(0);
        assertDetectiveToAct(state, 1, 0);
        assertEquals(0, state.getDoubleMoveLegs());
        assertEquals(1, state.getDoubleMoves());
        assertEquals(8, state.getMrXStation());
        assertEquals(List.of(new LogEntry(TAXI, HIDDEN)), state.getTravelLog());

        // detective 1 gives him a taxi ticket, so he can move in the next round, and may play his other card
        play(state, detective(0, 58, BUS), detective(1, 93, TAXI));
        assertToAct(state, 0);
        assertEquals(1, state.getRoundCounter());
        assertActions(state, List.of(DOUBLE_MOVE), mrXMoves(TAXI, 1, 18, 19));
    }

    @Test
    public void doubleMoveGoesOnWithABlackTicketForTheSecondMove() {
        // as above, but he has a black ticket for the second move; a taxi also goes to 1, where detective 0 is
        ScotlandYardGameState state = lastTaxiTo8InADoubleMove(1);
        assertToAct(state, 0);
        assertEquals(1, state.getDoubleMoveLegs());
        assertActions(state, mrXMoves(BLACK, 18, 19));
    }

    @Test
    public void doubleMoveCardDoesNotSaveMrXWhenHeCannotMove() {
        // as above without the black ticket, but the detectives give him only bus tickets
        ScotlandYardGameState state = lastTaxiTo8InADoubleMove(0);
        play(state, detective(0, 58, BUS), detective(1, 77, BUS));
        assertEquals(1, state.getDoubleMoves());
        assertDetectivesWon(state);
        assertFalse(state.isMrXCaught());
    }

    // Mr X plays a card at 19, and makes the first move to 8 with his only taxi ticket
    private static ScotlandYardGameState lastTaxiTo8InADoubleMove(int blackTickets) {
        ScotlandYardGameState state = doublePosition(3, 19, 1, 94);
        setMrXTickets(state, 1, 0, 0, blackTickets);
        play(state, DOUBLE_MOVE, mrX(8, TAXI));
        return state;
    }

    @Test
    public void twoDoubleMovesMake24MovesIn22Rounds() {
        // Mr X goes back and forth between 198 and 199, with double moves in the first and last rounds
        ScotlandYardGameState state = doublePosition(2, 198, 26);
        setDetectiveTickets(state, 0, 30, 0, 0);
        List<LogEntry> log = new ArrayList<>(hiddenLog(24));
        // his odd moves take him to 199, and the even ones back to 198
        log.set(2, new LogEntry(TAXI, 199));
        log.set(7, new LogEntry(TAXI, 198));
        log.set(12, new LogEntry(TAXI, 199));
        log.set(17, new LogEntry(TAXI, 198));
        log.set(23, new LogEntry(TAXI, 198));
        for (int round = 0; round < 22; round++) {
            assertToAct(state, 0);
            assertEquals(round, state.getRoundCounter());
            if (round == 0 || round == 21)
                play(state, DOUBLE_MOVE, mrX(state.mrXStation == 198 ? 199 : 198, TAXI));
            play(state, mrX(state.mrXStation == 198 ? 199 : 198, TAXI),
                    detective(0, round % 2 == 0 ? 15 : 26, TAXI));
        }
        assertMrXWon(state);
        assertEquals(log, state.getTravelLog());
        assertEquals(0, state.getDoubleMoves());
        // 4 taxi tickets and 22 from the detective, less 24 used
        assertTickets(state.mrXTickets, 2, 3, 3, 0);
    }

    @Test
    public void doubleMoveIsRefusedWithoutACardOrDuringAnother() {
        assertIllegal(position(params("doubleMoves", 0), 2, 74, 155, 198), DOUBLE_MOVE);

        // he has another card, but is in a double move, first with two moves still to make and then with one
        ScotlandYardGameState state = doublePosition(2, 74, 155, 198);
        play(state, DOUBLE_MOVE);
        assertIllegal(state, DOUBLE_MOVE);
        play(state, mrX(46, UNDERGROUND));
        assertIllegal(state, DOUBLE_MOVE);
    }
}
