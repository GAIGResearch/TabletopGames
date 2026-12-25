package players.mcts;

import core.*;
import core.actions.AbstractAction;
import core.components.Component;
import games.GameType;
import games.tictactoe.TicTacToeForwardModel;
import games.tictactoe.TicTacToeGameParameters;
import games.tictactoe.TicTacToeGameState;
import org.junit.Test;
import players.PlayerConstants;
import players.PlayerFactory;
import players.simple.RandomPlayer;

import java.util.*;

import static org.junit.Assert.*;

public class NestedMCTSTest {
    private static MCTSParams params(int samples, int horizon, PlayerConstants type, int budget) {
        MCTSParams params = new MCTSParams();
        params.setParameterValue("randomSeed", 42);
        params.setParameterValue("information", MCTSEnums.Information.Information_Set);
        params.setParameterValue("maxTreeDepth", 1);
        params.setParameterValue("treePolicy", MCTSEnums.TreePolicy.UniformFlat);
        params.setParameterValue("selectionPolicy", MCTSEnums.SelectionPolicy.SIMPLE);
        params.setParameterValue("commonRandomNumbers", true);
        params.setParameterValue("samplesPerAction", samples);
        params.setParameterValue("rolloutLength", horizon);
        params.setParameterValue("oppModelType", MCTSEnums.Strategies.RANDOM);
        params.setParameterValue("budgetType", type);
        params.setParameterValue("budget", budget);
        return params;
    }

    private static class CountingTTTFM extends TicTacToeForwardModel {
        int calls;
        @Override protected void _afterAction(AbstractGameState state, AbstractAction action) {
            calls++;
            super._afterAction(state, action);
        }
    }

    private record Fixture(TicTacToeGameState state, CountingTTTFM fm, MCTSPlayer player, List<AbstractAction> actions) {}

    private static Fixture ttt(MCTSParams params) {
        var state = new TicTacToeGameState(new TicTacToeGameParameters(), 2);
        var fm = new CountingTTTFM();
        fm.setup(state);
        var player = new MCTSPlayer(params);
        player.setPlayerID(0);
        player.setForwardModel(fm);
        player.initializePlayer(state);
        return new Fixture(state, fm, player, fm.computeAvailableActions(state));
    }

    private static SingleTreeNode choose(Fixture f) {
        var before = f.state.copy();
        assertTrue(f.actions.contains(f.player.getAction(f.state, f.actions)));
        assertEquals(before, f.state);
        var root = f.player.getRoot();
        assertEquals(f.fm.calls, root.getFMCalls());
        return root;
    }

    @Test public void flatCRNSearchIsBalancedAndUsesExistingTree() {
        Fixture f = ttt(params(2, 0, PlayerConstants.BUDGET_ITERATIONS, 100));
        SingleTreeNode root = choose(f);
        assertEquals(18, root.getVisits());
        assertEquals(2, root.getCompletedCRNBatches());
        assertEquals(18, root.getFMCalls());
        assertEquals(19, root.getCopyCalls());
        for (int visits : root.actionVisits()) assertEquals(2, visits);
    }

    @Test public void crnRootUsesOnlyTheSuppliedLegalCandidates() {
        Fixture f = ttt(params(2, 0, PlayerConstants.BUDGET_ITERATIONS, 100));
        List<AbstractAction> candidates = f.actions.subList(0, 2);
        assertTrue(candidates.contains(f.player.getAction(f.state, candidates)));
        var root = f.player.getRoot();
        assertEquals(4, root.getVisits());
        assertEquals(2, root.getCompletedCRNBatches());
        assertEquals(new HashSet<>(candidates), root.getActionValues().keySet());
        assertEquals(4, root.getFMCalls());
    }

