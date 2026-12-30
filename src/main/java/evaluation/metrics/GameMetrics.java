package evaluation.metrics;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import core.*;
import core.actions.AbstractAction;
import core.interfaces.IComponentContainer;
import core.interfaces.IGameEvent;
import evaluation.listeners.MetricsGameListener;
import evaluation.summarisers.TAGStatSummary;
import evaluation.summarisers.TAGSummariser;
import utilities.Pair;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.*;

import static evaluation.metrics.Event.GameEvent.*;

@SuppressWarnings("unused")
public class GameMetrics implements IMetricsCollection {
    public static class GameScore extends AbstractMetric {
        public GameScore() {
            super();
        }

        public GameScore(Event.GameEvent... args) {
            super(args);
        }

        @Override
        public boolean _run(MetricsGameListener listener, Event e, Map<String, Object> records) {
            double sum = 0;
            int leaderID = -1;
            int secondID = -1;
            for (int i = 0; i < e.state.getNPlayers(); i++) {
                double score = e.state.getGameScore(i);
                sum += score;
                records.put("Player-" + i, score);
                records.put("PlayerName-" + i, listener.getGame().getPlayers().get(i).toString());
                if (e.state.getOrdinalPosition(i) == 1) leaderID = i;
                if (e.state.getNPlayers() > 1 && e.state.getOrdinalPosition(i) == 2) secondID = i;
            }
            records.put("Average", sum / e.state.getNPlayers());
            if (secondID != -1) {
                records.put("LeaderGap", e.state.getGameScore(leaderID) - e.state.getGameScore(secondID));
            } else {
                records.put("LeaderGap", 0.0);
            }
            return true;
        }

        @Override
        public Set<IGameEvent> getDefaultEventTypes() {
            return new HashSet<>(Arrays.asList(ACTION_CHOSEN, ROUND_OVER, GAME_OVER));
        }

        @Override
        public Map<String, Class<?>> getColumns(int nPlayersPerGame, Set<String> playerNames) {
            Map<String, Class<?>> columns = new HashMap<>();
            for (int i = 0; i < nPlayersPerGame; i++) {
                columns.put("Player-" + i, Double.class);
                columns.put("PlayerName-" + i, String.class);
            }
            columns.put("Average", Double.class);
            columns.put("LeaderGap", Double.class);
            return columns;
        }
    }

    public static class FinalScore extends AbstractMetric {
        public FinalScore() {
            super();
        }

        public FinalScore(Event.GameEvent... args) {
            super(args);
        }

        @Override
        public boolean _run(MetricsGameListener listener, Event e, Map<String, Object> records) {
            for (int i = 0; i < e.state.getNPlayers(); i++) {
                records.put("Player-" + i, e.state.getGameScore(i));
                records.put("PlayerName-" + i, listener.getGame().getPlayers().get(i).toString());
            }
            return true;
        }

        @Override
        public Set<IGameEvent> getDefaultEventTypes() {
            return Collections.singleton(GAME_OVER);
        }

        @Override
        public Map<String, Class<?>> getColumns(int nPlayersPerGame, Set<String> playerNames) {
            Map<String, Class<?>> columns = new HashMap<>();
            for (int i = 0; i < nPlayersPerGame; i++) {
                columns.put("Player-" + i, Double.class);
                columns.put("PlayerName-" + i, String.class);
            }
            return columns;
        }
    }

    public static class StateSpace extends AbstractMetric {
        @Override
        public boolean _run(MetricsGameListener listener, Event e, Map<String, Object> records) {
            records.put("Size", countComponents(e.state).a);
            return true;
        }

        @Override
        public Set<IGameEvent> getDefaultEventTypes() {
            return new HashSet<>(Arrays.asList(ACTION_CHOSEN, Event.GameEvent.ABOUT_TO_START));
        }

        @Override
        public Map<String, Class<?>> getColumns(int nPlayersPerGame, Set<String> playerNames) {
            Map<String, Class<?>> columns = new HashMap<>();
            columns.put("Size", Integer.class);
            return columns;
        }
    }

    public static class PlayerType extends AbstractMetric {
        @Override
        public boolean _run(MetricsGameListener listener, Event e, Map<String, Object> records) {
            for (int i = 0; i < e.state.getNPlayers(); i++) {
                records.put("PlayerType-" + i, listener.getGame().getPlayers().get(i).toString());
            }
            return true;
        }

        @Override
        public Set<IGameEvent> getDefaultEventTypes() {
            return new HashSet<>(Collections.singletonList(GAME_OVER));
        }

