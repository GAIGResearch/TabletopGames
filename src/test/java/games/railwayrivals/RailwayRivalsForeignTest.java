package games.railwayrivals;

import games.railwayrivals.components.Ferry;
import games.railwayrivals.components.Route;
import games.railwayrivals.components.Run;
import games.railwayrivals.components.Side;
import org.junit.Before;
import org.junit.Test;

import java.util.*;

import static games.railwayrivals.RailwayRivalsTestUtils.*;
import static org.junit.Assert.*;

/**
 * Foreign countries on the France map. Most of this is by the Belgian border: the foreign B18 touches Dunkerque (B17)
 * and C18, and the foreign C19 touches C18 and D18. Lille is D19.
 */
public class RailwayRivalsForeignTest {

    private static final Run DUNKERQUE_TO_LILLE = new Run(32, 33), DUNKERQUE_TO_BELGIUM = new Run(32, 2);

    private final RailwayRivalsForwardModel fm = new RailwayRivalsForwardModel();
    private RailwayRivalsGameState state;

    @Before
    public void setup() {
        state = newState(3, params("mapFile", FRANCE));
        startAt(state, "M0", "M0", "M0");
    }

    @Test
    public void specialDestinationsAreTheForeignHexesBesideTheBorder() {
        RailwayRivalsMap map = state.getMap();
        Map<Integer, Set<String>> countries = Map.of(2, Set.of("Belgium", "Luxemburg"), 3, Set.of("West Germany"),
                4, Set.of("Switzerland"), 5, Set.of("Italy"), 6, Set.of("Spain"));
        countries.forEach((number, names) -> {
            Set<Integer> atBorder = new HashSet<>();
            for (Side side : map.sides())
                for (int hex : List.of(side.a(), side.b()))
                    if (map.isForeign(hex) && names.contains(map.country(hex))) atBorder.add(hex);
            assertEquals(map.destinationName(number), atBorder, new HashSet<>(map.destinationHexes(number)));
        });
        // England is reached only by ferry
        Set<Integer> ports = new HashSet<>();
        for (Ferry ferry : map.ferries())
            ports.add(ferry.foreignHex());
        assertEquals(ports, new HashSet<>(map.destinationHexes(1)));
    }

    // Building

    @Test
    public void trackGoesIntoAForeignHexButNotOnFromIt() {
        startAt(state, "C18");
        beginTurn(state, 0, 0, 5);
        play(fm, state, build(state, "C18-B18"));
        assertTrue(state.isServedBy(hex(state, "B18"), 0));
        assertEquals(4, state.getBuildingPoints());
        assertArrayEquals(new int[]{20, 20, 20}, state.money);
        // not from B18 to B17
        assertActions(stopOr(state, "C18-C17", "C18-C19", "C18-B17", "C18-D17", "C18-D18"), state);
    }

    @Test
    public void buildingAbroadHasTheUsualCost() {
        // Strasbourg, with Germany at M32 and N31 across the Rhine
        startAt(state, "M31");
        beginTurn(state, 0, 0, 2);
        assertActions(stopOr(state, "M31-L30", "M31-L31", "M31-N30"), state);
        beginTurn(state, 0, 0, 5);
        assertActions(stopOr(state, "M31-L30", "M31-L31", "M31-N30", "M31-M30", "M31-M32", "M31-N31"), state);
        play(fm, state, build(state, "M31-M32"));
        assertEquals(2, state.getBuildingPoints());                 // 5 - 1 - 2 for the river
    }

    @Test
    public void severalLinesCanCrossTheBorder() {
        state.ferryOwner[DUNKERQUE] = 1;
        startAt(state, "C18");
        layTrack(state, 0, "B18", "C18", "B17");
        beginTurn(state, 0, 0, 5);
        // a second line into B18, from B17, and one into C19
        assertActions(stopOr(state, "C18-C17", "C18-C19", "C18-D17", "C18-D18", "B17-C17", "B17-B18"), state);
    }

    @Test
    public void trackBetweenTwoHexesReachedIsOfferedFromTheOneAtHome() {
        state.ferryOwner[DUNKERQUE] = 1;
        startAt(state, "B17");
        layTrack(state, 0, "B18", "B17", "C18");
        beginTurn(state, 0, 0, 5);
        // B18 has a lower number than C18
        assertActions(stopOr(state, "B17-C17", "C18-C17", "C18-B18", "C18-C19", "C18-D17", "C18-D18"), state);
        play(fm, state, build(state, "C18-B18"));
        assertActions(stopOr(state, "B17-C17", "C18-C17", "C18-C19", "C18-D17", "C18-D18"), state);

        // here the foreign hex, M32, has a higher number than L31 and M31
        startAt(state, "M0", "M31");
        layTrack(state, 1, "M32", "M31", "L31");
        beginTurn(state, 0, 1, 3);
        assertActions(stopOr(state, "M31-L30", "M31-M30", "M31-N30", "M31-N31",
                "L31-L30", "L31-K31", "L31-K32", "L31-L32", "L31-M32"), state);
    }

