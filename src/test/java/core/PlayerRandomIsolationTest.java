package core;

import core.actions.AbstractAction;
import games.GameType;
import org.junit.Before;
import org.junit.Test;
import players.simple.RandomPlayer;

import java.util.List;
import java.util.Random;

import static org.junit.Assert.*;

/**
 * A player uses its own Random to make a decision, but must not leave it behind on the game state;
 * otherwise later game events (dice, shuffles) would be driven by the player. This matters when getAction()
 * is called on the live state (for example by an adviser), or on a state that a rollout then advances.
 */
public class PlayerRandomIsolationTest {

    private AbstractGameState state;
    private List<AbstractAction> actions;

    @Before
    public void setup() {
        Game game = GameType.LoveLetter.createGameInstance(2, 42L);
        game.reset(List.of(new RandomPlayer(), new RandomPlayer()));
        state = game.getGameState();
        actions = game.getForwardModel().computeAvailableActions(state);
        assertTrue("Test requires a real decision", actions.size() > 1);
    }

    @Test
    public void getActionRestoresTheRandomOfTheGameState() {
        Random gameRnd = new Random(71);
        state.rnd = gameRnd;
        new RandomPlayer(new Random(3)).getAction(state, actions);
        assertSame(gameRnd, state.getRnd());
        assertEquals(new Random(71).nextLong(), state.getRnd().nextLong());
    }

    @Test
    public void playerRandomIsUsedDuringTheDecision() {
        Random gameRnd = state.rnd;
        Random[] seen = new Random[1];
        RandomPlayer player = new RandomPlayer(new Random(3)) {
            @Override
            public AbstractAction _getAction(AbstractGameState observation, List<AbstractAction> possible) {
                seen[0] = observation.getRnd();
                return super._getAction(observation, possible);
            }
        };
        player.getAction(state, actions);
        assertSame(player.getRnd(), seen[0]);
        assertSame(gameRnd, state.getRnd());
    }

    @Test
    public void randomIsRestoredWhenThePlayerThrows() {
        Random gameRnd = state.rnd;
        RandomPlayer player = new RandomPlayer(new Random(3)) {
            @Override
            public AbstractAction _getAction(AbstractGameState observation, List<AbstractAction> possible) {
                throw new IllegalStateException("deliberate");
            }
        };
        assertThrows(IllegalStateException.class, () -> player.getAction(state, actions));
        assertSame(gameRnd, state.getRnd());
    }
}