        @Override
        public Map<String, Class<?>> getColumns(int nPlayersPerGame, Set<String> playerNames) {
            Map<String, Class<?>> columns = new HashMap<>();
            for (int i = 0; i < nPlayersPerGame; i++) {
                columns.put("PlayerType-" + i, String.class);
            }

            return columns;
        }
    }


    public static class CurrentPlayerVisibility extends AbstractMetric {

        @Override
        protected boolean _run(MetricsGameListener listener, Event e, Map<String, Object> records) {
            AbstractGameState gs = e.state;
            int player = gs.getCurrentPlayer();
            Pair<Integer, int[]> allComp = countComponents(gs);
            records.put("Percentage", (allComp.b[player] / (double) allComp.a) * 100.0);
            return true;
        }

        @Override
        public Set<IGameEvent> getDefaultEventTypes() {
            return Collections.singleton(ACTION_CHOSEN);
        }

        @Override
        public Map<String, Class<?>> getColumns(int nPlayersPerGame, Set<String> playerNames) {
            return new HashMap<>() {{
                put("Percentage", Double.class);
            }};
        }
    }

    /**
     * Records the time taken by the Game to calculate things (which is independent of the Agent/Player)
     */
    public static class ComputationTimes extends AbstractMetric {

        @Override
        public Map<String, Class<?>> getColumns(int nPlayersPerGame, Set<String> playerNames) {
            return new HashMap<>() {{
                put("Next (µs)", Double.class);
                put("Copy (µs)", Double.class);
                put("Actions Compute (µs)", Double.class);
            }};
        }

        @Override
        protected boolean _run(MetricsGameListener listener, Event e, Map<String, Object> records) {
            // the times are all recorded in nanoseconds, so we convert to microseconds
            records.put("Next (µs)", listener.getGame().getNextTime() / 1e3);
            records.put("Copy (µs)", listener.getGame().getCopyTime() / 1e3);
            records.put("Actions Compute (µs)", listener.getGame().getActionComputeTime() / 1e3);
            return true;
        }

        @Override
        public Set<IGameEvent> getDefaultEventTypes() {
            // We record the total time divided by events, so this is the average over a game
            // This is because timing on nanoseconds is innately a little inaccurate (especially with garbage collection)
            return Collections.singleton(GAME_OVER);
        }
    }

    /**
     * Records the wall-clock time each agent took over each decision (one row per call to getAction()).
     * Forced moves (only one action available, so the agent is not asked) are not recorded.
     * Use with a ReportType of RawData/RawDataPerEvent, and group by PlayerName for per-agent statistics.
     */
    public static class AgentDecisionTime extends AbstractMetric {

        @Override
        public Map<String, Class<?>> getColumns(int nPlayersPerGame, Set<String> playerNames) {
            return new HashMap<>() {{
                put("PlayerIdx", Integer.class);
                put("PlayerName", String.class);
                put("Time (ms)", Double.class);
                put("ActionSpace", Integer.class);
            }};
        }

        @Override
        protected boolean _run(MetricsGameListener listener, Event e, Map<String, Object> records) {
            long nanos = listener.getGame().getLastDecisionTime(e.playerID);
            if (nanos < 0) return false;  // forced move - the agent was not asked
            records.put("PlayerIdx", e.playerID);
            records.put("PlayerName", listener.getGame().getPlayers().get(e.playerID).toString());
            records.put("Time (ms)", nanos / 1e6);
            records.put("ActionSpace", e.actions == null ? -1 : e.actions.size());
            return true;
        }

        @Override
        public Set<IGameEvent> getDefaultEventTypes() {
            return Collections.singleton(ACTION_CHOSEN);
        }
    }

    public static class OrdinalPosition extends AbstractMetric {
        @Override
        public Map<String, Class<?>> getColumns(int nPlayersPerGame, Set<String> playerNames) {
            Map<String, Class<?>> columns = new HashMap<>();
            for (int i = 0; i < nPlayersPerGame; i++) {
                columns.put("Player-" + i, Integer.class);
                columns.put("Player-" + i + " rank", String.class);
                columns.put("PlayerName-" + i, String.class);
            }
            return columns;
        }

        @Override
        protected boolean _run(MetricsGameListener listener, Event e, Map<String, Object> records) {
            for (int i = 0; i < e.state.getNPlayers(); i++) {
                records.put("Player-" + i, e.state.getOrdinalPosition(i));
                records.put("Player-" + i + " rank", String.valueOf(e.state.getOrdinalPosition(i)));
                records.put("PlayerName-" + i, listener.getGame().getPlayers().get(i).toString());
            }
            return true;
        }

