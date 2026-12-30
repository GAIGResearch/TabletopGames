package games.railwayrivals;

import core.actions.AbstractAction;
import games.railwayrivals.actions.ChooseStart;
import games.railwayrivals.actions.StopBuilding;
import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

import static games.railwayrivals.RailwayRivalsTestUtils.*;
import static org.junit.Assert.*;

public class RailwayRivalsStartTest {

    private final RailwayRivalsForwardModel fm = new RailwayRivalsForwardModel();

    private static Set<AbstractAction> starts(RailwayRivalsGameState state, String... labels) {
        Set<AbstractAction> set = new HashSet<>();
        for (String label : labels)
            set.add(new ChooseStart(hex(state, label)));
        return set;
    }

    @Test
    public void onlyTheStartsAreOfferedBeforeTheFirstBuild() {
        RailwayRivalsGameState state = newState(3, params());
        // Grimsby, Hull, Preston, Birkenhead, Newport, Bristol, London
        assertActions(starts(state, "M47", "K44", "D3", "A9", "A31", "D32", "L72"), state);
    }

    @Test
    public void startOptionChoosesTheSetOfStarts() {
        RailwayRivalsGameState cities = newState(3, params("mapFile", FRANCE));
        assertActions(starts(cities, "M0", "X7", "M31", "AE9", "AJ21", "AK26"), cities);
        RailwayRivalsGameState paris = newState(3, params("mapFile", FRANCE, "startOption", 1));
        assertActions(starts(paris, "L17"), paris);
    }

    @Test
    public void playerBuildsInTheSameTurnAsTheyChooseAStart() {
        RailwayRivalsGameState state = newState(3, params());
        beginTurn(state, 0, 0, 2);
        play(fm, state, new ChooseStart(hex(state, "D3")));

        assertEquals(hex(state, "D3"), state.getStartHex(0));
        assertEquals(0, state.getCurrentPlayer());
        assertEquals(2, state.getBuildingPoints());
        // all six neighbours of Preston are open, and its sides are not rivers
        assertActions(stopOr(state, "D3-D2", "D3-D4", "D3-C3", "D3-C4", "D3-E3", "D3-E4"), state);
        // a start costs nothing, and has no town bonus
        for (int p = 0; p < 3; p++)
            assertEquals(20, state.getMoney(p));
    }

    @Test
    public void playersMayShareAStart() {
        RailwayRivalsGameState state = newState(3, params());
        play(fm, state, new ChooseStart(hex(state, "D3")));
        play(fm, state, new StopBuilding());
        assertEquals(1, state.getCurrentPlayer());
        assertActions(starts(state, "M47", "K44", "D3", "A9", "A31", "D32", "L72"), state);

        play(fm, state, new ChooseStart(hex(state, "D3")));
        assertEquals(hex(state, "D3"), state.getStartHex(0));
        assertEquals(hex(state, "D3"), state.getStartHex(1));
        assertEquals(RailwayRivalsGameState.NOT_STARTED, state.getStartHex(2));
    }
}