    // Payments for building

    @Test
    public void thereIsNoJunctionFeeAbroad() {
        layTrack(state, 1, "B17", "B18");
        layTrack(state, 2, "C18", "B18");
        startAt(state, "D18");
        // C18 has the track of player 2, and D18 none
        assertArrayEquals(new int[]{0, 0, 1}, state.getBuildingFees(0, hex(state, "D18"), hex(state, "C18")));
        // nothing to player 2 for B18, only 2 to player 1, whose track is beside this
        assertArrayEquals(new int[]{0, 2, 0}, state.getBuildingFees(0, hex(state, "B17"), hex(state, "B18")));
        assertArrayEquals(new int[]{0, 0, 4}, state.getBuildingFees(0, hex(state, "C18"), hex(state, "B18")));
    }

    @Test
    public void halfOfTheTrackAbroadIsPaidForBesideARival() {
        layTrack(state, 1, "B17", "B18", "C18");
        startAt(state, "B17");
        layTrack(state, 0, "B17", "C18");
        assertArrayEquals(new int[]{0, 4, 0}, state.getBuildingFees(0, hex(state, "C18"), hex(state, "B18")));
        // the half in Dunkerque is free
        assertArrayEquals(new int[]{0, 2, 0}, state.getBuildingFees(0, hex(state, "B17"), hex(state, "B18")));

        beginTurn(state, 0, 0, 5);
        play(fm, state, build(state, "B17-B18"));
        assertArrayEquals(new int[]{18, 22, 20}, state.money);
        play(fm, state, build(state, "C18-B18"));
        assertArrayEquals(new int[]{14, 26, 20}, state.money);
    }

    // Runs and routes

    @Test
    public void townsAreNotJoinedThroughAForeignHex() {
        layTrack(state, 0, "B17", "B18");
        layTrack(state, 1, "B18", "C18", "D18", "D19");
        assertFalse(state.isJoined(DUNKERQUE_TO_LILLE));
        assertFalse(state.isJoined(new Run(33, 32)));
        layTrack(state, 2, "B17", "C18");
        assertTrue(state.isJoined(DUNKERQUE_TO_LILLE));
    }

    @Test
    public void runByTrackIsNotMeasuredThroughAForeignHex() {
        layTrack(state, 0, "B17", "B18", "C18", "D18", "D19");
        layTrack(state, 0, "B17", "C17", "D16", "D17", "D18");
        // 5 steps by C17, not 4 by B18
        assertEquals(5, state.getRunLength(DUNKERQUE_TO_LILLE));
    }

    @Test
    public void runOnTheMapIsNotMeasuredThroughAForeignHex() {
        // Mulhouse to Italy would be 12 through a corner of Switzerland
        assertEquals(13, state.getRunLength(new Run(42, 5)));
    }

    @Test
    public void noRouteGoesThroughAForeignHex() {
        layTrack(state, 0, "B17", "B18", "C18", "D18", "D19");
        assertEquals(List.of(), state.findRoutes(DUNKERQUE_TO_LILLE, 0));
        layTrack(state, 1, "B17", "C18");
        assertEquals(List.of(route(state, "B17 C18 D18 D19", 1, 0, 0)), state.findRoutes(DUNKERQUE_TO_LILLE, 0));
    }

    @Test
    public void routeToACountryEndsInTheFirstHex() {
        // player 0 has track only beyond B18, which is as far as a train can go
        layTrack(state, 1, "B17", "B18");
        layTrack(state, 0, "B18", "C18", "C19");
        assertEquals(List.of(), state.findRoutes(DUNKERQUE_TO_BELGIUM, 0));
        assertEquals(List.of(route(state, "B17 B18", 1)), state.findRoutes(DUNKERQUE_TO_BELGIUM, 1));

        layTrack(state, 1, "B17", "C18");
        List<Route> routes = state.findRoutes(DUNKERQUE_TO_BELGIUM, 0);
        // the two are equal in length and payment, so either will do
        assertEquals(1, routes.size());
        assertTrue(Set.of(route(state, "B17 C18 B18", 1, 0), route(state, "B17 C18 C19", 1, 0)).contains(routes.get(0)));
    }
}