        @Override
        public Set<IGameEvent> getDefaultEventTypes() {
            return Collections.singleton(Event.GameEvent.GAME_OVER);
        }

    }

    /**
     * The number of decisions (with more than one action) made by each player
     *
     * @param actionSpaceRecord the player and number of actions for each decision
     */
    private static void recordPlayerDecisions(List<Pair<Integer, Integer>> actionSpaceRecord, int nPlayers, Map<String, Object> records) {
        int[] playerDecisions = new int[nPlayers];
        for (Pair<Integer, Integer> record : actionSpaceRecord)
            if (record.b > 1)
                playerDecisions[record.a]++;
        for (int p = 0; p < nPlayers; p++)
            records.put("Decisions-P" + p, playerDecisions[p]);
    }

    private static Map<String, Class<?>> playerDecisionColumns(int nPlayers) {
        Map<String, Class<?>> columns = new HashMap<>();
        for (int p = 0; p < nPlayers; p++)
            columns.put("Decisions-P" + p, Integer.class);
        return columns;
    }

    public static class Decisions extends AbstractMetric {

        @Override
        public Map<String, Class<?>> getColumns(int nPlayersPerGame, Set<String> playerNames) {
            Map<String, Class<?>> columns = new HashMap<>();
            columns.put("ActionsPerTurn (Sum)", Integer.class);
            columns.put("Decisions", Integer.class);
            columns.put("DecisionPoints (Mean)", Double.class);
            columns.putAll(playerDecisionColumns(nPlayersPerGame));
            return columns;
        }

        @Override
        protected boolean _run(MetricsGameListener listener, Event e, Map<String, Object> records) {

            List<Pair<Integer, Integer>> actionSpaceRecord = listener.getGame().getActionSpaceSize();
            TAGStatSummary statsDecisionsAll = actionSpaceRecord.stream()
                    .map(r -> r.b)
                    .collect(new TAGSummariser());
            TAGStatSummary statsDecisions = actionSpaceRecord.stream()
                    .map(r -> r.b)
                    .filter(size -> size > 1)
                    .collect(new TAGSummariser());

            records.put("ActionsPerTurn (Sum)", listener.getGame().getNActionsPerTurn());
            records.put("Decisions", statsDecisions.n());
            records.put("DecisionPoints (Mean)", statsDecisions.n() * 1.0 / statsDecisionsAll.n());
            recordPlayerDecisions(actionSpaceRecord, e.state.getNPlayers(), records);
            return true;
        }

        @Override
        public Set<IGameEvent> getDefaultEventTypes() {
            return Collections.singleton(Event.GameEvent.GAME_OVER);
        }
    }

    /**
     * The decisions (with more than one action) made by each player in the round just ended, and the number of rounds
     * played so far. At GAME_OVER the round is the last one if it did not end with a ROUND_OVER (as when the game ends
     * mid-round, or a game ends without ending its last round), and is empty otherwise.
     */
    public static class RoundDecisions extends AbstractMetric {
        // where the current round starts in the game's record of action space sizes
        private int roundStart;

        @Override
        public Map<String, Class<?>> getColumns(int nPlayersPerGame, Set<String> playerNames) {
            Map<String, Class<?>> columns = playerDecisionColumns(nPlayersPerGame);
            columns.put("Rounds", Integer.class);
            return columns;
        }

        @Override
        protected boolean _run(MetricsGameListener listener, Event e, Map<String, Object> records) {
            List<Pair<Integer, Integer>> actionSpaceRecord = listener.getGame().getActionSpaceSize();
            // the round counter is not yet incremented for the round that has ended, so in round 0 there has been no
            // earlier ROUND_OVER in this game
            int round = e.state.getRoundCounter();
            int start = round == 0 ? 0 : roundStart;
            recordPlayerDecisions(actionSpaceRecord.subList(start, actionSpaceRecord.size()), e.state.getNPlayers(), records);
            boolean unfinishedRound = start < actionSpaceRecord.size();
            records.put("Rounds", e.type == ROUND_OVER || unfinishedRound ? round + 1 : round);
            roundStart = actionSpaceRecord.size();
            return true;
        }

        @Override
        public Set<IGameEvent> getDefaultEventTypes() {
            return new HashSet<>(Arrays.asList(ROUND_OVER, GAME_OVER));
        }
    }

