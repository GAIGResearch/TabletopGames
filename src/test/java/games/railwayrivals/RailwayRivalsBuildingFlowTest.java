package games.railwayrivals;

import core.AbstractForwardModel;
import core.Game;
import core.actions.AbstractAction;
import games.railwayrivals.actions.BuildTrack;
import games.railwayrivals.actions.BuyFerry;
import games.railwayrivals.actions.ChooseStart;
import games.railwayrivals.actions.StopBuilding;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

import static games.railwayrivals.RailwayRivalsTestUtils.*;
import static org.junit.Assert.*;

/**
 * The Building Stage played through in real games.
 */
public class RailwayRivalsBuildingFlowTest {

    private static void assertState(RailwayRivalsGameState state, int currentPlayer, int[] money, int[] savedPoints) {
        assertEquals(currentPlayer, state.getCurrentPlayer());
        assertArrayEquals(money, state.money);
        assertArrayEquals(savedPoints, state.savedPoints);
    }

    @Test
    public void threePlayersBuildForThreeRoundsAndThenStop() {
        // every roll is a 3
        Game game = newGame(3, 11, params("averageDie", "3"));
        RailwayRivalsGameState state = stateOf(game);
        AbstractForwardModel fm = game.getForwardModel();

        // Round 1: players 0, 1, 2
        play(fm, state, new ChooseStart(hex(state, "D3")));
        playBuilds(fm, state, "D3-D4", "D4-D5", "D5-D6");
        assertState(state, 1, new int[]{20, 20, 20}, new int[]{0, 0, 0});
        play(fm, state, new ChooseStart(hex(state, "D3")));
        playBuilds(fm, state, "D3-D4");                                 // junction 1 + alongside 2 in D4
        play(fm, state, new StopBuilding());
        assertState(state, 2, new int[]{23, 17, 20}, new int[]{0, 2, 0});
        play(fm, state, new ChooseStart(hex(state, "M47")));
        playBuilds(fm, state, "M47-L47");
        play(fm, state, new StopBuilding());

        // Round 2: players 1, 2, 0
        assertState(state, 1, new int[]{23, 17, 20}, new int[]{0, 2, 2});
        assertTrue(fm.computeAvailableActions(state).stream().noneMatch(a -> a instanceof ChooseStart));
        playBuilds(fm, state, "D4-E4");
        play(fm, state, new StopBuilding());
        assertState(state, 2, new int[]{23, 17, 20}, new int[]{0, 4, 2});     // 2 + 2
        // a hill, 3; the 2 points saved are not enough for the hills beyond
        playBuilds(fm, state, "L47-K48");
        assertState(state, 0, new int[]{23, 17, 20}, new int[]{0, 4, 2});
        playBuilds(fm, state, "D6-E7", "E7-F6");                        // first to Bolton, 6
        play(fm, state, new StopBuilding());

        // Round 3: players 2, 0, 1
        assertState(state, 2, new int[]{29, 17, 20}, new int[]{1, 4, 2});
        playBuilds(fm, state, "K48-L48");                               // hill to hill: 2 saved + 3
        assertState(state, 0, new int[]{29, 17, 20}, new int[]{1, 4, 0});
        play(fm, state, new StopBuilding());
        play(fm, state, new StopBuilding());

        // Round 4: nobody builds
        assertState(state, 0, new int[]{29, 17, 20}, new int[]{4, 7, 0});
        for (int i = 0; i < 3; i++) {
            assertBuildingStageGoesOn(state);
            play(fm, state, new StopBuilding());
        }
        assertBuildingStageOver(state);
    }

    @Test
    public void firstPlayerGoesRoundTheTable() {
        Game game = newGame(6, 12, params("averageDie", "2"));
        RailwayRivalsGameState state = stateOf(game);
        AbstractForwardModel fm = game.getForwardModel();
        for (int round = 0; round < 8; round++)
            for (int i = 0; i < 6; i++) {
                int player = (round + i) % 6;
                assertEquals("round " + round, player, state.getCurrentPlayer());
                assertEquals("round " + round, round % 6, state.getFirstPlayer());
                // everyone builds once a round, so the stage goes on
                if (round == 0) play(fm, state, new ChooseStart(hex(state, "M47")));
                fm.next(state, fm.computeAvailableActions(state).stream()
                        .filter(a -> a instanceof BuildTrack).findFirst().orElseThrow());
                if (state.getCurrentPlayer() == player) play(fm, state, new StopBuilding());
            }
        assertBuildingStageGoesOn(state);
    }

