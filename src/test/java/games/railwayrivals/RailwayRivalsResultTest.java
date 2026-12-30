package games.railwayrivals;

import core.CoreConstants.GameResult;
import games.railwayrivals.actions.StayOut;
import org.junit.Test;

import static core.CoreConstants.GameResult.*;
import static games.railwayrivals.RailwayRivalsTestUtils.*;
import static org.junit.Assert.*;

/**
 * Who wins, once the last race is over.
 */
public class RailwayRivalsResultTest {

    private final RailwayRivalsForwardModel fm = new RailwayRivalsForwardModel();

    /**
     * The last race, which only player 0 can enter.
     */
    private RailwayRivalsGameState lastRace(int... money) {
        RailwayRivalsGameState state = raceState(money.length);
        layTrack(state, 0, "A55", "B54", "C54", "D54");
        state.money = money;
        startRace(fm, state, 41, 42);
        assertTrue(state.isNotTerminal());
        return state;
    }

    private void assertResultsWithNoEntry(int[] money, GameResult... expected) {
        RailwayRivalsGameState state = lastRace(money);
        play(fm, state, new StayOut());
        assertGameOver(state);
        assertArrayEquals(expected, state.getPlayerResults());
    }

    @Test
    public void mostMoneyWins() {
        assertResultsWithNoEntry(new int[]{12, 30, 5}, LOSE_GAME, WIN_GAME, LOSE_GAME);
        assertResultsWithNoEntry(new int[]{-3, -2, -1}, LOSE_GAME, LOSE_GAME, WIN_GAME);
    }

    @Test
    public void equalMoneyIsADraw() {
        assertResultsWithNoEntry(new int[]{30, 5, 30}, DRAW_GAME, LOSE_GAME, DRAW_GAME);
    }

    @Test
    public void prizeOfTheLastRaceCounts() {
        RailwayRivalsGameState state = lastRace(12, 30, 5);
        enter(fm, state);
        assertGameOver(state);
        assertArrayEquals(new int[]{32, 30, 5}, state.money);           // 12 + 20
        assertArrayEquals(new GameResult[]{WIN_GAME, LOSE_GAME, LOSE_GAME}, state.getPlayerResults());
    }
}
