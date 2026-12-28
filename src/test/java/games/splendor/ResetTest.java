package games.splendor;

import core.AbstractPlayer;
import core.Game;
import games.GameType;
import games.splendor.SplendorParameters.NobleAcquisition;
import games.splendor.SplendorParameters.ReservationSource;
import org.junit.Test;
import players.simple.RandomPlayer;

import java.util.List;
import java.util.Random;

import static games.splendor.SplendorTestUtils.*;
import static org.junit.Assert.*;

public class ResetTest {

    private static final long SEED = 42;

    private static Game newGame(long seed) {
        // so that random players reserve cards, hold gold and attract nobles
        return GameType.Splendor.createGameInstance(2, seed, exchangeParams("reservationSource", ReservationSource.BOTH,
                "goldSupply", 8, "reservationGold", 1, "nobleAcquisition", NobleAcquisition.AUTOMATIC_ALL,
                "nobleRequiredCards", 1, "nobleRequiredColours", 1, "nobleFocusCards", 1, "baseCost", 0));
    }

    @Test
    public void resetGameStartsAsAFreshOne() {
        List<AbstractPlayer> players = List.of(new RandomPlayer(new Random(1)), new RandomPlayer(new Random(2)));
        Game reused = newGame(1);
        for (long seed = 1; seed <= 4; seed++) {
            reused.reset(players, seed);
            reused.run();
        }
        SplendorGameState state = (SplendorGameState) reused.getGameState();
        List<Object> endOfLastGame = contents(state);

        reused.reset(players, SEED);
        Game fresh = newGame(SEED);
        fresh.reset(players, SEED);
        SplendorGameState expected = (SplendorGameState) fresh.getGameState();

        // otherwise the test would not detect a field that is not reset
        for (int i = 0; i < endOfLastGame.size(); i++)
            assertNotEquals(contents(expected).get(i), endOfLastGame.get(i));
        assertEquals(contents(expected), contents(state));
        assertEquals(fresh.getForwardModel().computeAvailableActions(expected),
                reused.getForwardModel().computeAvailableActions(state));
    }
}
