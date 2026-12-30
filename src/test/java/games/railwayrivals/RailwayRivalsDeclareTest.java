package games.railwayrivals;

import games.railwayrivals.actions.EnterRace;
import games.railwayrivals.actions.StayOut;
import games.railwayrivals.components.Route;
import games.railwayrivals.components.Run;
import org.junit.Test;

import java.util.*;

import static games.railwayrivals.RailwayRivalsTestUtils.*;
import static org.junit.Assert.*;

/**
 * Declaring before a race: who is asked, in what order, and what they can do. The race is from Derby (A55) to Nottingham
 * (D54).
 */
public class RailwayRivalsDeclareTest {

    private static final String[] THREE_STEPS = {"A55", "B54", "C54", "D54"};

    private final RailwayRivalsForwardModel fm = new RailwayRivalsForwardModel();

    @Test
    public void richestPlayerDeclaresFirstAndTiesGoBySeat() {
        RailwayRivalsGameState state = raceState(4);
        for (int p = 0; p < 4; p++)
            layTrack(state, p, THREE_STEPS);
        state.money = new int[]{10, 30, 20, 30};
        int round = state.getRoundCounter();
        startRace(fm, state, 41, 42);
        assertEquals(List.of(3, 2, 0), state.getToAct());
        assertEquals(1, state.getFirstPlayer());
        assertEquals(round + 1, state.getRoundCounter());
        for (int player : new int[]{1, 3, 2, 0}) {
            assertEquals(player, state.getCurrentPlayer());
            assertEquals(new Run(41, 42), state.getCurrentRun());
            play(fm, state, new StayOut());
        }
        assertGameOver(state);
    }

    @Test
    public void eachRaceIsARound() {
        RailwayRivalsGameState state = raceState(3);
        layTrack(state, 0, THREE_STEPS);
        layTrack(state, 2, THREE_STEPS);
        state.money = new int[]{20, 20, 25};
        state.heldOver.add(new Run(42, 41));
        startRace(fm, state, 41, 42);
        int round = state.getRoundCounter();
        assertEquals(2, state.getFirstPlayer());
        play(fm, state, new StayOut());
        enter(fm, state);
        // player 0 has won 20, and is now the richest
        assertEquals(new Run(42, 41), state.getCurrentRun());
        assertEquals(round + 1, state.getRoundCounter());
        assertEquals(0, state.getCurrentPlayer());
        assertEquals(0, state.getFirstPlayer());
        assertEquals(List.of(2), state.getToAct());
    }

    @Test
    public void playerWithNoRouteIsNotAsked() {
        RailwayRivalsGameState state = raceState(4);
        layTrack(state, 0, THREE_STEPS);
        // player 1 has no track, and that of player 3 only leaves the line
        layTrack(state, 2, THREE_STEPS);
        layTrack(state, 3, "B54", "B53");
        state.money = new int[]{10, 50, 20, 40};
        startRace(fm, state, 41, 42);
        assertEquals(2, state.getCurrentPlayer());
        assertEquals(2, state.getFirstPlayer());
        assertEquals(List.of(0), state.getToAct());
        assertEquals(List.of(), state.getRouteOptions(1));
        assertEquals(List.of(), state.getRouteOptions(3));
        assertEquals(List.of(route(state, "A55 B54 C54 D54", 0, 0, 0)), state.getRouteOptions(0));
    }

    /**
     * Player 0 can go by the track of player 1 in 3 steps, or by their own in 4, and is asked first. Player 1 has only the
     * first way. There are no offers, as the two could otherwise run a joint train.
     */
    private RailwayRivalsGameState twoWaysForPlayer0() {
        RailwayRivalsGameState state = raceState(3, "exchangeOfRunningPowers", false, "jointRuns", false);
        layTrack(state, 0, "A55", "B54");
        layTrack(state, 0, "A55", "B55", "C56", "D55", "D54");
        layTrack(state, 1, THREE_STEPS);
        state.money = new int[]{30, 20, 10};
        startRace(fm, state, 41, 42);
        return state;
    }

    @Test
    public void playerEntersWithOneOfTheirRoutesOrStaysOut() {
        RailwayRivalsGameState state = twoWaysForPlayer0();
        assertEquals(0, state.getCurrentPlayer());
        assertActions(Set.of(new EnterRace(route(state, "A55 B54 C54 D54", 0, 1, 1)),
                new EnterRace(route(state, "A55 B55 C56 D55 D54", 0, 0, 0, 0)), new StayOut()), state);
        play(fm, state, new StayOut());
        assertNull(state.getEntry(0));
        assertEquals(1, state.getCurrentPlayer());
        assertActions(Set.of(new EnterRace(route(state, "A55 B54 C54 D54", 1, 1, 1)), new StayOut()), state);
    }

    @Test
    public void nothingIsPaidUntilEveryoneHasDeclared() {
        RailwayRivalsGameState state = twoWaysForPlayer0();
        Route route = route(state, "A55 B54 C54 D54", 0, 1, 1);
        play(fm, state, new EnterRace(route));
        assertEquals(route, state.getEntry(0));
        assertArrayEquals(new int[]{30, 20, 10}, state.money);
        play(fm, state, new StayOut());
        // 2 to player 1, though they stayed out; and player 0, alone in the race, wins 20
        assertArrayEquals(new int[]{48, 22, 10}, state.money);
    }

    @Test
    public void raceIsClearedAwayWhenItIsOver() {
        RailwayRivalsGameState state = raceState(3);
        layTrack(state, 0, THREE_STEPS);
        layTrack(state, 1, THREE_STEPS);
        layTrack(state, 2, "D3", "D4", "D5", "D6", "E7", "F6");
        state.heldOver.add(new Run(31, 24));
        startRace(fm, state, 41, 42);
        everyoneEnters(fm, state);
        // only player 2 has a route in the next race
        assertEquals(new Run(31, 24), state.getCurrentRun());
        assertArrayEquals(new Route[3], state.entries);
        assertEquals(List.of(List.of(), List.of(), List.of(route(state, "D3 D4 D5 D6 E7 F6", 2, 2, 2, 2, 2))),
                state.routeOptions);
        enter(fm, state);
        assertGameOver(state);
        assertArrayEquals(new Route[3], state.entries);
        assertEquals(List.of(List.of(), List.of(), List.of()), state.routeOptions);
    }
}
