package players.mcts;

import core.AbstractPlayer;
import core.Game;
import games.GameType;
import org.junit.Test;
import players.PlayerConstants;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;

/**
 * Rollout length counted in turns (rolloutIncrementType TURN), in a game whose turn counter goes back to zero at the
 * end of each round.
 */
public class RolloutTurnIncrementTest {

    /** Records the most rounds any rollout has run for */
    static class RoundsInRollout extends SingleTreeNode {
        static int maxRounds;

        @Override
        protected double[] rollout(int lastActor) {
            // with Information_Set the rollout is played in the open-loop state
            int before = openLoopState.getRoundCounter();
            double[] retValue = super.rollout(lastActor);
            maxRounds = Math.max(maxRounds, openLoopState.getRoundCounter() - before);
            return retValue;
        }
    }

    @Test
    public void aRolloutOfMoreTurnsThanPlayersStopsAfterThoseTurns() {
        // Monopoly has one turn per player in each round
        List<AbstractPlayer> players = new ArrayList<>();
        for (int p = 0; p < 3; p++) {
            MCTSParams params = new MCTSParams();
            params.setRandomSeed(42 + p);
            params.setParameterValue("information", MCTSEnums.Information.Information_Set);
            params.setParameterValue("budgetType", PlayerConstants.BUDGET_ITERATIONS);
            params.setParameterValue("budget", 50);
            params.setParameterValue("maxTreeDepth", 2);
            params.setParameterValue("rolloutIncrementType", MCTSEnums.RolloutIncrement.TURN);
            params.setParameterValue("rolloutLength", 4);
            params.setParameterValue("rolloutTermination", MCTSEnums.RolloutTermination.EXACT);
            players.add(new TestMCTSPlayer(params, RoundsInRollout::new));
        }
        Game game = GameType.Monopoly.createGameInstance(3, 42);
        game.reset(players);

        RoundsInRollout.maxRounds = 0;
        for (int i = 0; i < 10 && game.getGameState().isNotTerminal(); i++)
            game.oneAction();
        // four turns of three players cross at most two round ends
        assertTrue("a rollout ran on for " + RoundsInRollout.maxRounds + " rounds", RoundsInRollout.maxRounds <= 2);
        assertTrue(RoundsInRollout.maxRounds >= 1);
    }
}