    @Test public void robustSelectionIsNotUsedWithCommonRandomNumbers() {
        MCTSParams params = params(20, 10, PlayerConstants.BUDGET_ITERATIONS, 1000);
        params.setParameterValue("selectionPolicy", MCTSEnums.SelectionPolicy.ROBUST);
        assertEquals(MCTSEnums.SelectionPolicy.SIMPLE, params.selectionPolicy);
        assertEquals(MCTSEnums.SelectionPolicy.SIMPLE, ((MCTSParams) params.copy()).selectionPolicy);
        Fixture f = ttt(params);
        AbstractAction chosen = f.player.getAction(f.state, f.actions);
        var root = f.player.getRoot();
        double best = f.actions.stream().mapToDouble(a -> root.getCRNValue(a).orElseThrow()).max().orElseThrow();
        assertEquals(best, root.getCRNValue(chosen).orElseThrow(), 1e-4);

        params.setParameterValue("commonRandomNumbers", false);
        assertEquals(MCTSEnums.SelectionPolicy.ROBUST, params.selectionPolicy);
    }

    @Test public void crnRootCanUseUcbBelowIt() {
        MCTSParams params = params(3, 1, PlayerConstants.BUDGET_ITERATIONS, 100);
        params.setParameterValue("maxTreeDepth", 3);
        params.setParameterValue("treePolicy", MCTSEnums.TreePolicy.UCB);
        var root = choose(ttt(params));
        assertEquals(27, root.getVisits());
        for (int visits : root.actionVisits()) assertEquals(3, visits);
        assertTrue(root.children.values().stream().filter(Objects::nonNull).flatMap(Arrays::stream)
                .filter(Objects::nonNull).anyMatch(child -> child.children.values().stream().anyMatch(Objects::nonNull)));
    }

    private static MCTSParams nestedParams(PlayerConstants budgetType, int budget, int outerSamples) {
        MCTSParams outer = params(outerSamples, 1, budgetType, budget);
        MCTSParams inner = params(1, 0, PlayerConstants.BUDGET_ITERATIONS, 100);
        outer.setParameterValue("oppModelType", MCTSEnums.Strategies.PARAMS);
        outer.setParameterValue("opponentModelParams", inner);
        return outer;
    }

    @Test public void nestedSearchCountsAllModelCallsAndCopies() {
        Fixture f = ttt(nestedParams(PlayerConstants.BUDGET_ITERATIONS, 100, 1));
        var root = choose(f);
        assertEquals(9, root.getVisits());
        assertEquals(9, root.budget.getNestedDecisions());
        assertEquals(90, root.getFMCalls());
        assertEquals(100, root.getCopyCalls());
        assertEquals(1, root.getCompletedCRNBatches());
        for (int visits : root.actionVisits()) assertEquals(1, visits);
    }

    @Test public void nestedUsesSharedResourceBudgetWithIndependentSamplingToo() {
        MCTSParams params = nestedParams(PlayerConstants.BUDGET_FM_CALLS, 17, 10);
        params.setParameterValue("commonRandomNumbers", false);
        var root = choose(ttt(params));
        assertTrue(root.getFMCalls() >= 17);
        assertTrue(root.getFMCalls() <= 19);
        assertTrue(root.budget.getNestedDecisions() > 0);
    }

    @Test public void nestedMultiTreeAccountingIncludesOpponentRoots() {
        MCTSParams outer = params(1, 3, PlayerConstants.BUDGET_FMANDCOPY_CALLS, 500);
        outer.setParameterValue("commonRandomNumbers", false);
        outer.setParameterValue("opponentTreePolicy", MCTSEnums.OpponentTreePolicy.MultiTree);
        outer.setParameterValue("rolloutType", MCTSEnums.Strategies.PARAMS);
        outer.setParameterValue("rolloutPolicyParams", params(1, 0, PlayerConstants.BUDGET_ITERATIONS, 100));
        var root = choose(ttt(outer));
        assertTrue(root instanceof MultiTreeNode);
        assertTrue(root.budget.getNestedDecisions() > 0);

        MCTSParams crn = params(2, 1, PlayerConstants.BUDGET_FMANDCOPY_CALLS, 100);
        MCTSParams inner = params(0, 0, PlayerConstants.BUDGET_ITERATIONS, 2);
        inner.setParameterValue("commonRandomNumbers", false);
        inner.setParameterValue("opponentTreePolicy", MCTSEnums.OpponentTreePolicy.MultiTree);
        crn.setParameterValue("oppModelType", MCTSEnums.Strategies.PARAMS);
        crn.setParameterValue("opponentModelParams", inner);
        var nestedRoot = choose(ttt(crn));
        assertTrue(nestedRoot.budget.getNestedDecisions() > 0);
        assertBudgetUsed(100, nestedRoot.getFMCalls() + nestedRoot.getCopyCalls());
    }

