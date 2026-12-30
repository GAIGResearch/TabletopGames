package games.railwayrivals;

import core.AbstractForwardModel;
import core.CoreConstants.GameResult;
import core.Game;
import games.railwayrivals.actions.BuyFerry;
import games.railwayrivals.actions.ChooseStart;
import games.railwayrivals.actions.EnterRace;
import games.railwayrivals.actions.StayOut;
import games.railwayrivals.actions.StopBuilding;
import games.railwayrivals.components.Run;
import org.junit.Test;

import java.util.Set;

import static games.railwayrivals.RailwayRivalsTestUtils.*;
import static org.junit.Assert.*;

/**
 * A whole game on the France map from Paris, with ferries to England and a line to Belgium.
 */
public class RailwayRivalsFranceFlowTest {

    /**
     * Makes this town and special destination the only ones left for the next draw.
     */
    private static void setNextDraw(RailwayRivalsGameState state, int town, int special) {
        leaveNumbers(state, town);
        leaveSpecials(state, special);
    }

    private static void assertRace(RailwayRivalsGameState state, int from, int to, int declarer) {
        assertEquals(RailwayRivalsPhase.ENTER_RACE, state.getGamePhase());
        assertEquals(new Run(from, to), state.getCurrentRun());
        assertEquals(declarer, state.getCurrentPlayer());
    }

    @Test
    public void gameWithFerriesAndAForeignCountry() {
        // Every roll is a 5, everyone starts at Paris, and all three races are special. There are no offers.
        Game game = newGame(3, 31, params("mapFile", FRANCE, "startOption", 1, "averageDie", "5",
                "nRaces", 3, "specialRaces", "1,2,3", "exchangeOfRunningPowers", false, "jointRuns", false));
        RailwayRivalsGameState state = stateOf(game);
        AbstractForwardModel fm = game.getForwardModel();

        // Round 1. Player 0 goes from Paris to Rouen, for a bonus of 6, and on
        play(fm, state, new ChooseStart(hex(state, "L17")));
        playBuilds(fm, state, "L17-K17", "K17-J16", "J16-J15", "J15-J14", "J14-I15");
        // Player 1 goes to Amiens, for a bonus of 6
        play(fm, state, new ChooseStart(hex(state, "L17")));
        playBuilds(fm, state, "L17-K18", "K18-J17", "J17-I17", "I17-H17", "H17-G17");
        // Player 2 builds beside player 0, and pays 1 for the junction and 2 for the half in K17
        play(fm, state, new ChooseStart(hex(state, "L17")));
        playBuilds(fm, state, "L17-K17");
        play(fm, state, new StopBuilding());
        assertArrayEquals(new int[]{29, 26, 17}, state.money);

        // Round 2. Player 1 goes to Belgium, with all 5 points, which ends their turn
        playBuilds(fm, state, "G17-F17", "F17-E18", "E18-D18", "D18-C18", "C18-B18");
        // Player 2 builds beside player 0 again, and pays 1 + 4
        assertEquals(2, state.getCurrentPlayer());
        playBuilds(fm, state, "K17-J16");
        play(fm, state, new StopBuilding());
        // Player 0 goes to Dieppe
        playBuilds(fm, state, "I15-H14", "H14-G14");
        play(fm, state, new StopBuilding());
        assertArrayEquals(new int[]{34, 26, 12}, state.money);

        // Round 3. Player 0 buys the ferry, but nobody builds, so the stage ends
        play(fm, state, new StopBuilding());
        play(fm, state, new BuyFerry(DIEPPE));
        play(fm, state, new StopBuilding());
        assertArrayEquals(new int[]{28, 26, 12}, state.money);
        assertBuildingStageGoesOn(state);
        setNextDraw(state, 11, 1);
        play(fm, state, new StopBuilding());

        // Paris to England, 7 steps and the ferry of 6. Player 2 has 2 steps of their own, and pays 5 + 5, the most allowed.
        assertRace(state, 11, 1, 0);
        play(fm, state, new EnterRace(route(state, "L17 K17 J16 J15 J14 I15 H14 G14 C12", 0, 0, 0, 0, 0, 0, 0, 0)));
        assertRace(state, 11, 1, 2);
        assertTrue(state.getToAct().isEmpty());
        setNextDraw(state, 12, 2);
        play(fm, state, new EnterRace(route(state, "L17 K17 J16 J15 J14 I15 H14 G14 C12", 2, 2, 0, 0, 0, 0, 0, 0)));
        // they draw: 28 + 10 + 15, 26, 12 - 10 + 15
        assertArrayEquals(new int[]{53, 26, 17}, state.money);

        // Paris to Belgium, 10 steps, with player 1 alone
        assertRace(state, 12, 2, 1);
        assertTrue(state.getToAct().isEmpty());
        play(fm, state, new EnterRace(route(state, "L17 K18 J17 I17 H17 G17 F17 E18 D18 C18 B18", 1, 1, 1, 1, 1, 1, 1, 1, 1, 1)));
        assertArrayEquals(new int[]{53, 46, 17}, state.money);

        // Extra building, the poorest first
        assertEquals(RailwayRivalsPhase.EXTRA_BUILDING, state.getGamePhase());
        assertEquals(2, state.getCurrentPlayer());
        play(fm, state, new StopBuilding());
        // Player 1 is the first to Dunkerque, for 1 and a bonus of 6, and buys the ferry
        playBuilds(fm, state, "C18-B17");
        play(fm, state, new BuyFerry(DUNKERQUE));
        assertEquals(9, state.getBuildingPoints());
        play(fm, state, new StopBuilding());
        assertArrayEquals(new int[]{53, 45, 17}, state.money);          // 46 - 1 + 6 - 6
        assertArrayEquals(new int[]{-1, -1, 0, -1, -1, 1}, state.ferryOwner);
        setNextDraw(state, 31, 1);
        play(fm, state, new StopBuilding());

        // Amiens to England. Player 0 has to go back by Paris, on 5 steps of player 1, and player 1 has 5 + 5 by Dunkerque.
        assertRace(state, 31, 1, 0);
        assertActions(Set.of(new StayOut(), new EnterRace(route(state, "G17 H17 I17 J17 K18 L17 K17 J16 J15 J14 I15 H14 G14 C12",
                1, 1, 1, 1, 1, 0, 0, 0, 0, 0, 0, 0, 0))), state);
        enter(fm, state);
        assertRace(state, 31, 1, 1);
        play(fm, state, new EnterRace(route(state, "G17 F17 E18 D18 C18 B17 B14", 1, 1, 1, 1, 1, 1)));
        // player 2 could go the same way as player 0, for 5 to player 1 and 5 + 5 to player 0
        assertRace(state, 31, 1, 2);
        assertActions(Set.of(new StayOut(), new EnterRace(route(state, "G17 H17 I17 J17 K18 L17 K17 J16 J15 J14 I15 H14 G14 C12",
                1, 1, 1, 1, 1, 2, 2, 0, 0, 0, 0, 0, 0))), state);
        play(fm, state, new StayOut());

        assertGameOver(state);
        assertArrayEquals(new int[]{58, 70, 17}, state.money);          // 53 - 5 + 10, 45 + 5 + 20
        assertArrayEquals(new GameResult[]{GameResult.LOSE_GAME, GameResult.WIN_GAME, GameResult.LOSE_GAME},
                state.getPlayerResults());
    }
}
