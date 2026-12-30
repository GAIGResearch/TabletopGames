package games.railwayrivals;

import games.railwayrivals.components.Route;
import games.railwayrivals.components.Run;
import games.railwayrivals.components.Side;
import org.junit.Test;

import java.util.*;

import static games.railwayrivals.RailwayRivalsTestUtils.*;
import static org.junit.Assert.*;

/**
 * The routes players can use for a run, what they cost and how long they are. Most are from Derby (A55, number 41) to
 * Nottingham (D54, number 42), by separate lines through B54 and C54, through B55 and C55, or through B55, C56 and D55.
 */
public class RailwayRivalsRoutesTest {

    private static final Run DERBY_TO_NOTTINGHAM = new Run(41, 42);

    private static final Run NOTTINGHAM_TO_OXFORD = new Run(42, 66);

    private static void assertRoutes(RailwayRivalsGameState state, int player, Run run, Route... expected) {
        List<Route> routes = state.findRoutes(run, player);
        assertEquals(Set.of(expected), new HashSet<>(routes));
        assertEquals("a route is given twice", expected.length, routes.size());
    }

    // Length

    @Test
    public void eachHillEnteredAddsToTheLength() {
        RailwayRivalsGameState state = newState(3, params());
        RailwayRivalsParameters params = state.getParams();
        assertEquals(3, params.getRaceLength(route(state, "A55 B54 C54 D54", 0, 0, 0)));
        assertEquals(5, params.getRaceLength(route(state, "D3 E4 F4 F5 F6", 0, 1, 1, 0)));      // F4 is a hill
        assertEquals(6, params.getRaceLength(route(state, "D3 D4 E5 E6 F6", 0, 0, 0, 0)));      // E5 and E6 are hills
    }

    @Test
    public void hillAtTheStartIsNotEntered() {
        RailwayRivalsGameState state = newState(3, params());
        assertEquals(2, state.getParams().getRaceLength(route(state, "F4 F5 F6", 0, 0)));
        assertEquals(3, state.getParams().getRaceLength(route(state, "F6 F5 F4", 0, 0)));
    }

    @Test
    public void hillDelayIsAParameter() {
        RailwayRivalsGameState state = newState(3, params("hillDelay", 2));
        assertEquals(8, state.getParams().getRaceLength(route(state, "D3 D4 E5 E6 F6", 0, 0, 0, 0)));   // 4 + 2 x 2
    }

    // Fees

    @Test
    public void rivalIsPaidForEachStepOnTheirTrack() {
        RailwayRivalsGameState state = newState(3, params());
        Route route = route(state, "D3 D4 E5 E6 F6", 0, 1, 1, 2);
        assertArrayEquals(new int[]{0, 2, 1}, state.getRaceFees(route, 0));
        // the player's own track is free
        assertArrayEquals(new int[]{1, 0, 1}, state.getRaceFees(route, 1));
    }

    @Test
    public void trackFeeIsAParameter() {
        RailwayRivalsGameState state = newState(3, params("trackFee", 3));
        assertArrayEquals(new int[]{0, 6, 3}, state.getRaceFees(route(state, "D3 D4 E5 E6 F6", 0, 1, 1, 2), 0));
    }

    // Finding routes

    @Test
    public void routeRunsFromTheFirstTownToTheSecond() {
        RailwayRivalsGameState state = newState(3, params());
        layTrack(state, 0, "A55", "B54", "C54", "D54");
        assertRoutes(state, 0, new Run(41, 42), route(state, "A55 B54 C54 D54", 0, 0, 0));
        assertRoutes(state, 0, new Run(42, 41), route(state, "D54 C54 B54 A55", 0, 0, 0));
    }

    @Test
    public void routeUsesSomeOfThePlayersOwnTrack() {
        RailwayRivalsGameState state = newState(4, params());
        layTrack(state, 0, "A55", "B54");
        layTrack(state, 1, "B54", "C54", "D54");
        // player 2 has track that joins the line but is no part of the way
        layTrack(state, 2, "B54", "B53");
        assertRoutes(state, 0, DERBY_TO_NOTTINGHAM, route(state, "A55 B54 C54 D54", 0, 1, 1));
        assertRoutes(state, 1, DERBY_TO_NOTTINGHAM, route(state, "A55 B54 C54 D54", 0, 1, 1));
        assertRoutes(state, 2, DERBY_TO_NOTTINGHAM);
        assertRoutes(state, 3, DERBY_TO_NOTTINGHAM);
    }

