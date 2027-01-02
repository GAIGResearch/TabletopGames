package players.mcts;

import evaluation.metrics.AbstractMetric;
import evaluation.metrics.Event;
import evaluation.metrics.MetricsTestRunner;
import games.GameType;
import games.gofish.metrics.GoFishTightInfoKey;
import org.junit.Test;
import players.PlayerConstants;
import players.simple.RandomPlayer;
import tech.tablesaw.api.Row;
import tech.tablesaw.api.Table;

import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

public class MCTSTreeStatsTest {

    /**
     * Columns are named after the metric's class, so a different name is needed to record both TreeStats on one game.
     */
    public static class PITreeStats extends PIMCTSMetrics.TreeStats {
    }

    private Table treeStats(GameType gameType, int nPlayers, Map<String, Object> settings) throws Exception {
        return treeStats(gameType, nPlayers, settings, new MCTSMetrics.TreeStats());
    }

    private Table treeStats(GameType gameType, int nPlayers, Map<String, Object> settings, AbstractMetric... metrics) throws Exception {
        MCTSParams params = new MCTSParams();
        params.setParameterValue("budgetType", PlayerConstants.BUDGET_ITERATIONS);
        params.setParameterValue("budget", 50);
        settings.forEach(params::setParameterValue);
        Table table = MetricsTestRunner.runFocus(gameType, nPlayers, null,
                List.of(new MCTSPlayer(params, "MCTS"), new RandomPlayer()), nPlayers, false,
                metrics).get(Event.GameEvent.ACTION_CHOSEN);
        assertTrue(table.rowCount() > 0);
        return table;
    }

    private double value(Row row, String column) {
        return row.getNumber("TreeStats(" + column + ")");
    }

    private void actingPlayerMatchesBestActionValue(Table table) {
        for (Row row : table)
            assertEquals(value(row, "BestActionValue"),
                    value(row, "BestActionValueP" + (int) value(row, "PlayerID")), 1e-6);
    }

    @Test
    public void bestActionValueIsRecordedForEachPlayer() throws Exception {
        for (MCTSEnums.OpponentTreePolicy policy : List.of(MCTSEnums.OpponentTreePolicy.OneTree, MCTSEnums.OpponentTreePolicy.MultiTree)) {
            Table table = treeStats(GameType.LoveLetter, 3, Map.of("opponentTreePolicy", policy));
            actingPlayerMatchesBestActionValue(table);
            assertFalse(table.containsColumn("TreeStats(BestActionValueP3)"));
            boolean othersDiffer = false;
            for (Row row : table) {
                int actor = (int) value(row, "PlayerID");
                for (int p = 0; p < 3; p++)
                    assertFalse(Double.isNaN(value(row, "BestActionValueP" + p)));
                othersDiffer |= value(row, "BestActionValueP" + (actor + 1) % 3) != value(row, "BestActionValueP" + (actor + 2) % 3);
            }
            assertTrue(policy + ": the other players should have their own estimates", othersDiffer);
        }
    }

    @Test
    public void paranoidSearchRecordsNegatedValueForOtherPlayers() throws Exception {
        Table table = treeStats(GameType.LoveLetter, 3, Map.of("paranoid", true));
        actingPlayerMatchesBestActionValue(table);
        for (Row row : table) {
            int actor = (int) value(row, "PlayerID");
            for (int p = 0; p < 3; p++)
                if (p != actor)
                    assertEquals(-value(row, "BestActionValue"), value(row, "BestActionValueP" + p), 1e-6);
        }
    }

    @Test
    public void selfOnlySearchRecordsZeroForAllPlayers() throws Exception {
        for (MCTSEnums.OpponentTreePolicy policy : List.of(MCTSEnums.OpponentTreePolicy.SelfOnly, MCTSEnums.OpponentTreePolicy.MCGSSelfOnly)) {
            Table table = treeStats(GameType.GoFish, 3, Map.of("opponentTreePolicy", policy, "MCGSStateKey", new GoFishTightInfoKey()));
            boolean bestActionHasValue = false;
            for (Row row : table) {
                bestActionHasValue |= value(row, "BestActionValue") != 0.0;
                for (int p = 0; p < 3; p++)
                    assertEquals(0.0, value(row, "BestActionValueP" + p), 0.0);
            }
            assertTrue(policy + ": BestActionValue should still be recorded", bestActionHasValue);
        }
    }

    @Test
    public void piMCTSRecordsTheSameActionValuesForASingleTree() throws Exception {
        for (MCTSEnums.OpponentTreePolicy policy : List.of(MCTSEnums.OpponentTreePolicy.OneTree,
                MCTSEnums.OpponentTreePolicy.SelfOnly, MCTSEnums.OpponentTreePolicy.MultiTree)) {
            Table table = treeStats(GameType.GoFish, 3, Map.of("opponentTreePolicy", policy),
                    new MCTSMetrics.TreeStats(), new PITreeStats());
            for (String column : MCTSMetrics.actionValueColumns(3).keySet())
                for (int r = 0; r < table.rowCount(); r++)
                    assertEquals(policy + " " + column, table.column("TreeStats(" + column + ")").getString(r),
                            table.column("PITreeStats(" + column + ")").getString(r));
        }
    }

    @Test
    public void piMCTSPoolsActionValuesOverDeterminisations() throws Exception {
        Table table = treeStats(GameType.GoFish, 3, Map.of("numDeterminizations", 3, "information", MCTSEnums.Information.Open_Loop,
                "perfectInformationPolicy", MCTSEnums.PerfectInformationPolicy.AverageValue), new PIMCTSMetrics.TreeStats());
        actingPlayerMatchesBestActionValue(table);
        for (Row row : table) {
            assertTrue(value(row, "BestActionValue") >= value(row, "SecondActionValue"));
            assertTrue(value(row, "SecondActionValue") >= value(row, "WorstActionValue"));
            // AverageValue takes the action with the best pooled value
            assertEquals(value(row, "BestActionValue"), value(row, "ActionValue"), 1e-3);
        }
    }
}
