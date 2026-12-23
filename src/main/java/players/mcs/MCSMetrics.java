package players.mcs;

import core.interfaces.IGameEvent;
import evaluation.listeners.MetricsGameListener;
import evaluation.metrics.AbstractMetric;
import evaluation.metrics.Event;
import evaluation.metrics.IMetricsCollection;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public class MCSMetrics implements IMetricsCollection {
    public static class SearchStats extends AbstractMetric {
        @Override
        protected boolean _run(MetricsGameListener listener, Event event, Map<String, Object> records) {
            if (!(listener.getGame().getPlayers().get(event.state.getCurrentPlayer()) instanceof MCSPlayer player))
                return false;
            MCSPlayer.SearchStatistics stats = player.getLastSearchStatistics();
            if (stats == null || stats.tick() != event.state.getGameTick()) return false;
            records.put("rootBatches", stats.rootBatches());
            records.put("fallbackBatches", stats.fallbackBatches());
            records.put("usedFlatFallback", stats.usedFlatFallback());
            records.put("fmCalls", (double) stats.fmCalls());
            records.put("copyCalls", (double) stats.copyCalls());
            records.put("stateEvaluations", (double) stats.stateEvaluations());
            records.put("actionEvaluations", (double) stats.actionEvaluations());
            records.put("completedRollouts", (double) stats.completedRollouts());
            records.put("nestedDecisions", (double) stats.nestedDecisions());
            records.put("timeMS", (double) stats.elapsedMillis());
            return true;
        }

        @Override
        public Set<IGameEvent> getDefaultEventTypes() { return Set.of(Event.GameEvent.ACTION_CHOSEN); }

        @Override
        public Map<String, Class<?>> getColumns(int nPlayersPerGame, Set<String> playerNames) {
            Map<String, Class<?>> columns = new LinkedHashMap<>();
            columns.put("rootBatches", Integer.class);
            columns.put("fallbackBatches", Integer.class);
            columns.put("usedFlatFallback", Boolean.class);
            for (String key : new String[]{"fmCalls", "copyCalls", "stateEvaluations", "actionEvaluations",
                    "completedRollouts", "nestedDecisions", "timeMS"}) columns.put(key, Double.class);
            return columns;
        }
    }
}
