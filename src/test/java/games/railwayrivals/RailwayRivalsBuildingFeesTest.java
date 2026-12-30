package games.railwayrivals;

import org.junit.Before;
import org.junit.Test;

import static games.railwayrivals.RailwayRivalsTestUtils.*;
import static org.junit.Assert.*;

/**
 * Payments to rivals for building, with the figures of the rule sheet. Player 0 builds and player 1 is the rival. The
 * hexes are in column D near Leicester, D59, and are all open.
 */
public class RailwayRivalsBuildingFeesTest {

    private final RailwayRivalsForwardModel fm = new RailwayRivalsForwardModel();
    private RailwayRivalsGameState state;

    @Before
    public void setup() {
        state = newState(3, params());
        startAt(state, "D57", "M47", "M47");
        for (int row = 55; row <= 61; row++) {
            assertFalse(state.getMap().isHill(hex(state, "D" + row)));
            assertEquals(row == 59, state.getMap().isTown(hex(state, "D" + row)));
        }
    }

    private void assertFees(String build, int... expected) {
        String[] labels = build.split("-");
        assertArrayEquals(build, expected, state.getBuildingFees(0, hex(state, labels[0]), hex(state, labels[1])));
    }

    @Test
    public void nothingIsPaidWithNoRivalInTheHexEntered() {
        assertFees("D57-D58", 0, 0, 0);
        // a rival only in the hex that is left
        layTrack(state, 1, "C58", "D57", "E57");
        assertFees("D57-D58", 0, 0, 0);
    }

    // Figures 2A and 2B
    @Test
    public void junctionIsPaidForEnteringAHexWithARivalsTrack() {
        layTrack(state, 1, "C59", "D58", "E59");
        assertFees("D57-D58", 0, 1, 0);
    }

    // Figure 2C
    @Test
    public void joiningARivalAndFollowingThemIntoATownCostsThreeInAll() {
        startAt(state, "E58");
        layTrack(state, 1, "C59", "D58", "D59");
        assertFees("E58-D58", 0, 1, 0);
        layTrack(state, 0, "E58", "D58");
        assertFees("D58-D59", 0, 2, 0);          // alongside in D58 only, and no junction in a town
    }

    // Figure 2D
    @Test
    public void buildBesideARivalBetweenTwoHexesCostsFive() {
        layTrack(state, 1, "D57", "D58");
        assertFees("D57-D58", 0, 5, 0);          // junction 1, alongside 2 in each hex
    }

    @Test
    public void nothingIsPaidForEnteringATownByAnotherSide() {
        startAt(state, "E59");
        layTrack(state, 1, "D58", "D59", "D60");
        assertFees("E59-D59", 0, 0, 0);
    }

    // Figure 3. The sheet gives a payment for each hex of the row: 1, 3, 5, 0 (the town), 3, 1.
    @Test
    public void figureThreeCostsThirteenInAll() {
        startAt(state, "D55");
        // the rival crosses D56 and D61, and is beside the row from D57 through Leicester to D60
        layTrack(state, 1, "E56", "D56", "C57", "D57", "D58", "D59", "D60", "E61", "D61", "C62");
        beginTurn(state, 0, 0, 7);
        String[] builds = {"D55-D56", "D56-D57", "D57-D58", "D58-D59", "D59-D60", "D60-D61"};
        int[] fees = {
                1,       // junction in D56
                1,       // junction in D57
                5,       // junction in D58, alongside in D57 and D58
                2,       // alongside in D58
                3,       // junction in D60, and alongside there
                1        // junction in D61
        };
        int paid = 0;
        for (int i = 0; i < builds.length; i++) {
            assertFees(builds[i], 0, fees[i], 0);
            play(fm, state, build(state, builds[i]));
            paid += fees[i];
            assertArrayEquals(builds[i], new int[]{20 - paid, 20 + paid, 20}, state.money);
        }
        assertArrayEquals(new int[]{7, 33, 20}, state.money);          // 1 + 3 + 5 + 0 + 3 + 1 = 13
        // the fees do not come out of the building points: six builds at 1 each
        assertEquals(1, state.getBuildingPoints());
    }

    @Test
    public void junctionIsNotPaidAgainInAHexTheBuilderHasReached() {
        layTrack(state, 0, "D57", "E58", "D58");
        layTrack(state, 1, "C59", "D58", "D59");
        assertFees("D57-D58", 0, 0, 0);
        layTrack(state, 1, "D57", "D58");
        assertFees("D57-D58", 0, 4, 0);          // alongside only, 2 in each hex
    }

    @Test
    public void buildBesideARivalBetweenAdjacentTownsCostsThree() {
        // Birkenhead and Liverpool
        startAt(state, "A9");
        layTrack(state, 1, "A10", "A9");
        layTrack(state, 1, "B8", "B7");
        assertFees("A9-B8", 0, 0, 0);
        layTrack(state, 1, "A9", "B8");
        assertFees("A9-B8", 0, 3, 0);
        startAt(state, "B8");
        assertFees("B8-A9", 0, 3, 0);
    }

    @Test
    public void everyRivalIsPaidInFull() {
        layTrack(state, 1, "D57", "D58");
        layTrack(state, 2, "C59", "D58", "E59");
        state.money = new int[]{4, 20, 20};
        beginTurn(state, 0, 0, 2);
        play(fm, state, build(state, "D57-D58"));
        // junction 1 and alongside 2 + 2 to player 1, junction 1 to player 2, and the account can go below zero
        assertArrayEquals(new int[]{-2, 25, 21}, state.money);          // 4 - 5 - 1
        assertEquals(1, state.getBuildingPoints());
    }

    @Test
    public void feesAreWorkedOutForThePlayerGiven() {
        startAt(state, "D55", "D57", "D55");
        layTrack(state, 0, "D57", "D58");
        layTrack(state, 2, "D58", "D59");
        assertArrayEquals(new int[]{5, 0, 1},
                state.getBuildingFees(1, hex(state, "D57"), hex(state, "D58")));
    }

    @Test
    public void feesAreParameters() {
        state = newState(3, params("junctionFee", 3, "alongsideFee", 4, "adjacentTownsFee", 10));
        startAt(state, "D57", "M47", "M47");
        layTrack(state, 1, "D57", "D58");
        layTrack(state, 2, "C59", "D58");
        assertFees("D57-D58", 0, 11, 3);         // 3 + 4 + 4, and 3
        startAt(state, "A9");
        layTrack(state, 1, "A9", "B8");
        assertFees("A9-B8", 0, 10, 0);
    }
}
