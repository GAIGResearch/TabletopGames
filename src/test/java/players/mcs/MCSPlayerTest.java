package players.mcs;

import core.AbstractGameState;
import core.AbstractParameters;
import core.CoreConstants;
import core.Game;
import core.StandardForwardModel;
import core.actions.AbstractAction;
import core.components.Component;
import games.GameType;
import evaluation.listeners.MetricsGameListener;
import evaluation.metrics.AbstractMetric;
import evaluation.metrics.IDataLogger;
import games.tictactoe.TicTacToeForwardModel;
import games.tictactoe.TicTacToeGameParameters;
import games.tictactoe.TicTacToeGameState;
import org.junit.Test;
import players.PlayerConstants;
import players.PlayerFactory;
import players.PlayerType;
import players.simple.RandomPlayer;

import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.Assert.*;

public class MCSPlayerTest {
    private static MCSParams params(String schedule, int horizon, PlayerConstants type, int budget) {
        MCSParams params = new MCSParams();
        params.setParameterValue("randomSeed", 42);
        params.setParameterValue("rolloutsPerLevel", schedule);
        params.setParameterValue("rolloutLength", horizon);
        params.setParameterValue("budgetType", type);
        params.setParameterValue("budget", budget);
        return params;
    }

    private static class CountingTTTFM extends TicTacToeForwardModel {
        int calls;

        @Override
        protected void _afterAction(AbstractGameState gs, AbstractAction action) {
            calls++;
            super._afterAction(gs, action);
        }
    }

    private record Fixture(TicTacToeGameState state, CountingTTTFM fm, MCSPlayer player, List<AbstractAction> actions) {}

    private static Fixture ttt(MCSParams params) {
        var state = new TicTacToeGameState(new TicTacToeGameParameters(), 2);
        var fm = new CountingTTTFM();
        fm.setup(state);
        var player = new MCSPlayer(params);
        player.setForwardModel(fm);
        player.initializePlayer(state);
        return new Fixture(state, fm, player, fm.computeAvailableActions(state));
    }

    private static void chooseAndCheck(Fixture f) {
        var before = f.state.copy();
        AbstractAction chosen = f.player.getAction(f.state, f.actions);
        assertTrue(f.actions.contains(chosen));
        assertEquals(before, f.state);
        assertEquals(f.fm.calls, f.player.getLastSearchStatistics().fmCalls());
    }

    private static void assertBalanced(MCSPlayer player, int actions, int samples) {
        assertEquals(actions, player.getDecisionStats().size());
        player.getDecisionStats().values().forEach(stats -> assertEquals(samples, stats.get("visits")));
        assertEquals(samples, player.getLastSearchStatistics().rootBatches());
    }

    @Test
    public void flatAllocatesEqualSamplesAndCountsAllWork() {
        Fixture f = ttt(params("10", 1, PlayerConstants.BUDGET_ITERATIONS, 2));
        chooseAndCheck(f);
        assertBalanced(f.player, 9, 2);
        var stats = f.player.getLastSearchStatistics();
        assertEquals(18, stats.fmCalls());
        assertEquals(21, stats.copyCalls()); // working copy, two worlds, 18 branches
        assertEquals(36, stats.stateEvaluations()); // two players per completed trajectory
        assertEquals(18, stats.completedRollouts());
        assertEquals(0, stats.nestedDecisions());
    }

    @Test
    public void nestingAndOneStepOpponentAccountForEveryModelCall() {
        MCSParams nested = params("1,1", 2, PlayerConstants.BUDGET_ITERATIONS, 1);
        nested.setParameterValue("nestOpponents", true);
        Fixture f = ttt(nested);
        chooseAndCheck(f);
        assertBalanced(f.player, 9, 1);
        var stats = f.player.getLastSearchStatistics();
        assertEquals(90, stats.fmCalls()); // nine trajectories, each with eight inner evaluations
        assertEquals(92, stats.copyCalls());
        assertEquals(81, stats.completedRollouts());
        assertEquals(9, stats.nestedDecisions());

        MCSParams oneStep = params("1", 2, PlayerConstants.BUDGET_ITERATIONS, 1);
        oneStep.setParameterValue("opponentPolicy", MCSParams.Policy.ONE_STEP);
        Fixture g = ttt(oneStep);
        chooseAndCheck(g);
        assertEquals(90, g.player.getLastSearchStatistics().fmCalls());
        assertEquals(92, g.player.getLastSearchStatistics().copyCalls());
        assertEquals(0, g.player.getLastSearchStatistics().nestedDecisions());
    }

