package games.scotlandyard;

import core.Game;
import games.scotlandyard.components.LogEntry;
import org.junit.Test;

import java.util.Arrays;

import static games.scotlandyard.ScotlandYardTestUtils.*;
import static games.scotlandyard.components.Ticket.*;
import static org.junit.Assert.*;

public class ScotlandYardResetTest {

    private static final long SEED = 42;

    // a whole game is run here, which a broken end condition would never finish
    @Test(timeout = 20000)
    public void resetGameStartsAsAFreshOne() {
        Game reused = newGame(3, 1);
        reused.run();
        ScotlandYardGameState state = (ScotlandYardGameState) reused.getGameState();
        assertFalse(state.isNotTerminal());
        assertFalse(state.travelLog.isEmpty());
        // make every field different from its value at the start, whatever that game left behind
        placePawns(state, 1, 2, 3, 4, 5, 6);
        for (int d = 0; d < 5; d++)
            setDetectiveTickets(state, d, 1, 1, 1);
        setMrXTickets(state, 20, 20, 20);
        state.doubleMoves = 0;
        state.doubleMoveLegs = 1;
        Arrays.fill(state.toMove, false);
        state.travelLog.add(new LogEntry(TAXI, 1));

        reused.reset(randomPlayers(3, 1), SEED);
        ScotlandYardGameState expected = (ScotlandYardGameState) newGame(3, SEED).getGameState();
        assertEquals(expected, state);
        assertEquals(expected.hashCode(), state.hashCode());
        assertToAct(state, 0);
        assertEquals(2, state.getNTeams());
        // the forward model carries nothing over either
        assertEquals(reused.getForwardModel().computeAvailableActions(expected),
                reused.getForwardModel().computeAvailableActions(state));
    }
}
