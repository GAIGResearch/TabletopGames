package games.railwayrivals;

import games.railwayrivals.actions.BuyFerry;
import games.railwayrivals.actions.StopBuilding;
import org.junit.Test;

import java.util.List;
import java.util.Set;

import static games.railwayrivals.RailwayRivalsTestUtils.*;
import static org.junit.Assert.*;

/**
 * Buying ferries during a turn of building. Dieppe is G14, beside H13. Calais is C16, beside Boulogne at D15.
 */
public class RailwayRivalsFerryPurchaseTest {

    private static final StopBuilding STOP = new StopBuilding();

    private final RailwayRivalsForwardModel fm = new RailwayRivalsForwardModel();

    /**
     * The first turn of a round, by player 0, with this start and roll. The others are at Brest.
     */
    private static RailwayRivalsGameState turnFrom(String start, int roll, Object... namesAndValues) {
        RailwayRivalsParameters params = params("mapFile", FRANCE, "averageDie", "4");
        for (int i = 0; i < namesAndValues.length; i += 2)
            params.setParameterValue((String) namesAndValues[i], namesAndValues[i + 1]);
        RailwayRivalsGameState state = newState(3, params);
        startAt(state, start, "M0", "M0");
        beginTurn(state, 0, 0, roll);
        return state;
    }

    // When it is offered

    @Test
    public void ferryIsOfferedToPlayersWhoHaveReachedItsHomePort() {
        // with no points, nothing can be built
        RailwayRivalsGameState state = turnFrom("H13", 0);
        startAt(state, "H13", "G14");
        assertActions(Set.of(STOP), state);
        layTrack(state, 0, "H13", "G14");
        assertActions(Set.of(STOP, new BuyFerry(DIEPPE)), state);
        layTrack(state, 0, "C16", "D15");
        assertActions(Set.of(STOP, new BuyFerry(DIEPPE), new BuyFerry(CALAIS), new BuyFerry(BOULOGNE)), state);
        // a start is enough
        beginTurn(state, 0, 1, 0);
        assertActions(Set.of(STOP, new BuyFerry(DIEPPE)), state);
        beginTurn(state, 0, 2, 0);
        assertActions(Set.of(STOP), state);
    }

    @Test
    public void ferryThatSomeoneOwnsIsNotOffered() {
        RailwayRivalsGameState state = turnFrom("C16", 0);
        layTrack(state, 0, "C16", "D15");
        state.ferryOwner[CALAIS] = 0;
        assertActions(Set.of(STOP, new BuyFerry(BOULOGNE)), state);
        state.ferryOwner[BOULOGNE] = 1;
        assertActions(Set.of(STOP), state);
    }

    // The purchase

    @Test
    public void ferryIsPaidForFromTheAccountAndNotInPoints() {
        RailwayRivalsGameState state = turnFrom("G14", 2);
        String[] builds = {"G14-G13", "G14-G15", "G14-F14", "G14-H13", "G14-H14"};
        play(fm, state, new BuyFerry(DIEPPE));

        assertArrayEquals(new int[]{-1, -1, 0, -1, -1, -1}, state.ferryOwner);
        assertEquals(0, state.getFerryOwner(state.getMap().ferries().get(DIEPPE)));
        assertArrayEquals(new int[]{14, 20, 20}, state.money);          // 20 - 6
        assertEquals(0, state.getCurrentPlayer());
        assertEquals(2, state.getBuildingPoints());
        assertArrayEquals(new int[]{0, 0, 0}, state.savedPoints);
        // the turn goes on, with the same builds as if there were no ferry
        assertActions(stopOr(state, builds), state);
    }

    @Test
    public void ferryCostIsAParameter() {
        RailwayRivalsGameState state = turnFrom("G14", 2, "ferryCost", 9);
        play(fm, state, new BuyFerry(DIEPPE));
        assertEquals(11, state.getMoney(0));
    }

    @Test
    public void lackOfMoneyDoesNotPreventAPurchase() {
        RailwayRivalsGameState state = turnFrom("G14", 2);
        state.money[0] = 1;
        play(fm, state, new BuyFerry(DIEPPE));
        assertEquals(-5, state.getMoney(0));
    }

