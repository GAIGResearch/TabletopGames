package players.mcts;

import core.AbstractGameState;
import core.AbstractParameters;
import core.AbstractPlayer;
import core.Game;
import core.actions.AbstractAction;
import games.GameType;
import games.tictactoe.TicTacToeForwardModel;
import games.tictactoe.TicTacToeGameParameters;
import games.tictactoe.TicTacToeGameState;
import org.junit.Before;
import org.junit.Test;
import players.PlayerConstants;
import players.PlayerFactory;
import players.rmhc.RMHCParams;
import players.simple.RandomPlayer;

import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.Assert.*;

public class FallbackMCTSPlayerTest {

    TicTacToeGameState state;
    CountingForwardModel fm;
    List<AbstractAction> actions;

    private static class CountingForwardModel extends TicTacToeForwardModel {
        int calls;

        @Override
        protected void _afterAction(AbstractGameState state, AbstractAction action) {
            calls++;
            super._afterAction(state, action);
        }
    }

    @Before
    public void setup() {
        state = new TicTacToeGameState(new TicTacToeGameParameters(), 2);
        fm = new CountingForwardModel();
        fm.setup(state);
        actions = fm.computeAvailableActions(state);
    }

    private static MCTSParams flat(int samplesPerAction) {
        MCTSParams params = new MCTSParams();
        params.setParameterValue("randomSeed", 42);
        params.setParameterValue("maxTreeDepth", 1);
        params.setParameterValue("treePolicy", MCTSEnums.TreePolicy.UniformFlat);
        params.setParameterValue("commonRandomNumbers", true);
        params.setParameterValue("samplesPerAction", samplesPerAction);
        // each iteration is 2 FM calls (plus those in any nested search)
        params.setParameterValue("rolloutLength", 1);
        params.setParameterValue("budgetType", PlayerConstants.BUDGET_ITERATIONS);
        params.setParameterValue("budget", 100000);
        return params;
    }

    private static MCTSParams nestedWithFallback(int budget) {
        MCTSParams params = flat(2);
        MCTSParams inner = flat(1);
        // the opponent model uses 1 FM call for each of 8 actions, so each iteration of the main search is 10 FM calls
        inner.setParameterValue("rolloutLength", 0);
        params.setParameterValue("oppModelType", MCTSEnums.Strategies.PARAMS);
        params.setParameterValue("opponentModelParams", inner);
        params.setParameterValue("budgetType", PlayerConstants.BUDGET_FM_CALLS);
        params.setParameterValue("budget", budget);
        params.setParameterValue("instantiationClass", FallbackMCTSPlayer.class.getName());
        params.setParameterValue("fallbackAgent", flat(3));
        return params;
    }

    private FallbackMCTSPlayer decide(MCTSParams params) {
        FallbackMCTSPlayer player = (FallbackMCTSPlayer) params.instantiate();
        player.setPlayerID(0);
        player.setForwardModel(fm);
        player.initializePlayer(state);
        AbstractGameState before = state.copy();
        fm.calls = 0;
        AbstractAction chosen = player.getAction(state, actions);
        assertTrue(actions.contains(chosen));
        assertEquals(chosen, player.lastAction.b);
        assertEquals(before, state);
        // the budget includes the work of the fallback
        assertEquals(fm.calls, player.getRoot().getFMCalls());
        return player;
    }

    @Test
    public void fallbackDecidesIfMainSearchDoesNotTryEveryAction() {
        // the fallback uses 9 * 3 * 2 = 54, leaving enough for about 3 iterations
        FallbackMCTSPlayer player = decide(nestedWithFallback(80));
        assertTrue(player.usedFallback());
        assertTrue(player.getRoot().getVisits() < 9);
        assertTrue(player.getRoot().getFMCalls() >= 80 && player.getRoot().getFMCalls() <= 90);

        assertEquals(27, player.getFallback().getRoot().getVisits());
        assertEquals(player.getFallback().getRoot().bestAction(), player.lastAction.b);
    }

