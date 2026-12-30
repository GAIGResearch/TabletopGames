package games.railwayrivals;

import games.railwayrivals.components.Route;
import games.railwayrivals.components.Run;
import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static games.railwayrivals.RailwayRivalsTestUtils.*;
import static org.junit.Assert.*;

/**
 * Runs and races to England (1) by ferry, most of them from Rouen (J14, number 15). The ferry from Dieppe (G14) to C12
 * is 4 hexes long, and the one from Le Havre (I12) to C7 is 8.
 */
public class RailwayRivalsFerryRouteTest {

    private static final Run ROUEN_TO_ENGLAND = new Run(15, 1), LE_HAVRE_TO_ENGLAND = new Run(16, 1),
            CHERBOURG_TO_ENGLAND = new Run(22, 1);

    // all open; they have no hex in common but the ends, unless noted
    private static final String[] TO_LE_HAVRE = {"J14", "I14", "I13", "I12"};
    private static final String[] TO_DIEPPE = {"J14", "I15", "H14", "G14"};
    // has hexes in common with TO_DIEPPE
    private static final String[] TO_DIEPPE_IN_4 = {"J14", "J15", "I15", "H14", "G14"};
    private static final String[] TO_DIEPPE_IN_7 = {"J14", "J15", "J16", "I16", "H16", "G16", "G15", "G14"};
    private static final String[] LE_HAVRE_TO_DIEPPE = {"I12", "H12", "G13", "G14"};

    private final RailwayRivalsForwardModel fm = new RailwayRivalsForwardModel();
    private RailwayRivalsGameState state;

    @Before
    public void setup() {
        state = newState(3, params("mapFile", FRANCE));
        startAt(state, "M0", "M0", "M0");
    }

    private void assertRoutes(int player, Run run, Route... expected) {
        List<Route> routes = state.findRoutes(run, player);
        assertEquals(Set.of(expected), new HashSet<>(routes));
        assertEquals("a route is given twice", expected.length, routes.size());
    }

    // Whether a run is joined, and how long it is

    @Test
    public void ferryJoinsARunOnlyIfSomeoneOwnsIt() {
        layTrack(state, 0, TO_DIEPPE);
        assertFalse(state.isJoined(ROUEN_TO_ENGLAND));
        state.ferryOwner[LE_HAVRE] = 0;
        assertFalse(state.isJoined(ROUEN_TO_ENGLAND));
        state.ferryOwner[DIEPPE] = 2;
        assertTrue(state.isJoined(ROUEN_TO_ENGLAND));
    }

    @Test
    public void ferriesDoNotJoinTwoPorts() {
        // both go to Southampton
        state.ferryOwner[CHERBOURG] = 0;
        state.ferryOwner[LE_HAVRE] = 0;
        assertFalse(state.isJoined(new Run(22, 16)));
        layTrack(state, 0, TO_LE_HAVRE);
        assertFalse(state.isJoined(new Run(22, 15)));
        assertRoutes(0, new Run(22, 15));
        assertRoutes(0, new Run(15, 22));
    }

    @Test
    public void ferryCountsAsItsLengthInARunThatIsJoined() {
        state.ferryOwner[CHERBOURG] = 1;
        assertEquals(5, state.getRunLength(CHERBOURG_TO_ENGLAND));
        layTrack(state, 0, TO_DIEPPE);
        state.ferryOwner[DIEPPE] = 2;
        assertEquals(7, state.getRunLength(ROUEN_TO_ENGLAND));          // 3 + 4
        // 1 step by the ferry of 8, or 4 steps by way of Dieppe
        state.ferryOwner[LE_HAVRE] = 1;
        assertEquals(8, state.getRunLength(LE_HAVRE_TO_ENGLAND));
        layTrack(state, 0, LE_HAVRE_TO_DIEPPE);
        assertEquals(7, state.getRunLength(LE_HAVRE_TO_ENGLAND));       // 3 + 4
    }