    public static class Actions extends AbstractMetric {
        Set<String> playerNames;
        public Actions() {
            super();
        }

        public Actions(Event.GameEvent... args) {
            super(args);
        }

        @Override
        public boolean _run(MetricsGameListener listener, Event e, Map<String, Object> records) {
            Game g = listener.getGame();
            AbstractAction a = e.action.copy();
            AbstractPlayer currentPlayer = g.getPlayers().get(e.playerID);
            int size = e.actions.size();

            if (e.state.isActionInProgress()) {
                e.action = null;
            }

            records.put("Player-" + e.playerID, e.action == null ? null : e.action.toString());
            records.put(currentPlayer.toString(), e.action == null ? null : e.action.toString());
            records.put("Size-" + currentPlayer, size);

            records.put("Actions Played", e.action == null ? null : e.action.toString());
            records.put("Actions Played Description", e.action == null ? null : e.action.getString(e.state));
            records.put("Action Space Size", size);
            records.put("Phase", e.state.getGamePhase().toString());

            e.action = a;
            return true;
        }

        @Override
        public Set<IGameEvent> getDefaultEventTypes() {
            return Collections.singleton(ACTION_CHOSEN);
        }

        @Override
        public Map<String, Class<?>> getColumns(int nPlayersPerGame, Set<String> playerNames) {
            this.playerNames = playerNames;
            Map<String, Class<?>> columns = new HashMap<>();
            for (int i = 0; i < nPlayersPerGame; i++) {
                columns.put("Player-" + i, String.class);
            }
            for (String playerName : playerNames) {
                columns.put(playerName, String.class);
                columns.put("Size-" + playerName, Integer.class);
            }
            columns.put("Actions Played", String.class);
            columns.put("Actions Played Description", String.class);
            columns.put("Action Space Size", Integer.class);
            columns.put("Phase", String.class);
            return columns;
        }
    }


    /**
     * Records the actions taken during the game
     * This is 'Reduced' compared to the Actions metric in that it does not have separate columns for each player
     * Instead of having separate columns for 'Player-2', 'Player-3' etc, it has a single column 'Player' with
     * the player ID taking the action. (And similarly for PlayerName)
     * This simplifies data analysis in some circumstances (in others the Actions metric is more useful)
     */
    public static class ActionsReduced extends AbstractMetric {
        public ActionsReduced() {
            super();
        }

        public ActionsReduced(Event.GameEvent... args) {
            super(args);
        }

        @Override
        public boolean _run(MetricsGameListener listener, Event e, Map<String, Object> records) {
            Game g = listener.getGame();
            AbstractPlayer currentPlayer = g.getPlayers().get(e.playerID);
            int size = e.actions.size();

            records.put("Player", e.playerID);
            records.put("PlayerType", currentPlayer.toString());
            records.put("Size", size);

            records.put("Action", e.action == null ? null : e.action.toString());
            records.put("ActionClass", e.action.getClass().getSimpleName());
            records.put("ActionDescription", e.action == null ? null : e.action.getString(e.state));
            records.put("Phase", e.state.getGamePhase().toString());
            return true;
        }

        @Override
        public Set<IGameEvent> getDefaultEventTypes() {
            return Collections.singleton(ACTION_CHOSEN);
        }

        @Override
        public Map<String, Class<?>> getColumns(int nPlayersPerGame, Set<String> playerNames) {
            Map<String, Class<?>> columns = new HashMap<>();
            columns.put("Player", Integer.class);
            columns.put("PlayerType", String.class);
            columns.put("Size", Integer.class);
            columns.put("Action", String.class);
            columns.put("ActionClass", String.class);
            columns.put("ActionDescription", String.class);
            columns.put("Phase", String.class);
            return columns;
        }
    }

    public static class Winner extends AbstractMetric {
        public Winner() {
            super();
        }

        public Winner(Event.GameEvent... args) {
            super(args);
        }

        @Override
        public boolean _run(MetricsGameListener listener, Event e, Map<String, Object> records) {
            // iterate through player results in game state and find the winner
            int winner = -1;
            for (int i = 0; i < e.state.getNPlayers(); i++) {
                if (e.state.getPlayerResults()[i] == CoreConstants.GameResult.WIN_GAME) {
                    winner = i;
                    break;
                }
            }
            records.put("PlayerIdx", String.valueOf(winner));
            return true;
        }

