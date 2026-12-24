package players.mcts;

import core.AbstractGameState;
import core.AbstractPlayer;
import core.actions.AbstractAction;
import utilities.Pair;
import utilities.Utils;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * MultiTreeNode is really a wrapper for SingleTreeNode when we are using MultiTree MCTS.
 * In this case we maintain a separate tree for each player as a form of opponent modelling.
 * We need to keep track of where we are in each of these distinct trees - and that is what MultiTreeNode does.
 * <p>
 * Only the root node will be a MultiTreeNode
 */
public class MultiTreeNode extends SingleTreeNode {

    boolean debug = false;
    SingleTreeNode[] roots;
    SingleTreeNode[] currentLocation;
    AbstractAction[] lastAction;
    boolean[] nodeExpanded;
    boolean[] maxDepthReached;
    boolean rolloutStarted;
    int lastActorInIteration;
    MCTSPlayer mctsPlayer;

    public MultiTreeNode(MCTSPlayer player, AbstractGameState state, Random rnd) {
        this.decisionPlayer = player.getPlayerID();
        this.params = player.getParameters();
        this.forwardModel = player.getForwardModel();
        if (params.information == MCTSEnums.Information.Closed_Loop)
           params.information = MCTSEnums.Information.Open_Loop;
        // TODO: Closed Loop is not yet supported for MultiTree search
        // TODO: implement this (not too difficult, but some tricky bits as we shift from tree to rollout and back again)

        this.rnd = rnd;
        mctsPlayer = player;
        // only root node (this) maintains MAST statistics
        MASTStatistics = new ArrayList<>();
        for (int i = 0; i < state.getNPlayers(); i++)
            MASTStatistics.add(new HashMap<>());
        instantiate(null, null, state);

        roots = new SingleTreeNode[state.getNPlayers()];
        roots[this.decisionPlayer] = SingleTreeNode.createRootNode(player, state, rnd, player.getFactory());
        if (params.paranoid)
            roots[this.decisionPlayer].paranoidPlayer = decisionPlayer;
        currentLocation = new SingleTreeNode[state.getNPlayers()];
        currentLocation[this.decisionPlayer] = roots[decisionPlayer];
    }
    void attachPlayerRoots() {
        for (SingleTreeNode playerRoot : roots) {
            if (playerRoot != null && playerRoot.enclosingSearch == null) playerRoot.attachEnclosingSearch(this);
        }
    }

    /**
     * oneSearchIteration() implements the strategy for tree search (plus expansion, rollouts, backup and so on)
     * Its result is purely stored in the tree generated from root
     */
    @Override
    public void oneSearchIteration() {

        if (debug)
            System.out.printf("%n%n%nStarting iteration...");
        AbstractGameState currentState = this.openLoopState;  // this will have been set correctly before calling this method
        SingleTreeNode currentNode;

        if (!currentState.isNotTerminal())
            return;

        // arrays to store the expansion actions taken, and whether we have expanded - indexed by player
        lastAction = new AbstractAction[currentLocation.length];
        nodeExpanded = new boolean[currentLocation.length];
        maxDepthReached = new boolean[currentLocation.length];
        System.arraycopy(roots, 0, currentLocation, 0, currentLocation.length);

        actionsInTree = new ArrayList<>();
        currentNodeTrajectory = new ArrayList<>();
        actionsInRollout = new ArrayList<>();
        rolloutStarted = false;
        rolloutStartTick = 0;
        lastActorInIteration = decisionPlayer;
        // Keep iterating while the state reached is not terminal and the depth of the tree is not exceeded
        do {
            if (debug)
                System.out.printf("P%d%n", currentState.getCurrentPlayer());
            int currentActor = currentState.getCurrentPlayer();
            if (roots[currentActor] == null) {
                // their first action in search; set a root for their tree
                if (accountNestedWork) checkPairedBudget(true, 2);
                AbstractGameState pseudoState = currentState.copy();
                if (accountNestedWork) recordCopies(1);
                SingleTreeNode pseudoRoot = SingleTreeNode.createRootNode(mctsPlayer, pseudoState, rnd, mctsPlayer.getFactory());
                if (accountNestedWork) pseudoRoot.attachEnclosingSearch(this);
                pseudoRoot.decisionPlayer = currentActor;
                if (params.paranoid)
                    pseudoRoot.paranoidPlayer = decisionPlayer;
                roots[currentActor] = pseudoRoot;
                currentLocation[currentActor] = pseudoRoot;
            }
            updateCurrentLocation(currentActor, currentState);
            // if the decision player has just expanded a node, the rollout clock starts before their first rollout action
            // (so that, as in SingleTree, a rolloutLength of 0 evaluates the state at the expanded node)
            if (checkRolloutStart(currentState) && finishRollout(currentState))
                break;

            if (nodeExpanded[currentActor] || maxDepthReached[currentActor]) {
                // all actions after the expansion for a player are rollout actions
                // note that different players will enter rollout at different times, which is why
                // we cannot have a simple rollout() method as in SingleTree search
                AbstractPlayer agent = currentActor == decisionPlayer ? params.getRolloutStrategy() : params.getOpponentModel();
                List<AbstractAction> availableActions = forwardModel.computeAvailableActions(currentState, mctsPlayer.getParameters().actionSpace);
                if (availableActions.isEmpty())
                    throw new AssertionError("We should always have something to choose from");

                AbstractAction chosen = rolloutAction(agent, currentState, availableActions);
                if (debug)
                    System.out.printf("Rollout action chosen for P%d - %s %n", currentActor, chosen);

                advanceState(currentState, chosen, true);
            } else {  // in the tree still for this player
                // currentNode is the last node that this actor was at in their tree
                currentNode = currentLocation[currentActor];
                currentNode.setActionsFromOpenLoopState(currentState);

                AbstractAction chosen = currentNode.treePolicyAction(true);
                lastAction[currentActor] = chosen;

                if (debug)
                    System.out.printf("Tree action chosen for P%d - %s %n", currentActor, chosen);
                advanceState(currentState, chosen, false);
                currentNodeTrajectory.add(currentNode);

                if (currentLocation[currentActor].depth >= params.maxTreeDepth)
                    maxDepthReached[currentActor] = true;
            }
            lastActorInIteration = currentActor;
            // we terminate if the game is over, or if we have exceeded our rollout count
            // The rollout clock only starts once the decision player has left their tree; after that it counts
            // rollout actions by all players. (Otherwise opponents' rollout actions, or a rolloutLength of 0,
            // could end the iteration while we are still descending our own tree.)
        } while (currentState.isNotTerminal() && !(checkRolloutStart(currentState) && finishRollout(currentState)));

        // Evaluate final state and return normalised score
        double[] finalValues = new double[state.getNPlayers()];

        for (int i = 0; i < finalValues.length; i++) {
            finalValues[i] = params.heuristic.evaluateState(currentState, i);
        }
        for (int p = 0; p < roots.length; p++) {
            if (currentLocation[p] != null) { // the currentLocation will be null if the player has not acted at all (if, say they have been eliminated)
                // the full actions in tree and rollout are stored on the overall root
                // for each player-specific sub-tree we filter these to just their actions
                if (p != currentLocation[p].decisionPlayer)
                    throw new AssertionError("We should only be backing up for the decision player");

                currentLocation[p].root.actionsInTree = new ArrayList<>();
                currentLocation[p].root.currentNodeTrajectory = new ArrayList<>();
                for (int i = 0; i < actionsInTree.size(); i++) {
                    if (actionsInTree.get(i).a == p) {
                        currentLocation[p].root.actionsInTree.add(actionsInTree.get(i));
                        if (i < currentNodeTrajectory.size())
                            currentLocation[p].root.currentNodeTrajectory.add(currentNodeTrajectory.get(i));
                    }
                }
                currentLocation[p].backUp(finalValues);
            }
        }
        rolloutActionsTaken += actionsInRollout.size();
        root.updateMASTStatistics(actionsInTree, actionsInRollout, finalValues);
    }


