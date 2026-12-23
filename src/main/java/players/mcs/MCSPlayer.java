package players.mcs;

import core.AbstractForwardModel;
import core.AbstractGameState;
import core.AbstractPlayer;
import core.actions.AbstractAction;
import core.interfaces.IActionHeuristic;
import core.interfaces.IStateHeuristic;
import llm.IHasStateHeuristic;
import players.IAnyTimePlayer;
import players.PlayerConstants;
import utilities.ElapsedCpuTimer;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Flat or nested Information Set Monte Carlo search. A sample batch evaluates every
 * candidate action once. Nested decisions sample from their own information set and
 * return a move to the enclosing trajectory, whose determinisation is preserved.
 */
public class MCSPlayer extends AbstractPlayer implements IAnyTimePlayer, IHasStateHeuristic {
    public record SearchStatistics(int tick, int rootBatches, int fallbackBatches, boolean usedFlatFallback,
                                   long fmCalls, long copyCalls,
                                   long stateEvaluations, long actionEvaluations, long completedRollouts,
                                   long nestedDecisions, long elapsedMillis) {}

    private SearchStatistics lastSearch;
    private Map<AbstractAction, Map<String, Object>> decisionStats = Map.of();

    public MCSPlayer() { this(new MCSParams()); }

    public MCSPlayer(MCSParams params) {
        super(params, "MCSPlayer");
        rnd = new Random(params.getRandomSeed());
    }

    @Override
    public MCSParams getParameters() { return (MCSParams) parameters; }

    @Override
    public void initializePlayer(AbstractGameState state) {
        if (parameters.resetSeedEachGame) rnd.setSeed(parameters.getRandomSeed());
        lastSearch = null;
        decisionStats = Map.of();
        super.initializePlayer(state);
    }

    @Override
    public AbstractAction _getAction(AbstractGameState observation, List<AbstractAction> actions) {
        MCSParams params = getParameters();
        SearchContext context = new SearchContext(getForwardModel(), params);
        Estimates estimates = new Estimates(actions.size(), observation.getNPlayers());
        Estimates fallback = new Estimates(actions.size(), observation.getNPlayers());
        int actor = observation.getCurrentPlayer();
        if (actions.size() > 1) {
            try {
                context.checkStartBatch();
                // Only the agent's own simulation copies are explicitly reseeded for pairing.
                AbstractGameState workingState = context.copyObservation(observation);
                int rootSamples = context.schedule[0];
                if (params.budgetType == PlayerConstants.BUDGET_ITERATIONS) {
                    rootSamples = Math.min(rootSamples, params.budget);
                } else if (context.schedule.length > 1 && params.fallbackBatches > 0) {
                    // A few inexpensive flat batches give a balanced fallback if the first nested batch is too costly.
                    search(workingState, actions, context.schedule.length - 1, params.rolloutLength,
                            params.fallbackBatches, rnd, context, fallback);
                }
                search(workingState, actions, 0, params.rolloutLength, rootSamples, rnd, context, estimates);
            } catch (BudgetExhausted ignored) {
                // An incomplete batch contributes no values, but all work is counted.
            }
        }
        boolean usedFlatFallback = estimates.batches == 0 && fallback.batches > 0;
        Estimates selected = usedFlatFallback ? fallback : estimates;
        int chosen = actions.size() == 1 ? 0 : selected.best(actor, rnd, params.randomTieBreak);
        lastSearch = new SearchStatistics(observation.getGameTick(), estimates.batches, fallback.batches,
                usedFlatFallback, context.fmCalls,
                context.copyCalls, context.stateEvaluations, context.actionEvaluations,
                context.completedRollouts, context.nestedDecisions, context.timer.elapsedMillis());
        recordEstimates(actions, selected, actor);
        return actions.get(chosen).copy();
    }

    /** Evaluate all candidate actions with the specified number of paired batches. */
    private void search(AbstractGameState state, List<AbstractAction> actions, int level, int remaining,
                        int samples, Random random, SearchContext context, Estimates estimates) {
        int actor = state.getCurrentPlayer();
        MCSParams params = context.params;
        double[][] batch = new double[actions.size()][state.getNPlayers()];
        for (int sample = 0; sample < samples; sample++) {
            context.checkStartBatch();
            AbstractGameState shared = params.commonRandomNumbers
                    ? context.determinise(state, actor, random.nextLong()) : null;
            long branchSeed = random.nextLong(), chanceSeed = random.nextLong(), policySeed = random.nextLong();
            for (int a = 0; a < actions.size(); a++) {
                AbstractGameState trajectory;
                Random policyRandom;
                if (shared != null) {
                    trajectory = context.seededCopy(shared, -1, branchSeed);
                    trajectory.getRnd().setSeed(chanceSeed);
                    policyRandom = new Random(policySeed);
                } else {
                    trajectory = context.determinise(state, actor, random.nextLong());
                    trajectory.getRnd().setSeed(random.nextLong());
                    policyRandom = new Random(random.nextLong());
                }
                context.fm.reset();
                context.advance(trajectory, actions.get(a));
                finishRollout(trajectory, actor, level, remaining - 1, policyRandom, context);
                for (int p = 0; p < state.getNPlayers(); p++) {
                    batch[a][p] = context.value(trajectory, p);
                }
                context.completedRollouts++;
            }
            estimates.add(batch);
        }
    }