    @Test
    public void franceCanBePlayed() {
        Game game = newGame(3, 13, params("mapFile", FRANCE, "averageDie", "3"));
        RailwayRivalsGameState state = stateOf(game);
        AbstractForwardModel fm = game.getForwardModel();
        play(fm, state, new ChooseStart(hex(state, "M0")));             // Brest
        playBuilds(fm, state, "M0-L0", "L0-L1", "L1-L2");
        play(fm, state, new ChooseStart(hex(state, "AE9")));            // Bordeaux, and over the Garonne
        playBuilds(fm, state, "AE9-AE10");
        play(fm, state, new ChooseStart(hex(state, "X7")));             // La Rochelle
        playBuilds(fm, state, "X7-X8");
        play(fm, state, new StopBuilding());
        assertState(state, 1, new int[]{20, 20, 20}, new int[]{0, 0, 2});
        playBuilds(fm, state, "AE10-AE11");
        assertState(state, 1, new int[]{20, 20, 20}, new int[]{0, 0, 2});
        assertBuildingStageGoesOn(state);
    }

    @Test(timeout = 30000)
    public void randomBuildingRunsToItsEnd() {
        // these games end when 9 towns have a railway, before the limit on rounds
        buildAtRandom(3, 103, params("townsLeftOut", 21));
        buildAtRandom(6, 106, params("townsLeftOut", 21));
    }

    @Test(timeout = 30000)
    public void randomBuildingInFranceRunsToItsEnd() {
        buildAtRandom(3, 113, params("townsLeftOut", 21, "mapFile", FRANCE));
        buildAtRandom(6, 116, params("townsLeftOut", 21, "mapFile", FRANCE, "startOption", 1));
    }

    /**
     * Plays random actions until the stage ends, checking after each that points and money are accounted for.
     */
    private static void buildAtRandom(int nPlayers, long seed, RailwayRivalsParameters params) {
        Game game = newGame(nPlayers, seed, params);
        RailwayRivalsGameState state = stateOf(game);
        AbstractForwardModel fm = game.getForwardModel();
        Random rnd = new Random(seed);
        boolean built = false;
        int steps = 0, rounds = 1;
        while (state.getGamePhase() == RailwayRivalsPhase.BUILDING) {
            assertTrue("the stage did not end within 20000 actions", steps++ < 20000);
            int player = state.getCurrentPlayer(), firstPlayer = state.getFirstPlayer();
            int[] money = state.money.clone();
            int points = state.savedPoints[player] + state.buildingPoints;
            int trackBefore = state.track[player].cardinality();
            List<AbstractAction> actions = fm.computeAvailableActions(state);
            AbstractAction action = actions.get(rnd.nextInt(actions.size()));
            if (state.getStartHex(player) != RailwayRivalsGameState.NOT_STARTED)
                assertEquals(ferriesForSale(state), actions.stream().filter(a -> a instanceof BuyFerry).collect(Collectors.toSet()));

            // a ferry costs money but no points
            int cost = 0, bonus = 0, ferryCost = action instanceof BuyFerry ? 6 : 0;
            if (action instanceof BuildTrack b) {
                cost = costOf(state, b);
                bonus = bonusFor(state, b);
                assertTrue(state.isServedBy(b.from, player));
                assertFalse("built from abroad", state.getMap().isForeign(b.from));
                assertFalse(state.hasTrack(player, state.getMap().side(b.from, b.to)));
            }
            fm.next(state, action);

            built |= cost > 0;
            assertEquals(trackBefore + (cost > 0 ? 1 : 0), state.track[player].cardinality());
            // what the builder pays for track goes to their rivals, and only the bonus comes from the bank
            assertEquals(Arrays.stream(money).sum() + bonus - ferryCost, Arrays.stream(state.money).sum());
            for (int p = 0; p < nPlayers; p++)
                if (p != player) assertTrue(state.money[p] >= money[p]);
            if (state.getGamePhase() != RailwayRivalsPhase.BUILDING) break;
            int pointsLeft = state.savedPoints[player] + (state.getCurrentPlayer() == player ? state.buildingPoints : 0);
            assertEquals(points - cost, pointsLeft);
            if (state.getFirstPlayer() != firstPlayer) {
                assertTrue("a round without building did not end the stage", built);
                built = false;
                rounds++;
            }
        }
        assertTrue(countTownsNotReached(state) <= 21 || !built || rounds == 50);
    }
}