    @Test
    public void ferryDoesNotBringTheRailwayToTheForeignPort() {
        RailwayRivalsGameState state = turnFrom("G14", 2);
        int newhaven = hex(state, "C12");
        play(fm, state, new BuyFerry(DIEPPE));
        assertFalse(state.isServedBy(newhaven, 0));
        assertFalse(state.isServed(newhaven));
        assertFalse(state.getHexesServedBy(0).get(newhaven));
        assertTrue(state.track[0].isEmpty());
    }

    // The end of the turn, the round and the stage

    @Test
    public void turnGoesOnWithoutPointsWhileAFerryCanBeBought() {
        RailwayRivalsGameState state = turnFrom("H13", 1);
        play(fm, state, build(state, "H13-G14"));
        assertEquals(0, state.getCurrentPlayer());
        assertEquals(0, state.getBuildingPoints());
        assertActions(Set.of(STOP, new BuyFerry(DIEPPE)), state);
        // it ends by itself after the purchase
        play(fm, state, new BuyFerry(DIEPPE));
        assertEquals(1, state.getCurrentPlayer());
        assertEquals(1, state.getBuildingPoints());

        // or if the ferry is not for sale
        state = turnFrom("H13", 1);
        state.ferryOwner[DIEPPE] = 2;
        play(fm, state, build(state, "H13-G14"));
        assertEquals(1, state.getCurrentPlayer());
    }

    @Test
    public void playerNeedNotBuyTheFerry() {
        RailwayRivalsGameState state = turnFrom("H13", 1);
        play(fm, state, build(state, "H13-G14"));
        play(fm, state, STOP);
        assertEquals(1, state.getCurrentPlayer());
        assertEquals(RailwayRivalsGameState.NOT_OWNED, state.ferryOwner[DIEPPE]);
        assertEquals(20, state.getMoney(0));
    }

    @Test
    public void severalFerriesCanBeBoughtInATurn() {
        RailwayRivalsGameState state = turnFrom("C16", 1);
        play(fm, state, build(state, "C16-D15"));
        play(fm, state, new BuyFerry(CALAIS));
        assertEquals(0, state.getCurrentPlayer());
        assertActions(Set.of(STOP, new BuyFerry(BOULOGNE)), state);
        play(fm, state, new BuyFerry(BOULOGNE));
        assertEquals(1, state.getCurrentPlayer());
        assertArrayEquals(new int[]{-1, -1, -1, 0, 0, -1}, state.ferryOwner);
        assertEquals(8, state.getMoney(0));                             // 20 - 2 x 6
    }

    @Test
    public void roundOfPurchasesAloneEndsTheBuildingStage() {
        for (boolean built : new boolean[]{false, true}) {
            // no races follow
            RailwayRivalsGameState state = turnFrom("G14", 2, "nRaces", 0, "specialRaces", "");
            state.builtThisRound = built;
            play(fm, state, new BuyFerry(DIEPPE));
            assertBuildingStageGoesOn(state);
            everyoneStops(fm, state);
            if (built) assertBuildingStageGoesOn(state);
            else assertBuildingStageOver(state);
        }
    }

    @Test
    public void ferryCanBeBoughtInTheExtraBuilding() {
        RailwayRivalsGameState state = turnFrom("H13", 0);
        state.setGamePhase(RailwayRivalsPhase.EXTRA_BUILDING);
        state.buildingPoints = 2;
        play(fm, state, build(state, "H13-G14"));
        play(fm, state, build(state, "G14-G13"));
        assertEquals(0, state.getCurrentPlayer());
        assertActions(Set.of(STOP, new BuyFerry(DIEPPE)), state);
        play(fm, state, new BuyFerry(DIEPPE));
        assertEquals(0, state.ferryOwner[DIEPPE]);
        assertArrayEquals(new int[]{12, 20, 20}, state.money);          // 20 - 2 for the track - 6
        assertEquals(1, state.getCurrentPlayer());
        assertEquals(List.of(2), state.getToAct());
        assertEquals(10, state.getBuildingPoints());
    }
}
