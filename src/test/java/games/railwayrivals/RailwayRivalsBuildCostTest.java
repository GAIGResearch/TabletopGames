package games.railwayrivals;

import games.railwayrivals.components.Side;
import org.junit.Test;

import static games.railwayrivals.RailwayRivalsTestUtils.*;
import static org.junit.Assert.*;

public class RailwayRivalsBuildCostTest {

    /**
     * The cost of building between the hexes, after checking that the map has what the test expects there.
     */
    private static int cost(RailwayRivalsParameters params, String a, String b, int nHills, boolean river) {
        RailwayRivalsMap map = params.getMap();
        Side side = map.side(map.hex(a), map.hex(b));
        assertEquals("arrangement: hills of " + a + "-" + b, nHills,
                (map.isHill(map.hex(a)) ? 1 : 0) + (map.isHill(map.hex(b)) ? 1 : 0));
        assertEquals("arrangement: river of " + a + "-" + b, river, side.river());
        return params.buildCost(side);
    }

    @Test
    public void costDependsOnHillsAndRivers() {
        RailwayRivalsParameters params = params();
        assertEquals(1, cost(params, "C5", "C6", 0, false));
        // into and out of Preston
        assertEquals(1, cost(params, "D2", "D3", 0, false));
        assertEquals(1, cost(params, "D3", "D4", 0, false));
        assertEquals(3, cost(params, "C3", "C4", 0, true));        // 1 + 2 for the river
        assertEquals(3, cost(params, "D10", "D11", 1, false));     // 1 + 2, into a hill
        assertEquals(3, cost(params, "D11", "D12", 1, false));     // 1 + 2, out of a hill
        assertEquals(5, cost(params, "K10", "K11", 2, false));     // 1 + 2 + 2
        // the only river beside a hill is the Loire, just east of Nantes
        assertEquals(5, cost(params("mapFile", FRANCE), "S8", "T8", 1, true));    // 1 + 2 + 2
    }

    @Test
    public void estuariesCannotBeCrossedButTheRiversAboveThemCan() {
        RailwayRivalsParameters params = params("mapFile", FRANCE);
        RailwayRivalsMap map = params.getMap();
        String[] estuaries = {"S5-T5", "S6-T5", "S6-T6", "S7-T6",       // the Loire, up to Nantes (S7)
                "E15-F14",                                              // the Somme
                "AJ24-AK24", "AK24-AK25",                               // the eastern Rhone
                "I13-J13", "I14-J13", "J13-J14",                        // the Seine, up to Rouen (J14)
                "AC9-AD8", "AD8-AD9"};                                  // the Gironde, up to Bordeaux (AE9)
        for (String side : estuaries) {
            String[] hexes = side.split("-");
            assertNull(side, map.side(map.hex(hexes[0]), map.hex(hexes[1])));
        }
        assertEquals(3, cost(params, "S7", "T7", 0, true));             // 1 + 2 for the river
        assertEquals(3, cost(params, "F14", "F15", 0, true));
        assertEquals(3, cost(params, "J14", "K14", 0, true));
        assertEquals(3, cost(params, "AD9", "AE9", 0, true));
        // the western Rhone, as far as the sea
        assertEquals(3, cost(params, "AJ23", "AK24", 0, true));
        assertEquals(3, cost(params, "AK23", "AK24", 0, true));
    }

    @Test
    public void eachPartOfTheCostIsAParameter() {
        RailwayRivalsParameters params = params("openCost", 2, "hillCost", 3, "riverCost", 5);
        assertEquals(2, cost(params, "C5", "C6", 0, false));
        assertEquals(7, cost(params, "C3", "C4", 0, true));        // 2 + 5
        assertEquals(5, cost(params, "D10", "D11", 1, false));     // 2 + 3
        assertEquals(8, cost(params, "K10", "K11", 2, false));     // 2 + 3 + 3
    }

    @Test
    public void merseyTunnelHasItsOwnCost() {
        assertEquals(5, cost(params(), "A9", "B8", 0, false));
        assertEquals(5, cost(params("openCost", 2, "hillCost", 3, "riverCost", 5), "A9", "B8", 0, false));
    }

    @Test
    public void costIsPaidFromBuildingPointsAndNotTheAccount() {
        RailwayRivalsForwardModel fm = new RailwayRivalsForwardModel();
        RailwayRivalsGameState state = newState(3, params());
        startAt(state, "D10", "M47", "M47");
        beginTurn(state, 0, 0, 5);
        play(fm, state, build(state, "D10-D11"));                  // a hill, 3
        assertEquals(2, state.getBuildingPoints());                // 5 - 3
        play(fm, state, build(state, "D10-C11"));                  // open, 1
        assertEquals(1, state.getBuildingPoints());                // 2 - 1
        for (int p = 0; p < 3; p++)
            assertEquals(20, state.getMoney(p));
    }
}
