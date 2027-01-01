package players.mcts;

import core.AbstractForwardModel;
import core.AbstractGameState;
import core.AbstractPlayer;
import core.Game;
import core.actions.AbstractAction;
import games.GameType;
import org.junit.Test;
import players.PlayerConstants;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import static org.junit.Assert.*;
import static players.mcts.MCTSEnums.OpponentTreePolicy.*;

/**
 * In a closed loop search each node holds the one state reached by the actions from the root to that node.
 * Connect 4 is deterministic, so the state at every node can be checked against the forward model.
 */
public class ClosedLoopTests {

    private static TestMCTSPlayer closedLoopPlayer(Consumer<MCTSParams> tweak) {
        MCTSParams p = new MCTSParams();
        p.setRandomSeed(4711);
        p.budgetType = PlayerConstants.BUDGET_ITERATIONS;
        p.budget = 500;
        p.maxTreeDepth = 30;
        p.rolloutLength = 50;
        p.K = 1.0;
        p.information = MCTSEnums.Information.Closed_Loop;
        p.discardStateAfterEachIteration = false;
        tweak.accept(p);
        // a null factory gives the production node type for each opponent tree policy
        TestMCTSPlayer player = new TestMCTSPlayer(p, null);
        player.rolloutTest = false;
        return player;
    }

    private static Game game(GameType type, int nPlayers, Consumer<MCTSParams> tweak) {
        List<AbstractPlayer> players = new ArrayList<>();
        for (int i = 0; i < nPlayers; i++)
            players.add(closedLoopPlayer(tweak));
        Game game = type.createGameInstance(nPlayers, 42);
        game.reset(players);
        return game;
    }

    /** A game of Connect 4 after one counter has been dropped in each of the given columns in turn */
    private static Game connect4(Consumer<MCTSParams> tweak, int... columns) {
        Game game = game(GameType.Connect4, 2, tweak);
        for (int column : columns)
            game.getForwardModel().next(game.getGameState(), drop(game, column));
        return game;
    }

    /** One action is available for each column, in order, as long as no column is full */
    private static AbstractAction drop(Game game, int column) {
        return game.getForwardModel().computeAvailableActions(game.getGameState()).get(column);
    }

    private static AbstractAction decide(Game game) {
        AbstractGameState state = game.getGameState();
        int player = state.getCurrentPlayer();
        return game.getPlayers().get(player)
                .getAction(state.copy(player), game.getForwardModel().computeAvailableActions(state));
    }

    private static SingleTreeNode root(Game game) {
        return ((TestMCTSPlayer) game.getPlayers().get(game.getGameState().getCurrentPlayer())).getRoot();
    }

    private static List<SingleTreeNode> childNodes(SingleTreeNode root) {
        List<SingleTreeNode> nodes = root.allNodesInTree().stream().filter(n -> n != root).toList();
        assertFalse(nodes.isEmpty());
        return nodes;
    }

    private static void assertEachNodeIsOneActionOnFromItsParent(MCTSEnums.OpponentTreePolicy policy) {
        Game game = connect4(p -> p.opponentTreePolicy = policy);
        decide(game);
        AbstractForwardModel fm = game.getForwardModel();
        for (SingleTreeNode node : childNodes(root(game))) {
            AbstractGameState expected = node.parent.getState().copy();
            fm.next(expected, node.actionToReach.copy());
            assertEquals("at depth " + node.depth, node.depth, node.getState().getGameTick());
            assertEquals("at depth " + node.depth, expected, node.getState());
            if (node.getState().isNotTerminal())
                assertEquals("players alternate", node.depth % 2, node.getActor());
        }
        assertEquals("the root state is not changed by the search", game.getGameState(), root(game).getState());
    }

    @Test
    public void oneTreeNodesHoldTheStateAfterTheirAction() {
        assertEachNodeIsOneActionOnFromItsParent(OneTree);
    }

    @Test
    public void omaNodesHoldTheStateAfterTheirAction() {
        assertEachNodeIsOneActionOnFromItsParent(OMA);
    }

    @Test
    public void selfOnlyNodesHoldTheStateAtOurNextDecision() {
        Game game = connect4(p -> p.opponentTreePolicy = SelfOnly);
        decide(game);
        for (SingleTreeNode node : childNodes(root(game))) {
            assertEquals(0, node.getActor());
            if (node.getState().isNotTerminal()) {
                assertEquals("one action each per level", 2 * node.depth, node.getState().getGameTick());
                assertEquals(0, node.getState().getCurrentPlayer());
            }
        }
    }

    @Test
    public void searchesTheSameTreeAsOpenLoop() {
        // in a deterministic game the only difference is when the states are copied
        // (not true of SelfOnly, where closed loop samples the opponent's reply only once for each node)
        Game closed = connect4(p -> p.opponentTreePolicy = OneTree);
        Game open = connect4(p -> {
            p.opponentTreePolicy = OneTree;
            p.information = MCTSEnums.Information.Open_Loop;
        });
        // the same state for both, as actions refer to components by their ID
        open.reset(closed.getGameState());
        decide(closed);
        decide(open);
        assertEquals(SequentialMCTSGoldenTests.treeDump(root(open)), SequentialMCTSGoldenTests.treeDump(root(closed)));
    }

    @Test
    public void finishedGameIsANodeWithNoDecision() {
        // player 0 has three in column 0
        Game game = connect4(p -> p.opponentTreePolicy = OneTree, 0, 6, 0, 6, 0, 5);
        AbstractAction win = drop(game, 0);
        assertEquals(win, decide(game));

        SingleTreeNode root = root(game);
        List<SingleTreeNode> won = Arrays.stream(root.children.get(win)).filter(Objects::nonNull).toList();
        assertEquals(1, won.size());
        assertFalse(won.getFirst().getState().isNotTerminal());
        assertEquals(List.of(), won.getFirst().getActionsFromOpenLoopState());
        assertTrue(won.getFirst().children.isEmpty());
        assertEquals("every visit wins", 1.0, root.getActionStats(win).totValue[0] / root.actionVisits(win), 1e-9);
    }

    @Test
    public void blocksAnImmediateLoss() {
        // player 1 has three in column 0, and player 0 cannot win this turn
        Game game = connect4(p -> p.opponentTreePolicy = OneTree, 5, 0, 6, 0, 5, 0);
        assertEquals(drop(game, 0), decide(game));
    }

    @Test
    public void mcgsIsRejected() {
        for (MCTSEnums.OpponentTreePolicy policy : List.of(MCGS, MCGSSelfOnly)) {
            Game game = connect4(p -> p.opponentTreePolicy = policy);
            assertThrows(IllegalArgumentException.class, () -> decide(game));
        }
    }

    @Test
    public void decoupledSearchReachesTheEndOfTheGame() {
        for (GameType type : List.of(GameType.SushiGo, GameType.Diamant)) {
            Game game = game(type, 3, p -> {
                p.opponentTreePolicy = OneTree;
                p.decoupled = true;
                p.budget = 100;
            });
            game.run();
            assertFalse(game.getGameState().isNotTerminal());
        }
    }
}
