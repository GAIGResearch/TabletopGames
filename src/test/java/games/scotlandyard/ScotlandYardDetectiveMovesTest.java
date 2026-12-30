package games.scotlandyard;

import games.scotlandyard.components.LogEntry;
import games.scotlandyard.components.Ticket;
import org.junit.Test;

import java.util.List;

import static games.scotlandyard.ScotlandYardTestUtils.*;
import static games.scotlandyard.components.Ticket.*;
import static org.junit.Assert.*;

/**
 * Where a detective may move, and the ticket they give to Mr X. Most tests start from 74: by taxi to 58, 73, 75 and 92, by
 * bus to 58 and 94, and by underground to 46.
 */
public class ScotlandYardDetectiveMovesTest {

    @Test
    public void detectiveMovesAlongOneConnectionOfAnyTransport() {
        ScotlandYardGameState state = position(2, 198, 74, 155);
        detectiveToAct(state, 0);
        assertActions(state, detectiveMoves(0, TAXI, 58, 73, 75, 92), detectiveMoves(0, BUS, 58, 94),
                detectiveMoves(0, UNDERGROUND, 46));
    }

    @Test
    public void detectiveNeedsTheirOwnTicketForTheTransport() {
        ScotlandYardGameState state = position(2, 198, 74, 13);
        setDetectiveTickets(state, 0, 0, 1, 0);
        setDetectiveTickets(state, 1, 0, 0, 1);
        detectiveToAct(state, 0);
        assertActions(state, detectiveMoves(0, BUS, 58, 94));
        detectiveToAct(state, 1);
        assertActions(state, detectiveMoves(1, UNDERGROUND, 46, 67, 89));
    }

    @Test
    public void detectiveCannotMoveToAnotherDetective() {
        // 58 is reached from 74 by taxi and by bus
        ScotlandYardGameState state = position(2, 198, 74, 58, 46);
        detectiveToAct(state, 0);
        assertActions(state, detectiveMoves(0, TAXI, 73, 75, 92), detectiveMoves(0, BUS, 94));
    }

    @Test
    public void detectiveCannotTakeTheFerry() {
        // 115 has only taxis, and the ferry to 108 and 157
        ScotlandYardGameState state = position(params(), 2, 198, 115, 155);
        detectiveToAct(state, 0);
        assertActions(state, detectiveMoves(0, TAXI, 102, 114, 126, 127));
        for (Ticket ticket : Ticket.values())
            assertIllegal(state, detective(0, 108, ticket));
    }

    @Test
    public void stationsHeldAreThoseAfterTheEarlierDetectivesHaveMoved() {
        ScotlandYardGameState state = position(2, 198, 74, 58);
        detectiveToAct(state, 0);
        play(state, detective(0, 75, TAXI));
        // From 58, taxis go to 44, 45, 57, 59, 74 and 75, and buses to 1, 46, 74 and 77. Detective 0 has left 74
        // and is at 75.
        assertActions(state, detectiveMoves(1, TAXI, 44, 45, 57, 59, 74), detectiveMoves(1, BUS, 1, 46, 74, 77));
    }

    @Test
    public void actionsDoNotShowWhereMrXIs() {
        // Mr X is at 46, which detective 0 can reach by underground, and has surfaced there only in the second state. In the
        // third he is out of reach.
        ScotlandYardGameState unseen = position(2, 46, 74, 155);
        ScotlandYardGameState seen = position(2, 46, 74, 155);
        seen.travelLog.add(new LogEntry(TAXI, 46));
        ScotlandYardGameState far = position(2, 198, 74, 155);
        for (ScotlandYardGameState state : List.of(unseen, seen, far))
            detectiveToAct(state, 0);
        for (ScotlandYardGameState state : List.of(unseen, seen, far)) {
            assertActions(state, detectiveMoves(0, TAXI, 58, 73, 75, 92), detectiveMoves(0, BUS, 58, 94),
                    detectiveMoves(0, UNDERGROUND, 46));
            assertEquals(actions(far).stream().map(a -> a.getString(far)).toList(),
                    actions(state).stream().map(a -> a.getString(state)).toList());
        }
    }

    @Test
    public void detectiveGivesTheTicketToMrX() {
        ScotlandYardGameState state = position(2, 198, 74, 155, 26);
        detectiveToAct(state, 0);
        play(state, detective(0, 46, UNDERGROUND));
        assertArrayEquals(new int[]{46, 155, 26}, state.detectiveStations);
        assertEquals(198, state.getMrXStation());
        // the detectives started with 10 taxi, 8 bus and 4 underground tickets, and Mr X with 4, 3 and 3
        assertTickets(state.detectiveTickets[0], 10, 8, 3, 0);
        assertTickets(state.mrXTickets, 4, 3, 4, 0);

        play(state, detective(1, 154, TAXI));
        assertTickets(state.detectiveTickets[1], 9, 8, 4, 0);
        assertTickets(state.mrXTickets, 5, 3, 4, 0);
        assertTickets(state.detectiveTickets[0], 10, 8, 3, 0);
        assertTickets(state.detectiveTickets[2], 10, 8, 4, 0);
        // the log is of Mr X's moves only
        assertEquals(List.of(), state.getTravelLog());
    }

    @Test
    public void illegalMovesAreRefused() {
        ScotlandYardGameState state = position(2, 198, 74, 58);
        setDetectiveTickets(state, 0, 1, 1, 0);
        detectiveToAct(state, 0);
        // no underground ticket, though the other detective has some
        assertIllegal(state, detective(0, 46, UNDERGROUND));
        // detectives never have black tickets
        assertIllegal(state, detective(0, 73, BLACK));
        // only a bus goes to 94, and only a taxi to 73
        assertIllegal(state, detective(0, 94, TAXI));
        assertIllegal(state, detective(0, 73, BUS));
        // two stops away by taxi, and not moving at all
        assertIllegal(state, detective(0, 57, TAXI));
        assertIllegal(state, detective(0, 74, TAXI));
        // another detective is there
        assertIllegal(state, detective(0, 58, BUS));
    }
}