        @Override
        public Set<IGameEvent> getDefaultEventTypes() {
            return Collections.singleton(GAME_OVER);
        }

        @Override
        public Map<String, Class<?>> getColumns(int nPlayersPerGame, Set<String> playerNames) {
            return new HashMap<>() {{
                put("PlayerIdx", String.class);
            }};
        }
    }

    public static class ScoresPerRound extends AbstractMetric {

        ArrayList<Double> scoreArrayPerRound = new ArrayList<>();
        @Override
        protected boolean _run(MetricsGameListener listener, Event e, Map<String, Object> records) {
            if (e.type == Event.GameEvent.ROUND_OVER) {
                for (int i=0; i<e.state.getNPlayers(); i++) {
                    scoreArrayPerRound.add(e.state.getGameScore(i));
                }
                return false;
            }
            if (e.type == Event.GameEvent.GAME_OVER) {
                for (int i=0; i<e.state.getNPlayers(); i++) {
                    scoreArrayPerRound.add(e.state.getGameScore(i));
                }
                String scoreArrayStr = scoreArrayPerRound.toString();
                records.put("ScoresPerRound", scoreArrayStr);
                return true;
            }
            return false;
        }

        @Override
        public void notifyGameOver() {
            super.notifyGameOver();
            scoreArrayPerRound.clear();
        }

        @Override
        public Set<IGameEvent> getDefaultEventTypes() {
            return Set.of(Event.GameEvent.ROUND_OVER, Event.GameEvent.GAME_OVER);
        }
        @Override
        public Map<String, Class<?>> getColumns(int nPlayersPerGame, Set<String> playerNames) {
            Map<String, Class<?>> columns = new HashMap<>();
            columns.put("ScoresPerRound", String.class);
            return columns;
        }
    }

    public static abstract class ActionsCount extends AbstractMetric {
        // TODO let inheritor do proper initialization of actionsTracked somehow
        protected Set<Class<?>> actionsTracked;
        protected final HashMap<String, Integer> actionsCount = new HashMap<>();
        @Override
        protected final boolean _run(MetricsGameListener listener, Event e, Map<String, Object> records) {
            if (e.type == Event.GameEvent.ACTION_CHOSEN) {
                updateActionCount(e.action);
                return false;
            }
            if (e.type == Event.GameEvent.GAME_OVER) {
                return updateRecord(records);
            }
            return false;
        }

        protected void updateActionCount(AbstractAction a) {
            if (actionsTracked.contains(a.getClass())) {
                String actionName = a.getClass().getSimpleName();
                actionsCount.put(actionName, actionsCount.getOrDefault(actionName, 0) + 1);
            }
        }

        protected boolean updateRecord(Map<String, Object> records) {
            for (Class<?> a : actionsTracked) {
                String actionName = a.getSimpleName();
                records.put(actionName, actionsCount.getOrDefault(actionName, 0));
            }
            return true;
        }

        @Override
        public void notifyGameOver() {
            super.notifyGameOver();
            actionsCount.clear();
        }

        @Override
        public Set<IGameEvent> getDefaultEventTypes() {
            return Set.of(Event.GameEvent.ACTION_CHOSEN, Event.GameEvent.GAME_OVER);
        }

        @Override
        public Map<String, Class<?>> getColumns(int nPlayersPerGame, Set<String> playerNames) {
            if (actionsTracked == null) {
                initializeActionsTracked();
            }
            Map<String, Class<?>> columns = new HashMap<>();
            for (Class<?> a : actionsTracked) {
                columns.put(a.getSimpleName(), Integer.class);
            }
            return columns;
        }

        // Initialize actionsTracked, have to implement this
        protected abstract void initializeActionsTracked();
    }

    /**
     * Returns the total number of components in the state as the first element of the returned value
     * and an array of the counts that are hidden to each player
     * <p>
     *
     * @param state where components are to be counted.
     * @return The total number of components
     */
    public static Pair<Integer, int[]> countComponents(AbstractGameState state) {
        int[] hiddenByPlayer = new int[state.getNPlayers()];
        // we do not include containers in the count...just the lowest-level items
        // open to debate on this. But we are consistent across State Size and Hidden Information stats
        int total = (int) state.getAllComponents().stream().filter(c -> !(c instanceof IComponentContainer)).count();
        for (int p = 0; p < hiddenByPlayer.length; p++)
            hiddenByPlayer[p] = state.getUnknownComponentsIds(p).size();
        return new Pair<>(total, hiddenByPlayer);
    }
}