    /**
     * Starts the rollout clock the first time the decision player is found to have left their tree. From then on
     * rollout length (and turn/round termination) is measured from this point.
     *
     * @return true if the rollout clock has started
     */
    private boolean checkRolloutStart(AbstractGameState state) {
        if (!rolloutStarted && decisionPlayerOutOfTree(state)) {
            rolloutStarted = true;
            rolloutStartTick = actionsInRollout.size();
            turnAtStartOfRollout = state.getTurnCounter();
            roundAtStartOfRollout = state.getRoundCounter();
            lastTurnInRollout = state.getTurnCounter();
            lastRoundInRollout = state.getRoundCounter();
            lastActorInRollout = lastActorInIteration;
        }
        return rolloutStarted;
    }

    /**
     * The decision player has left their tree once they have expanded a node or reached the maximum tree depth
     * (or if the state is terminal for them, so that they will not act again)
     */
    protected boolean decisionPlayerOutOfTree(AbstractGameState state) {
        return nodeExpanded[decisionPlayer] || maxDepthReached[decisionPlayer] || !state.isNotTerminalForPlayer(decisionPlayer);
    }

    private void updateCurrentLocation(int playerId, AbstractGameState state) {
        if (lastAction[playerId] != null && !nodeExpanded[playerId]) { // we have a previous action and are not yet in rollout
            // nextNodeInTree returns null if this is an expansion node
            SingleTreeNode newLocation = currentLocation[playerId].nextNodeInTree(lastAction[playerId]);
            if (newLocation == null) {
                // currentLocation now stores the last node in the tree for that player..so that we can back-propagate
                nodeExpanded[playerId] = true;
                if (debug)
                    System.out.printf("Node expanded for P%d : %s %n", playerId, lastAction[playerId]);
                newLocation = currentLocation[playerId].expandNode(lastAction[playerId], state);
            }
            currentLocation[playerId] = newLocation;
        }
        lastAction[playerId] = null;
        // we reset this as we have processed the action (required so that when we terminate the loop of
        // tree/rollout policies we know what remains to be cleared up

    }

    @Override
    public AbstractAction bestAction() {
        return roots[decisionPlayer].bestAction();
    }

    @Override
    public double getValue(AbstractAction action) {
        // delegate to the root for the decision player
        return roots[decisionPlayer].getValue(action);
    }

    public SingleTreeNode getRoot(int player) {
        return roots[player];
    }

    public void resetRoot(int player) {
        roots[player] = null;
    }

}

