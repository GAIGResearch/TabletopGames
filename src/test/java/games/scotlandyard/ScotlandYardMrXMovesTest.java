package games.scotlandyard;

import games.scotlandyard.components.LogEntry;
import org.junit.Test;

import java.util.List;

import static games.scotlandyard.ScotlandYardTestUtils.*;
import static games.scotlandyard.components.LogEntry.HIDDEN;
import static games.scotlandyard.components.Ticket.*;
import static org.junit.Assert.*;

/**
 * Mr X's moves by taxi, bus and underground, his tickets, and his travel log. Most start from 74, the rulebook's example:
 * by taxi to 58, 73, 75 and 92, by bus to 58 and 94, and by underground to 46.
 */
public class ScotlandYardMrXMovesTest {

    @Test
    public void mrXMovesAlongOneConnectionOfAnyTransport() {
        ScotlandYardGameState state = position(2, 74, 155, 198);
        assertActions(state, mrXMoves(TAXI, 58, 73, 75, 92), mrXMoves(BUS, 58, 94), mrXMoves(UNDERGROUND, 46));
        // a station with taxis only
        assertActions(position(2, 8, 155, 198), mrXMoves(TAXI, 1, 18, 19));
    }

    @Test
    public void mrXNeedsATicketForTheTransport() {
        ScotlandYardGameState state = position(2, 74, 155, 198);
        setMrXTickets(state, 0, 1, 1);
        assertActions(state, mrXMoves(BUS, 58, 94), mrXMoves(UNDERGROUND, 46));
        setMrXTickets(state, 1, 0, 0);
        assertActions(state, mrXMoves(TAXI, 58, 73, 75, 92));
    }

    @Test
    public void mrXCannotMoveToADetective() {
        // the detectives hold 58, which has a taxi and a bus, and 46
        ScotlandYardGameState state = position(2, 74, 58, 46);
        assertActions(state, mrXMoves(TAXI, 73, 75, 92), mrXMoves(BUS, 94));
    }

    @Test
    public void mrXSpendsTheTicketAndNobodyGetsIt() {
        ScotlandYardGameState state = position(2, 74, 155, 198);
        play(state, mrX(46, UNDERGROUND));
        assertEquals(46, state.getMrXStation());
        // he started with 4 taxi, 3 bus and 3 underground
        assertTickets(state.mrXTickets, 4, 3, 2, 0);
        for (int d = 0; d < 2; d++)
            assertTickets(state.detectiveTickets[d], 10, 8, 4, 0);

        // 58 is reached by taxi or by bus, and the ticket chosen is the one spent
        state = position(2, 74, 155, 198);
        play(state, mrX(58, BUS));
        assertEquals(58, state.getMrXStation());
        assertTickets(state.mrXTickets, 4, 2, 3, 0);
        assertEquals(List.of(new LogEntry(BUS, HIDDEN)), state.getTravelLog());
    }

    @Test
    public void mrXSurfacesAfterMoves3And8And13And18And24() {
        List<Integer> surfacing = List.of(3, 8, 13, 18, 24);
        for (int move = 1; move <= 24; move++)
            assertEntry(position(2, 74, 155, 198), move, surfacing.contains(move));
    }

    @Test
    public void parameterSetsTheMovesOnWhichMrXSurfaces() {
        for (int move = 1; move <= 5; move++)
            assertEntry(position(ordinaryParams("surfacingMoves", "1,4"), 2, 74, 155, 198), move, move == 1 || move == 4);
    }

    private static void assertEntry(ScotlandYardGameState state, int move, boolean surfaces) {
        // moves are counted by the log and not by the round, as a round with a double move has two
        state.travelLog = hiddenLog(move - 1);
        play(state, mrX(94, BUS));
        List<LogEntry> expected = hiddenLog(move - 1);
        expected.add(new LogEntry(BUS, surfaces ? 94 : LogEntry.HIDDEN));
        assertEquals("move " + move, expected, state.getTravelLog());
    }

    @Test
    public void illegalMovesAreRefused() {
        ScotlandYardGameState state = position(2, 74, 58, 198);
        setMrXTickets(state, 1, 1, 0);
        // no underground ticket
        assertIllegal(state, mrX(46, UNDERGROUND));
        // only a bus goes to 94, and only a taxi to 73
        assertIllegal(state, mrX(94, TAXI));
        assertIllegal(state, mrX(73, BUS));
        // two stops away by taxi, and not moving at all
        assertIllegal(state, mrX(57, TAXI));
        assertIllegal(state, mrX(74, TAXI));
        // a detective is there
        assertIllegal(state, mrX(58, TAXI));
    }
}