    @Test
    public void thereIsNoRouteBetweenTownsNotJoined() {
        RailwayRivalsGameState state = newState(3, params());
        layTrack(state, 0, "A55", "B54", "C54");
        assertRoutes(state, 0, DERBY_TO_NOTTINGHAM);
    }

    @Test
    public void playersUseTheirOwnTrackWhereTheyHaveIt() {
        RailwayRivalsGameState state = newState(3, params());
        layTrack(state, 0, "A55", "B54", "C54", "D54");
        layTrack(state, 1, "A55", "B54", "C54", "D54");
        assertRoutes(state, 0, DERBY_TO_NOTTINGHAM, route(state, "A55 B54 C54 D54", 0, 0, 0));
        assertRoutes(state, 1, DERBY_TO_NOTTINGHAM, route(state, "A55 B54 C54 D54", 1, 1, 1));
    }

    @Test
    public void slowerRouteIsGivenIfItIsCheaper() {
        RailwayRivalsGameState state = newState(3, params());
        layTrack(state, 0, "A55", "B54");
        layTrack(state, 1, "B54", "C54", "D54");
        layTrack(state, 0, "A55", "B55", "C56", "D55", "D54");
        // 3 steps for a payment of 2, or 4 for nothing
        assertRoutes(state, 0, DERBY_TO_NOTTINGHAM, route(state, "A55 B54 C54 D54", 0, 1, 1),
                route(state, "A55 B55 C56 D55 D54", 0, 0, 0, 0));
    }

    @Test
    public void slowerRouteThatIsNoCheaperIsNotGiven() {
        RailwayRivalsGameState state = newState(3, params());
        layTrack(state, 0, "A55", "B54", "C54", "D54");
        layTrack(state, 0, "A55", "B55", "C56", "D55", "D54");
        assertRoutes(state, 0, DERBY_TO_NOTTINGHAM, route(state, "A55 B54 C54 D54", 0, 0, 0));
    }

    @Test
    public void dearerRouteThatIsNoFasterIsNotGiven() {
        RailwayRivalsGameState state = newState(3, params());
        layTrack(state, 0, "A55", "B54", "C54", "D54");
        layTrack(state, 0, "A55", "B55");
        layTrack(state, 1, "B55", "C55", "D54");
        assertRoutes(state, 0, DERBY_TO_NOTTINGHAM, route(state, "A55 B54 C54 D54", 0, 0, 0));
    }

    @Test
    public void routesAreComparedByLengthWithHills() {
        RailwayRivalsGameState state = newState(3, params());
        // 4 steps with two hills, 6 in all, against 5 steps with none
        layTrack(state, 0, "D3", "D4", "E5", "E6", "F6");
        layTrack(state, 0, "D4", "D5", "D6", "E7", "F6");
        assertRoutes(state, 0, new Run(31, 24), route(state, "D3 D4 D5 D6 E7 F6", 0, 0, 0, 0, 0));
    }

    @Test
    public void onlyOneOfEqualRoutesIsGiven() {
        RailwayRivalsGameState state = newState(3, params());
        layTrack(state, 0, "A55", "B54", "C54", "D54");
        layTrack(state, 0, "A55", "B55", "C55", "D54");
        List<Route> routes = state.findRoutes(DERBY_TO_NOTTINGHAM, 0);
        assertEquals(1, routes.size());
        assertTrue(Set.of(route(state, "A55 B54 C54 D54", 0, 0, 0), route(state, "A55 B55 C55 D54", 0, 0, 0))
                .contains(routes.get(0)));
    }

    @Test
    public void paymentsToEachRivalAreComparedSeparately() {
        RailwayRivalsGameState state = newState(3, params());
        // 2 to player 1, or 1 to player 2, for the same 3 steps
        layTrack(state, 0, "A55", "B54");
        layTrack(state, 1, "B54", "C54", "D54");
        layTrack(state, 0, "A55", "B55", "C55");
        layTrack(state, 2, "C55", "D54");
        assertRoutes(state, 0, DERBY_TO_NOTTINGHAM, route(state, "A55 B54 C54 D54", 0, 1, 1),
                route(state, "A55 B55 C55 D54", 0, 0, 2));
    }