    private static void assertBudgetUsed(int budget, int used) {
        // the budget may be exceeded by part of an iteration
        assertTrue(used + " calls for a budget of " + budget, used >= budget && used <= budget + 10);
    }

    @Test public void crnSearchStopsOnceSharedBudgetIsUsed() {
        for (PlayerConstants type : List.of(PlayerConstants.BUDGET_FM_CALLS, PlayerConstants.BUDGET_COPY_CALLS,
                PlayerConstants.BUDGET_FMANDCOPY_CALLS)) {
            var root = choose(ttt(nestedParams(type, 17, 10)));
            int total = switch (type) {
                case BUDGET_FM_CALLS -> root.getFMCalls();
                case BUDGET_COPY_CALLS -> root.getCopyCalls();
                default -> root.getFMCalls() + root.getCopyCalls();
            };
            assertBudgetUsed(17, total);
            assertEquals(0, root.getCompletedCRNBatches());
            assertTrue(root.budget.getNestedDecisions() > 0);
        }
        var root = choose(ttt(params(10, 0, PlayerConstants.BUDGET_FM_CALLS, 20)));
        assertEquals(21, root.getFMCalls()); // stops after the iteration that exceeds the budget
        assertEquals(2, root.getCompletedCRNBatches());
        assertEquals(21, root.getVisits());
    }

    @Test public void seededCopiesAndCRNSearchShareHiddenWorldAndChance() {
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

        MCTSParams params = params(10, 0, PlayerConstants.BUDGET_ITERATIONS, 100);
        List<AbstractAction> actions = fm.computeAvailableActions(state);
        MCTSPlayer player = new MCTSPlayer(params);
        player.setForwardModel(fm);
        assertTrue(actions.contains(player.getAction(state, actions)));
        double first = player.getRoot().getValue(actions.get(0));
        assertEquals(first, player.getRoot().getValue(actions.get(1)), 0.0);
        assertEquals(10, player.getRoot().getCompletedCRNBatches());
        MCTSPlayer repeat = new MCTSPlayer(params);
        repeat.setForwardModel(fm);
        repeat.getAction(state, actions);
        assertEquals(first, repeat.getRoot().getValue(actions.get(0)), 0.0);
        assertEquals(0, state.getGameTick());
    }

    @Test public void legacyCopyRedeterminisationAlsoSupportsSeededSampling() {
        Game game = GameType.GoFish.createGameInstance(2, 42L);
        game.reset(List.of(new RandomPlayer(), new RandomPlayer()));
        AbstractGameState observation = game.getGameState().copy(0);
        AbstractGameState first = observation.copy(0, 77L);
        assertEquals(first, observation.copy(0, 77L));
        assertNotEquals(first, observation.copy(0, 78L));
        TicTacToeGameParameters seeded = new TicTacToeGameParameters();
        seeded.setRedeterminisationSeed(1234L);
        ChanceState left = new ChanceState(seeded), right = new ChanceState(seeded.copy());
        ChanceFM fm = new ChanceFM();
        fm.setup(left);
        fm.setup(right);
        left.copy(0, 999L);
        assertEquals(left.copy(0), right.copy(0));
    }

    @Test public void nestedJsonAndOrdinaryGameLoop() {
        var flat = (MCTSPlayer) PlayerFactory.createPlayer("json/players/mcs.json");
        var nested = (MCTSPlayer) PlayerFactory.createPlayer("json/players/mcs-nested.json");
        assertEquals(100, flat.getParameters().samplesPerAction);
        assertTrue(nested.getParameters().commonRandomNumbers);
        assertTrue(nested.getParameters().getRolloutStrategy() instanceof MCTSPlayer);
        for (GameType type : List.of(GameType.TicTacToe, GameType.GoFish)) {
            MCTSParams params = params(2, 3, PlayerConstants.BUDGET_FMANDCOPY_CALLS, 1000);
            params.setParameterValue("rolloutType", MCTSEnums.Strategies.PARAMS);
            params.setParameterValue("rolloutPolicyParams", params(1, 2, PlayerConstants.BUDGET_ITERATIONS, 100));
            MCTSPlayer player = new MCTSPlayer(params);
            Game game = type.createGameInstance(2, 42L);
            game.reset(List.of(player, new RandomPlayer(new Random(42))));
            game.run();
            assertFalse(game.getGameState().isNotTerminal());
        }
    }