    @Test
    public void strictBudgetsDiscardPartialBatchesAndKeepLegalFallback() {
        Fixture f = ttt(params("10", 1, PlayerConstants.BUDGET_FM_CALLS, 25));
        chooseAndCheck(f);
        assertEquals(25, f.player.getLastSearchStatistics().fmCalls());
        assertBalanced(f.player, 9, 2);

        Fixture copies = ttt(params("10", 1, PlayerConstants.BUDGET_COPY_CALLS, 15));
        chooseAndCheck(copies);
        assertEquals(15, copies.player.getLastSearchStatistics().copyCalls());
        assertBalanced(copies.player, 9, 1);

        Fixture combined = ttt(params("10", 1, PlayerConstants.BUDGET_FMANDCOPY_CALLS, 20));
        chooseAndCheck(combined);
        var stats = combined.player.getLastSearchStatistics();
        assertEquals(20, stats.fmCalls() + stats.copyCalls());
        assertBalanced(combined.player, 9, 1);

        MCSParams nested = params("10,2", 2, PlayerConstants.BUDGET_FM_CALLS, 17);
        nested.setParameterValue("nestOpponents", true);
        nested.setParameterValue("fallbackBatches", 0);
        Fixture insufficient = ttt(nested);
        chooseAndCheck(insufficient);
        assertEquals(17, insufficient.player.getLastSearchStatistics().fmCalls());
        assertTrue(insufficient.player.getLastSearchStatistics().nestedDecisions() > 0);
        assertBalanced(insufficient.player, 9, 0);

        Fixture zero = ttt(params("2", 3, PlayerConstants.BUDGET_ITERATIONS, 0));
        chooseAndCheck(zero);
        assertEquals(0, zero.player.getLastSearchStatistics().copyCalls());
        assertBalanced(zero.player, 9, 0);
    }

    @Test
    public void nestedSearchRetainsBalancedFlatFallbackWhenBudgetIsTooSmall() {
        MCSParams params = params("10,2", 2, PlayerConstants.BUDGET_FM_CALLS, 25);
        params.setParameterValue("nestOpponents", true);
        Fixture f = ttt(params);
        chooseAndCheck(f);
        var stats = f.player.getLastSearchStatistics();
        assertEquals(25, stats.fmCalls());
        assertEquals(0, stats.rootBatches());
        assertEquals(1, stats.fallbackBatches());
        assertTrue(stats.usedFlatFallback());
        f.player.getDecisionStats().values().forEach(action -> assertEquals(1, action.get("visits")));
    }

    @Test
    public void seededCopiesPairHiddenInformationAndGameChance() {
        ChanceFM fm = new ChanceFM();
        ChanceState state = new ChanceState(new TicTacToeGameParameters());
        fm.setup(state);
        state.getRnd().setSeed(71);
        var a = (ChanceState) state.copy(0, 12345L);
        var b = (ChanceState) state.copy(0, 12345L);
        assertEquals(a.hidden, b.hidden);
        assertEquals(a.getRnd().nextInt(), b.getRnd().nextInt());
        assertEquals(new Random(71).nextInt(), state.getRnd().nextInt());
        assertEquals(100, state.hidden);

        MCSParams params = params("10", 1, PlayerConstants.BUDGET_ITERATIONS, 10);
        MCSPlayer paired = new MCSPlayer(params);
        paired.setForwardModel(fm);
        List<AbstractAction> actions = fm.computeAvailableActions(state);
        assertTrue(actions.contains(paired.getAction(state, actions)));
        assertBalanced(paired, 2, 10);
        double first = (double) paired.getDecisionStats().get(actions.get(0)).get("meanValue");
        double second = (double) paired.getDecisionStats().get(actions.get(1)).get("meanValue");
        assertEquals(first, second, 0.0);
        assertEquals(0, state.getGameTick());

        MCSPlayer repeat = new MCSPlayer(params);
        repeat.setForwardModel(fm);
        repeat.getAction(state, actions);
        assertEquals(first, (double) repeat.getDecisionStats().get(actions.get(0)).get("meanValue"), 0.0);

        params.setParameterValue("commonRandomNumbers", false);
        MCSPlayer unpaired = new MCSPlayer(params);
        unpaired.setForwardModel(fm);
        unpaired.getAction(state, actions);
        assertNotEquals(unpaired.getDecisionStats().get(actions.get(0)).get("meanValue"),
                unpaired.getDecisionStats().get(actions.get(1)).get("meanValue"));
    }

    @Test
    public void seededCopyAlsoSupportsLegacyCopyRedeterminisation() {
        Game game = GameType.GoFish.createGameInstance(2, 42L);
        game.reset(List.of(new RandomPlayer(), new RandomPlayer()));
        AbstractGameState observation = game.getGameState().copy(0);
        AbstractGameState first = observation.copy(0, 77L);
        assertEquals(first, observation.copy(0, 77L));
        assertNotEquals(first, observation.copy(0, 78L));
    }