    @Test
    public void statisticsAreFromTheSearchThatMadeTheDecision() {
        FallbackMCTSPlayer player = decide(nestedWithFallback(80));
        assertEquals(27, player.getRootVisits());
        Map<AbstractAction, Map<String, Object>> stats = player.getDecisionStats();
        assertEquals(9, stats.size());
        for (AbstractAction action : actions) {
            assertEquals(3, player.getVisits(action));
            assertEquals(3, stats.get(action).get("visits"));
            assertEquals(player.getFallback().getRoot().getValue(action), player.getValue(action), 0.0);
        }

        player = decide(nestedWithFallback(10000));
        assertEquals(18, player.getRootVisits());
        for (AbstractAction action : actions) {
            assertEquals(2, player.getVisits(action));
            assertEquals(2, player.getDecisionStats().get(action).get("visits"));
            assertEquals(player.getRoot().getValue(action), player.getValue(action), 0.0);
        }
    }

    @Test
    public void mainSearchDecidesOnceEveryActionHasBeenTried() {
        FallbackMCTSPlayer player = decide(nestedWithFallback(10000));
        assertFalse(player.usedFallback());
        assertEquals(18, player.getRoot().getVisits());
        assertEquals(9 * 3 * 2 + 9 * 2 * 10, player.getRoot().getFMCalls());
        assertEquals(player.getRoot().bestAction(), player.lastAction.b);
    }

    @Test
    public void fallbackDoesNotRequireCommonRandomNumbers() {
        for (var policy : List.of(MCTSEnums.OpponentTreePolicy.OneTree, MCTSEnums.OpponentTreePolicy.SelfOnly,
                MCTSEnums.OpponentTreePolicy.MultiTree)) {
            // The fallback uses 54 FM calls. The opponent has their own tree in MultiTree, and an iteration of the main
            // search can then use just 2 FM calls
            for (int budget : new int[]{60, 10000}) {
                MCTSParams params = nestedWithFallback(budget);
                params.setParameterValue("commonRandomNumbers", false);
                params.setParameterValue("treePolicy", MCTSEnums.TreePolicy.UCB);
                params.setParameterValue("opponentTreePolicy", policy);
                params.setParameterValue("fallbackAgent.commonRandomNumbers", false);
                assertEquals(policy + " with " + budget, budget == 60, decide(params).usedFallback());
            }
        }
    }

    @Test
    public void fallbackIsNotRunWithAnIterationBudget() {
        MCTSParams params = nestedWithFallback(4);
        params.setParameterValue("budgetType", PlayerConstants.BUDGET_ITERATIONS);
        FallbackMCTSPlayer player = decide(params);
        assertFalse(player.usedFallback());
        assertNull(player.getFallback().getRoot());
        assertEquals(4, player.getRoot().getVisits());
    }

    @Test
    public void sameSeedGivesTheSameDecision() {
        MCTSParams params = nestedWithFallback(80);
        FallbackMCTSPlayer first = decide(params);
        // the random seed of the fallbackAgent makes no difference
        params.setParameterValue("fallbackAgent.randomSeed", 99);
        FallbackMCTSPlayer second = decide(params);
        for (AbstractAction action : actions)
            assertEquals(first.getValue(action), second.getValue(action), 0.0);
        assertEquals(first.lastAction, second.lastAction);
    }

    @Test
    public void copyHasItsOwnFallback() {
        FallbackMCTSPlayer player = decide(nestedWithFallback(80));
        FallbackMCTSPlayer copy = player.copy();
        assertNotSame(player.getFallback(), copy.getFallback());
        assertNotSame(player.getParameters().getOpponentModel(), copy.getParameters().getOpponentModel());
        assertEquals(3, copy.getFallback().getParameters().samplesPerAction);
        assertFalse(copy.usedFallback());
    }

    @Test
    public void playersFromTheSameParametersDoNotSharePolicies() {
        MCTSParams params = nestedWithFallback(80);
        assertNotSame(params.instantiate().getParameters().getOpponentModel(), params.instantiate().getParameters().getOpponentModel());
    }

