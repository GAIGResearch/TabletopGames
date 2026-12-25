package evaluation.metrics;

import core.AbstractForwardModel;
import core.actions.AbstractAction;
import core.interfaces.IGameEvent;
import evaluation.listeners.MetricsGameListener;
import games.GameType;
import players.mcts.MCTSParams;
import players.mcts.MCTSPlayer;

import java.util.*;

import static evaluation.metrics.Event.GameEvent.*;

/**
 * A collection of metrics that aims to extract data to characterise games on the lines of
 * Browne and Maire (2010) "Evolutionary Game Design"
 * Browne (2008) "Automatic Generation and Evaluation of Recombination Games"
 */
public class DramaMetrics implements IMetricsCollection {

    public static class StateEstimate extends AbstractMetric {

        private final MCTSPlayer oracle;
        private final AbstractForwardModel fm;
        private double[] lastValues;
        private final boolean onlyProcessGenuineChoices;

        public StateEstimate(String gameType, boolean onlyProcessGenuineChoices, MCTSParams oracleDetails) {
            GameType game = GameType.valueOf(gameType);
            oracle = oracleDetails.instantiate();
            fm = game.createForwardModel(null, 0);
            oracle.setForwardModel(fm);
            this.onlyProcessGenuineChoices = onlyProcessGenuineChoices;
            // params and nPlayers are only used for Pandemic and the AbstractRuleForwardModel
        }

        @Override
        public boolean _run(MetricsGameListener listener, Event e, Map<String, Object> records) {
            if (e.type == GAME_OVER) {
                // we just zero out the last values
                lastValues = null;
            } else {
                double[] oracleActionValues = new double[e.state.getNPlayers()];
                double[] oracleHeuristicValues = new double[e.state.getNPlayers()];
                if (oracle != null) {
                    // use oracle to calculate state values
                    List<AbstractAction> actions = fm.computeAvailableActions(e.state);
                    if (actions.size() > 1 || !onlyProcessGenuineChoices) {
                        AbstractAction oracleAction = oracle._getAction(e.state, actions);
                        records.put("OracleAction", oracleAction.getString(e.state));
                        Map<AbstractAction, Map<String, Object>> stats = oracle.getDecisionStats();

                        if (!stats.isEmpty()) {
                            Map<String, Object> actionStats = stats.get(oracleAction);
                            if (actionStats != null) {
                                oracleActionValues = (double[]) actionStats.get("nodeValue");
                                oracleHeuristicValues = (double[]) actionStats.get("heuristicValue");
                            }

                            List<AbstractAction> sortedActions = stats.keySet().stream()
                                    .sorted(Comparator.comparingDouble(a -> -(double) ((double[]) stats.get(a).get("nodeValue"))[e.state.getCurrentPlayer()]))
                                    .toList();
                            if (sortedActions.size() > 1) {
                                AbstractAction secondAction = sortedActions.get(1);
                                records.put("SecondOracleAction", secondAction.getString(e.state));
                                double[] secondActionValues = (double[]) stats.get(secondAction).get("nodeValue");
                                for (int i = 0; i < e.state.getNPlayers(); i++) {
                                    records.put("SecondOracleP" + i, secondActionValues[i]);
                                }
                            }
                            AbstractAction worstAction = sortedActions.getLast();
                            records.put("WorstOracleAction", worstAction.getString(e.state));
                            double[] worstActionValues = (double[]) stats.get(worstAction).get("nodeValue");
                            for (int i = 0; i < e.state.getNPlayers(); i++) {
                                records.put("WorstOracleP" + i, worstActionValues[i]);
                            }
                        }
                    } else {
                        return true; // no genuine choice to make, so skip recording
                    }
                }
                for (int i = 0; i < e.state.getNPlayers(); i++) {
                    records.put("ScoreP" + i, e.state.getGameScore(i));
                    records.put("HeuristicP" + i, e.state.getHeuristicScore(i));
                    if (oracle != null) {
                        records.put("HeuristicP" + i, oracleHeuristicValues[i]);  // overrides heuristic with oracle heuristic
                        records.put("OracleP" + i, oracleActionValues[i]);
                        records.put("OracleDiffP" + i, lastValues == null ? oracleActionValues[i] : oracleActionValues[i] - lastValues[i]);
                    }
                }
                lastValues = oracleActionValues;
            }
            return true;
        }

        @Override
        public Set<IGameEvent> getDefaultEventTypes() {
            return Set.of(ACTION_CHOSEN, GAME_OVER);
        }

        @Override
        public Map<String, Class<?>> getColumns(int nPlayersPerGame, Set<String> playerNames) {
            Map<String, Class<?>> columns = new HashMap<>();
            for (int i = 0; i < nPlayersPerGame; i++) {
                columns.put("ScoreP" + i, Double.class);
                columns.put("HeuristicP" + i, Double.class);
                if (oracle != null) {
                    columns.put("OracleP" + i, Double.class);
                    columns.put("OracleDiffP" + i, Double.class);
                    columns.put("SecondOracleP" + i, Double.class);
                    columns.put("WorstOracleP" + i, Double.class);
                }
            }
            if (oracle != null) {
                columns.put("OracleAction", String.class);
                columns.put("SecondOracleAction", String.class);
                columns.put("WorstOracleAction", String.class);
            }
            return columns;
        }
    }
}
