package games.lexyz;

import core.AbstractPlayer;
import core.Game;
import games.GameType;
import org.junit.Test;
import players.simple.RandomPlayer;

import java.util.List;

import static org.junit.Assert.*;

public class ResetTest {

    private static final long SEED = 42;

    @Test
    public void resetGameStartsAsAFreshOne() {
        List<AbstractPlayer> players = List.of(new RandomPlayer(), new RandomPlayer());
        Game reused = GameType.Lexyz.createGameInstance(2, 1L);
        for (long seed = 1; seed <= 3; seed++) {
            reused.reset(players, seed);
            reused.run();
        }
        LexyzGameState state = (LexyzGameState) reused.getGameState();
        assertEquals(25, state.nRevealed);
        assertTrue(state.getGameScore(0) + state.getGameScore(1) > 0);

        reused.reset(players, SEED);
        Game fresh = GameType.Lexyz.createGameInstance(2, SEED);
        fresh.reset(players, SEED);
        LexyzGameState expected = (LexyzGameState) fresh.getGameState();

        assertArrayEquals(expected.boards, state.boards);
        assertArrayEquals(expected.scores, state.scores);
        assertArrayEquals(expected.deal, state.deal);
        assertEquals(1, state.nRevealed);
        // the state holds no Components, so the whole states can be compared too
        assertEquals(expected, state);
        assertEquals(fresh.getForwardModel().computeAvailableActions(expected),
                reused.getForwardModel().computeAvailableActions(state));
    }
}
