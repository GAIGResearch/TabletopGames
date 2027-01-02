package players.mcts;

import core.AbstractPlayer;
import core.actions.AbstractAction;
import core.interfaces.IGameEvent;
import evaluation.listeners.MetricsGameListener;
import evaluation.metrics.AbstractMetric;
import evaluation.metrics.Event;
import evaluation.metrics.IMetricsCollection;

import java.util.*;
import java.util.stream.Collectors;

public class MCTSMetrics implements IMetricsCollection {

    /**
     * The actions in descending order of value to the player.
     */
    static List<AbstractAction> sortByValue(Map<AbstractAction, ActionStats> actionValues,
                                            Collection<AbstractAction> actionsConsidered, int player) {
        return actionValues.keySet().stream()
                .filter(a -> actionValues.get(a) != null) // exclude those never tried (through pruning)
                .filter(actionsConsidered::contains)  // exclude impossible actions (from reused parts of the tree)
                .sorted(Comparator.comparingDouble(a -> -actionValues.get(a).valueOf(player)))
                .toList();
    }

    /**
     * Records the columns in actionValueColumns().
     *
     * @param sortedActions at least two actions, from sortByValue()
     */
    static void recordActionValues(Map<String, Object> records, Event e, Map<AbstractAction, ActionStats> actionValues,
                                   List<AbstractAction> sortedActions, MCTSEnums.OpponentTreePolicy treePolicy) {
        // Action Taken and Best Action may not be the same, either due to ROBUST selection, or because of DDA
        records.put("ActionValue", actionValues.get(e.action).valueOf(e.playerID));
        AbstractAction bestAction = sortedActions.getFirst();
        records.put("BestAction", bestAction.getString(e.state));
        records.put("BestActionValue", actionValues.get(bestAction).valueOf(e.playerID));
        // The value to each player of the acting player's best action.
        // SelfOnly has no estimates for the other players, so we record zero.
        boolean selfOnly = treePolicy == MCTSEnums.OpponentTreePolicy.SelfOnly ||
                treePolicy == MCTSEnums.OpponentTreePolicy.MCGSSelfOnly;
        for (int p = 0; p < e.state.getNPlayers(); p++)
            records.put("BestActionValueP" + p, selfOnly ? 0.0 : actionValues.get(bestAction).valueOf(p));
        AbstractAction secondAction = sortedActions.get(1);
        records.put("SecondAction", secondAction.getString(e.state));
        records.put("SecondActionValue", actionValues.get(secondAction).valueOf(e.playerID));
        // this may just be the same as the second action
        AbstractAction worstAction = sortedActions.getLast();
        records.put("WorstAction", worstAction.getString(e.state));
        records.put("WorstActionValue", actionValues.get(worstAction).valueOf(e.playerID));
    }

    static Map<String, Class<?>> actionValueColumns(int nPlayers) {
        Map<String, Class<?>> cols = new HashMap<>();
        cols.put("ActionValue", Double.class);
        cols.put("BestAction", String.class);
        cols.put("BestActionValue", Double.class);
        for (int p = 0; p < nPlayers; p++)
            cols.put("BestActionValueP" + p, Double.class);
        cols.put("SecondAction", String.class);
        cols.put("SecondActionValue", Double.class);
        cols.put("WorstAction", String.class);
        cols.put("WorstActionValue", Double.class);
        return cols;
    }

    /** The total work done for each decision, including any nested searches */
    public static class SearchWork extends AbstractMetric {
        @Override
        protected boolean _run(MetricsGameListener listener, Event e, Map<String, Object> records) {
            if (!(listener.getGame().getPlayers().get(e.playerID) instanceof MCTSPlayer player)
                    || e.actions == null || e.actions.size() <= 1) return false;
            SingleTreeNode root = player.getRoot();
            if (root != null && root.state != null && root.state.getGameTick() != e.state.getGameTick()) return false;
            records.put("PlayerID", e.playerID);
            records.put("TotalFMCalls", root == null ? 0 : root.getFMCalls());
            records.put("TotalCopyCalls", root == null ? 0 : root.getCopyCalls());
            records.put("NestedDecisions", root == null ? 0 : root.budget.getNestedDecisions());
            records.put("NestedFallbacks", root == null ? 0 : root.budget.getNestedFallbacks());
            records.put("CompletedCRNBatches", root instanceof CRNRootNode crn ? crn.getCompletedCRNBatches() : 0);
            records.put("UsedFallback", player instanceof FallbackMCTSPlayer f && f.usedFallback() ? 1 : 0);
            return true;
        }