    @Test
    public void playerChoosesWhichRivalToPayOnSharedTrack() {
        RailwayRivalsGameState state = newState(3, params());
        layTrack(state, 0, "A55", "B54");
        layTrack(state, 1, "B54", "C54", "D54");
        layTrack(state, 2, "B54", "C54", "D54");
        Set<List<Integer>> payments = new HashSet<>();
        List<Route> routes = state.findRoutes(DERBY_TO_NOTTINGHAM, 0);
        for (Route route : routes)
            payments.add(List.of(Collections.frequency(route.owners(), 1), Collections.frequency(route.owners(), 2)));
        assertEquals(Set.of(List.of(2, 0), List.of(1, 1), List.of(0, 2)), payments);
        // paying each of them 1 is the same whichever step is whose
        assertEquals(3, routes.size());
    }

    @Test
    public void routeThatCannotBeUsedDoesNotBeatOneThatCan() {
        RailwayRivalsGameState state = newState(3, params());
        // 3 steps, all on the track of player 1; or 4 with one on the player's own, also for a payment of 3
        layTrack(state, 1, "A55", "B54", "C54", "D54");
        layTrack(state, 0, "A55", "B55");
        layTrack(state, 1, "B55", "C56", "D55", "D54");
        assertRoutes(state, 0, DERBY_TO_NOTTINGHAM, route(state, "A55 B55 C56 D55 D54", 0, 1, 1, 1));
    }

    // Special destinations. The run is from Burnley (H3) to the North, which has Preston (D3) and, at the top of the map,
    // C1, E1 and I1.

    private static final Run BURNLEY_TO_THE_NORTH = new Run(23, 3);

    @Test
    public void eachPlayersRouteEndsInWhicheverHexSuitsThem() {
        RailwayRivalsGameState state = newState(3, params());
        layTrack(state, 0, "H3", "G4", "F3", "E4", "D3");
        layTrack(state, 1, "H3", "I3", "I2", "I1");
        assertRoutes(state, 0, BURNLEY_TO_THE_NORTH, route(state, "H3 G4 F3 E4 D3", 0, 0, 0, 0));
        assertRoutes(state, 1, BURNLEY_TO_THE_NORTH, route(state, "H3 I3 I2 I1", 1, 1, 1));
        assertRoutes(state, 2, BURNLEY_TO_THE_NORTH);
    }

    @Test
    public void routesToDifferentHexesAreCompared() {
        RailwayRivalsGameState state = newState(3, params());
        // free either way: 4 to D3, against 5 steps and two hills to E1
        layTrack(state, 0, "H3", "G4", "F3", "E4", "D3");
        layTrack(state, 0, "F3", "E3", "E2", "E1");
        assertRoutes(state, 0, BURNLEY_TO_THE_NORTH, route(state, "H3 G4 F3 E4 D3", 0, 0, 0, 0));

        // now 1 has to be paid to reach D3, so the longer way is worth having too
        state = newState(3, params());
        layTrack(state, 0, "H3", "G4", "F3", "E4");
        layTrack(state, 1, "E4", "D3");
        layTrack(state, 0, "F3", "E3", "E2", "E1");
        assertRoutes(state, 0, BURNLEY_TO_THE_NORTH, route(state, "H3 G4 F3 E4 D3", 0, 0, 0, 1),
                route(state, "H3 G4 F3 E3 E2 E1", 0, 0, 0, 0, 0));
    }

    @Test
    public void routeGoesThroughADestinationHexIfItHasStillToUseThePlayersTrack() {
        RailwayRivalsGameState state = newState(3, params());
        layTrack(state, 1, "H3", "G4", "F3", "E4", "D3");
        layTrack(state, 0, "D3", "C3", "C2", "C1");
        assertRoutes(state, 0, BURNLEY_TO_THE_NORTH, route(state, "H3 G4 F3 E4 D3 C3 C2 C1", 1, 1, 1, 1, 0, 0, 0));
        assertRoutes(state, 1, BURNLEY_TO_THE_NORTH, route(state, "H3 G4 F3 E4 D3", 1, 1, 1, 1));
    }

