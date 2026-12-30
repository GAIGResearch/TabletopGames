package players.mcts;

import players.PlayerConstants;
import utilities.ElapsedCpuTimer;

import static players.PlayerConstants.BUDGET_ITERATIONS;

/**
 * The budget for a single MCTS decision, and the work done so far against it.
 * <p>
 * If an MCTSPlayer is used as the rollout policy or opponent model of another, then the budget for each of its
 * decisions has the budget of the enclosing search as its parent. Its work counts against both.
 * <p>
 * A search always completes at least one iteration, and may exceed its budget by part of an iteration.
 * <p>
 * With a clock budget, MCTSTimeManager decides the time for each decision (see ofMillis()).
 */
class SearchBudget {

    private final SearchBudget parent;
    private final PlayerConstants type;
    private long limit;  // milliseconds, iterations or calls
    private final int breakMS;
    private final ElapsedCpuTimer timer = new ElapsedCpuTimer();
    private long iterationsStart;  // on the timer, in nanoseconds
    private int fmCalls, copyCalls;
    private int nestedDecisions, nestedFallbacks;

    /**
     * @param parent the budget of the enclosing search, or null if there is none
     */
    SearchBudget(MCTSParams params, SearchBudget parent) {
        this(params.budgetType, params.budget, params.breakMS, parent);
    }

    private SearchBudget(PlayerConstants type, long limit, int breakMS, SearchBudget parent) {
        this.type = type;
        this.limit = limit;
        this.breakMS = breakMS;
        this.parent = parent;
        timer.setMaxTimeMillis(type == PlayerConstants.BUDGET_TIME ? limit : 0);
    }

    /**
     * A budget with no limit, to record the total work of several searches
     */
    static SearchBudget aggregate(SearchBudget parent) {
        return new SearchBudget(BUDGET_ITERATIONS, Long.MAX_VALUE, 0, parent);
    }

    /**
     * A budget of the given time from now
     */
    static SearchBudget ofMillis(long millis, int breakMS, SearchBudget parent) {
        return new SearchBudget(PlayerConstants.BUDGET_TIME, millis, breakMS, parent);
    }

    /**
     * Only for a budget of time
     */
    void extendMillis(long millis) {
        limit += millis;
        timer.setMaxTimeMillis(limit);
    }

    /**
     * Called when initialisation is complete
     */
    void startIterations() {
        iterationsStart = timer.elapsed();
    }

    /**
     * @return the time since startIterations()
     */
    long searchMillis() {
        return (timer.elapsed() - iterationsStart) / 1_000_000;
    }

    /**
     * Only for a budget of time. This is estimated from the rate so far.
     */
    double estimatedRemainingIterations(int iterations) {
        long elapsed = timer.elapsed() - iterationsStart;
        return elapsed <= 0 ? Double.POSITIVE_INFINITY
                : iterations * (double) Math.max(0, timer.remainingTimeNanos()) / elapsed;
    }

    void recordFMCall() {
        for (SearchBudget b = this; b != null; b = b.parent) b.fmCalls++;
    }

    void recordCopy() {
        for (SearchBudget b = this; b != null; b = b.parent) b.copyCalls++;
    }

    /**
     * @param fallback true if a random action was used because the budget was exhausted
     */
    void recordNestedDecision(boolean fallback) {
        for (SearchBudget b = this; b != null; b = b.parent) {
            if (fallback) b.nestedFallbacks++;
            else b.nestedDecisions++;
        }
    }

    /**
     * @param iterations the number of iterations completed
     */
    boolean isFinished(int iterations) {
        boolean finished = switch (type) {
            case BUDGET_ITERATIONS -> iterations >= limit;
            case BUDGET_TIME -> {
                double meanTime = (double) searchMillis() / iterations;
                yield outOfTime() || timer.remainingTimeMillis() <= 2 * meanTime;
            }
            case BUDGET_FM_CALLS, BUDGET_COPY_CALLS, BUDGET_FMANDCOPY_CALLS -> outOfCalls() || iterations > limit;
            case BUDGET_GAME_SECONDS, BUDGET_ROUND_SECONDS ->
                    throw new AssertionError("A clock budget needs a time from MCTSTimeManager for each decision");
            // in normal running this will have been allocated when the iteration started and BUDGET_TIME set
        };
        return finished || (parent != null && parent.isExhausted());
    }

    /**
     * This search, or an enclosing one, has no time or calls left. Iteration budgets are ignored.
     */
    boolean isExhausted() {
        for (SearchBudget b = this; b != null; b = b.parent)
            if (b.outOfTime() || b.outOfCalls()) return true;
        return false;
    }

    private boolean outOfTime() {
        return type == PlayerConstants.BUDGET_TIME && timer.remainingTimeMillis() <= breakMS;
    }

    private boolean outOfCalls() {
        return switch (type) {
            case BUDGET_FM_CALLS -> fmCalls > limit;
            case BUDGET_COPY_CALLS -> copyCalls > limit;
            case BUDGET_FMANDCOPY_CALLS -> (long) fmCalls + copyCalls > limit;
            case BUDGET_TIME, BUDGET_GAME_SECONDS, BUDGET_ROUND_SECONDS, BUDGET_ITERATIONS -> false;
        };
    }

    boolean isNested() {
        return parent != null;
    }

    int getFMCalls() {
        return fmCalls;
    }

    int getCopyCalls() {
        return copyCalls;
    }

    int getNestedDecisions() {
        return nestedDecisions;
    }

    int getNestedFallbacks() {
        return nestedFallbacks;
    }
}
