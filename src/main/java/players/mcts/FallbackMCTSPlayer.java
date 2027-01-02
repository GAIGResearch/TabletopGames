package players.mcts;

import core.AbstractForwardModel;
import core.AbstractGameState;
import core.actions.AbstractAction;
import evaluation.metrics.Event;
import players.PlayerConstants;
import utilities.Pair;

import java.util.List;
import java.util.Map;

/**
 * Runs a second MCTSPlayer (MCTSParams.fallbackAgent) before the main search, and uses its decision if the main search
 * does not have time to try every action. This is most useful with nested search, for which a single iteration can use
 * most of the budget.
 * <p>
 * The budget is shared by both searches, so the fallback should be configured to use only a small part of it.
 */
public class FallbackMCTSPlayer extends MCTSPlayer {

    private final MCTSPlayer fallback;
    private boolean usedFallback;

    public FallbackMCTSPlayer(MCTSParams params) {
        this(params, "FallbackMCTSPlayer");
    }

    public FallbackMCTSPlayer(MCTSParams params, String name) {
        super(params, name);
        if (params.fallbackAgent == null)
            throw new IllegalArgumentException("FallbackMCTSPlayer requires the fallbackAgent parameter");
        if (params.usesForest())
            throw new IllegalArgumentException("fallbackAgent cannot be used with numDeterminizations > 1 (unless information is Information_Set), as each tree then has its own budget");
        if (!(params.fallbackAgent.instantiate() instanceof MCTSPlayer mctsPlayer))
            throw new IllegalArgumentException("fallbackAgent must be an MCTSPlayer, so that its work is counted against the budget");
        fallback = mctsPlayer;
        // the fallback must have the same actions available as the main search
        fallback.getParameters().actionSpace = params.actionSpace;
    }

    @Override
    protected AbstractAction search(AbstractGameState gameState, List<AbstractAction> actions) {
        usedFallback = false;
        // a budget of iterations cannot be shared, so in this case we do not run the fallback
        if (getParameters().budgetType == PlayerConstants.BUDGET_ITERATIONS)
            return super.search(gameState, actions);

        fallback.getRnd().setSeed(rnd.nextLong());
        AbstractAction fallbackAction = fallback.getNestedAction(gameState, actions, getSearchBudget(), getForwardModel());
        AbstractAction mainAction = super.search(gameState, actions);

        // Some actions may never be tried, for example with progressive widening. So we check that there have been enough
        // visits to try every action
        SingleTreeNode mainRoot = root instanceof MultiTreeNode multiRoot ? multiRoot.getRoot(multiRoot.decisionPlayer) : root;
        if (mainRoot.getVisits() >= actions.size())
            return mainAction;
        usedFallback = true;
        lastAction = Pair.of(gameState.getCurrentPlayer(), fallbackAction);
        return fallbackAction.copy();
    }

    public boolean usedFallback() {
        return usedFallback;
    }

    public MCTSPlayer getFallback() {
        return fallback;
    }

    // These statistics are from the search that made the decision. getRoot() is always the root of the main search.

    @Override
    public Map<AbstractAction, Map<String, Object>> getDecisionStats() {
        return usedFallback ? fallback.getDecisionStats() : super.getDecisionStats();
    }

    @Override
    public double[] getSoftmaxPolicy(List<AbstractAction> possibleActions, double temperature) {
        return usedFallback ? fallback.getSoftmaxPolicy(possibleActions, temperature) : super.getSoftmaxPolicy(possibleActions, temperature);
    }

    @Override
    public double getValue(AbstractAction action) {
        return usedFallback ? fallback.getValue(action) : super.getValue(action);
    }

    @Override
    public double getVisitProportion(AbstractAction action) {
        return usedFallback ? fallback.getVisitProportion(action) : super.getVisitProportion(action);
    }

    @Override
    public int getVisits(AbstractAction action) {
        return usedFallback ? fallback.getVisits(action) : super.getVisits(action);
    }

    @Override
    public int getRootVisits() {
        return usedFallback ? fallback.getRootVisits() : super.getRootVisits();
    }

    @Override
    public void initializePlayer(AbstractGameState state) {
        super.initializePlayer(state);
        usedFallback = false;
        fallback.setPlayerID(getPlayerID());
        fallback.initializePlayer(state);
    }

    @Override
    public void finalizePlayer(AbstractGameState state) {
        super.finalizePlayer(state);
        fallback.finalizePlayer(state);
    }

    @Override
    public void registerUpdatedObservation(AbstractGameState gameState) {
        super.registerUpdatedObservation(gameState);
        usedFallback = false;
        fallback.registerUpdatedObservation(gameState);
    }

    @Override
    public void onEvent(Event event) {
        super.onEvent(event);
        fallback.onEvent(event);
    }

    @Override
    public void setForwardModel(AbstractForwardModel model) {
        super.setForwardModel(model);
        fallback.setForwardModel(model);
    }

    @Override
    public FallbackMCTSPlayer copy() {
        FallbackMCTSPlayer retValue = new FallbackMCTSPlayer((MCTSParams) getParameters().copy(), toString());
        if (getForwardModel() != null)
            retValue.setForwardModel(getForwardModel());
        return retValue;
    }
}
