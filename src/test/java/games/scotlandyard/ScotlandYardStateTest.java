package games.scotlandyard;

import games.scotlandyard.components.LogEntry;
import org.junit.Test;

import java.util.List;
import java.util.function.Consumer;

import static games.scotlandyard.ScotlandYardTestUtils.*;
import static games.scotlandyard.components.Ticket.*;
import static org.junit.Assert.*;

/**
 * Copies and equality.
 */
public class ScotlandYardStateTest {

    @Test
    public void playingOnACopyLeavesTheOriginalAlone() {
        ScotlandYardGameState state = position(3, 74, 26, 155);
        ScotlandYardGameState copy = (ScotlandYardGameState) state.copy();
        assertEquals(state, copy);
        assertEquals(state.hashCode(), copy.hashCode());

        play(copy, mrX(46, UNDERGROUND), detective(0, 15, TAXI));
        assertNotEquals(state, copy);
        assertEquals(74, state.getMrXStation());
        assertArrayEquals(new int[]{26, 155}, state.detectiveStations);
        assertTickets(state.detectiveTickets[0], 10, 8, 4, 0);
        assertTickets(state.mrXTickets, 4, 3, 3, 0);
        assertArrayEquals(new boolean[]{true, true}, state.toMove);
        assertEquals(List.of(), state.getTravelLog());
        assertToAct(state, 0);
    }

    @Test
    public void doubleMoveGoesOnInACopy() {
        ScotlandYardGameState state = position(params(), 3, 74, 26, 155);
        play(state, DOUBLE_MOVE, mrX(46, UNDERGROUND));
        assertEquals(1, state.getDoubleMoveLegs());
        assertEquals(1, state.getDoubleMoves());
        ScotlandYardGameState copy = (ScotlandYardGameState) state.copy();
        assertEquals(state, copy);
        assertEquals(state.hashCode(), copy.hashCode());

        play(copy, mrX(74, BLACK));
        assertEquals(0, copy.getDoubleMoveLegs());
        assertDetectiveToAct(copy, 1, 0);
        assertNotEquals(state, copy);
        // the original still waits for the second move
        assertToAct(state, 0);
        assertEquals(1, state.getDoubleMoveLegs());
        assertEquals(46, state.getMrXStation());
        assertTickets(state.mrXTickets, 4, 3, 2, 5);
        assertEquals(List.of(new LogEntry(UNDERGROUND, LogEntry.HIDDEN)), state.getTravelLog());
    }

    @Test
    public void surfacingGoesOnInACopy() {
        ScotlandYardGameState state = position(ordinaryParams("voluntarySurfacing", true), 3, 74, 26, 155, 198);
        play(state, mrX(58, TAXI));
        ScotlandYardGameState undecided = (ScotlandYardGameState) state.copy();
        assertEquals(state, undecided);
        assertEquals(state.hashCode(), undecided.hashCode());

        play(state, SURFACE, take(0, BUS));
        assertActions(undecided, List.of(SURFACE, STAY_HIDDEN));
        ScotlandYardGameState copy = (ScotlandYardGameState) state.copy();
        // the detectives know where he is now, so a copy for one of them is the same
        ScotlandYardGameState forDetective = (ScotlandYardGameState) state.copy(1);
        for (ScotlandYardGameState same : List.of(copy, forDetective)) {
            assertEquals(state, same);
            assertEquals(state.hashCode(), same.hashCode());
        }

        // each state goes on from detective 1, and does not affect the others
        play(copy, take(1, TAXI), take(2, UNDERGROUND));
        assertDetectiveToAct(copy, 1, 0);
        assertNotEquals(state, copy);
        assertActions(state, List.of(take(1, TAXI), take(1, BUS), take(1, UNDERGROUND)));
        assertTickets(state.mrXTickets, 3, 4, 3, 0);
        play(forDetective, take(1, BUS));
        assertActions(forDetective, List.of(take(2, TAXI), take(2, BUS), take(2, UNDERGROUND)));
        play(state, take(1, TAXI), take(2, UNDERGROUND));
        assertEquals(copy, state);
    }

    @Test
    public void statesThatDifferInAnyFieldAreNotEqual() {
        assertDifferent(s -> s.mrXStation = 73);
        assertDifferent(s -> s.detectiveStations[1] = 154);
        assertDifferent(s -> s.detectiveTickets[1][BUS.ordinal()]--);
        assertDifferent(s -> s.mrXTickets[BLACK.ordinal()]++);
        assertDifferent(s -> s.doubleMoves++);
        assertDifferent(s -> s.doubleMoveLegs++);
        assertDifferent(s -> s.toMove[1] = false);
        assertDifferent(s -> s.travelLog.add(new LogEntry(TAXI, 74)));
        assertDifferent(s -> s.possibleStations.set(73));
        // the same moves, but with a different ticket, or having surfaced or not
        assertDifferent(s -> s.travelLog.set(0, new LogEntry(BUS, LogEntry.HIDDEN)));
        assertDifferent(s -> s.travelLog.set(0, new LogEntry(TAXI, 74)));
    }

    // the change is made to a copy, so this also checks that the copy shares nothing that changes
    private static void assertDifferent(Consumer<ScotlandYardGameState> change) {
        ScotlandYardGameState state = position(3, 74, 26, 155);
        state.travelLog = hiddenLog(1);
        ScotlandYardGameState changed = (ScotlandYardGameState) state.copy();
        assertEquals(state, changed);
        assertEquals(state.hashCode(), changed.hashCode());
        change.accept(changed);
        assertNotEquals(state, changed);
        assertNotEquals(state.hashCode(), changed.hashCode());
    }
}
