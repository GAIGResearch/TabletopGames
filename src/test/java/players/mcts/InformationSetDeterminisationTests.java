package players.mcts;

import core.AbstractGameState;
import core.AbstractPlayer;
import core.Game;
import core.actions.AbstractAction;
import games.GameType;
import games.hearts.HeartsGameState;
import games.whist.WhistGameState;
import games.whist.metrics.WhistTightInfoKey;
import org.json.simple.JSONObject;
import org.junit.Test;
import players.PlayerConstants;
import players.simple.RandomPlayer;

import java.util.*;

import static org.junit.Assert.*;
import static players.mcts.MCTSEnums.Information.*;
import static players.mcts.MCTSEnums.OpponentTreePolicy.*;

/**
 * Tests that Information_Set with numDeterminizations > 1 builds one tree by cycling through a fixed number of
 * determinisations.
 */
public class InformationSetDeterminisationTests {

    /**
     * Records the state that each iteration starts from
     */
    static class RecordingNode extends SingleTreeNode {
        final List<AbstractGameState> startStates = new ArrayList<>();

        @Override
        protected void oneSearchIteration() {
            startStates.add(openLoopState.copy());
            super.oneSearchIteration();
        }
    }

    private static MCTSParams params(int budget, int nDeterminisations) {
        MCTSParams params = new MCTSParams();
        params.setParameterValue("randomSeed", 4711);
        params.setParameterValue("budgetType", PlayerConstants.BUDGET_ITERATIONS);
        params.setParameterValue("budget", budget);
        params.setParameterValue("rolloutLength", 10);
        params.setParameterValue("information", Information_Set);
        params.setParameterValue("numDeterminizations", nDeterminisations);
        return params;
    }

    private static Game game(GameType type, AbstractPlayer player) {
        Game game = type.createGameInstance(4, 34);
        game.reset(List.of(player, new RandomPlayer(new Random(1)), new RandomPlayer(new Random(2)), new RandomPlayer(new Random(3))));
        return game;
    }

    /**
     * Makes one decision at the start of a game of Whist, for whoever plays first
     */
    private static RecordingNode whistSearch(MCTSParams params) {
        TestMCTSPlayer player = new TestMCTSPlayer(params, RecordingNode::new);
        Game game = game(GameType.Whist, player);
        AbstractGameState state = game.getGameState();
        AbstractGameState before = state.copy();
        player._getAction(state, game.getForwardModel().computeAvailableActions(state));
        assertEquals("the search changed the state it was given", before, state);
        return (RecordingNode) player.getRoot();
    }

    @Test
    public void cyclesThroughAFixedSetOfDeterminisations() {
        RecordingNode root = whistSearch(params(50, 7));
        assertEquals(50, root.startStates.size());
        assertEquals(50, root.getVisits());
        for (int i = 7; i < 50; i++)
            assertEquals("iteration " + i, root.startStates.get(i - 7), root.startStates.get(i));
        for (int i = 0; i < 7; i++)
            for (int j = 0; j < i; j++)
                assertNotEquals(root.startStates.get(i), root.startStates.get(j));
        // the root state, the determinisations, and then one for each iteration
        assertEquals(1 + 7 + 50, root.getCopyCalls());
    }

    /**
     * Records the state that each iteration of a MultiTree search starts from
     */
    static class RecordingMultiTreeNode extends MultiTreeNode {
        final List<AbstractGameState> startStates = new ArrayList<>();

        RecordingMultiTreeNode(MCTSPlayer player, AbstractGameState state, Random rnd) {
            super(player, state, rnd);
        }

        @Override
        public void oneSearchIteration() {
            startStates.add(openLoopState.copy());
            super.oneSearchIteration();
        }
    }

    @Test
    public void multiTreeCyclesThroughAFixedSetOfDeterminisations() {
        MCTSParams params = params(50, 7);
        params.setParameterValue("opponentTreePolicy", MultiTree);
        MCTSPlayer player = new MCTSPlayer(params) {
            @Override
            protected void createRootNode(AbstractGameState gameState, List<AbstractAction> actions) {
                root = new RecordingMultiTreeNode(this, gameState, rnd);
            }
        };
        Game game = game(GameType.Whist, player);
        AbstractGameState state = game.getGameState();
        while (state.getCurrentPlayer() != player.getPlayerID())
            game.getForwardModel().next(state, game.getForwardModel().computeAvailableActions(state).getFirst());
        player._getAction(state, game.getForwardModel().computeAvailableActions(state));

        RecordingMultiTreeNode root = (RecordingMultiTreeNode) player.getRoot();
        assertEquals(50, root.startStates.size());
        for (int i = 7; i < 50; i++)
            assertEquals("iteration " + i, root.startStates.get(i - 7), root.startStates.get(i));
        for (int i = 0; i < 7; i++)
            for (int j = 0; j < i; j++)
                assertNotEquals(root.startStates.get(i), root.startStates.get(j));
        // the root state, one for the decision player's tree, two for the tree of each opponent, the determinisations,
        // and then one for each iteration
        assertEquals(1 + 1 + 2 * 3 + 7 + 50, root.getCopyCalls());
        assertEquals(50, root.getRoot(player.getPlayerID()).getVisits());
        // every player has one tree, whichever determinisation is being searched
        for (int p = 0; p < state.getNPlayers(); p++)
            assertNotNull(root.getRoot(p));
    }