    // The most that one rival can be paid

    @Test
    public void rivalIsPaidAtMostTen() {
        RailwayRivalsGameState state = newState(3, params());
        layToOxford(state, 0, 0, 6);
        layToOxford(state, 1, 6, 16);
        assertRoutes(state, 0, NOTTINGHAM_TO_OXFORD, toOxford(state, 6, 10));

        state = newState(3, params());
        layToOxford(state, 0, 0, 5);
        layToOxford(state, 1, 5, 16);
        assertRoutes(state, 0, NOTTINGHAM_TO_OXFORD);
        // the other way round only 5 is paid
        assertRoutes(state, 1, NOTTINGHAM_TO_OXFORD, toOxford(state, 5, 11));
    }

    @Test
    public void limitIsForEachRivalAndNotForTheRoute() {
        RailwayRivalsGameState state = newState(3, params());
        layToOxford(state, 0, 0, 4);
        layToOxford(state, 1, 4, 11);
        layToOxford(state, 2, 11, 16);
        assertRoutes(state, 0, NOTTINGHAM_TO_OXFORD, toOxford(state, 4, 7, 5));
    }

    @Test
    public void paymentTooLargeForOneRivalCanBeSplitOnSharedTrack() {
        RailwayRivalsGameState state = newState(3, params());
        layToOxford(state, 0, 0, 5);
        layToOxford(state, 1, 5, 16);
        layToOxford(state, 2, 5, 16);
        // 11 between the two, with 10 at most to either: 1 to 10 for player 1
        Set<Integer> toPlayer1 = new TreeSet<>();
        List<Route> routes = state.findRoutes(NOTTINGHAM_TO_OXFORD, 0);
        for (Route route : routes) {
            int steps = Collections.frequency(route.owners(), 1);
            assertEquals(11 - steps, Collections.frequency(route.owners(), 2));
            toPlayer1.add(steps);
        }
        assertEquals(Set.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10), toPlayer1);
        assertEquals(10, routes.size());
    }

    @Test
    public void limitIsAParameterInMoney() {
        RailwayRivalsGameState state = newState(3, params("maxFeesPerRival", 9));
        layToOxford(state, 0, 0, 6);
        layToOxford(state, 1, 6, 16);
        assertRoutes(state, 0, NOTTINGHAM_TO_OXFORD);

        // 6 steps at 2 each come to 12, and 5 to 10
        state = newState(3, params("trackFee", 2));
        layToOxford(state, 0, 0, 10);
        layToOxford(state, 1, 10, 16);
        assertRoutes(state, 0, NOTTINGHAM_TO_OXFORD);
        layToOxford(state, 0, 10, 11);
        assertRoutes(state, 0, NOTTINGHAM_TO_OXFORD, toOxford(state, 11, 5));
    }

    @Test(timeout = 10000)
    public void routesAreFoundAcrossAMapFullOfTrack() {
        // the four rivals have track nearly everywhere, and player 0 only on the first step
        RailwayRivalsGameState state = newState(5, params());
        for (int p = 1; p < 5; p++)
            for (Side side : state.getMap().sides())
                if ((side.index() + p) % 4 != 0) state.track[p].set(side.index());
        layTrack(state, 0, "D54", "D55");
        List<Route> routes = state.findRoutes(NOTTINGHAM_TO_OXFORD, 0);

        assertFalse(routes.isEmpty());
        for (Route route : routes) {
            assertTrue(route.owners().contains(0));
            assertEquals(route.hexes().size(), new HashSet<>(route.hexes()).size());
            for (int fee : state.getRaceFees(route, 0))
                assertTrue(fee <= 10);
            for (Route other : routes)
                // with this much track only the total payment is compared
                assertFalse(route != other && state.getParams().getRaceLength(other) <= state.getParams().getRaceLength(route)
                        && Arrays.stream(state.getRaceFees(other, 0)).sum() <= Arrays.stream(state.getRaceFees(route, 0)).sum());
        }
        assertEquals(state.getRunLength(NOTTINGHAM_TO_OXFORD),
                routes.stream().mapToInt(r -> r.owners().size()).min().orElseThrow());
    }
}
