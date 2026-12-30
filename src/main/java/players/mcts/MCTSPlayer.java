package players.mcts;

import core.AbstractForwardModel;
import core.AbstractGameState;
import core.AbstractPlayer;
import core.actions.AbstractAction;
import evaluation.listeners.IGameListener;
import core.interfaces.IStateHeuristic;
import evaluation.metrics.Event;
import llm.IHasStateHeuristic;
import players.IAnyTimePlayer;
import utilities.Pair;
import utilities.Utils;

import java.util.*;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import static java.util.stream.Collectors.toSet;
import static players.mcts.MCTSEnums.OpponentTreePolicy.*;
import static players.mcts.MCTSEnums.OpponentTreePolicy.MultiTree;
import static players.mcts.MCTSEnums.SelectionPolicy.ROBUST;
import static players.mcts.MCTSEnums.SelectionPolicy.SIMPLE;
import static players.mcts.MCTSEnums.TreePolicy.RegretMatching;
import static utilities.Utils.*;

public class MCTSPlayer extends AbstractPlayer implements IAnyTimePlayer, IHasStateHeuristic {

    // Heuristics used for the agent
    protected boolean debug = false;
    protected SingleTreeNode root;
    // the budget for the current decision
    private SearchBudget searchBudget;
    // the budget of the MCTS search that is using this player as a policy (or null if there is none)
    private SearchBudget enclosingBudget;
    protected Pair<Integer, AbstractAction> lastAction;
    List<Map<Object, Pair<Integer, Double>>> MASTStats;
    protected Map<Object, Integer> oldGraphKeys = new HashMap<>();
    protected List<Object> recentlyRemovedKeys = new ArrayList<>();
    // null unless the parameters use time management
    protected MCTSTimeManager timeManager;
    // the game tick of the last search (-1 before the first search of a game)
    protected int lastSearchTick = -1;
    public MCTSPlayer() {
        this(new MCTSParams());
    }

    public MCTSPlayer(MCTSParams params) {
        this(params, "MCTSPlayer");
    }

    public MCTSPlayer(MCTSParams params, String name) {
        super(params, name);
        rnd = new Random(parameters.getRandomSeed());
        considerSingletonActions = true;
    }

    @Override
    public MCTSParams getParameters() {
        return (MCTSParams) parameters;
    }

    @Override
    public void initializePlayer(AbstractGameState state) {
        if (getParameters().resetSeedEachGame) {
            rnd = new Random(parameters.getRandomSeed());
            getParameters().rolloutPolicy = null;
            getParameters().getRolloutStrategy();
            getParameters().opponentModel = null;  // this will force reconstruction from random seed
            getParameters().getOpponentModel();
            //       System.out.println("Resetting seed for MCTS player to " + params.getRandomSeed());
        }
        if (getParameters().actionHeuristic instanceof AbstractPlayer)
            ((AbstractPlayer) getParameters().actionHeuristic).initializePlayer(state);
        MASTStats = null;
        root = null;
        oldGraphKeys = new HashMap<>();
        getParameters().getRolloutStrategy().initializePlayer(state);
        getParameters().getOpponentModel().initializePlayer(state);
        if (getTimeManager() != null)
            timeManager.newGame(state);
        lastSearchTick = -1;
        super.initializePlayer(state);
    }

    /**
     * This is intended mostly for debugging purposes. It allows the user to provide a Node
     * factory that specifies the node class, and can have relevant tests/hooks inserted; for
     * example to run a check after each MCTS iteration
     */
    protected Supplier<? extends SingleTreeNode> getFactory() {
        return () -> {
            if (getParameters().opponentTreePolicy == OMA || getParameters().opponentTreePolicy == OMA_All)
                return new OMATreeNode();
            else if (getParameters().opponentTreePolicy == MCGS || getParameters().opponentTreePolicy == MCGSSelfOnly)
                return new MCGSNode();
            else
                return new SingleTreeNode();
        };
    }

    @Override
    public void registerUpdatedObservation(AbstractGameState gameState) {
        super.registerUpdatedObservation(gameState);
        if (!getParameters().reuseTree) {
            root = null;
        }
    }