    @Test
    public void determinisationsKeepWhatTheDecisionPlayerKnows() {
        RecordingNode root = whistSearch(params(20, 5));
        int player = root.decisionPlayer;
        for (AbstractGameState start : root.startStates)
            assertEquals(((WhistGameState) root.state).getPlayerHand(player), ((WhistGameState) start).getPlayerHand(player));
    }

    @Test
    public void unusedDeterminisationsAreNotCreated() {
        RecordingNode root = whistSearch(params(10, 1000));
        assertEquals(1 + 10 + 10, root.getCopyCalls());
        for (int i = 0; i < 10; i++)
            for (int j = 0; j < i; j++)
                assertNotEquals(root.startStates.get(i), root.startStates.get(j));
    }

    @Test
    public void withTheDefaultOfOneEveryIterationIsRedeterminised() {
        RecordingNode root = whistSearch(params(20, 1));
        for (int i = 0; i < 20; i++)
            for (int j = 0; j < i; j++)
                assertNotEquals(root.startStates.get(i), root.startStates.get(j));
        assertEquals(1 + 20, root.getCopyCalls());
    }

    /**
     * PI-MCTS has one determinisation per tree
     */
    @Test
    public void eachTreeInAForestHasOneDeterminisation() {
        MCTSParams params = params(60, 3);
        params.setParameterValue("information", Open_Loop);
        TestMCTSPlayer player = new TestMCTSPlayer(params, RecordingNode::new);
        Game game = game(GameType.Whist, player);
        AbstractGameState state = game.getGameState();
        player._getAction(state, game.getForwardModel().computeAvailableActions(state));
        List<SingleTreeNode> roots = ((ForestNode) player.getRoot()).getRoots();
        assertEquals(3, roots.size());
        for (SingleTreeNode root : roots) {
            List<AbstractGameState> startStates = ((RecordingNode) root).startStates;
            assertEquals(20, startStates.size());
            for (AbstractGameState start : startStates)
                assertEquals(startStates.getFirst(), start);
        }
    }

    @Test
    public void budgetIsOnlyDividedForAForest() {
        MCTSParams params = params(1000, 10);
        assertFalse(params.usesForest());
        assertEquals(1000, params.budget);
        assertEquals(1000, ((MCTSParams) params.copy()).budget);

        params.setParameterValue("information", Open_Loop);
        assertTrue(params.usesForest());
        assertEquals(100, params.budget);
    }

    @Test
    public void multiTreeIsOnlyReplacedForAForest() {
        MCTSParams params = params(1000, 10);
        params.setParameterValue("opponentTreePolicy", MultiTree);
        assertEquals(MultiTree, params.opponentTreePolicy);
        params.setParameterValue("information", Open_Loop);
        assertEquals(OneTree, params.opponentTreePolicy);
    }

    @SuppressWarnings("unchecked")
    @Test
    public void multiTreeIsReplacedForAForestLoadedFromJSON() {
        JSONObject json = new JSONObject();
        json.put("class", "players.mcts.MCTSParams");
        json.put("opponentTreePolicy", "MultiTree");
        json.put("numDeterminizations", 10L);
        json.put("information", "Open_Loop");
        MCTSParams params = new MCTSParams();
        MCTSParams.loadFromJSON(params, json);
        assertEquals(OneTree, params.opponentTreePolicy);

        json.put("information", "Information_Set");
        params = new MCTSParams();
        MCTSParams.loadFromJSON(params, json);
        assertEquals(MultiTree, params.opponentTreePolicy);
        assertEquals(10, params.numDeterminizations);
    }

    @Test
    public void playsWithEachOpponentTreePolicy() {
        for (MCTSEnums.OpponentTreePolicy policy : MCTSEnums.OpponentTreePolicy.values()) {
            MCTSParams params = params(40, 5);
            params.setParameterValue("MCGSStateKey", new WhistTightInfoKey());
            params.setParameterValue("opponentTreePolicy", policy);
            MCTSPlayer player = new MCTSPlayer(params);
            Game game = game(GameType.Whist, player);
            game.run();
            assertFalse(policy.toString(), game.getGameState().isNotTerminal());
            assertFalse(policy.toString(), player.getRoot() instanceof ForestNode);
            assertEquals(policy.toString(), policy == MultiTree, player.getRoot() instanceof MultiTreeNode);
        }
    }

    @Test
    public void playsWithTreeReuse() {
        MCTSParams params = params(300, 3);
        params.setParameterValue("reuseTree", true);
        int[] reused = new int[1];
        MCTSPlayer player = new MCTSPlayer(params) {
            @Override
            protected void createRootNode(AbstractGameState gameState, List<AbstractAction> actions) {
                super.createRootNode(gameState, actions);
                if (root.inheritedVisits > 0) reused[0]++;
            }
        };
        Game game = game(GameType.Whist, player);
        game.run();
        assertFalse(game.getGameState().isNotTerminal());
        assertTrue("the tree was never reused", reused[0] > 0);
    }

    @Test
    public void canBeDecoupled() {
        MCTSParams params = params(100, 5);
        params.setParameterValue("decoupled", true);
        assertTrue(params.decoupled);
        MCTSPlayer player = new MCTSPlayer(params);
        Game game = game(GameType.Hearts, player);
        HeartsGameState state = (HeartsGameState) game.getGameState();
        player._getAction(state, game.getForwardModel().computeAvailableActions(state));
        assertTrue(player.getRoot().isMultiActor());
        assertEquals(100, player.getRoot().getVisits());
    }
}