        @Override public Set<IGameEvent> getDefaultEventTypes() {
            return Set.of(Event.GameEvent.ACTION_CHOSEN);
        }

        @Override public Map<String, Class<?>> getColumns(int nPlayersPerGame, Set<String> playerNames) {
            return Map.of("PlayerID", Integer.class, "TotalFMCalls", Integer.class, "TotalCopyCalls", Integer.class,
                    "NestedDecisions", Integer.class, "NestedFallbacks", Integer.class, "CompletedCRNBatches", Integer.class,
                    "UsedFallback", Integer.class);
        }
    }

    public static class TreeStats extends AbstractMetric {

        @Override
        protected boolean _run(MetricsGameListener listener, Event e, Map<String, Object> records) {
            AbstractPlayer player = listener.getGame().getPlayers().get(e.playerID);
            if (!(player instanceof MCTSPlayer mctsPlayer)) return false;
            SingleTreeNode root = mctsPlayer.root;
            if (root instanceof MultiTreeNode) {
                root = Arrays.stream(((MultiTreeNode) root).roots).filter(Objects::nonNull)
                        .filter(node -> node.decisionPlayer == e.playerID)
                        .findFirst().orElse(null);
            }
            if (root == null) return false;
            // if this is a single action, then we skip
            boolean skipMCTSMetrics = e.actions != null && e.actions.size() == 1;
            List<AbstractAction> actionsConsidered = root.actionsToConsider(root.getActionsFromOpenLoopState());
            if (skipMCTSMetrics) {
                // to make sure, we also check the root stats, because there may have been actions added via a Decorator
                if (e.state.getGameTick() == root.state.getGameTick() && actionsConsidered.size() > 1 && actionsConsidered.contains(e.action))
                    skipMCTSMetrics = false;
            }
            if (!skipMCTSMetrics) {
                TreeStatistics treeStats = new TreeStatistics(root);
                int visits = root.getVisits();
                if (visits == 0) visits = 1;
                Map<AbstractAction, ActionStats> actionValueEstimates = root.getActionValues();
                List<AbstractAction> sortedActions = sortByValue(actionValueEstimates, actionsConsidered, e.playerID);

                records.put("PlayerType", mctsPlayer.toString());
                records.put("PlayerID", e.playerID);
                records.put("Iterations", root.getVisits());
                records.put("ReusedVisits", mctsPlayer.root.inheritedVisits);
                records.put("MaxDepth", treeStats.depthReached);
                records.put("MeanLeafDepth", treeStats.meanLeafDepth);
                records.put("MeanNodeDepth", treeStats.meanNodeDepth);
                records.put("Nodes", treeStats.totalNodes);
                records.put("LeafNodes", treeStats.totalLeaves);
                records.put("OneActionNodes", treeStats.oneActionNodes);
                records.put("MeanActionsAtNode", treeStats.meanActionsAtNode);
                records.put("MeanActionsExpanded", treeStats.meanActionsExpanded);
                records.put("RolloutLength", mctsPlayer.root.rolloutActionsTaken / (double) visits);
                records.put("NodeClashes", mctsPlayer.root.nodeClash);
                OptionalInt maxVisits = Arrays.stream(root.actionVisits()).max();
                records.put("maxVisitProportion", (maxVisits.isPresent() ? maxVisits.getAsInt() : 0) / (double) visits);
                records.put("Action", e.action.getString(e.state));
                if (actionValueEstimates.containsKey(e.action)) {
                    recordActionValues(records, e, actionValueEstimates, sortedActions, root.params.opponentTreePolicy);
                } else {
//                    throw new AssertionError("Action should really have an estimate");
                    System.out.println("Warning: action has no value");
                    throw new AssertionError("as above");
                }
                records.put("ActionsAtRoot", root.getActionValues().size());
                records.put("ActionsConsidered", actionsConsidered.size());
                records.put("fmCalls", mctsPlayer.root.getFMCalls() / visits);
                records.put("copyCalls", mctsPlayer.root.getCopyCalls() / visits);
                records.put("time", mctsPlayer.root.timeTaken);
                records.put("initTime", mctsPlayer.root.initialisationTimeTaken);
                return true;
            }
            return false;
        }

        @Override
        public Set<IGameEvent> getDefaultEventTypes() {
            return new HashSet<>(Collections.singletonList(Event.GameEvent.ACTION_CHOSEN));
        }

