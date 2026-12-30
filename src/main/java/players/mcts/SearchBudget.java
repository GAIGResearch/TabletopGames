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
 * With a clock budget there is no limit until the time manager sets one for the decision.
 */
class SearchBudget {

    // the most that ElapsedCpuTimer can hold (in nanoseconds)
    private static final long UNLIMITED_MILLIS = Long.MAX_VALUE / 1_000_000;

    private final SearchBudget parent;
    private final PlayerConstants type;
    private final long limit;
    private final int breakMS;
    private final ElapsedCpuTimer timer = new ElapsedCpuTimer();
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
        timer.setMaxTimeMillis(type.isClock() ? UNLIMITED_MILLIS : type == PlayerConstants.BUDGET_TIME ? limit : 0);
    }

    /**
     * A budget with no limit, to record the total work of several searches
     */
    static SearchBudget aggregate(SearchBudget parent) {
        return new SearchBudget(BUDGET_ITERATIONS, Long.MAX_VALUE, 0, parent);
    }

    /**
     * For a clock budget: the time left for this decision, from now
     */
    void setRemainingMillis(long millis) {
        timer.setMaxTimeMillis(timer.elapsedMillis() + millis);
    }

    void extendMillis(long millis) {
        setRemainingMillis(timer.remainingTimeMillis() + millis);
    }

    long remainingNanos() {
        return timer.remainingTimeNanos();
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
     * @param iterations  the number of iterations completed
     * @param searchTimer the time taken by these iterations (excluding initialisation)
     */
    boolean isFinished(int iterations, ElapsedCpuTimer searchTimer) {
        boolean finished = switch (type) {
            case BUDGET_ITERATIONS -> iterations >= limit;
            case BUDGET_TIME, BUDGET_GAME_SECONDS, BUDGET_ROUND_SECONDS -> {
                double meanTime = (double) searchTimer.elapsedMillis() / iterations;
                yield outOfTime() || timer.remainingTimeMillis() <= 2 * meanTime;
            }
            case BUDGET_FM_CALLS, BUDGET_COPY_CALLS, BUDGET_FMANDCOPY_CALLS -> outOfCalls() || iterations > limit;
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
        return (type == PlayerConstants.BUDGET_TIME || type.isClock()) && timer.remainingTimeMillis() <= breakMS;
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