    @Test
    public void actionHeuristicPolicyAndMetricListenerWork() {
        MCSParams params = params("1", 2, PlayerConstants.BUDGET_ITERATIONS, 1);
        params.setParameterValue("opponentPolicy", MCSParams.Policy.ACTION_HEURISTIC);
        params.setParameterValue("opponentActionHeuristic", (core.interfaces.IActionHeuristic) (action, state, actions) -> 0.0);
        Fixture f = ttt(params);
        chooseAndCheck(f);
        assertEquals(18, f.player.getLastSearchStatistics().fmCalls());
        assertEquals(72, f.player.getLastSearchStatistics().actionEvaluations());
        assertEquals(20, f.player.getLastSearchStatistics().copyCalls()); // one view for each opponent decision

        MCSPlayer player = new MCSPlayer(params);
        Game game = GameType.TicTacToe.createGameInstance(2, 42L);
        game.reset(List.of(player, new RandomPlayer()));
        MetricsGameListener listener = new MetricsGameListener(IDataLogger.ReportDestination.ToConsole,
                new IDataLogger.ReportType[]{IDataLogger.ReportType.RawData},
                new AbstractMetric[]{new MCSMetrics.SearchStats()});
        listener.init(game, 2, Set.of(player.toString(), "RandomPlayer"));
        game.addListener(listener);
        game.oneAction();
        assertEquals(1, game.getGameState().getGameTick());
    }

    @Test
    public void normalGameLoopAndFactoryWorkForPerfectAndHiddenInformationGames() {
        assertTrue(PlayerFactory.createPlayer("mcs") instanceof MCSPlayer);
        assertTrue(PlayerType.MCS.createPlayerInstance(23L) instanceof MCSPlayer);
        assertArrayEquals(new int[]{100}, ((MCSPlayer) PlayerFactory.createPlayer("json/players/mcs.json"))
                .getParameters().getRolloutsPerLevel());
        assertArrayEquals(new int[]{100, 1}, ((MCSPlayer) PlayerFactory.createPlayer("json/players/mcs-nested.json"))
                .getParameters().getRolloutsPerLevel());
        for (GameType type : List.of(GameType.TicTacToe, GameType.GoFish)) {
            MCSPlayer player = new MCSPlayer(params("2,1", 4, PlayerConstants.BUDGET_FMANDCOPY_CALLS, 1000));
            Game game = type.createGameInstance(2, 42L);
            game.reset(List.of(player, new RandomPlayer(new Random(42))));
            game.run();
            assertFalse(game.getGameState().isNotTerminal());
            assertNotNull(player.getLastSearchStatistics());
        }
    }

    private static final class ChanceState extends AbstractGameState {
        int hidden, score;

        ChanceState(AbstractParameters params) { super(params, 1); }
        @Override protected GameType _getGameType() { return GameType.GameTemplate; }
        @Override protected List<Component> _getAllComponents() { return List.of(); }
        @Override protected AbstractGameState _copy(int playerId) {
            var copy = new ChanceState(gameParameters.copy());
            copy.hidden = hidden;
            copy.score = score;
            return copy;
        }
        // Exercise the newer post-copy hook, whose RNG must also be seeded for common random numbers.
        @Override public void redeterminise(int playerId) { hidden = redeterminisationRnd.nextInt(100000); }
        @Override protected double _getHeuristicScore(int playerId) { return score; }
        @Override public double getGameScore(int playerId) { return score; }
        @Override protected boolean _equals(Object o) {
            return o instanceof ChanceState other && hidden == other.hidden && score == other.score;
        }
    }

    private static final class ChanceFM extends StandardForwardModel {
        @Override protected void _setup(AbstractGameState gs) { ((ChanceState) gs).hidden = 100; }
        @Override protected List<AbstractAction> _computeAvailableActions(AbstractGameState gs) {
            return gs.isNotTerminal() ? List.of(new ChanceAction(0), new ChanceAction(1)) : List.of();
        }
        @Override protected void _afterAction(AbstractGameState gs, AbstractAction action) { endGame(gs); }
    }

    private static final class ChanceAction extends AbstractAction {
        final int id;
        ChanceAction(int id) { this.id = id; }
        @Override public boolean execute(AbstractGameState gs) {
            ChanceState state = (ChanceState) gs;
            state.score = state.hidden + gs.getRnd().nextInt(100000);
            return true;
        }
        @Override public AbstractAction copy() { return new ChanceAction(id); }
        @Override public boolean equals(Object o) { return o instanceof ChanceAction other && id == other.id; }
        @Override public int hashCode() { return id; }
        @Override public String getString(AbstractGameState gs) { return "Chance action " + id; }
    }
}
