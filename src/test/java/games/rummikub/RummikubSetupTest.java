package games.rummikub;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

import static games.rummikub.RummikubTestUtils.*;
import static org.junit.Assert.*;

public class RummikubSetupTest {

    private void checkDeal(RummikubParameters params, int nPlayers, int expectedPool) {
        RummikubGameState state = dealtState(params, nPlayers, 3);
        for (int p = 0; p < nPlayers; p++) {
            assertEquals(14, state.getRack(p).getSize());
            assertFalse(state.hasMadeInitialMeld(p));
        }
        assertEquals(expectedPool, state.getPool().getSize());
        assertTrue(state.getTable().isEmpty());
        assertEquals(0, state.getPlayedTiles().getSize());
        assertAllTilesPresent(state);
    }

    @Test
    public void eachPlayerHasFourteenTilesAndTheRestAreInThePool() {
        // 2 x 4 x 13 + 2 jokers = 106 tiles
        checkDeal(new RummikubParameters(), 2, 78);
        checkDeal(new RummikubParameters(), 3, 64);
        checkDeal(new RummikubParameters(), 4, 50);
    }

    @Test
    public void withoutJokersThereAreTwoFewerTilesInThePool() {
        checkDeal(params(), 2, 76);
        checkDeal(params(), 4, 48);
    }

    @Test
    public void everyPlayerMayGoFirst() {
        for (int nPlayers = 2; nPlayers <= 4; nPlayers++) {
            Set<Integer> first = new HashSet<>();
            // the probability that a given player never goes first by chance is at most (3/4)^100 = 3e-13
            for (long seed = 0; seed < 100; seed++) {
                RummikubGameState state = dealtState(params(), nPlayers, seed);
                assertEquals(state.getFirstPlayer(), state.getCurrentPlayer());
                first.add(state.getFirstPlayer());
            }
            assertEquals(nPlayers == 2 ? Set.of(0, 1) : nPlayers == 3 ? Set.of(0, 1, 2) : Set.of(0, 1, 2, 3), first);
        }
    }

    @Test
    public void theTilesAreShuffled() {
        RummikubGameState one = dealtState(params(), 2, 1), other = dealtState(params(), 2, 2);
        assertNotEquals(one.getPool().getComponents(), other.getPool().getComponents());
        assertNotEquals(sorted(one.getRack(0).getComponents()), sorted(other.getRack(0).getComponents()));
    }
}
