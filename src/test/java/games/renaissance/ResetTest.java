package games.renaissance;

import core.AbstractPlayer;
import core.Game;
import games.GameType;
import games.renaissance.RenaissanceParameters.PatronAcquisition;
import games.renaissance.RenaissanceParameters.ReservationSource;
import org.junit.Test;
import players.simple.RandomPlayer;

import java.util.List;

import static games.renaissance.RenaissanceTestUtils.*;
import static org.junit.Assert.*;

public class ResetTest {

    private static final long SEED = 42;

    private static Game newGame(long seed) {
        // so that random players reserve cards, hold credits and attract patrons
        return GameType.Renaissance.createGameInstance(2, seed, params("reservationSource", ReservationSource.BOTH,
                "creditSupply", 8, "reservationCredit", 1, "patronAcquisition", PatronAcquisition.AUTOMATIC_ALL,
                "patronRequiredWorkshops", 1, "patronRequiredGuilds", 1, "patronFocusWorkshops", 1, "baseCost", 0));
    }

    @Test
    public void resetGameStartsAsAFreshOne() {
        List<AbstractPlayer> players = List.of(new RandomPlayer(), new RandomPlayer());
        Game reused = newGame(1);
        for (long seed = 1; seed <= 3; seed++) {
            reused.reset(players, seed);
            reused.run();
        }
        RenaissanceGameState state = (RenaissanceGameState) reused.getGameState();
        assertTrue(state.getTotalHeld(0) + state.getTotalHeld(1) > 0);
        assertTrue(state.getWorkshops(0).getSize() + state.getWorkshops(1).getSize() > 0);
        assertTrue(state.getPatrons(0).getSize() + state.getPatrons(1).getSize() > 0);

        reused.reset(players, SEED);
        Game fresh = newGame(SEED);
        fresh.reset(players, SEED);
        RenaissanceGameState expected = (RenaissanceGameState) fresh.getGameState();

        assertEquals(contents(expected), contents(state));
        assertEquals(fresh.getForwardModel().computeAvailableActions(expected),
                reused.getForwardModel().computeAvailableActions(state));
    }
}