    @Test
    public void everyFerryCountsInTheLengthOnTheMap() {
        assertEquals(5, state.getRunLength(CHERBOURG_TO_ENGLAND));
        assertEquals(3, state.getRunLength(new Run(32, 1)));            // Dunkerque
        assertEquals(5, state.getRunLength(new Run(31, 1)));            // Amiens: G17, F16, E16, Boulogne, and 2
        // it is 7 by Dieppe, whether or not someone owns the ferry there
        assertEquals(7, state.getRunLength(LE_HAVRE_TO_ENGLAND));
        state.ferryOwner[DIEPPE] = 1;
        assertEquals(7, state.getRunLength(LE_HAVRE_TO_ENGLAND));
        // but once someone owns the ferry from Le Havre the run is joined, and that is the only way built
        state.ferryOwner[LE_HAVRE] = 1;
        assertEquals(8, state.getRunLength(LE_HAVRE_TO_ENGLAND));
    }

    // Length in a race, and payments

    @Test
    public void ferryTakesTheTimeToEmbarkCrossAndDisembark() {
        RailwayRivalsParameters params = state.getParams();
        assertEquals(6, params.getRaceLength(route(state, "G14 C12", 0)));      // 1 + 4 + 1
        assertEquals(7, params.getRaceLength(route(state, "H7 C7", 0)));        // 1 + 5 + 1
        assertEquals(10, params.getRaceLength(route(state, "I12 C7", 0)));      // 1 + 8 + 1
        assertEquals(4, params.getRaceLength(route(state, "D15 B14", 0)));      // 1 + 2 + 1
        assertEquals(4, params.getRaceLength(route(state, "C16 B14", 0)));      // 1 + 2 + 1
        assertEquals(5, params.getRaceLength(route(state, "B17 B14", 0)));      // 1 + 3 + 1
        assertEquals(9, params.getRaceLength(route(state, "J14 I15 H14 G14 C12", 0, 0, 0, 1)));      // 3 + 6

        params = params("mapFile", FRANCE, "ferryDelay", 0);
        assertEquals(7, params.getRaceLength(route(state, "J14 I15 H14 G14 C12", 0, 0, 0, 1)));      // 3 + 4
    }

    @Test
    public void rivalsPayTheOwnerOfAFerry() {
        Route route = route(state, "J14 I15 H14 G14 C12", 0, 1, 1, 1);
        assertArrayEquals(new int[]{0, 7, 0}, state.getRaceFees(route, 0));     // 2 x 1 + 5
        // it is free to its owner
        assertArrayEquals(new int[]{1, 0, 0}, state.getRaceFees(route, 1));
        assertArrayEquals(new int[]{1, 7, 0}, state.getRaceFees(route, 2));
        state = newState(3, params("mapFile", FRANCE, "ferryFee", 8, "trackFee", 2));
        assertArrayEquals(new int[]{0, 12, 0}, state.getRaceFees(route, 0));    // 2 x 2 + 8
    }

    // Finding routes

    @Test
    public void ferryIsTheLastStepOfARoute() {
        layTrack(state, 0, TO_DIEPPE);
        assertRoutes(0, ROUEN_TO_ENGLAND);
        state.ferryOwner[DIEPPE] = 0;
        assertRoutes(0, ROUEN_TO_ENGLAND, route(state, "J14 I15 H14 G14 C12", 0, 0, 0, 0));
        // or the ferry of a rival
        state.ferryOwner[DIEPPE] = 2;
        assertRoutes(0, ROUEN_TO_ENGLAND, route(state, "J14 I15 H14 G14 C12", 0, 0, 0, 2));
    }

    @Test
    public void ownFerryDoesNotCountAsOwnTrack() {
        layTrack(state, 1, TO_DIEPPE);
        state.ferryOwner[DIEPPE] = 0;
        assertRoutes(0, ROUEN_TO_ENGLAND);
        assertRoutes(1, ROUEN_TO_ENGLAND, route(state, "J14 I15 H14 G14 C12", 1, 1, 1, 0));
        // one step of the player's own is enough
        layTrack(state, 0, "I15", "H14");
        assertRoutes(0, ROUEN_TO_ENGLAND, route(state, "J14 I15 H14 G14 C12", 1, 0, 1, 0));

        // from a port the ferry is the whole way
        state.ferryOwner[CHERBOURG] = 0;
        assertRoutes(0, CHERBOURG_TO_ENGLAND);
    }

