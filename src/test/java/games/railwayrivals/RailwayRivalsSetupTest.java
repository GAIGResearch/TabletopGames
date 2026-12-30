package games.railwayrivals;

import core.Game;
import games.railwayrivals.components.Offer;
import games.railwayrivals.components.Route;
import games.railwayrivals.components.Run;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static games.railwayrivals.RailwayRivalsTestUtils.*;
import static org.junit.Assert.*;

public class RailwayRivalsSetupTest {

    @Test
    public void everyoneStartsWithMoneyAndNoRailway() {
        RailwayRivalsGameState state = newState(4, params());
        for (int p = 0; p < 4; p++) {
            assertEquals(20, state.getMoney(p));
            assertEquals(0, state.getSavedPoints(p));
            assertEquals(RailwayRivalsGameState.NOT_STARTED, state.getStartHex(p));
            assertTrue(state.track[p].isEmpty());
        }
        assertBuildingStageGoesOn(state);
        assertEquals(0, state.getCurrentPlayer());
        assertEquals(List.of(1, 2, 3), state.getToAct());
        assertEquals(35, newState(3, params("startingMoney", 35)).getMoney(2));
    }

    @Test
    public void firstRollIsOneOfTheFacesOfTheAverageDie() {
        Set<Integer> rolls = new HashSet<>();
        for (int seed = 0; seed < 200; seed++) {
            RailwayRivalsParameters params = params();
            params.setRandomSeed(seed);
            RailwayRivalsGameState state = newState(3, params);
            assertEquals(state.getBuildingRoll(), state.getBuildingPoints());
            rolls.add(state.getBuildingRoll());
        }
        assertEquals(Set.of(2, 3, 4, 5), rolls);
    }

    @Test
    public void resetGameStartsAsAFreshOne() {
        Game reused = newGame(3, 1, new RailwayRivalsParameters());
        RailwayRivalsGameState state = stateOf(reused);
        // make every field different from its value at the start
        Arrays.fill(state.money, -5);
        Arrays.fill(state.savedPoints, 7);
        startAt(state, "D3", "D3", "M47");
        for (int p = 0; p < 3; p++)
            layTrack(state, p, "D3", "D4", "D5");
        beginTurn(state, 2, 1, 9);
        state.builtThisRound = true;
        state.setGamePhase(RailwayRivalsPhase.ENTER_RACE);
        state.numbersUsed.set(11, 40);
        state.currentRun = new Run(31, 24);
        state.heldOver.add(new Run(41, 42));
        state.runsDrawn = 5;
        state.racesRun = 4;
        Route route = route(state, "D3 D4 D5", 0, 0);
        Collections.fill(state.routeOptions, List.of(route));
        Arrays.fill(state.entries, route);
        Arrays.fill(state.partners, 1);
        state.refusals.set(2);
        state.offer = new Offer(0, 1, route, true);

        reused.reset(randomPlayers(3, 1), 77);
        RailwayRivalsGameState expected = stateOf(newGame(3, 77, new RailwayRivalsParameters()));
        assertEquals(expected, state);
        assertEquals(expected.hashCode(), state.hashCode());
        assertEquals(0, state.getFirstPlayer());
    }

    @Test
    public void nobodyOwnsAFerryAtTheStart() {
        Game game = newGame(3, 1, params("mapFile", FRANCE));
        int[] notOwned = {-1, -1, -1, -1, -1, -1};
        assertArrayEquals(notOwned, stateOf(game).ferryOwner);
        Arrays.fill(stateOf(game).ferryOwner, 2);
        game.reset(randomPlayers(3, 1), 77);
        assertArrayEquals(notOwned, stateOf(game).ferryOwner);
    }
}
