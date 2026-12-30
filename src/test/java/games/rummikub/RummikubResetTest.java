package games.rummikub;

import core.AbstractPlayer;
import core.Game;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static games.rummikub.RummikubTestUtils.*;
import static org.junit.Assert.*;

public class RummikubResetTest {

    private static final long SEED = 42;

    // whole games are run here, which a broken end condition would never finish
    @Test(timeout = 20000)
    public void resetGameStartsAsAFreshOne() {
        List<AbstractPlayer> players = randomPlayers(3, 1);
        Game reused = newGame(roundParams(), 3, 1);
        for (long seed = 1; seed <= 2; seed++) {
            reused.reset(players, seed);
            reused.run();
        }
        RummikubGameState state = (RummikubGameState) reused.getGameState();
        // the match has a game for each of the 3 players, so 2 framework rounds are over
        assertEquals(2, state.getRoundCounter());
        assertTrue(Arrays.stream(state.gamesWon).sum() >= 3);
        // make every field different from its value at the start, whatever those games left behind
        state.table.add(set("K1 K2 K3"));
        state.playedTiles.add(tile("O9"));
        Arrays.fill(state.initialMeldMade, true);
        state.consecutivePasses = 2;
        Arrays.fill(state.playerScores, 7);
        Arrays.fill(state.gamesWon, 1);

        reused.reset(players, SEED);
        RummikubGameState expected = (RummikubGameState) newGame(roundParams(), 3, SEED).getGameState();

        for (int p = 0; p < 3; p++)
            assertEquals(expected.racks.get(p).getComponents(), state.racks.get(p).getComponents());
        assertEquals(expected.pool.getComponents(), state.pool.getComponents());
        assertEquals(0, state.playedTiles.getSize());
        assertTrue(state.table.isEmpty());
        assertArrayEquals(new boolean[3], state.initialMeldMade);
        assertEquals(0, state.consecutivePasses);
        assertArrayEquals(new int[3], state.playerScores);
        assertArrayEquals(new int[3], state.gamesWon);
        assertEquals(0, state.getRoundCounter());
        assertEquals(0, state.getTurnCounter());
        assertEquals(expected.getFirstPlayer(), state.getFirstPlayer());
        assertEquals(expected.getFirstPlayer(), state.getCurrentPlayer());
        assertTrue(state.isNotTerminal());
        assertAllTilesPresent(state);
        assertEquals(reused.getForwardModel().computeAvailableActions(expected),
                reused.getForwardModel().computeAvailableActions(state));
    }
}