    @Test
    public void routesByFerryAreComparedByRaceLength() {
        layTrack(state, 0, TO_LE_HAVRE);
        layTrack(state, 0, TO_DIEPPE_IN_4);
        state.ferryOwner[LE_HAVRE] = 0;
        state.ferryOwner[DIEPPE] = 0;
        // 4 + 6 = 10 by Dieppe, against 3 + 10 = 13 by Le Havre with fewer steps
        assertRoutes(0, ROUEN_TO_ENGLAND, route(state, "J14 J15 I15 H14 G14 C12", 0, 0, 0, 0, 0));
    }

    @Test
    public void slowerFerryIsGivenIfItIsCheaper() {
        layTrack(state, 0, TO_LE_HAVRE);
        layTrack(state, 0, TO_DIEPPE);
        state.ferryOwner[LE_HAVRE] = 0;
        state.ferryOwner[DIEPPE] = 1;
        // 9 for a payment of 5, or 13 for nothing
        assertRoutes(0, ROUEN_TO_ENGLAND, route(state, "J14 I15 H14 G14 C12", 0, 0, 0, 1),
                route(state, "J14 I14 I13 I12 C7", 0, 0, 0, 0));
        // if the slower one costs as much it is not
        state.ferryOwner[LE_HAVRE] = 1;
        assertRoutes(0, ROUEN_TO_ENGLAND, route(state, "J14 I15 H14 G14 C12", 0, 0, 0, 1));
    }

    @Test
    public void ferryCountsTowardsTheMostPaidToARival() {
        String line = "J14 J15 J16 I16 H16 G16 G15 G14 C12";
        // 5 steps and the ferry of player 1: 5 + 5 = 10
        layTrack(state, 0, Arrays.copyOfRange(TO_DIEPPE_IN_7, 0, 3));
        layTrack(state, 1, Arrays.copyOfRange(TO_DIEPPE_IN_7, 2, 8));
        state.ferryOwner[DIEPPE] = 1;
        assertRoutes(0, ROUEN_TO_ENGLAND, route(state, line, 0, 0, 1, 1, 1, 1, 1, 1));

        // 6 steps would make it 11
        state = newState(3, params("mapFile", FRANCE));
        layTrack(state, 0, Arrays.copyOfRange(TO_DIEPPE_IN_7, 0, 2));
        layTrack(state, 1, Arrays.copyOfRange(TO_DIEPPE_IN_7, 1, 8));
        state.ferryOwner[DIEPPE] = 1;
        assertRoutes(0, ROUEN_TO_ENGLAND);
        // but not if the ferry is another's: 6 to one and 5 to the other
        state.ferryOwner[DIEPPE] = 2;
        assertRoutes(0, ROUEN_TO_ENGLAND, route(state, line, 0, 1, 1, 1, 1, 1, 1, 2));
    }

    @Test
    public void limitDoesNotApplyToAPlayersOwnFerry() {
        // the ferry costs others 5, which is more than anyone can be paid
        state = newState(3, params("mapFile", FRANCE, "maxFeesPerRival", 4));
        layTrack(state, 0, TO_DIEPPE);
        layTrack(state, 1, TO_DIEPPE);
        state.ferryOwner[DIEPPE] = 0;
        assertRoutes(0, ROUEN_TO_ENGLAND, route(state, "J14 I15 H14 G14 C12", 0, 0, 0, 0));
        assertRoutes(1, ROUEN_TO_ENGLAND);
    }

    // At sea

    @Test
    public void turnThatStartsAtSeaIsSlower() {
        RailwayRivalsParameters params = state.getParams();
        Route route = route(state, "J14 I15 H14 G14 C12", 0, 0, 0, 0);
        // 4 hexes and 1 to disembark, so a train has 5 left in port, and less at sea
        assertEquals(3, params.getDistanceLeft(route, 4, 2));           // 4 - 2 + 1
        assertEquals(2, params.getDistanceLeft(route, 3, 2));           // 3 - 2 + 1
        assertEquals(1, params.getDistanceLeft(route, 4, 4));           // 4 - 4 + 1
        // also if it ends the crossing
        assertEquals(1, params.getDistanceLeft(route, 3, 3));           // 3 - 3 + 1
        assertEquals(0, params.getDistanceLeft(route, 2, 3));           // 2 - 3 + 1
        assertEquals(-2, params.getDistanceLeft(route, 2, 5));          // 2 - 5 + 1
    }