        @Override
        public Map<String, Class<?>> getColumns(int nPlayersPerGame, Set<String> playerNames) {
            Map<String, Class<?>> cols = new HashMap<>();
            cols.put("PlayerType", String.class);
            cols.put("PlayerID", Integer.class);
            cols.put("Iterations", Integer.class);
            cols.put("ReusedVisits", Integer.class); // visits from reused tree
            cols.put("MaxDepth", Integer.class);
            cols.put("MeanLeafDepth", Double.class);
            cols.put("MeanNodeDepth", Double.class);
            cols.put("Nodes", Integer.class);
            cols.put("LeafNodes", Integer.class);
            cols.put("OneActionNodes", Integer.class);
            cols.put("MeanActionsAtNode", Double.class);
            cols.put("MeanActionsExpanded", Double.class);
            cols.put("RolloutLength", Double.class);
            cols.put("NodeClashes", Integer.class);
            cols.put("maxVisitProportion", Double.class);
            cols.put("Action", String.class);
            cols.putAll(actionValueColumns(nPlayersPerGame));
            cols.put("ActionsAtRoot", Integer.class);
            cols.put("ActionsConsidered", Integer.class);
            cols.put("fmCalls", Integer.class);
            cols.put("copyCalls", Integer.class);
            cols.put("time", Double.class);
            cols.put("initTime", Double.class);
            return cols;
        }
    }


    public static class MultiTreeStats extends AbstractMetric {

        @Override
        protected boolean _run(MetricsGameListener listener, Event e, Map<String, Object> records) {
            AbstractPlayer player = listener.getGame().getPlayers().get(e.playerID);
            if (player instanceof MCTSPlayer mctsPlayer) {
                List<SingleTreeNode> otherRoots;
                if (mctsPlayer.root instanceof MultiTreeNode) {
                    otherRoots = Arrays.stream(((MultiTreeNode) mctsPlayer.root).roots).filter(Objects::nonNull)
                            .filter(node -> node.decisionPlayer != e.playerID)
                            .toList();
                    if (otherRoots.isEmpty())
                        return false; // can happen at end of game if other players have no moves
                } else {
                    return false;  // nothing to record
                }
                List<TreeStatistics> treeStats = otherRoots.stream().map(TreeStatistics::new).toList();
                records.put("PlayerType", mctsPlayer.toString());
                records.put("PlayerID", e.playerID);
                records.put("MaxDepth", treeStats.stream().mapToInt(ts -> ts.depthReached).average().orElse(0.0));
                records.put("MeanLeafDepth", treeStats.stream().mapToDouble(ts -> ts.meanLeafDepth).average().orElse(0.0));
                records.put("MeanNodeDepth", treeStats.stream().mapToDouble(ts -> ts.meanNodeDepth).average().orElse(0.0));
                records.put("Nodes", treeStats.stream().mapToInt(ts -> ts.totalNodes).average().orElse(0.0));
                records.put("LeafNodes", treeStats.stream().mapToInt(ts -> ts.totalLeaves).average().orElse(0.0));
                records.put("OneActionNodes", treeStats.stream().mapToInt(ts -> ts.oneActionNodes).average().orElse(0.0));
                records.put("MeanActionsAtNode", treeStats.stream().mapToDouble(ts -> ts.meanActionsAtNode).average().orElse(0.0));
                records.put("MeanActionsExpanded", treeStats.stream().mapToDouble(ts -> ts.meanActionsExpanded).average().orElse(0.0));
                records.put("ActionsAtRoot", otherRoots.stream().mapToInt(node -> node.getActionValues().size()).average().orElse(0.0));
                records.put("ActionsConsidered", otherRoots.stream().mapToInt(node -> node.actionsToConsider(node.getActionsFromOpenLoopState()).size()).average().orElse(0.0));
                return true;
            }
            return false;
        }

        @Override
        public Set<IGameEvent> getDefaultEventTypes() {
            return new HashSet<>(Collections.singletonList(Event.GameEvent.ACTION_CHOSEN));
        }

        @Override
        public Map<String, Class<?>> getColumns(int nPlayersPerGame, Set<String> playerNames) {
            Map<String, Class<?>> cols = new HashMap<>();
            cols.put("PlayerType", String.class);
            cols.put("PlayerID", Integer.class);
            cols.put("MaxDepth", Double.class);
            cols.put("MeanLeafDepth", Double.class);
            cols.put("MeanNodeDepth", Double.class);
            cols.put("Nodes", Double.class);
            cols.put("LeafNodes", Double.class);
            cols.put("OneActionNodes", Double.class);
            cols.put("MeanActionsAtNode", Double.class);
            cols.put("MeanActionsExpanded", Double.class);
            cols.put("ActionsAtRoot", Double.class);
            cols.put("ActionsConsidered", Double.class);
            return cols;
        }
    }
}
