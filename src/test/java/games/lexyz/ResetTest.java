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
        assertEquals(25, state.revealed.getSize());
        assertTrue(state.getGameScore(0) + state.getGameScore(1) > 0);

        reused.reset(players, SEED);
        Game fresh = GameType.Lexyz.createGameInstance(2, SEED);
        fresh.reset(players, SEED);
        LexyzGameState expected = (LexyzGameState) fresh.getGameState();

        assertEquals(2, state.boards.size());
        for (var board : state.boards) assertTrue(board.isEmpty());
        assertArrayEquals(expected.scores, state.scores);
        assertEquals(expected.drawDeck.getComponents(), state.drawDeck.getComponents());
        assertEquals(expected.revealed.getComponents(), state.revealed.getComponents());
        assertEquals(1, state.revealed.getSize());
        assertEquals(fresh.getForwardModel().computeAvailableActions(expected),
                reused.getForwardModel().computeAvailableActions(state));
    }
}
