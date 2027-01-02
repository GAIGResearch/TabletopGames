package evaluation.optimisation;

import core.AbstractGameState;
import core.AbstractPlayer;
import core.Game;
import core.actions.AbstractAction;
import games.GameType;
import org.junit.Test;
import players.PlayerConstants;
import players.heuristics.WinOnlyHeuristic;
import players.mcts.FallbackMCTSPlayer;
import players.mcts.MCTSParams;
import players.mcts.MCTSPlayer;
import utilities.JsonUtilsSimple;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import static org.junit.Assert.*;

/**
 * Connect4 has no chance element, so a batch of games tells us something only if the agents vary their play.
 */
public class GameVarietyTest {

    private static final int GAMES = 8;

    private static MCTSParams params(int seed) {
        MCTSParams params = new MCTSParams();
        params.setParameterValue("budgetType", PlayerConstants.BUDGET_ITERATIONS);
        params.setParameterValue("budget", 50);
        params.setParameterValue("rolloutLength", 10);
        params.setParameterValue("randomSeed", seed);
        return params;
    }

    private static List<String> playCopies(AbstractPlayer first, AbstractPlayer second) {
        List<String> games = new ArrayList<>();
        Game game = GameType.Connect4.createGameInstance(2);
        for (int i = 0; i < GAMES; i++) {
            game.reset(List.of(first.copy(), second.copy()), i);
            game.run();
            games.add(moves(game.getGameState()));
        }
        return games;
    }

    private static String moves(AbstractGameState state) {
        return state.getHistoryAsText().toString();
    }

    private static void assertVaried(List<String> games) {
        int distinct = new HashSet<>(games).size();
        // two games may coincide by chance
        assertTrue(distinct + " distinct of " + games.size(), distinct >= GAMES - 1);
    }

    @Test
    public void copiesOfMCTSPlayersVaryTheirPlay() {
        assertVaried(playCopies(new MCTSPlayer(params(1)), new MCTSPlayer(params(2))));
    }

    @Test
    public void copiesAreRepeatableFromTheSeedOfTheOriginal() {
        assertEquals(playCopies(new MCTSPlayer(params(1)), new MCTSPlayer(params(2))),
                playCopies(new MCTSPlayer(params(1)), new MCTSPlayer(params(2))));
    }

    @Test
    public void copyKeepsTheSeedIfItIsResetEachGame() {
        MCTSParams params = params(1);
        params.setParameterValue("resetSeedEachGame", true);
        MCTSPlayer player = new MCTSPlayer(params);
        assertEquals(1, player.copy().getParameters().getRandomSeed());
        assertEquals(1, new HashSet<>(playCopies(player, player)).size());
    }

    @Test
    public void newSeedSurvivesAChangeOfParameters() {
        MCTSPlayer copy = new MCTSPlayer(params(1)).copy();
        long seed = copy.getParameters().getRandomSeed();
        assertNotEquals(1, seed);
        copy.setBudget(20);
        assertEquals(seed, copy.getParameters().getRandomSeed());
    }

    @Test
    public void copyOfAFallbackPlayerHasANewSeed() {
        MCTSParams params = params(1);
        params.setParameterValue("instantiationClass", FallbackMCTSPlayer.class.getName());
        params.setParameterValue("fallbackAgent", params(2));
        AbstractPlayer player = params.instantiate();
        assertNotEquals(player.copy().getParameters().getRandomSeed(), player.copy().getParameters().getRandomSeed());
    }

    /** Does not override copy(). */
    public static class CustomMCTSPlayer extends MCTSPlayer {
        static int decisions = 0;

        public CustomMCTSPlayer(MCTSParams params) {
            super(params);
        }

        @Override
        public AbstractAction _getAction(AbstractGameState gameState, List<AbstractAction> actions) {
            decisions++;
            return super._getAction(gameState, actions);
        }
    }

    private static List<String> evaluate(NTBEAParameters.Mode mode) {
        return evaluate(mode, params(1));
    }

    /** Evaluates one setting several times, and returns the games played. */
    private static List<String> evaluate(NTBEAParameters.Mode mode, MCTSParams tuned) {
        NTBEAParameters params = new NTBEAParameters();
        params._reset();
        params.mode = mode;
        params.seed = 10;
        params.budget = 0;
        params.searchSpace = new ITPSearchSpace<>(tuned, JsonUtilsSimple.fromString("{\"K\": [1.0, 2.0]}"));
        List<String> games = new ArrayList<>();
        WinOnlyHeuristic recorder = new WinOnlyHeuristic() {
            @Override
            public double evaluateState(AbstractGameState state, int playerId) {
                games.add(playerId + moves(state));
                return super.evaluateState(state, playerId);
            }
        };
        GameEvaluator evaluator = new GameEvaluator(GameType.Connect4, params, 2,
                List.of(new MCTSPlayer(params(2))), recorder, null, false);
        for (int i = 0; i < GAMES; i++)
            evaluator.evaluate(new int[]{0});
        return games;
    }

    @Test
    public void evaluationsOfOneSettingVary() {
        assertVaried(evaluate(NTBEAParameters.Mode.NTBEA));
    }

    @Test
    public void evaluationsInSelfPlayVary() {
        assertVaried(evaluate(NTBEAParameters.Mode.CoopNTBEA));
    }

    @Test
    public void tunedAgentKeepsItsClass() {
        MCTSParams tuned = params(1);
        tuned.setParameterValue("instantiationClass", CustomMCTSPlayer.class.getName());
        CustomMCTSPlayer.decisions = 0;
        assertVaried(evaluate(NTBEAParameters.Mode.NTBEA, tuned));
        assertTrue(CustomMCTSPlayer.decisions > 0);
    }

    @Test
    public void evaluationsAreRepeatableFromTheirSeeds() {
        assertEquals(evaluate(NTBEAParameters.Mode.NTBEA), evaluate(NTBEAParameters.Mode.NTBEA));
    }
}
