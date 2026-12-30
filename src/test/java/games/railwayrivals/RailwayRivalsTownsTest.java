package games.railwayrivals;

import org.junit.Before;
import org.junit.Test;

import static games.railwayrivals.RailwayRivalsTestUtils.*;
import static org.junit.Assert.*;

/**
 * Which towns have a railway, and the bonus for being the first to reach one. F6 is Bolton, which is not a start.
 */
public class RailwayRivalsTownsTest {

    private final RailwayRivalsForwardModel fm = new RailwayRivalsForwardModel();
    private RailwayRivalsGameState state;

    @Before
    public void setup() {
        state = newState(3, params());
        startAt(state, "G6", "M47", "K44");
        beginTurn(state, 0, 0, 3);
    }

    @Test
    public void hexIsServedByAnyStartOrTrack() {
        layTrack(state, 2, "D4", "D5");
        assertTrue(state.isServed(hex(state, "M47")));
        assertTrue(state.isServed(hex(state, "G6")));
        assertTrue(state.isServed(hex(state, "D4")));
        assertTrue(state.isServed(hex(state, "D5")));
        assertFalse(state.isServed(hex(state, "D3")));
        assertFalse(state.isServed(hex(state, "F6")));
    }

    @Test
    public void townsNotServedAreCountedOnce() {
        RailwayRivalsGameState fresh = newState(3, params());
        assertEquals(30, fresh.getTownsNotServed());
        startAt(fresh, "D3", "D3", "M47");
        assertEquals(28, fresh.getTownsNotServed());                // Preston and Grimsby
        layTrack(fresh, 0, "D3", "D4", "D5", "D6", "E7");
        assertEquals(28, fresh.getTownsNotServed());
        layTrack(fresh, 0, "E7", "F6");
        assertEquals(27, fresh.getTownsNotServed());                // and Bolton
        layTrack(fresh, 1, "G6", "F6");
        assertEquals(27, fresh.getTownsNotServed());
    }

    @Test
    public void firstRailwayToReachATownGetsTheBonus() {
        play(fm, state, build(state, "G6-F6"));
        assertArrayEquals(new int[]{26, 20, 20}, state.money);      // 20 + 6
    }

    @Test
    public void nothingIsPaidForATownARivalHasReached() {
        layTrack(state, 1, "E7", "F6");
        play(fm, state, build(state, "G6-F6"));
        assertArrayEquals(new int[]{20, 20, 20}, state.money);
    }

    @Test
    public void nothingIsPaidForATownWhereARivalStarted() {
        startAt(state, "N47");
        assertEquals(0, state.track[1].cardinality());
        play(fm, state, build(state, "N47-M47"));
        assertArrayEquals(new int[]{20, 20, 20}, state.money);
    }

    @Test
    public void nothingIsPaidForReturningToTheBuildersOwnTowns() {
        // round from Bristol, D32, and back
        startAt(state, "D32");
        layTrack(state, 0, "D32", "C32", "C33");
        play(fm, state, build(state, "C33-D32"));
        assertArrayEquals(new int[]{20, 20, 20}, state.money);

        // and from Bolton, reached earlier
        startAt(state, "G6");
        layTrack(state, 0, "F5", "G6", "F6");
        beginTurn(state, 0, 0, 3);
        play(fm, state, build(state, "F5-F6"));
        assertArrayEquals(new int[]{20, 20, 20}, state.money);
    }

    @Test
    public void nothingIsPaidForAHexWithNoTown() {
        play(fm, state, build(state, "G6-F5"));
        assertArrayEquals(new int[]{20, 20, 20}, state.money);
    }

    @Test
    public void townBonusIsAParameter() {
        state = newState(3, params("townBonus", 9));
        startAt(state, "G6", "M47", "K44");
        beginTurn(state, 0, 0, 3);
        play(fm, state, build(state, "G6-F6"));
        assertArrayEquals(new int[]{29, 20, 20}, state.money);      // 20 + 9
    }
}
