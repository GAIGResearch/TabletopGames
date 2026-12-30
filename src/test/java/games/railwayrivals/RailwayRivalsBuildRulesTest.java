package games.railwayrivals;

import org.junit.Before;
import org.junit.Test;

import static games.railwayrivals.RailwayRivalsTestUtils.*;
import static org.junit.Assert.*;

/**
 * Which builds are offered. Player 0 is always the one to build.
 */
public class RailwayRivalsBuildRulesTest {

    private final RailwayRivalsForwardModel fm = new RailwayRivalsForwardModel();
    private RailwayRivalsGameState state;

    @Before
    public void setup() {
        state = newState(3, params());
        startAt(state, "D3", "M47", "M47");
    }

    @Test
    public void railwayIsExtendedFromAnyHexItHasReached() {
        layTrack(state, 0, "D3", "D4");
        layTrack(state, 0, "D3", "E4");
        beginTurn(state, 0, 0, 1);
        // F4 and E5 are hills, which cost 3. D4 and E4 are both on the railway, so D4-E4 is offered once, from the hex
        // with the lower number.
        assertTrue(hex(state, "D4") < hex(state, "E4"));
        assertActions(stopOr(state, "D3-D2", "D3-C3", "D3-C4", "D3-E3",
                "D4-C4", "D4-C5", "D4-D5", "D4-E4",
                "E4-E3", "E4-F3"), state);
    }

    @Test
    public void buildCanGoIntoAHexWithALowerNumber() {
        startAt(state, "E4");
        beginTurn(state, 0, 0, 1);
        assertTrue(hex(state, "D4") < hex(state, "E4"));
        assertActions(stopOr(state, "E4-D3", "E4-D4", "E4-E3", "E4-F3"), state);
    }

    @Test
    public void newTrackCanBeExtendedInTheSameTurnOrAnotherBranchStarted() {
        beginTurn(state, 0, 0, 3);
        playBuilds(fm, state, "D3-D2", "D3-D4", "D4-D5");
        for (String[] ends : new String[][]{{"D2", "D3"}, {"D3", "D4"}, {"D4", "D5"}})
            assertTrue(state.hasTrack(0, state.getMap().side(hex(state, ends[0]), hex(state, ends[1]))));
        assertEquals(3, state.track[0].cardinality());
        assertEquals(0, state.track[1].cardinality());
    }

    @Test
    public void onlyBuildsThatCanBeAffordedAreOffered() {
        startAt(state, "D10");
        // C10 is sea, D11 is a hill, and there is a river between D9 and D10
        beginTurn(state, 0, 0, 2);
        assertActions(stopOr(state, "D10-C11", "D10-E10", "D10-E11"), state);
        beginTurn(state, 0, 0, 3);
        assertActions(stopOr(state, "D10-C11", "D10-E10", "D10-E11", "D10-D9", "D10-D11"), state);

        // K11 is a hill, and so are all its neighbours but L10
        startAt(state, "K11");
        beginTurn(state, 0, 0, 4);
        assertActions(stopOr(state, "K11-L10"), state);
        beginTurn(state, 0, 0, 5);
        assertActions(stopOr(state, "K11-L10", "K11-K10", "K11-K12", "K11-J10", "K11-J11", "K11-L11"), state);
    }

    @Test
    public void builderCannotUseTheirOwnTrackAgainButCanBuildBesideARival() {
        startAt(state, "A9");
        beginTurn(state, 0, 0, 1);
        // the only other way out of Birkenhead is the tunnel, which costs 5
        layTrack(state, 1, "A9", "A10");
        assertActions(stopOr(state, "A9-A10"), state);
        // A10 lies between seas, so leads only to B10
        layTrack(state, 0, "A9", "A10");
        assertActions(stopOr(state, "A10-B10"), state);
    }

    @Test
    public void lackOfMoneyDoesNotPreventABuild() {
        startAt(state, "A9");
        layTrack(state, 1, "A9", "A10");
        state.money[0] = -3;
        beginTurn(state, 0, 0, 1);
        assertActions(stopOr(state, "A9-A10"), state);
    }

    @Test
    public void rivalsTrackIsNotPartOfTheBuildersRailway() {
        startAt(state, "A9", "A9", "M47");
        layTrack(state, 1, "A9", "A10", "B10");
        beginTurn(state, 0, 0, 2);
        assertActions(stopOr(state, "A9-A10"), state);
    }

    @Test
    public void trackCannotCrossWater() {
        // the harbour lies between Brest, M0, and N0
        RailwayRivalsGameState france = newState(3, params("mapFile", FRANCE));
        startAt(france, "M0", "X7", "X7");
        beginTurn(france, 0, 0, 5);
        assertActions(stopOr(france, "M0-L0", "M0-M1"), france);
    }
}