    @Test public void threeNestedLevelsShareAllWork() {
        MCTSParams outer = nestedParams(PlayerConstants.BUDGET_ITERATIONS, 100, 1);
        MCTSParams middle = params(1, 1, PlayerConstants.BUDGET_ITERATIONS, 100);
        middle.setParameterValue("oppModelType", MCTSEnums.Strategies.PARAMS);
        middle.setParameterValue("opponentModelParams", params(1, 0, PlayerConstants.BUDGET_ITERATIONS, 100));
        outer.setParameterValue("opponentModelParams", middle);
        var root = choose(ttt(outer));
        assertEquals(81, root.budget.getNestedDecisions());
        assertEquals(666, root.getFMCalls());
        assertEquals(748, root.getCopyCalls());
        assertEquals(1, root.getCompletedCRNBatches());
    }

    @Test public void nestedActorObservationsKeepTheOuterWorldAndChanceStream() {
        TraceState state = new TraceState(new TicTacToeGameParameters(), new Count());
        TraceFM fm = new TraceFM();
        fm.setup(state);
        MCTSPlayer player = new MCTSPlayer(nestedParams(PlayerConstants.BUDGET_ITERATIONS, 100, 2));
        player.setPlayerID(0);
        player.setForwardModel(fm);
        var actions = fm.computeAvailableActions(state);
        assertTrue(actions.contains(player.getAction(state, actions)));
        var root = player.getRoot();
        assertEquals(state.count.copies, root.getCopyCalls());
        assertEquals(fm.calls, root.getFMCalls());
        assertEquals(2, root.getCompletedCRNBatches());
        assertEquals(0, state.stage);
        assertArrayEquals(new int[]{101, 202}, state.hidden);
        var outer = fm.traces.stream().filter(t -> t.hidden0 == 101).toList();
        var inner = fm.traces.stream().filter(t -> t.hidden0 != 101).toList();
        assertEquals(4, outer.size()); // two root actions in each of two batches
        assertEquals(8, inner.size()); // two nested actions per outer trajectory
        for (int i = 0; i < outer.size(); i += 2) {
            Trace a = outer.get(i), b = outer.get(i + 1);
            assertEquals(a.hidden1, b.hidden1);
            assertEquals(a.firstChance, b.firstChance);
            assertEquals(a.secondChance, b.secondChance);
            assertNotEquals(a.firstAction, b.firstAction);
            for (int innerIndex = 2 * i; innerIndex < 2 * (i + 2); innerIndex++) {
                assertEquals(a.hidden1, inner.get(innerIndex).hidden1);
                assertTrue(inner.get(innerIndex).hidden0 >= 1000);
            }
        }
        assertNotEquals(outer.get(0).hidden1, outer.get(2).hidden1);
        assertEquals(root.getValue(actions.get(0)), root.getValue(actions.get(1)), 0.0);
    }

    @Test public void flatFallbackUsesTheSameBudgetAndSeparateBalancedValues() {
        MCTSParams params = nestedParams(PlayerConstants.BUDGET_FM_CALLS, 25, 10);
        params.setParameterValue("flatFallbackBatches", 1);
        Fixture f = ttt(params);
        var root = choose(f);
        assertBudgetUsed(25, root.getFMCalls());
        assertEquals(0, root.getCompletedCRNBatches());
        assertTrue(root.usedFlatFallback());
        assertTrue(root.getVisits() < 9);
        for (AbstractAction action : f.actions) assertTrue(root.getCRNValue(action).isPresent());
        assertTrue(f.player.getDecisionStats().values().stream().allMatch(v -> v.containsKey("crnValue")));
    }