    /** Follow a lower-level policy without modifying the enclosing sampled future. */
    private void finishRollout(AbstractGameState state, int decisionPlayer, int level, int remaining,
                               Random random, SearchContext context) {
        MCSParams params = context.params;
        for (int step = remaining; step > 0 && state.isNotTerminal(); step--) {
            context.checkTime();
            List<AbstractAction> actions = context.fm.computeAvailableActions(state, params.actionSpace);
            if (actions.isEmpty()) throw new IllegalStateException("No legal action in ongoing MCS rollout");
            int actor = state.getCurrentPlayer();
            boolean ownDecision = actor == decisionPlayer;
            AbstractAction action;
            if (actions.size() == 1) {
                action = actions.getFirst();
            } else if (level + 1 < context.schedule.length && (ownDecision || params.nestOpponents)) {
                context.nestedDecisions++;
                Estimates estimates = new Estimates(actions.size(), state.getNPlayers());
                search(state, actions, level + 1, step, context.schedule[level + 1], random, context, estimates);
                action = actions.get(estimates.best(actor, random, params.randomTieBreak));
            } else {
                action = policyAction(state, actions, ownDecision, random, context);
            }
            context.advance(state, action);
        }
    }

    /** Lightweight policies keep all calls to copy and next visible to the shared budget. */
    private AbstractAction policyAction(AbstractGameState state, List<AbstractAction> actions, boolean ownDecision,
                                        Random random, SearchContext context) {
        MCSParams params = context.params;
        MCSParams.Policy policy = ownDecision ? params.rolloutPolicy : params.opponentPolicy;
        if (policy == MCSParams.Policy.RANDOM) return actions.get(randomIndex(actions.size(), random));

        int actor = state.getCurrentPlayer();
        AbstractGameState view = context.determinise(state, actor, random.nextLong());
        double[] values = new double[actions.size()];
        if (policy == MCSParams.Policy.ACTION_HEURISTIC) {
            IActionHeuristic heuristic = ownDecision ? params.rolloutActionHeuristic : params.opponentActionHeuristic;
            for (int a = 0; a < actions.size(); a++) {
                context.checkTime();
                context.actionEvaluations++;
                values[a] = finite(heuristic.evaluateAction(actions.get(a), view, actions));
            }
        } else {
            long branchSeed = random.nextLong(), chanceSeed = random.nextLong();
            for (int a = 0; a < actions.size(); a++) {
                AbstractGameState branch = context.seededCopy(view, -1, branchSeed);
                branch.getRnd().setSeed(chanceSeed);
                context.advance(branch, actions.get(a));
                values[a] = context.value(branch, actor);
            }
        }
        return actions.get(argmax(values, random, params.randomTieBreak));
    }

    private static double finite(double value) {
        if (!Double.isFinite(value)) throw new IllegalArgumentException("MCS heuristic must return finite values: " + value);
        return value;
    }

    private static int randomIndex(int size, Random random) {
        return (int) (random.nextDouble() * size);
    }

    private static int argmax(double[] values, Random random, boolean randomTieBreak) {
        int best = 0, ties = 1;
        for (int a = 1; a < values.length; a++) {
            if (values[a] > values[best]) {
                best = a;
                ties = 1;
            } else if (values[a] == values[best] && randomTieBreak && randomIndex(++ties, random) == 0) {
                best = a;
            }
        }
        return best;
    }

    private void recordEstimates(List<AbstractAction> actions, Estimates estimates, int actor) {
        Map<AbstractAction, Map<String, Object>> stats = new LinkedHashMap<>();
        for (int a = 0; a < actions.size(); a++) {
            double[] means = estimates.sums[a].clone();
            if (estimates.batches > 0) {
                for (int p = 0; p < means.length; p++) means[p] /= estimates.batches;
            }
            stats.put(actions.get(a), Map.of("visits", estimates.batches,
                    "visitProportion", estimates.batches == 0 ? 0.0 : 1.0 / actions.size(),
                    "nodeValue", means, "meanValue", means[actor]));
        }
        decisionStats = stats;
    }