    protected MultiTreeNode newMultiTreeRootNode(AbstractGameState state) {
        // We need to update each of the individual player root nodes independently
        MultiTreeNode mtRoot = (MultiTreeNode) this.root;
        // We retain this, but update the root nodes
        // We could have run through the history once...but more robust to do this once per player
        // and reuse the code for SelfOnly
        SingleTreeNode[] newRoots = new SingleTreeNode[state.getNPlayers()];

        for (int p = 0; p < state.getNPlayers(); p++) {
            SingleTreeNode oldRoot = mtRoot.roots[p];
            if (oldRoot == null)
                continue;
            if (debug)
                System.out.println("\tBacktracking for player " + mtRoot.roots[p].decisionPlayer);
            newRoots[p] = backtrack(mtRoot.roots[p], state);
            if (newRoots[p] != null) {
                // here we do not fully rootify as that would set the turnOwner and currentPlayer
                // to the decision player, which we want to avoid
                newRoots[p].budget = searchBudget;
                newRoots[p].rootify(oldRoot, null);
                newRoots[p].resetDepth(newRoots[p]);
                newRoots[p].state = state.copy();
                searchBudget.recordCopy();
            }
        }
        mtRoot.roots = newRoots;
        mtRoot.budget = searchBudget;
        mtRoot.state = state.copy();
        searchBudget.recordCopy();
        return mtRoot;
    }

