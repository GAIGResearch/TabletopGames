package core;

import core.PlayerClockTest.SlowPlayer;
import core.actions.AbstractAction;
import games.GameType;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import players.ComparisonPlayer;
import players.PlayerConstants;
import players.basicMCTS.BasicMCTSPlayer;
import players.rhea.RHEAParams;
import players.rhea.RHEAPlayer;
import players.rmhc.RMHCPlayer;
import players.search.MaxNSearchPlayer;
import players.simple.RandomPlayer;

import java.util.List;
import java.util.Random;

import static org.junit.Assert.*;
import static players.PlayerConstants.*;
import static utilities.ElapsedCpuTimerTest.spin;

public class BudgetClockTest {

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();
    private AbstractForwardModel fm;
    private AbstractGameState state;
    private List<AbstractAction> actions;

    @Before
    public void setup() {
        Game game = GameType.TicTacToe.createGameInstance(2, 1);
        fm = game.getForwardModel();
        state = game.getGameState();
        actions = fm.computeAvailableActions(state);
    }

    private static <P extends AbstractPlayer> P withBudget(P player, PlayerConstants budgetType, int budget) {
        player.getParameters().setParameterValue("budgetType", budgetType);
        player.getParameters().setParameterValue("budget", budget);
        return player;
    }

    private static void assertBetween(long min, long max, long actual) {
        assertTrue(actual + " should be from " + min + " to " + max, actual >= min && actual <= max);
    }

    @Test
    public void onlyDecisionsAreCharged() {
        SlowPlayer player = withBudget(new SlowPlayer(30), BUDGET_GAME_SECONDS, 20);
        player.getAction(state, actions);
        player.getAction(state, actions);
        long remaining = player.getBudgetClock().remainingMillis();
        assertBetween(19_000, 20_000 - 50, remaining);

        spin(30);
        assertEquals("between decisions", remaining, player.getBudgetClock().remainingMillis());
        player.getAction(state, actions.subList(0, 1));
        assertEquals("with only one action", remaining, player.getBudgetClock().remainingMillis());
    }

    @Test
    public void gameClockIsFullOnlyAtTheStartOfAGame() {
        SlowPlayer player = withBudget(new SlowPlayer(50), BUDGET_GAME_SECONDS, 20);
        player.getAction(state, actions);
        state.roundCounter = 1;
        player.getAction(state, actions);
        assertBetween(19_000, 20_000 - 80, player.getBudgetClock().remainingMillis());

        player.initializePlayer(state);
        player.getAction(state, actions);
        assertBetween(20_000 - 80, 20_000 - 40, player.getBudgetClock().remainingMillis());
    }

    @Test
    public void playersInAComparisonPlayerStartEachGameWithAFullClock() {
        SlowPlayer player = withBudget(new SlowPlayer(50) {
            @Override
            public SlowPlayer copy() {
                return this;
            }
        }, BUDGET_GAME_SECONDS, 20);
        ComparisonPlayer comparison = new ComparisonPlayer(List.of(player), folder.getRoot().getPath());
        player.getAction(state, actions);
        player.getAction(state, actions);
        comparison.initializePlayer(state);
        player.getAction(state, actions);
        assertBetween(20_000 - 80, 20_000 - 40, player.getBudgetClock().remainingMillis());
    }

    @Test
    public void roundClockIsFullAtTheFirstDecisionInEachRound() {
        SlowPlayer player = withBudget(new SlowPlayer(50), BUDGET_ROUND_SECONDS, 2);
        player.getAction(state, actions);
        player.getAction(state, actions);
        assertBetween(1_000, 2_000 - 80, player.getBudgetClock().remainingMillis());

        state.roundCounter = 1;
        player.getAction(state, actions);
        assertBetween(2_000 - 80, 2_000 - 40, player.getBudgetClock().remainingMillis());
    }

    @Test
    public void clockStopsIfTheDecisionFails() {
        AbstractPlayer player = withBudget(new RandomPlayer(new Random(1)) {
            @Override
            public AbstractAction _getAction(AbstractGameState gameState, List<AbstractAction> possibleActions) {
                assertTrue(getBudgetClock().isRunning());
                throw new UnsupportedOperationException();
            }
        }, BUDGET_GAME_SECONDS, 2);
        assertThrows(UnsupportedOperationException.class, () -> player.getAction(state, actions));
        assertFalse(player.getBudgetClock().isRunning());
    }

    @Test
    public void noClockForOtherBudgets() {
        SlowPlayer player = withBudget(new SlowPlayer(0), BUDGET_TIME, 20);
        player.getAction(state, actions);
        assertNull(player.getBudgetClock());
    }

    @Test
    public void playersThatDoNotUseTheClockRejectIt() {
        for (PlayerConstants budgetType : List.of(BUDGET_GAME_SECONDS, BUDGET_ROUND_SECONDS)) {
            for (AbstractPlayer player : List.of(new RHEAPlayer(new RHEAParams()), new RMHCPlayer(), new BasicMCTSPlayer(), new MaxNSearchPlayer())) {
                withBudget(player, budgetType, 1);
                player.setForwardModel(fm);
                player.initializePlayer(state);
                IllegalArgumentException e = assertThrows(player.toString(), IllegalArgumentException.class,
                        () -> player.getAction(state.copy(), actions));
                assertEquals(player.getClass().getSimpleName() + " does not support " + budgetType + " yet", e.getMessage());
            }
        }
    }

    @Test
    public void maxNStillConvertsOtherBudgetsToTime() {
        assertEquals(BUDGET_TIME, withBudget(new MaxNSearchPlayer(), BUDGET_FM_CALLS, 10).getParameters().budgetType);
    }
}