    @Override
    public Map<AbstractAction, Map<String, Object>> getDecisionStats() { return decisionStats; }

    public SearchStatistics getLastSearchStatistics() { return lastSearch; }

    @Override
    public void setBudget(int budget) { parameters.setParameterValue("budget", budget); }

    @Override
    public int getBudget() { return parameters.budget; }

    @Override
    public IStateHeuristic getStateHeuristic() { return getParameters().heuristic; }

    @Override
    public void setStateHeuristic(IStateHeuristic heuristic) { parameters.setParameterValue("heuristic", heuristic); }

    @Override
    public MCSPlayer copy() {
        MCSPlayer copy = new MCSPlayer((MCSParams) parameters.copy());
        copy.setName(toString());
        if (getForwardModel() != null) copy.setForwardModel(getForwardModel());
        return copy;
    }

    private static final class Estimates {
        final double[][] sums;
        int batches;

        Estimates(int actions, int players) { sums = new double[actions][players]; }

        void add(double[][] batch) {
            for (int a = 0; a < sums.length; a++) {
                for (int p = 0; p < sums[a].length; p++) sums[a][p] += batch[a][p];
            }
            batches++;
        }

        int best(int actor, Random random, boolean randomTieBreak) {
            if (batches == 0) return randomIndex(sums.length, random);
            double[] values = new double[sums.length];
            for (int a = 0; a < sums.length; a++) values[a] = sums[a][actor];
            return argmax(values, random, randomTieBreak);
        }
    }

    /** Every recursive level shares the same budget and counters. */
    private static final class SearchContext {
        final AbstractForwardModel fm;
        final MCSParams params;
        final int[] schedule;
        final ElapsedCpuTimer timer = new ElapsedCpuTimer();
        long fmCalls, copyCalls, stateEvaluations, actionEvaluations, completedRollouts, nestedDecisions;

        SearchContext(AbstractForwardModel fm, MCSParams params) {
            this.fm = fm;
            this.params = params;
            schedule = params.getRolloutsPerLevel();
            timer.setMaxTimeMillis(params.budget);
        }

        void checkTime() {
            if (params.budgetType == PlayerConstants.BUDGET_TIME && timer.remainingTimeMillis() <= params.breakMS)
                throw BudgetExhausted.INSTANCE;
        }

        void checkStartBatch() {
            checkTime();
            if (params.budgetType == PlayerConstants.BUDGET_ITERATIONS && params.budget == 0)
                throw BudgetExhausted.INSTANCE;
            checkCopyBudget();
            checkFMBudget();
        }

        private void checkCopyBudget() {
            if ((params.budgetType == PlayerConstants.BUDGET_COPY_CALLS && copyCalls >= params.budget) ||
                    (params.budgetType == PlayerConstants.BUDGET_FMANDCOPY_CALLS && fmCalls + copyCalls >= params.budget))
                throw BudgetExhausted.INSTANCE;
        }

        private void checkFMBudget() {
            if ((params.budgetType == PlayerConstants.BUDGET_FM_CALLS && fmCalls >= params.budget) ||
                    (params.budgetType == PlayerConstants.BUDGET_FMANDCOPY_CALLS && fmCalls + copyCalls >= params.budget))
                throw BudgetExhausted.INSTANCE;
        }

        AbstractGameState copyObservation(AbstractGameState state) {
            checkTime();
            checkCopyBudget();
            copyCalls++;
            return state.copy();
        }

        AbstractGameState seededCopy(AbstractGameState state, int perspective, long seed) {
            checkTime();
            checkCopyBudget();
            copyCalls++;
            return state.copy(perspective, seed);
        }

        AbstractGameState determinise(AbstractGameState state, int actor, long seed) {
            return seededCopy(state, state.getCoreGameParameters().partialObservable ? actor : -1, seed);
        }

        void advance(AbstractGameState state, AbstractAction action) {
            checkTime();
            checkFMBudget();
            fmCalls++;
            fm.next(state, action.copy());
        }

        double value(AbstractGameState state, int player) {
            checkTime();
            stateEvaluations++;
            return finite(params.heuristic.evaluateState(state, player));
        }
    }

    private static final class BudgetExhausted extends RuntimeException {
        static final BudgetExhausted INSTANCE = new BudgetExhausted();
        private BudgetExhausted() { super(null, null, false, false); }
    }
}