    @Test public void flatFallbackIsDiscardedOnceANestedBatchIsComplete() {
        MCTSParams params = nestedParams(PlayerConstants.BUDGET_FM_CALLS, 10000, 2);
        params.setParameterValue("flatFallbackBatches", 3);
        Fixture f = ttt(params);
        var root = choose(f);
        assertFalse(root.usedFlatFallback());
        assertEquals(2, root.getCompletedCRNBatches());
        assertEquals(18, root.getVisits());
        assertEquals(18, root.budget.getNestedDecisions());
        assertEquals(0, root.budget.getNestedFallbacks());
        // 2 calls for each fallback iteration; and 10 for each nested one
        assertEquals(27 * 2 + 18 * 10, root.getFMCalls());
        for (AbstractAction action : f.actions)
            assertEquals(root.getValue(action), root.getCRNValue(action).orElseThrow(), 0.0);
    }

    @Test public void zeroBudgetStillCompletesOneIteration() {
        var root = choose(ttt(params(2, 3, PlayerConstants.BUDGET_FMANDCOPY_CALLS, 0)));
        assertEquals(1, root.getVisits());
    }

    @Test public void nestedForestCountsTheWorkOfEveryTree() {
        MCTSParams outer = nestedParams(PlayerConstants.BUDGET_ITERATIONS, 30, 0);
        outer.setParameterValue("commonRandomNumbers", false);
        outer.setParameterValue("numDeterminizations", 3);
        // choose() checks that all forward model calls have been recorded
        var root = choose(ttt(outer));
        assertTrue(root instanceof ForestNode);
        int treeCalls = Arrays.stream(((ForestNode) root).roots).mapToInt(SingleTreeNode::getFMCalls).sum();
        assertEquals(treeCalls, root.getFMCalls());
        assertEquals(30, root.budget.getNestedDecisions()); // one per iteration, with 10 iterations for each tree

        // The forest is the nested policy
        MCTSParams single = params(1, 1, PlayerConstants.BUDGET_ITERATIONS, 100);
        MCTSParams forest = params(0, 0, PlayerConstants.BUDGET_ITERATIONS, 12); // 4 for each tree
        forest.setParameterValue("commonRandomNumbers", false);
        forest.setParameterValue("numDeterminizations", 3);
        single.setParameterValue("oppModelType", MCTSEnums.Strategies.PARAMS);
        single.setParameterValue("opponentModelParams", forest);
        root = choose(ttt(single));
        assertEquals(9 * (2 + 3 * 4), root.getFMCalls());
    }

    /** Plays a game of TicTacToe, checking the tree reuse and budget of every decision */
    private static void playWithTreeReuse(MCTSParams params, int minIterations) {
        params.setParameterValue("reuseTree", true);
        Fixture f = ttt(params);
        Random rnd = new Random(3);
        int decisions = 0;
        while (f.state.isNotTerminal()) {
            List<AbstractAction> actions = f.fm.computeAvailableActions(f.state);
            AbstractAction action = actions.get(rnd.nextInt(actions.size()));
            if (f.state.getCurrentPlayer() == 0 && actions.size() > 1) {
                f.fm.calls = 0;
                action = f.player.getAction(f.state.copy(0), actions);
                assertTrue(actions.contains(action));
                assertEquals(f.fm.calls, f.player.getRoot().getFMCalls());
                var root = f.player.getRoot() instanceof MultiTreeNode multi ? multi.getRoot(0) : f.player.getRoot();
                assertEquals(decisions > 0, root.inheritedVisits > 0);
                int iterations = root.getVisits() - root.inheritedVisits;
                assertTrue("Only " + iterations + " on decision " + decisions, iterations >= minIterations);
                decisions++;
            }
            f.fm.next(f.state, action.copy());
        }
        assertTrue(decisions > 1);
    }

    @Test public void eachDecisionHasItsOwnBudgetWhenTreeIsReused() {
        for (var policy : List.of(MCTSEnums.OpponentTreePolicy.OneTree, MCTSEnums.OpponentTreePolicy.SelfOnly,
                MCTSEnums.OpponentTreePolicy.MultiTree)) {
            MCTSParams params = new MCTSParams();
            params.setParameterValue("randomSeed", 42);
            params.setParameterValue("opponentTreePolicy", policy);
            params.setParameterValue("budgetType", PlayerConstants.BUDGET_FM_CALLS);
            params.setParameterValue("budget", 2000);
            playWithTreeReuse(params, 200);
        }
    }

