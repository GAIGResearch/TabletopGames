package games.scotlandyard;

import games.scotlandyard.components.LogEntry;
import games.scotlandyard.components.Ticket;
import org.junit.Test;

import java.util.List;

import static games.scotlandyard.ScotlandYardTestUtils.*;
import static games.scotlandyard.components.LogEntry.HIDDEN;
import static games.scotlandyard.components.Ticket.*;
import static org.junit.Assert.*;

/**
 * Mr X's black tickets. The ferry runs 194-157-115-108. There are no double moves here.
 */
public class ScotlandYardBlackTicketTest {

    private static ScotlandYardGameState blackPosition(int nPlayers, int mrX, int... detectives) {
        return position(params("doubleMoves", 0), nPlayers, mrX, detectives);
    }

    @Test
    public void blackTicketPaysForAnyTransport() {
        // 58 is reached by taxi and by bus, but a black ticket to it is offered once
        ScotlandYardGameState state = blackPosition(2, 74, 155, 198);
        assertActions(state, mrXMoves(TAXI, 58, 73, 75, 92), mrXMoves(BUS, 58, 94), mrXMoves(UNDERGROUND, 46),
                mrXMoves(BLACK, 46, 58, 73, 75, 92, 94));
        // the black ticket is enough without a ticket for the transport
        setMrXTickets(state, 0, 0, 0, 1);
        assertActions(state, mrXMoves(BLACK, 46, 58, 73, 75, 92, 94));
    }

    @Test
    public void onlyABlackTicketPaysForTheFerry() {
        ScotlandYardGameState state = blackPosition(2, 194, 26, 53);
        assertActions(state, mrXMoves(TAXI, 192, 193, 195), mrXMoves(BLACK, 157, 192, 193, 195));
        placePawns(state, 157, 26, 53);
        assertActions(state, mrXMoves(TAXI, 156, 158, 170), mrXMoves(BUS, 133, 142, 156, 185),
                mrXMoves(BLACK, 115, 133, 142, 156, 158, 170, 185, 194));
        placePawns(state, 115, 26, 53);
        assertActions(state, mrXMoves(TAXI, 102, 114, 126, 127), mrXMoves(BLACK, 102, 108, 114, 126, 127, 157));
        placePawns(state, 108, 26, 53);
        assertActions(state, mrXMoves(TAXI, 105, 117, 119), mrXMoves(BUS, 105, 116, 135),
                mrXMoves(BLACK, 105, 115, 116, 117, 119, 135));

        setMrXTickets(state, 4, 3, 3, 0);
        assertActions(state, mrXMoves(TAXI, 105, 117, 119), mrXMoves(BUS, 105, 116, 135));
    }

    @Test
    public void blackTicketCannotReachADetective() {
        // 194 is reached by ferry, and 156 by taxi and by bus
        ScotlandYardGameState state = blackPosition(2, 157, 194, 156);
        assertActions(state, mrXMoves(TAXI, 158, 170), mrXMoves(BUS, 133, 142, 185),
                mrXMoves(BLACK, 115, 133, 142, 158, 170, 185));
    }

    @Test
    public void blackTicketIsSpentAndNeverComesBack() {
        ScotlandYardGameState state = blackPosition(2, 74, 155, 26);
        play(state, mrX(46, BLACK));
        assertEquals(46, state.getMrXStation());
        // 46 is reached by underground, but he keeps his underground tickets
        assertTickets(state.mrXTickets, 4, 3, 3, 4);
        assertDetectiveToAct(state, 1, 0);
        play(state, detective(0, 154, TAXI), detective(1, 15, TAXI));
        assertTickets(state.mrXTickets, 6, 3, 3, 4);
        for (int d = 0; d < 2; d++)
            assertTickets(state.detectiveTickets[d], 9, 8, 4, 0);
    }

    @Test
    public void logShowsABlackTicketWhateverTheTransport() {
        // by taxi, bus, underground and ferry
        assertBlackEntry(74, 73, 2, false);
        assertBlackEntry(74, 94, 2, false);
        assertBlackEntry(74, 46, 2, false);
        assertBlackEntry(157, 194, 2, false);
        // he surfaces after his third move as usual, but not after his fourth
        assertBlackEntry(157, 194, 3, true);
        assertBlackEntry(157, 194, 4, false);
    }

    private static void assertBlackEntry(int from, int to, int move, boolean surfaces) {
        ScotlandYardGameState state = blackPosition(2, from, 26, 53);
        state.travelLog = hiddenLog(move - 1);
        play(state, mrX(to, BLACK));
        List<LogEntry> expected = hiddenLog(move - 1);
        expected.add(new LogEntry(BLACK, surfaces ? to : HIDDEN));
        assertEquals("move " + move + " to " + to, expected, state.getTravelLog());
    }

    @Test
    public void illegalBlackMovesAreRefused() {
        ScotlandYardGameState state = blackPosition(2, 157, 194, 26);
        // a detective is there
        assertIllegal(state, mrX(194, BLACK));
        // two stops along the ferry line, and not moving at all
        assertIllegal(state, mrX(108, BLACK));
        assertIllegal(state, mrX(157, BLACK));
        // the ferry takes no other ticket
        for (Ticket ticket : List.of(TAXI, BUS, UNDERGROUND))
            assertIllegal(state, mrX(115, ticket));
        setMrXTickets(state, 4, 3, 3, 0);
        assertIllegal(state, mrX(115, BLACK));
        assertIllegal(state, mrX(158, BLACK));
    }

    @Test
    public void mrXCanMoveWithOnlyABlackTicket() {
        // 2 has only taxis, to 10 and 20
        ScotlandYardGameState state = blackPosition(2, 2, 10, 9);
        setMrXTickets(state, 0, 0, 0, 1);
        assertTrue(state.canMrXMove());
        placePawns(state, 2, 10, 20);
        assertFalse(state.canMrXMove());
        // the detectives hold every station next to 194 except 157, which is over the ferry
        state = blackPosition(2, 194, 192, 193, 195);
        assertTrue(state.canMrXMove());
        setMrXTickets(state, 4, 3, 3, 0);
        assertFalse(state.canMrXMove());
    }

    @Test
    public void mrXShutInByDetectivesGoesOnByFerry() {
        ScotlandYardGameState state = shutInAt194(2);
        assertToAct(state, 0);
        assertActions(state, mrXMoves(BLACK, 157));
    }

    @Test
    public void mrXShutInWithoutABlackTicketLoses() {
        assertDetectivesWon(shutInAt194(1));
    }

    // Mr X uses a black ticket to reach 194, and the detectives then take 192, 193 and 195, the stations next to it
    private static ScotlandYardGameState shutInAt194(int blackTickets) {
        ScotlandYardGameState state = position(params("doubleMoves", 0, "blackTickets", blackTickets), 3,
                157, 190, 180, 182);
        play(state, mrX(194, BLACK), detective(0, 192, TAXI), detective(1, 193, TAXI), detective(2, 195, TAXI));
        assertFalse(state.isMrXCaught());
        return state;
    }
}
