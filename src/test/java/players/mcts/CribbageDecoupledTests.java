package players.mcts;

import core.AbstractPlayer;
import core.Game;
import games.GameType;
import org.junit.Test;
import players.PlayerConstants;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;

/**
 * Decoupled and sequential MCTS on Cribbage, where both players discard to the crib simultaneously.
 */
public class CribbageDecoupledTests {

    private static final int N_PLAYERS = 2;

    private static Game game(long seed, boolean decoupled) {
        List<AbstractPlayer> players = new ArrayList<>();
        for (int p = 0; p < N_PLAYERS; p++) {
            MCTSParams params = new MCTSParams();
            params.setRandomSeed(seed + p);
            params.budgetType = PlayerConstants.BUDGET_ITERATIONS;
            params.budget = 50;
            params.rolloutLength = 20;
            params.opponentTreePolicy = MCTSEnums.OpponentTreePolicy.OneTree;
            params.information = MCTSEnums.Information.Information_Set;
            params.decoupled = decoupled;
            TestMCTSPlayer player = new TestMCTSPlayer(params);
            player.rolloutTest = false;
            players.add(player);
        }
        Game g = GameType.Cribbage.createGameInstance(N_PLAYERS, seed);
        g.reset(players);
        return g;
    }

    @Test
    public void everyPlayerActsAtTheDecoupledRoot() {
        Game g = game(10, true);
        List<Integer> acting = g.getGameState().getCurrentSimultaneousPlayers();
        assertEquals(N_PLAYERS, acting.size());
        g.oneAction();
        for (int p = 0; p < N_PLAYERS; p++) {
            SingleTreeNode root = ((TestMCTSPlayer) g.getPlayers().get(p)).getRoot();
            assertTrue(root.isMultiActor());
            assertEquals(p, root.getActor());
            assertEquals(acting, root.getActingPlayers());
        }
    }

    @Test
    public void decoupledSearchPlaysWholeGames() {
        for (long seed = 1; seed <= 2; seed++) {
            Game g = game(seed, true);
            g.run();
            assertFalse(g.getGameState().isNotTerminal());
        }
    }

    @Test
    public void sequentialSearchPlaysWholeGames() {
        for (long seed = 1; seed <= 2; seed++) {
            Game g = game(seed, false);
            g.run();
            assertFalse(g.getGameState().isNotTerminal());
        }
    }
}
