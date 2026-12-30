package games.scotlandyard;

import games.scotlandyard.components.LogEntry;
import org.junit.Test;

import java.util.List;

import static games.scotlandyard.ScotlandYardTestUtils.*;
import static games.scotlandyard.components.LogEntry.HIDDEN;
import static games.scotlandyard.components.Ticket.*;
import static org.junit.Assert.*;

/**
 * The rule of ScotlandYardParameters.voluntarySurfacing. Mr X has no black tickets here, and has double moves only in the
 * tests that use doublePosition.
 */
public class ScotlandYardVoluntarySurfacingTest {

    private static ScotlandYardGameState surfacingPosition(int nPlayers, int mrX, int... detectives) {
        return position(ordinaryParams("voluntarySurfacing", true), nPlayers, mrX, detectives);
    }

    private static ScotlandYardGameState doublePosition(int nPlayers, int mrX, int... detectives) {
        return position(params("voluntarySurfacing", true, "blackTickets", 0), nPlayers, mrX, detectives);
    }

    @Test
    public void mrXMayStayHiddenAfterAHiddenMove() {
        ScotlandYardGameState state = surfacingPosition(3, 74, 155, 198);
        play(state, mrX(58, TAXI));
        assertToAct(state, 0);
        assertActions(state, List.of(SURFACE, STAY_HIDDEN));
        assertPossible(state, 58, 73, 75, 92);

        play(state, STAY_HIDDEN);
        assertDetectiveToAct(state, 1, 0);
        assertPossible(state, 58, 73, 75, 92);
        assertEquals(List.of(new LogEntry(TAXI, HIDDEN)), state.getTravelLog());
        assertTickets(state.mrXTickets, 3, 3, 3, 0);
        for (int d = 0; d < 2; d++)
            assertTickets(state.detectiveTickets[d], 10, 8, 4, 0);
    }

    @Test
    public void mrXSurfacesAndTakesATicketFromEachDetectiveInTurn() {
        ScotlandYardGameState state = surfacingPosition(3, 74, 155, 198, 26);
        setDetectiveTickets(state, 1, 2, 0, 1);
        setDetectiveTickets(state, 2, 0, 3, 0);
        play(state, mrX(58, BUS));
        assertPossible(state, 58, 94);
        int held = ticketsHeld(state);

        play(state, SURFACE);
        assertPossible(state, 58);
        assertEquals(List.of(new LogEntry(BUS, 58)), state.getTravelLog());
        // he chooses among the types that each detective has, and cannot decline
        assertToAct(state, 0);
        assertActions(state, List.of(take(0, TAXI), take(0, BUS), take(0, UNDERGROUND)));
        play(state, take(0, UNDERGROUND));
        assertToAct(state, 0);
        assertActions(state, List.of(take(1, TAXI), take(1, UNDERGROUND)));
        play(state, take(1, TAXI));
        assertToAct(state, 0);
        assertActions(state, List.of(take(2, BUS)));
        play(state, take(2, BUS));

        assertTickets(state.detectiveTickets[0], 10, 8, 3, 0);
        assertTickets(state.detectiveTickets[1], 1, 0, 1, 0);
        assertTickets(state.detectiveTickets[2], 0, 2, 0, 0);
        // he had 4, 3 and 3, and used one for the bus
        assertTickets(state.mrXTickets, 5, 3, 4, 0);
        assertEquals(held, ticketsHeld(state));
        assertPossible(state, 58);
        assertDetectiveToAct(state, 1, 0);
        assertEquals(0, state.getRoundCounter());
    }

    @Test
    public void detectivesWithoutTicketsArePassedOver() {
        ScotlandYardGameState state = surfacingPosition(4, 74, 155, 198, 26);
        setDetectiveTickets(state, 0, 0, 0, 0);
        setDetectiveTickets(state, 2, 0, 0, 0);
        play(state, mrX(58, TAXI), SURFACE);
        assertActions(state, List.of(take(1, TAXI), take(1, BUS), take(1, UNDERGROUND)));
        play(state, take(1, BUS));
        assertDetectiveToAct(state, 2, 1);
    }

    @Test
    public void surfacingByChoiceLeavesTheOtherSurfacingMovesAsTheyWere() {
        // these are his moves 2, 3 and 4, and he has to surface on the third
        ScotlandYardGameState state = surfacingPosition(3, 74, 155, 198);
        state.travelLog = hiddenLog(1);
        play(state, mrX(58, TAXI), SURFACE, take(0, BUS), take(1, BUS));
        play(state, detective(0, 154, TAXI), detective(1, 199, TAXI));

        // on the third there is nothing to decide, and no ticket to take
        play(state, mrX(45, TAXI));
        assertDetectiveToAct(state, 1, 0);
        assertPossible(state, 45);
        for (int d = 0; d < 2; d++)
            assertTickets(state.detectiveTickets[d], 9, 7, 4, 0);
        play(state, detective(0, 155, TAXI), detective(1, 198, TAXI));

        play(state, mrX(46, TAXI));
        assertToAct(state, 0);
        assertActions(state, List.of(SURFACE, STAY_HIDDEN));
        play(state, STAY_HIDDEN);
        assertEquals(List.of(new LogEntry(TAXI, HIDDEN), new LogEntry(TAXI, 58), new LogEntry(TAXI, 45),
                new LogEntry(TAXI, HIDDEN)), state.getTravelLog());
    }

