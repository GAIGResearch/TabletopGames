package games.scotlandyard;

import games.scotlandyard.components.Transport;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;

import static games.scotlandyard.components.Transport.*;
import static org.junit.Assert.*;

/**
 * The board of data/scotlandyard/london.json.
 */
public class ScotlandYardMapTest {

    private final ScotlandYardMap map = new ScotlandYardParameters().getMap();

    @Test
    public void stationsAreNumberedFrom1To199() {
        assertEquals(IntStream.rangeClosed(1, 199).boxed().toList(), map.stations());
    }

    @Test
    public void connectionsOfEachTransportAreCompleteAndRunBothWays() {
        // the numbers of lines in the spreadsheet the map was made from
        assertConnections(346, TAXI);
        assertConnections(99, BUS);
        assertConnections(20, UNDERGROUND);
        assertConnections(3, FERRY);
    }

    private void assertConnections(int expected, Transport transport) {
        int n = 0;
        for (int from : map.stations())
            for (int to : map.connections(from, transport)) {
                assertNotEquals(from, to);
                assertTrue(transport + " " + from + "-" + to, map.connections(to, transport).contains(from));
                if (from < to) n++;
            }
        assertEquals(transport.toString(), expected, n);
    }

    @Test
    public void station74HasTheConnectionsOfTheRulebookExample() {
        assertEquals(List.of(58, 73, 75, 92), map.connections(74, TAXI));
        assertEquals(List.of(58, 94), map.connections(74, BUS));
        assertEquals(List.of(46), map.connections(74, UNDERGROUND));
        assertEquals(List.of(), map.connections(74, FERRY));
    }

    @Test
    public void ferryRunsFrom194To108() {
        assertEquals(List.of(157), map.connections(194, FERRY));
        assertEquals(List.of(115, 194), map.connections(157, FERRY));
        assertEquals(List.of(108, 157), map.connections(115, FERRY));
        assertEquals(List.of(115), map.connections(108, FERRY));
    }

    @Test
    public void stationsPassedAreInOrderFromTheFirstStation() {
        assertEquals(List.of(154), map.stationsPassed(153, 140, UNDERGROUND));
        assertEquals(List.of(154), map.stationsPassed(140, 153, UNDERGROUND));
        assertEquals(List.of(8, 18, 31, 44), map.stationsPassed(1, 58, BUS));
        assertEquals(List.of(44, 31, 18, 8), map.stationsPassed(58, 1, BUS));
        // the file has this one from the higher number to the lower
        assertEquals(List.of(40), map.stationsPassed(41, 52, BUS));
        assertEquals(List.of(168, 167), map.stationsPassed(184, 153, BUS));
    }

    @Test
    public void onlyStationsOnTheLineOfThatTransportArePassed() {
        // the bus stops at 184, which the underground passes on its way to 185
        assertEquals(List.of(167, 168), map.stationsPassed(153, 184, BUS));
        assertEquals(List.of(167, 168, 184), map.stationsPassed(153, 185, UNDERGROUND));
        // connections that pass nothing
        assertEquals(List.of(), map.stationsPassed(153, 154, BUS));
        assertEquals(List.of(), map.stationsPassed(1, 9, TAXI));
        assertEquals(List.of(), map.stationsPassed(108, 115, FERRY));
    }

    @Test
    public void everyRouteInTheFilePassesItsStationsBothWays() {
        // the file lists 58 bus and 20 underground routes, with 81 and 59 stations between their ends
        assertStationsPassed(58, 81, BUS);
        assertStationsPassed(20, 59, UNDERGROUND);
        assertStationsPassed(0, 0, TAXI);
        assertStationsPassed(0, 0, FERRY);
    }

    private void assertStationsPassed(int expectedRoutes, int expectedStations, Transport transport) {
        int routes = 0, stations = 0;
        for (int from : map.stations())
            for (int to : map.connections(from, transport)) {
                List<Integer> passed = map.stationsPassed(from, to, transport);
                List<Integer> back = new ArrayList<>(map.stationsPassed(to, from, transport));
                Collections.reverse(back);
                assertEquals(transport + " " + from + "-" + to, passed, back);
                if (from < to && !passed.isEmpty()) {
                    routes++;
                    stations += passed.size();
                }
            }
        assertEquals(transport.toString(), expectedRoutes, routes);
        assertEquals(transport.toString(), expectedStations, stations);
    }
}