    @Test
    public void inconsistentParametersAreRejected() {
        MCTSParams noClass = nestedWithFallback(80);
        noClass.setParameterValue("instantiationClass", MCTSPlayer.class.getName());
        assertThrows(IllegalArgumentException.class, noClass::instantiate);

        MCTSParams noFallback = flat(1);
        noFallback.setParameterValue("instantiationClass", FallbackMCTSPlayer.class.getName());
        assertRejected(noFallback, "requires the fallbackAgent");

        MCTSParams forest = nestedWithFallback(80);
        forest.setParameterValue("commonRandomNumbers", false);
        forest.setParameterValue("numDeterminizations", 3);
        forest.setParameterValue("information", MCTSEnums.Information.Open_Loop); // Information_Set would use a single tree
        assertRejected(forest, "numDeterminizations");

        MCTSParams notMCTS = nestedWithFallback(80);
        notMCTS.setParameterValue("fallbackAgent", new RMHCParams());
        assertRejected(notMCTS, "must be an MCTSPlayer");
    }

    @Test
    public void informationSetSearchCanUseAFixedSetOfDeterminisations() {
        MCTSParams params = nestedWithFallback(500);
        params.setParameterValue("commonRandomNumbers", false);
        params.setParameterValue("samplesPerAction", 0);
        params.setParameterValue("numDeterminizations", 3);
        FallbackMCTSPlayer player = (FallbackMCTSPlayer) params.instantiate();
        player.setForwardModel(fm);
        player.setPlayerID(0);
        assertTrue(actions.contains(player.getAction(state, actions)));
        assertFalse(player.getRoot() instanceof ForestNode);
        assertFalse(player.usedFallback());
        // the budget is shared by both searches, and may be exceeded by part of an iteration
        int fmCalls = player.getRoot().getFMCalls();
        assertTrue("" + fmCalls, fmCalls > 500 && fmCalls <= 510);
        assertEquals(fm.calls, fmCalls);
    }

    private static void assertRejected(MCTSParams params, String message) {
        AssertionError error = assertThrows(AssertionError.class, params::instantiate);
        // the constructor is called by reflection, which wraps the original exception
        String cause = error.getCause().getCause().getMessage();
        assertTrue(cause, cause.contains(message));
    }

    @Test
    public void playsWholeGamesFromJSON() {
        for (GameType type : List.of(GameType.TicTacToe, GameType.GoFish)) {
            FallbackMCTSPlayer player = (FallbackMCTSPlayer) PlayerFactory.createPlayer("json/players/mcs-nested.json");
            assertEquals(1, player.getFallback().getParameters().samplesPerAction);
            assertEquals(100, player.getParameters().samplesPerAction);
            player.setBudget(500);
            playGame(type, player);
        }
    }

    @Test
    public void playsWholeGamesWithTreeReuse() {
        for (var policy : List.of(MCTSEnums.OpponentTreePolicy.OneTree, MCTSEnums.OpponentTreePolicy.SelfOnly,
                MCTSEnums.OpponentTreePolicy.MultiTree)) {
            MCTSParams params = nestedWithFallback(150);
            params.setParameterValue("commonRandomNumbers", false);
            params.setParameterValue("maxTreeDepth", 5);
            params.setParameterValue("treePolicy", MCTSEnums.TreePolicy.UCB);
            params.setParameterValue("opponentTreePolicy", policy);
            params.setParameterValue("reuseTree", true);
            playGame(GameType.TicTacToe, params.instantiate());
        }
    }

    private static void playGame(GameType type, AbstractPlayer player) {
        AbstractParameters gameParams = type.createParameters(42L);
        Game game = type.createGameInstance(2, 42L, gameParams);
        game.reset(List.of(player, new RandomPlayer(new Random(42))));
        game.run();
        assertFalse(game.getGameState().isNotTerminal());
    }
}