    @Test
    public void detectiveWhoLosesTheirLastTicketMissesTheirTurn() {
        ScotlandYardGameState state = surfacingPosition(3, 74, 155, 198);
        setDetectiveTickets(state, 0, 1, 0, 0);
        play(state, mrX(58, TAXI), SURFACE, take(0, TAXI), take(1, BUS));
        assertDetectiveToAct(state, 2, 1);
        play(state, detective(1, 199, TAXI));
        assertToAct(state, 0);
        assertEquals(1, state.getRoundCounter());
        assertEquals(155, state.getDetectiveStation(0));
    }

    @Test
    public void mrXWinsByTakingTheLastTickets() {
        ScotlandYardGameState state = surfacingPosition(3, 74, 155, 198);
        setDetectiveTickets(state, 0, 1, 0, 0);
        setDetectiveTickets(state, 1, 1, 0, 0);
        play(state, mrX(58, TAXI), SURFACE, take(0, TAXI));
        assertToAct(state, 0);
        play(state, take(1, TAXI));
        assertMrXWon(state);
        assertEquals(1, state.getRoundCounter());
    }

    @Test
    public void mrXDecidesAfterEachMoveOfADoubleMove() {
        ScotlandYardGameState state = doublePosition(3, 74, 155, 198);
        play(state, DOUBLE_MOVE, mrX(58, TAXI));
        assertToAct(state, 0);
        assertActions(state, List.of(SURFACE, STAY_HIDDEN));
        play(state, STAY_HIDDEN);
        assertToAct(state, 0);
        assertEquals(1, state.getDoubleMoveLegs());
        assertActions(state, mrXMoves(TAXI, 44, 45, 57, 59, 74, 75), mrXMoves(BUS, 1, 46, 74, 77));

        play(state, mrX(45, TAXI));
        assertToAct(state, 0);
        assertActions(state, List.of(SURFACE, STAY_HIDDEN));
        play(state, SURFACE, take(0, TAXI), take(1, TAXI));
        assertDetectiveToAct(state, 1, 0);
        assertEquals(0, state.getDoubleMoveLegs());
        assertPossible(state, 45);
        assertEquals(List.of(new LogEntry(TAXI, HIDDEN), new LogEntry(TAXI, 45)), state.getTravelLog());
    }

    @Test
    public void ticketTakenInADoubleMoveCanPayForTheSecondMove() {
        ScotlandYardGameState state = lastTaxiTo8InADoubleMove();
        play(state, SURFACE, take(0, TAXI), take(1, BUS));
        assertToAct(state, 0);
        assertEquals(1, state.getDoubleMoveLegs());
        assertPossible(state, 8);
        // the taxi to 1 is no use, as detective 0 is there
        assertActions(state, mrXMoves(TAXI, 18, 19));
        play(state, mrX(18, TAXI), STAY_HIDDEN);
        assertDetectiveToAct(state, 1, 0);
        assertPossible(state, 18, 19);
        assertTickets(state.mrXTickets, 0, 1, 0, 0);
        assertEquals(List.of(new LogEntry(TAXI, 8), new LogEntry(TAXI, HIDDEN)), state.getTravelLog());
    }

    @Test
    public void doubleMoveEndsIfMrXHasNoSecondMoveOnceHeHasDecided() {
        // only taxis go from 8, and he takes two bus tickets
        ScotlandYardGameState state = lastTaxiTo8InADoubleMove();
        play(state, SURFACE, take(0, BUS), take(1, BUS));
        assertDetectiveToAct(state, 1, 0);
        assertEquals(0, state.getDoubleMoveLegs());
        assertPossible(state, 8);

        // if he stays hidden, he has no tickets at all; from 19 a taxi goes to 8, 9 or 32
        state = lastTaxiTo8InADoubleMove();
        play(state, STAY_HIDDEN);
        assertDetectiveToAct(state, 1, 0);
        assertEquals(0, state.getDoubleMoveLegs());
        assertPossible(state, 8, 9, 32);
    }

    // Mr X plays a card at 19, makes the first move to 8 with his only ticket, and is to decide whether to surface
    private static ScotlandYardGameState lastTaxiTo8InADoubleMove() {
        ScotlandYardGameState state = doublePosition(3, 19, 1, 94);
        setMrXTickets(state, 1, 0, 0);
        play(state, DOUBLE_MOVE, mrX(8, TAXI));
        return state;
    }

    @Test
    public void ticketTheDetectiveDoesNotHaveCannotBeTaken() {
        ScotlandYardGameState state = surfacingPosition(3, 74, 155, 198);
        setDetectiveTickets(state, 0, 3, 0, 1);
        play(state, mrX(58, TAXI), SURFACE);
        assertIllegal(state, take(0, BUS));
        assertIllegal(state, take(0, BLACK));
        // and he can still take one that they have
        play(state, take(0, TAXI));
        assertTickets(state.detectiveTickets[0], 2, 0, 1, 0);
    }
}