    protected SingleTreeNode newRootNode(AbstractGameState gameState) {
        MCTSParams params = getParameters();
        recentlyRemovedKeys.clear();
        if (params.reuseTree && (params.opponentTreePolicy == MCGS || params.opponentTreePolicy == MCGSSelfOnly)) {
            // In this case we remove any nodes from the graph that were not present before the last action was taken
            MCGSNode mcgsRoot = (MCGSNode) root;
            for (Object key : oldGraphKeys.keySet()) {
                int oldVisits = oldGraphKeys.get(key);
                MCGSNode node = mcgsRoot.getTranspositionMap().get(key);
                if (node != null) { // it might have been removed for having a negative depth
                    int newVisits = node.nVisits;
                    if (newVisits == oldVisits) {
                        // no change, so remove
                        mcgsRoot.getTranspositionMap().remove(key);
                        recentlyRemovedKeys.add(key);
                    } else if (newVisits < oldVisits) {
                        throw new AssertionError("Unexpectedly fewer visits to a state than before");
                    }
                }
            }
            // then reset the old keys
            if (mcgsRoot == null) {
                oldGraphKeys = new HashMap<>();
                return null;
            }

            oldGraphKeys = mcgsRoot.getTranspositionMap().entrySet().stream()
                    .collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().nVisits));
            // we create the root node as we would have done normally; and then override the transposition map
            MCGSNode retValue = ((MCGSNode) root).getTranspositionMap().get(params.MCGSStateKey.getKey(gameState));
            if (retValue == null) {
                // have left graph; start from scratch
                oldGraphKeys = new HashMap<>();
                return null;
            }
        //    int oldDepth = retValue.depth;
            retValue.setTranspositionMap(mcgsRoot.getTranspositionMap());
            retValue.budget = searchBudget;
            retValue.rootify(root, gameState);
      //      retValue.depth = oldDepth;
            return retValue;
        }

        // Now for standard open loop processing
        SingleTreeNode newRoot = null;
        if (params.reuseTree && root != null && params.decoupled && gameState.getCurrentSimultaneousPlayers().size() > 1) {
            // Tree reuse across a simultaneous turn is not yet supported with decoupled search
            root = null;
        }
        if (params.reuseTree && root != null) {
            // we see if we can reuse the tree
            // We need to look at all actions taken since our last action
            if (debug)
                System.out.println("Backtracking for " + lastAction + " by " + gameState.getCurrentPlayer());

            if (params.opponentTreePolicy == MultiTree)
                return newMultiTreeRootNode(gameState);

            newRoot = backtrack(root, gameState);

            if (root == newRoot)
                throw new AssertionError("Root node should not be the same as the new root node");
            if (debug && newRoot == null)
                System.out.println("No matching node found");
        }
        // at this stage we should have moved down the tree to get to the correct node
        // based on the actions taken in the game since our last decision
        // The node we have reached should be the new root node
        if (newRoot != null) {
            if (debug)
                System.out.println("Matching node found");
            if (newRoot.turnOwner != gameState.getCurrentPlayer() || newRoot.decisionPlayer != gameState.getCurrentPlayer()) {
                throw new AssertionError("Current player does not match decision player in tree");
                // if this is a problem, we can just set newRoot = null;
            }
            // We need to make the new root the root of the tree
            // We need to remove the parent link from the new root
            //   newRoot.instantiate(null, null, gameState);
            newRoot.budget = searchBudget;
            newRoot.rootify(root, gameState);
        }
        return newRoot;
    }

    protected SingleTreeNode backtrack(SingleTreeNode startingRoot, AbstractGameState gameState) {
        List<Pair<Integer, AbstractAction>> history = gameState.getHistory();
        Pair<Integer, AbstractAction> lastExpected = lastAction;
        MCTSParams params = getParameters();
        boolean selfOnly = params.opponentTreePolicy == SelfOnly || params.opponentTreePolicy == MultiTree;
        SingleTreeNode newRoot = startingRoot;
        int rootPlayer = startingRoot.decisionPlayer;
        boolean foundPointInHistory = false;
        for (int backwardLoop = history.size() - 1; backwardLoop >= 0; backwardLoop--) {
            if (history.get(backwardLoop).equals(lastExpected)) {
                // We can reuse the tree from this point
                // We now work forward through the actions
                foundPointInHistory = true;
                if (debug)
                    System.out.println("Matching action found at " + backwardLoop + " of " + history.size() + " - tracking forward");
                for (int forwardLoop = backwardLoop; forwardLoop < history.size(); forwardLoop++) {
                    if (selfOnly && history.get(forwardLoop).a != rootPlayer)
                        continue; // we only care about our actions
                    AbstractAction action = history.get(forwardLoop).b;
                    int nextActionPlayer = forwardLoop < history.size() - 1 ? history.get(forwardLoop + 1).a : gameState.getCurrentPlayer();
                    // then make sure that we have a transition for this player and this action
                    // If we are SelfOnly, then we only store our actions in the tree
                    nextActionPlayer = selfOnly ? rootPlayer : nextActionPlayer;
                    if (debug)
                        System.out.println("\tAction: " + action.toString() + "\t Next Player: " + nextActionPlayer);
                    if (newRoot.children != null && newRoot.children.get(action) != null)
                        newRoot = newRoot.children.get(action)[nextActionPlayer];
                    else
                        newRoot = null;
                    if (newRoot == null)
                        break;
                }
                break;
            }
        }
        if (!foundPointInHistory) {
            String message = String.format("Agent: %s, P%d unable to find matching action in history : %s%n\t\t%b:%s%d%n%s", this, rootPlayer, lastExpected,
                    params.reuseTree, params.opponentTreePolicy, params.maxTreeDepth,
                    history.reversed().stream().limit(20).map(p -> String.format("%d:%s", p.a, p.b)).collect(Collectors.joining("\n\t\t")));
            System.out.println(message);
            throw new AssertionError(message);
        }
        if (debug)
            System.out.println("\tBacktracking complete : " + (newRoot == null ? "no matching node found" : "node found"));
        return newRoot;
    }

    protected void createRootNode(AbstractGameState gameState, List<AbstractAction> actions) {
        SingleTreeNode newRoot = enclosingBudget == null ? newRootNode(gameState) : null;
        if (newRoot == null) {
            if (getParameters().opponentTreePolicy == MultiTree)
                root = new MultiTreeNode(this, gameState, rnd);
            else {
                if(getParameters().numDeterminizations > 1)
                {
                    root = new ForestNode(this, gameState, rnd);
                }
                else if (getParameters().commonRandomNumbers) {
                    root = new CRNRootNode(this, gameState, rnd, actions);
                }
                else {
                    root = SingleTreeNode.createRootNode(this, gameState, rnd, getFactory());
                }
            }
        } else {
            root = newRoot;
        }
        if (MASTStats != null && getParameters().MASTGamma > 0.0)
            root.MASTStatistics = MASTStats.stream()
                    .map(m -> Utils.decay(m, getParameters().MASTGamma))
                    .collect(Collectors.toList());

        if (getParameters().getRolloutStrategy() instanceof IMASTUser) {
            ((IMASTUser) getParameters().getRolloutStrategy()).setMASTStats(root.MASTStatistics);
        }
        if (getParameters().getOpponentModel() instanceof IMASTUser) {
            ((IMASTUser) getParameters().getOpponentModel()).setMASTStats(root.MASTStatistics);
        }
        if (getParameters().actionHeuristic instanceof IMASTUser) {
            ((IMASTUser) getParameters().actionHeuristic).setMASTStats(root.MASTStatistics);
        }
    }

    SearchBudget getSearchBudget() {
        // this is null if a root node is created directly, without calling _getAction()
        return searchBudget == null ? new SearchBudget(getParameters(), enclosingBudget) : searchBudget;
    }

    /**
     * Take a decision as the rollout policy or opponent model of another MCTSPlayer
     */
    AbstractAction getNestedAction(AbstractGameState observation, List<AbstractAction> actions,
                                   SearchBudget enclosing, AbstractForwardModel model) {
        int previousPlayer = getPlayerID();
        enclosingBudget = enclosing;
        setPlayerID(observation.getCurrentPlayer());
        MASTStats = null;
        try {
            setForwardModel(model);
            AbstractAction chosen = getAction(observation, actions);
            return actions.contains(chosen) ? chosen : actions.get(rnd.nextInt(actions.size())).copy();
        } finally {
            enclosingBudget = null;
            setPlayerID(previousPlayer);
        }
    }

    private void validateSearchOptions() {
        MCTSParams p = getParameters();
        if (p.samplesPerAction < 0) throw new IllegalArgumentException("samplesPerAction must be non-negative");
        if (p.commonRandomNumbers && (p.information == MCTSEnums.Information.Closed_Loop
                || p.decoupled || p.numDeterminizations > 1 || p.reuseTree || p.initialiseVisits > 0
                || p.progressiveWideningConstant > 0
                || (p.opponentTreePolicy != MCTSEnums.OpponentTreePolicy.OneTree
                    && p.opponentTreePolicy != MCTSEnums.OpponentTreePolicy.SelfOnly)
                || p.treePolicy == MCTSEnums.TreePolicy.EXP3 || p.treePolicy == MCTSEnums.TreePolicy.RegretMatching)) {
            throw new IllegalArgumentException("Common random numbers require a fresh sequential OneTree or SelfOnly open/information-set search without progressive widening, seeded visits or EXP3/regret matching");
        }
    }

    @Override
    public AbstractAction _getAction(AbstractGameState gameState, List<AbstractAction> actions) {
        // Search for best action from the root
        if (actions.size() == 1)
            return actions.getFirst();  // take the only action available
        validateSearchOptions();
        MCTSTimeManager tm = getTimeManager();
        if (tm != null) {
            tm.startDecision(gameState);
            searchBudget = SearchBudget.ofMillis(tm.plannedMillis(), getParameters().breakMS, enclosingBudget);
            AbstractAction chosen = search(gameState, actions);
            tm.endDecision(root.timeTaken);
            return chosen;
        }
        // each tree in a forest has its own budget
        boolean forest = getParameters().numDeterminizations > 1 && getParameters().opponentTreePolicy != MultiTree;
        searchBudget = forest ? SearchBudget.aggregate(enclosingBudget) : new SearchBudget(getParameters(), enclosingBudget);
        return search(gameState, actions);
    }

    /**
     * Also sets lastAction to the action chosen
     */
    protected AbstractAction search(AbstractGameState gameState, List<AbstractAction> actions) {
        long currentTimeNano = System.nanoTime();
        // creating the root node also sets the Forward Model (and wraps it in any decorators)
        createRootNode(gameState, actions);
        long timeTaken = System.nanoTime() - currentTimeNano;

        root.timeManager = getTimeManager();
        root.mctsSearch(timeTaken / 1000000);
        lastSearchTick = gameState.getGameTick();

        if (getParameters().actionHeuristic instanceof ITreeProcessor)
            ((ITreeProcessor) getParameters().actionHeuristic).process(root);
        if (getParameters().getRolloutStrategy() instanceof ITreeProcessor)
            ((ITreeProcessor) getParameters().getRolloutStrategy()).process(root);
        if (getParameters().heuristic instanceof ITreeProcessor)
            ((ITreeProcessor) getParameters().heuristic).process(root);
        if (getParameters().getOpponentModel() instanceof ITreeProcessor)
            ((ITreeProcessor) getParameters().getOpponentModel()).process(root);

        if (debug) {
            if (getParameters().opponentTreePolicy == MultiTree)
                System.out.println(((MultiTreeNode) root).getRoot(gameState.getCurrentPlayer()));
            else
                System.out.println(root);
        }
        MASTStats = root.MASTStatistics;

        checkRootChildCount(root, actions, gameState);
        lastAction = Pair.of(gameState.getCurrentPlayer(), root.bestAction());
        return lastAction.b.copy();
    }

    /**
     * Get softmax policy of possible actions based on n_visits
     * @param possibleActions
     * @param temperature
     * @return
     */
    public double[] getSoftmaxPolicy(List<AbstractAction> possibleActions, double temperature) {
        double[] policy = new double[possibleActions.size()];
        Arrays.fill(policy, 0);
        SingleTreeNode currentRoot = root;
        if (root instanceof MultiTreeNode multiRoot) {
            currentRoot = multiRoot.getRoot(multiRoot.decisionPlayer);
        }
        for (int i = 0; i < possibleActions.size(); i++) {
            AbstractAction a = possibleActions.get(i);
            if (currentRoot.getActionValues().containsKey(a)) {
                policy[i] = currentRoot.getActionValues().get(a).nVisits;
            }
        }
        // SoftMax
        policy = exponentiatePotentials(policy, temperature);
        return pdf(policy);
    }

    // ONLY USE FOR IF A NESTED MCTSPlayer IN ANOTHER AbstractPlayer WHO DOES NOT ALWAYS RETURN THE MOVE CHOSEN BY MCTSPlayer
    public void setLastAction(AbstractAction action) {
        lastAction.b = action.copy();
    }

    /**
     * Sanity check on the tree after a search. The root player's own actions at the root are fixed,
     * so a fresh tree should have more children than that action count at a sequential root, or
     * than the product of the acting players' action counts at a multi-actor root, where the
     * children are joint actions. We add a tolerance of 3x to account for differences between open loop states.
     * Not applied under MCGS (transpositions) or tree reuse (the root was not built from this state).
     */
    protected void checkRootChildCount(SingleTreeNode root, List<AbstractAction> actions, AbstractGameState gameState) {
        if (root instanceof MCGSNode || getParameters().reuseTree)
            return;
        // The check on action space size runs only when this player's action space differs from the game's.
        if (getParameters().actionSpace.equals(gameState.getCoreGameParameters().actionSpace))
            return;
        int expectedBound = 3 * (root.isMultiActor() ? root.jointActionSpaceSize() : actions.size());
        if (expectedBound < 0) expectedBound = Integer.MAX_VALUE;  // to catch the rare case of overflow
        if (root.children.size() > expectedBound)
            throw new AssertionError(String.format("Unexpectedly large number of children: %d with action size of %d%s",
                    root.children.size(), expectedBound,
                    root.isMultiActor() ? " (joint actions over players " + root.getActingPlayers() + ")" : ""));
    }

    @Override
    public void overrideAction(AbstractAction originalAction, AbstractAction override) {
        if (!lastAction.b.equals(originalAction)) {
            throw new IllegalArgumentException("Original action does not match the last action taken" + lastAction.b + " vs " + originalAction);
        }
        lastAction = Pair.of(lastAction.a, override.copy());
    }

    public double getValue(AbstractAction action) {
        return root.getValue(action);
    }
    // Proportion of visits - this does not take account of nValidVisits (which would be especially important away from root node)
    public double getVisitProportion(AbstractAction action) {
        return root.actionVisits(action) / (double) root.getVisits();
    }
    public int getVisits(AbstractAction action) {
        return root.actionVisits(action);
    }
    public int getRootVisits() {
        return root.getVisits();
    }
    public SingleTreeNode getRoot() {
        return root;
    }

    /**
     * Created on first use, if the budget is a clock (otherwise null)
     */
    public MCTSTimeManager getTimeManager() {
        if (timeManager == null && getParameters().budgetType.isClock()) {
            timeManager = new MCTSTimeManager(getParameters());
        }
        return timeManager;
    }

    @Override
    public void finalizePlayer(AbstractGameState state) {
        getParameters().getRolloutStrategy().onEvent(Event.createEvent(Event.GameEvent.GAME_OVER, state));
        getParameters().getOpponentModel().onEvent(Event.createEvent(Event.GameEvent.GAME_OVER, state));
        if (getParameters().heuristic instanceof IGameListener)
            ((IGameListener) getParameters().heuristic).onEvent(Event.createEvent(Event.GameEvent.GAME_OVER, state));
        if (getParameters().actionHeuristic instanceof IGameListener)
            ((IGameListener) getParameters().actionHeuristic).onEvent(Event.createEvent(Event.GameEvent.GAME_OVER, state));

    }

    @Override
    public MCTSPlayer copy() {
        MCTSPlayer retValue = new MCTSPlayer((MCTSParams) getParameters().copy(), toString());
        if (getForwardModel() != null)
            retValue.setForwardModel(getForwardModel());
        return retValue;
    }

    @Override
    public void setForwardModel(AbstractForwardModel model) {
        super.setForwardModel(model);
        if (getParameters().getRolloutStrategy() != null)
            getParameters().getRolloutStrategy().setForwardModel(model);
        if (getParameters().getOpponentModel() != null)
            getParameters().getOpponentModel().setForwardModel(model);
    }

    @Override
    public Map<AbstractAction, Map<String, Object>> getDecisionStats() {
        Map<AbstractAction, Map<String, Object>> retValue = new LinkedHashMap<>();

        // no decision statistics
        if (root == null)
            return retValue;

        int players = root.state.getNPlayers();
        if (root.getVisits() > 1) {
            for (AbstractAction action : root.getActionValues().keySet()) {
                ActionStats stats = root.getActionValues().get(action);
                int visits = stats == null ? 0 : stats.nVisits;
                double visitProportion = root.getVisits() == 0 ? 0.0 : visits / (double) root.getVisits();
                double[] meanValues = new double[players];
                double[] heuristicValues = new double[players];
                if (stats != null && visits > 0) {
                    for (int p = 0; p < players; p++) {
                        meanValues[p] = stats.totValue[p] / visits;
                        heuristicValues[p] = getStateHeuristic().evaluateState(root.getState(), p);
                    }
                }
                double actionValue = getParameters().actionHeuristic.evaluateAction(action, root.state, root.getActionsFromOpenLoopState());

                Map<String, Object> actionValues = new HashMap<>();
                actionValues.put("visits", visits);
                actionValues.put("visitProportion", visitProportion);
                actionValues.put("nodeValue", meanValues);
                if (root instanceof CRNRootNode crnRoot)
                    crnRoot.getCRNValue(action).ifPresent(value -> actionValues.put("crnValue", value));
                actionValues.put("heuristicValue", heuristicValues);
                actionValues.put("actionHeuristicValue", actionValue);
                retValue.put(action, actionValues);
            }
        }

        return retValue;
    }

    @Override
    public void setBudget(int budget) {
        parameters.budget = budget;
        parameters.setParameterValue("budget", budget);
    }

    @Override
    public int getBudget() {
        return parameters.budget;
    }

    @Override
    public void setStateHeuristic(IStateHeuristic heuristic) {
        getParameters().setParameterValue("heuristic", heuristic);
    }
    @Override
    public IStateHeuristic getStateHeuristic() {
        return getParameters().heuristic;
    }

    @Override
    public String toString() {
        return super.toString();
    }
}