    @Test public void outerTreeCanBeReusedWithNestedSearch() {
        for (var policy : List.of(MCTSEnums.OpponentTreePolicy.OneTree, MCTSEnums.OpponentTreePolicy.SelfOnly,
                MCTSEnums.OpponentTreePolicy.MultiTree)) {
            MCTSParams params = new MCTSParams();
            params.setParameterValue("randomSeed", 42);
            params.setParameterValue("opponentTreePolicy", policy);
            params.setParameterValue("budgetType", PlayerConstants.BUDGET_FM_CALLS);
            params.setParameterValue("budget", 20000);
            params.setParameterValue("rolloutType", MCTSEnums.Strategies.PARAMS);
            params.setParameterValue("rolloutPolicyParams", params(1, 5, PlayerConstants.BUDGET_ITERATIONS, 100));
            params.setParameterValue("oppModelType", MCTSEnums.Strategies.RANDOM);
            playWithTreeReuse(params, 100);
        }
    }

    private static final class Count { int copies; }

    private static final class TraceState extends AbstractGameState {
        final Count count;
        int[] hidden = {101, 202};
        int stage, firstAction, firstChance, secondChance;
        TraceState(AbstractParameters params, Count count) { super(params, 2); this.count = count; }
        @Override protected GameType _getGameType() { return GameType.GameTemplate; }
        @Override protected List<Component> _getAllComponents() { return List.of(); }
        @Override protected AbstractGameState _copy(int playerId) {
            count.copies++;
            var copy = new TraceState(gameParameters, count);
            copy.hidden = hidden.clone();
            copy.stage = stage;
            copy.firstAction = firstAction;
            copy.firstChance = firstChance;
            copy.secondChance = secondChance;
            return copy;
        }
        @Override public void redeterminise(int playerId) {
            hidden[1 - playerId] = 1000 + redeterminisationRnd.nextInt(100000);
        }
        @Override protected double _getHeuristicScore(int playerId) { return getGameScore(playerId); }
        @Override public double getGameScore(int playerId) { return hidden[0] + hidden[1] + firstChance + secondChance; }
        @Override protected boolean _equals(Object o) {
            return o instanceof TraceState other && Arrays.equals(hidden, other.hidden) && stage == other.stage
                    && firstAction == other.firstAction && firstChance == other.firstChance && secondChance == other.secondChance;
        }
    }

    private record Trace(int firstAction, int hidden0, int hidden1, int firstChance, int secondChance) {}

    private static final class TraceFM extends StandardForwardModel {
        int calls;
        final List<Trace> traces = new ArrayList<>();
        @Override protected void _setup(AbstractGameState state) {}
        @Override protected List<AbstractAction> _computeAvailableActions(AbstractGameState state) {
            return state.isNotTerminal() ? List.of(new TraceAction(0), new TraceAction(1)) : List.of();
        }
        @Override protected void _afterAction(AbstractGameState gs, AbstractAction action) {
            calls++;
            TraceState state = (TraceState) gs;
            if (state.stage == 1) {
                endPlayerTurn(state, 1);
            } else {
                traces.add(new Trace(state.firstAction, state.hidden[0], state.hidden[1], state.firstChance, state.secondChance));
                endGame(state);
            }
        }
    }

    private static final class TraceAction extends AbstractAction {
        final int id;
        TraceAction(int id) { this.id = id; }
        @Override public boolean execute(AbstractGameState gs) {
            var state = (TraceState) gs;
            if (state.stage++ == 0) {
                state.firstAction = id;
                state.firstChance = state.getRnd().nextInt(100000);
            } else {
                state.secondChance = state.getRnd().nextInt(100000);
            }
            return true;
        }
        @Override public TraceAction copy() { return new TraceAction(id); }
        @Override public boolean equals(Object o) { return o instanceof TraceAction other && id == other.id; }
        @Override public int hashCode() { return id; }
        @Override public String getString(AbstractGameState gs) { return "Trace action " + id; }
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