    @Test
    public void turnThatStartsOnLandOrInPortIsNotSlower() {
        RailwayRivalsParameters params = state.getParams();
        Route route = route(state, "J14 I15 H14 G14 C12", 0, 0, 0, 0);
        assertEquals(6, params.getDistanceLeft(route, 9, 3));
        assertEquals(4, params.getDistanceLeft(route, 7, 3));           // ends at sea
        // reaching the port has yet to take its 1 off the roll
        assertEquals(4, params.getDistanceLeft(route, 6, 2));
        // it has done, but the train has not left
        assertEquals(3, params.getDistanceLeft(route, 5, 2));
        assertEquals(0, params.getDistanceLeft(route, 5, 5));
    }

    @Test
    public void whereTheSeaBeginsDependsOnTheFerry() {
        RailwayRivalsParameters params = state.getParams();
        // a train in port at Le Havre has 8 + 1 = 9 left
        Route route = route(state, "J14 I14 I13 I12 C7", 0, 0, 0, 0);
        assertEquals(7, params.getDistanceLeft(route, 9, 2));
        assertEquals(7, params.getDistanceLeft(route, 8, 2));           // 8 - 2 + 1
        // no sea on a route by land
        assertEquals(3, params.getDistanceLeft(route(state, "G17 H17 I17 J17 K18 L17", 0, 0, 0, 0, 0), 5, 2));
    }

    @Test
    public void ferryDelayIsAParameter() {
        Route route = route(state, "J14 I15 H14 G14 C12", 0, 0, 0, 0);
        RailwayRivalsParameters params = params("mapFile", FRANCE, "ferryDelay", 0);
        assertEquals(1, params.getDistanceLeft(route, 3, 2));
        // a train in port has 4 + 2 = 6 left
        params = params("mapFile", FRANCE, "ferryDelay", 2);
        assertEquals(3, params.getDistanceLeft(route, 6, 3));
        assertEquals(4, params.getDistanceLeft(route, 5, 3));           // 5 - 3 + 2
    }

    /**
     * A race where player 0 goes by Le Havre, and player 1 by a longer line to Dieppe, each with their own ferry.
     */
    private int[] prizesByLeHavreAndDieppe(Object... namesAndValues) {
        state = raceState(3, namesAndValues);
        layTrack(state, 0, TO_LE_HAVRE);
        layTrack(state, 1, TO_DIEPPE_IN_7);
        state.ferryOwner[LE_HAVRE] = 0;
        state.ferryOwner[DIEPPE] = 1;
        startRace(fm, state, 15, 1);
        everyoneEnters(fm, state);
        assertGameOver(state);
        return new int[]{state.money[0] - 20, state.money[1] - 20, state.money[2] - 20};
    }

    @Test
    public void trainsAreSlowerAtSeaInARace() {
        // Both have 13 to go, 3 + 10 and 7 + 6. Rolls of 2 leave the train by Le Havre with
        // 11, 9, 7, 6, 5, 4, 3, 2, 1, 0, and the other with 11, 9, 7, 5, 3, 2, 1, 0.
        assertArrayEquals(new int[]{10, 20, 0}, prizesByLeHavreAndDieppe("mapFile", FRANCE, "averageDie", "2"));
        // without the delay both have 11, and take 6 turns
        assertArrayEquals(new int[]{15, 15, 0},
                prizesByLeHavreAndDieppe("mapFile", FRANCE, "averageDie", "2", "ferryDelay", 0));
    }

    @Test
    public void ownerIsPaidWhenATrainUsesTheFerry() {
        state = raceState(3, "mapFile", FRANCE);
        layTrack(state, 0, TO_DIEPPE);
        state.ferryOwner[DIEPPE] = 1;
        startRace(fm, state, 15, 1);
        // the owner of the ferry has no track of their own to use
        assertEquals(0, state.getCurrentPlayer());
        assertEquals(List.of(), state.getToAct());
        everyoneEnters(fm, state);
        assertArrayEquals(new int[]{35, 25, 20}, state.money);          // 20 - 5 + 20, 20 + 5
    }
}
