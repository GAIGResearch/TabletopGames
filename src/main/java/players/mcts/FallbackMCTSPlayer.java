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
 * An MCTSPlayer that first runs a second, and much cheaper, MCTSPlayer (the fallback). The decision of the fallback is
 * used if the main search does not have time to try every action.
 * This is most useful with nested search, for which a single iteration can use most of the budget.
 * <p>
 * To use this set the parameters of the main search in MCTSParams as normal, plus:
 * - instantiationClass : players.mcts.FallbackMCTSPlayer
 * - fallbackAgent : the MCTSParams of the fallback (or the name of a JSON file that contains them)
 * <p>
 * Both searches share the budget of the main search. The fallback also has its own budget, and this
 * (or samplesPerAction) should be set to use only a small part of the total.
 * If the main search uses BUDGET_ITERATIONS, then the budget cannot be shared, and the fallback is not run.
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
        if (params.numDeterminizations > 1)
            throw new IllegalArgumentException("fallbackAgent cannot be used with numDeterminizations > 1, as each tree then has its own budget");
        if (!(params.fallbackAgent.instantiate() instanceof MCTSPlayer mctsPlayer))
            throw new IllegalArgumentException("fallbackAgent must be an MCTSPlayer, so that its work is counted against the budget");
        fallback = mctsPlayer;
        // both have to choose between the same actions
        fallback.getParameters().actionSpace = params.actionSpace;
    }

    @Override
    protected AbstractAction search(AbstractGameState gameState, List<AbstractAction> actions) {
        usedFallback = false;
        if (getParameters().budgetType == PlayerConstants.BUDGET_ITERATIONS)
            return super.search(gameState, actions);

        fallback.getRnd().setSeed(rnd.nextLong());
        AbstractAction fallbackAction = fallback.getNestedAction(gameState, actions, getSearchBudget(), getForwardModel());
        AbstractAction mainAction = super.search(gameState, actions);

        // We do not check that every action has been tried, as with progressive widening (for example) some may never be
        SingleTreeNode mainRoot = root instanceof MultiTreeNode multiRoot ? multiRoot.getRoot(multiRoot.decisionPlayer) : root;
        if (mainRoot.getVisits() >= actions.size())
            return mainAction;
        usedFallback = true;
        lastAction = Pair.of(gameState.getCurrentPlayer(), fallbackAction);
        return fallbackAction.copy();
    }

    /** True if the last decision was made by the fallback */
    public boolean usedFallback() {
        return usedFallback;
    }

    public MCTSPlayer getFallback() {
        return fallback;
    }

    // The statistics are from whichever search made the decision. getRoot() is always from the main search.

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
