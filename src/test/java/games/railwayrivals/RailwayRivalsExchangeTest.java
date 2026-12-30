package games.railwayrivals;

import games.railwayrivals.actions.EnterRace;
import games.railwayrivals.actions.OfferExchange;
import games.railwayrivals.actions.OfferJointRun;
import games.railwayrivals.actions.RefuseOffer;
import games.railwayrivals.actions.StayOut;
import games.railwayrivals.components.Route;
import games.railwayrivals.components.Run;
import org.junit.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static games.railwayrivals.RailwayRivalsTestUtils.*;
import static org.junit.Assert.*;

/**
 * The most a player can pay a rival, and the exchange of running powers. The race is from Nottingham (D54) to Oxford
 * (B69), by the line of 16 steps in RailwayRivalsTestUtils unless noted.
 */
public class RailwayRivalsExchangeTest {

    private static final String D59_TO_OXFORD = "D59 D60 D61 D62 D63 D64 D65 D66 D67 D68 C69 B69";
    // a line of 17 steps and a hill (B57), with no hex in common with the usual one but the ends
    private static final String[] WEST = {"D54", "C54", "B54", "B55", "B56", "B57", "B58", "B59", "B60", "B61", "B62", "B63",
            "B64", "B65", "B66", "B67", "B68", "B69"};

    private final RailwayRivalsForwardModel fm = new RailwayRivalsForwardModel();

    /**
     * A race where the first steps of the line belong to player 0, and the others to player 1.
     */
    private RailwayRivalsGameState sharedLine(int stepsOfPlayer0, int[] money, Object... namesAndValues) {
        RailwayRivalsGameState state = raceState(3, namesAndValues);
        layToOxford(state, 0, 0, stepsOfPlayer0);
        layToOxford(state, 1, stepsOfPlayer0, 16);
        state.money = money;
        return state;
    }

    // The most that a player can pay

    @Test
    public void rivalWhoIsPayingAPlayerCanBePaidThatMuchMore() {
        RailwayRivalsGameState state = newState(3, params());
        state.currentRun = new Run(42, 66);
        assertEquals(10, state.getMaxFee(0, 1));
        // player 1 pays 8 to player 0
        state.entries[1] = toOxford(state, 8, 8);
        assertEquals(18, state.getMaxFee(0, 1));
        assertEquals(10, state.getMaxFee(0, 2));
        assertEquals(10, state.getMaxFee(2, 1));
        assertEquals(10, state.getMaxFee(1, 0));

        state = newState(3, params("maxFeesPerRival", 15, "trackFee", 2));
        state.entries[1] = toOxford(state, 8, 8);
        assertEquals(31, state.getMaxFee(0, 1));                        // 15 + 8 x 2
    }

    @Test
    public void jointTrainDoesNotRaiseWhatItsOwnersCanBePaid() {
        RailwayRivalsGameState state = newState(4, params());
        state.currentRun = new Run(42, 66);
        // the train of players 1 and 2 pays 8 to player 0
        state.entries[1] = toOxford(state, 8, 4, 4);
        state.partners = new int[]{-1, 2, 1, -1};
        assertEquals(10, state.getMaxFee(0, 1));
        assertEquals(10, state.getMaxFee(0, 2));
    }

    @Test
    public void laterPlayerNeedsNoAgreementToPayMore() {
        RailwayRivalsGameState state = sharedLine(3, new int[]{20, 30, 10}, "averageDie", "5");
        Route route = toOxford(state, 3, 13);
        startRace(fm, state, 42, 66);
        assertDeclarers(state, 1, 0);
        assertEquals(List.of(), state.getRouteOptions(0));
        play(fm, state, new EnterRace(route));
        // 10 + 3
        assertEquals(13, state.getMaxFee(0, 1));
        assertEquals(List.of(route), state.getRouteOptions(0));
        assertDeclarers(state, 0);
        assertActions(Set.of(new EnterRace(route), new StayOut()), state);
        play(fm, state, new EnterRace(route));
        // they draw: 20 - 13 + 3 + 15, 30 - 3 + 13 + 15
        assertArrayEquals(new int[]{25, 55, 10}, state.money);
    }

    @Test
    public void netPaymentIsStillAtMostTen() {
        RailwayRivalsGameState state = sharedLine(2, new int[]{20, 30, 10});
        startRace(fm, state, 42, 66);
        // player 0 would need to pay 14, and is only paid 2, so they have no route and the race is over
        play(fm, state, new EnterRace(toOxford(state, 2, 14)));
        assertGameOver(state);
        assertArrayEquals(new int[]{22, 48, 10}, state.money);          // 20 + 2, 30 - 2 + 20
    }

    @Test
    public void routesOfThoseStillToDeclareAreBroughtUpToDateAfterEachEntry() {
        // players 1 and 2 both have the last 11 steps, and player 0 chooses whom to pay for each
        RailwayRivalsGameState state = raceState(3);
        layToOxford(state, 0, 0, 5);
        layToOxford(state, 1, 5, 16);
        layToOxford(state, 2, 5, 16);
        state.money = new int[]{10, 30, 20};
        startRace(fm, state, 42, 66);
        // 1 to 10 for player 1, and the rest for player 2
        assertEquals(10, state.getRouteOptions(0).size());
        play(fm, state, new EnterRace(toOxford(state, 5, 11)));
        // player 1 is paying 5, so they can have all 11
        assertEquals(11, state.getRouteOptions(0).size());
        assertTrue(state.getRouteOptions(0).contains(toOxford(state, 5, 11)));
        play(fm, state, new EnterRace(toOxford(state, 5, 0, 11)));
        // and now so can player 2
        assertEquals(12, state.getRouteOptions(0).size());
        assertTrue(state.getRouteOptions(0).contains(toOxford(state, 5, 0, 11)));
    }

    // Who can offer an exchange

    @Test
    public void exchangeIsOfferedWithARouteThatCostsMoreThanTen() {
        // player 0 would pay 13 and be paid 3, which is just enough
        RailwayRivalsGameState state = sharedLine(3, new int[]{30, 20, 10}, "jointRuns", false);
        startRace(fm, state, 42, 66);
        assertDeclarers(state, 0, 1);
        assertActions(Set.of(new OfferExchange(toOxford(state, 3, 13), 1), new StayOut()), state);
        // player 1 pays only 3, which needs no offer
        assertEquals(List.of(), state.getExchangeOffers(1));
    }

    @Test
    public void routeThatCostsTenNeedsNoOffer() {
        RailwayRivalsGameState state = sharedLine(6, new int[]{30, 20, 10}, "jointRuns", false);
        startRace(fm, state, 42, 66);
        assertActions(Set.of(new EnterRace(toOxford(state, 6, 10)), new StayOut()), state);
    }

    @Test
    public void partnerMustPayEnoughBack() {
        // player 0 would pay 14 and be paid 2
        RailwayRivalsGameState state = sharedLine(2, new int[]{30, 20, 10}, "jointRuns", false);
        startRace(fm, state, 42, 66);
        assertDeclarers(state, 1);
        assertEquals(List.of(), state.getExchangeOffers(0));

        // enough if the limit is 12
        state = sharedLine(2, new int[]{30, 20, 10}, "jointRuns", false, "maxFeesPerRival", 12);
        startRace(fm, state, 42, 66);
        assertDeclarers(state, 0, 1);
        assertActions(Set.of(new OfferExchange(toOxford(state, 2, 14), 1), new StayOut()), state);
    }

    @Test
    public void partnersRoutesThatOthersBeatDoNotCount() {
        // player 1 could pay 3 to player 0, but has their own track beside it
        RailwayRivalsGameState state = sharedLine(3, new int[]{30, 20, 10}, "jointRuns", false);
        layToOxford(state, 1, 0, 3);
        startRace(fm, state, 42, 66);
        assertDeclarers(state, 1);
        assertEquals(List.of(), state.getExchangeOffers(0));
    }

    @Test
    public void onlyOneRivalCanBePaidMoreThanTen() {
        // At 2 a step, player 0 has 4 steps and would pay 12 to each of the others. They pay 8 to player 0, and 12 to each other.
        RailwayRivalsGameState state = raceState(3, "jointRuns", false, "trackFee", 2);
        layToOxford(state, 0, 0, 4);
        layToOxford(state, 1, 4, 10);
        layToOxford(state, 2, 10, 16);
        state.money = new int[]{30, 20, 10};
        startRace(fm, state, 42, 66);
        assertEquals(List.of(), state.getExchangeOffers(0));
        assertDeclarers(state, 1, 2);
        Route route = toOxford(state, 4, 6, 6);
        assertActions(Set.of(new OfferExchange(route, 2), new StayOut()), state);
        // the partner can pay more than 10 as well
        play(fm, state, new OfferExchange(route, 2));
        assertActions(Set.of(new EnterRace(route), new RefuseOffer(1)), state);
    }

    @Test
    public void partnerCannotPayMoreThanUsualToAnyOtherRival() {
        // The limit is 4. Player 1 has the first 5 steps, player 0 the next 3, and player 2 the last 8. Player 0 has a longer way
        // of their own for those 8, by the hills in column C.
        RailwayRivalsGameState state = raceState(3, "jointRuns", false, "maxFeesPerRival", 4);
        layToOxford(state, 1, 0, 5);
        layToOxford(state, 0, 5, 8);
        layToOxford(state, 2, 8, 16);
        layTrack(state, 0, "D62", "C63", "C64", "C65", "C66", "C67", "C68", "C69", "B69");
        state.money = new int[]{30, 20, 10};
        startRace(fm, state, 42, 66);
        // Player 0 would pay 5 to player 1, who can go by the line for 3 to player 0 and 8 to player 2 (or 4 and 7, with the last
        // step on the track of player 0). By the hills they would pay 11 or 10 to player 0, and that is more than 4 above the 5.
        assertEquals(List.of(), state.getExchangeOffers(0));
        assertDeclarers(state, 1, 2);
        // player 2 can go by the line for 5 to player 1 and 3 to player 0
        String line = String.join(" ", TO_OXFORD);
        assertActions(Set.of(new OfferExchange(route(state, line, owners(1, 5, 0, 3, 2, 8)), 2),
                new OfferExchange(route(state, line, owners(1, 5, 0, 3, 2, 7, 0, 1)), 2), new StayOut()), state);
    }

    @Test
    public void rivalWhoHasEnteredCanBePaidMoreInAnExchangeToo() {
        // At 2 a step, the line is that of player 0 for 4 steps, player 1 for 6 and player 2 for 6
        RailwayRivalsGameState state = raceState(3, "jointRuns", false, "trackFee", 2, "averageDie", "5");
        layToOxford(state, 0, 0, 4);
        layToOxford(state, 1, 4, 10);
        layToOxford(state, 2, 10, 16);
        // each has a longer way for the part of another: length 18 in all for player 2, 20 for player 1, and 18 for player 0
        layTrack(state, 2, "D58", "C59", "C60", "C61", "C62", "C63", "C64", "D64");
        layTrack(state, 1, "D64", "E65", "E66", "E67", "E68", "E69", "D69", "C70", "B69");
        layTrack(state, 0, WEST);
        state.money = new int[]{20, 10, 30};
        startRace(fm, state, 42, 66);
        assertDeclarers(state, 2, 0, 1);
        Route free = route(state, String.join(" ", WEST), owners(0, 17));
        Route line = toOxford(state, 4, 6, 6);
        assertEquals(List.of(), state.getExchangeOffers(0));            // 12 to each of the others
        play(fm, state, new EnterRace(route(state, "D54 D55 D56 D57 D58 C59 C60 C61 C62 C63 C64 D64 D65 D66 D67 D68 C69 B69",
                owners(0, 4, 2, 13))));
        // player 2 is paying 8 to player 0, and can be paid 18
        assertActions(Set.of(new EnterRace(free), new OfferExchange(line, 1), new StayOut()), state);
        play(fm, state, new OfferExchange(line, 1));
        // but player 1 is not paid by player 2, and cannot pay them 12
        Route byTheEast = route(state, "D54 D55 D56 D57 D58 D59 D60 D61 D62 D63 D64 E65 E66 E67 E68 E69 D69 C70 B69",
                owners(0, 4, 1, 14));
        assertActions(Set.of(new EnterRace(byTheEast), new RefuseOffer(0)), state);
        play(fm, state, new EnterRace(byTheEast));
        // Rolls of 5 take the lengths 17, 18 and 20 to 3, 2 and 0 past the post.
        // 20 - 24 + 16 + 20, 10 - 8 + 12, 30 - 8 + 12 + 10
        assertArrayEquals(new int[]{32, 14, 44}, state.money);
    }

    // The reply

    /**
     * Player 0 has the first 5 steps, and player 1 the others. Player 1 can also go round the first 3 by C55, and round the
     * next 2 by E58, for a step more each. So they pay 5, 2 or nothing, and player 0, who is the first to declare, 11.
     */
    private RailwayRivalsGameState threeWaysForPlayer1(Object... namesAndValues) {
        RailwayRivalsGameState state = sharedLine(5, new int[]{30, 20, 10}, namesAndValues);
        layTrack(state, 1, "D54", "C55", "C56", "C57", "D57", "E58", "E59", "D59");
        startRace(fm, state, 42, 66);
        return state;
    }

    private static Route roundTheFirstSteps(RailwayRivalsGameState state) {
        return route(state, "D54 C55 C56 C57 D57 D58 " + D59_TO_OXFORD, owners(1, 4, 0, 2, 1, 11));
    }

    private static Route roundAllTheSteps(RailwayRivalsGameState state) {
        return route(state, "D54 C55 C56 C57 D57 E58 E59 " + D59_TO_OXFORD, owners(1, 18));
    }

    @Test
    public void partnerRepliesWithARouteThatPaysEnoughOrRefuses() {
        RailwayRivalsGameState state = threeWaysForPlayer1("jointRuns", false, "averageDie", "5");
        Route line = toOxford(state, 5, 11);
        assertEquals(Set.of(line, roundTheFirstSteps(state), roundAllTheSteps(state)), new HashSet<>(state.getRouteOptions(1)));
        assertActions(Set.of(new OfferExchange(line, 1), new StayOut()), state);
        play(fm, state, new OfferExchange(line, 1));
        assertEquals(1, state.getCurrentPlayer());
        // at least 1 must be paid
        assertActions(Set.of(new EnterRace(line), new EnterRace(roundTheFirstSteps(state)), new RefuseOffer(0)), state);
        assertArrayEquals(new int[]{30, 20, 10}, state.money);

        play(fm, state, new EnterRace(roundTheFirstSteps(state)));
        // the lengths are 17 and 18: 30 - 11 + 2 + 20, 20 - 2 + 11 + 10
        assertArrayEquals(new int[]{41, 39, 10}, state.money);
        assertGameOver(state);
    }

    @Test
    public void partnerCannotEnterWithARouteThatDoesNotPayEnough() {
        RailwayRivalsGameState state = threeWaysForPlayer1();
        play(fm, state, new OfferExchange(toOxford(state, 5, 11), 1));
        assertThrows(IllegalArgumentException.class, () -> new EnterRace(roundAllTheSteps(state)).execute(state));
    }

    @Test
    public void bothHaveEnteredAfterAnExchange() {
        RailwayRivalsGameState state = sharedLine(3, new int[]{30, 10, 20}, "averageDie", "5");
        layTrack(state, 2, WEST);
        Route route = toOxford(state, 3, 13);
        startRace(fm, state, 42, 66);
        assertDeclarers(state, 0, 2, 1);
        play(fm, state, new OfferExchange(route, 1));
        play(fm, state, new EnterRace(route));
        // player 1 has no turn of their own
        assertDeclarers(state, 2);
        assertArrayEquals(new Route[]{route, route, null}, state.entries);
        assertArrayEquals(new int[]{-1, -1, -1}, state.partners);
        assertArrayEquals(new int[]{30, 10, 20}, state.money);
        assertActions(Set.of(new EnterRace(route(state, String.join(" ", WEST), owners(2, 17))), new StayOut()), state);
        play(fm, state, new StayOut());
        // they draw: 30 - 13 + 3 + 15, 10 - 3 + 13 + 15
        assertArrayEquals(new int[]{35, 35, 20}, state.money);
    }

    // Refusal

    @Test
    public void offererGoesOnWithTheirTurnAfterARefusal() {
        RailwayRivalsGameState state = sharedLine(3, new int[]{30, 20, 10}, "jointRuns", false);
        // a way for player 0 round 4 of the steps of player 1, one step longer
        layTrack(state, 0, "D57", "E58", "E59", "E60", "E61", "D61");
        Route line = toOxford(state, 3, 13);
        Route cheaper = route(state, "D54 D55 D56 D57 E58 E59 E60 E61 D61 D62 D63 D64 D65 D66 D67 D68 C69 B69", owners(0, 8, 1, 9));
        startRace(fm, state, 42, 66);
        assertActions(Set.of(new EnterRace(cheaper), new OfferExchange(line, 1), new StayOut()), state);
        play(fm, state, new OfferExchange(line, 1));
        play(fm, state, new RefuseOffer(0));
        assertDeclarers(state, 0, 1);
        assertArrayEquals(new Route[3], state.entries);
        assertActions(Set.of(new EnterRace(cheaper), new StayOut()), state);
        play(fm, state, new EnterRace(cheaper));
        // the player who refused still has their own turn
        assertDeclarers(state, 1);
        assertArrayEquals(new Route[]{cheaper, null, null}, state.entries);
        assertActions(Set.of(new EnterRace(line), new StayOut()), state);
    }

    @Test
    public void refusalOfOneKindOfOfferRulesOutBoth() {
        for (boolean exchange : new boolean[]{true, false}) {
            RailwayRivalsGameState state = sharedLine(3, new int[]{30, 20, 10});
            Route line = toOxford(state, 3, 13);
            startRace(fm, state, 42, 66);
            assertActions(Set.of(new OfferExchange(line, 1), new OfferJointRun(line, 1), new StayOut()), state);
            play(fm, state, exchange ? new OfferExchange(line, 1) : new OfferJointRun(line, 1));
            play(fm, state, new RefuseOffer(0));
            // nothing else is left, but it is still their turn
            assertDeclarers(state, 0, 1);
            assertActions(Set.of(new StayOut()), state);
        }
    }

    // Who is asked

    @Test
    public void playerWithNothingLeftToOfferIsPassedOver() {
        // player 0 could only exchange with player 1, who declares first and stays out
        RailwayRivalsGameState state = sharedLine(3, new int[]{20, 30, 10});
        layTrack(state, 2, WEST);
        startRace(fm, state, 42, 66);
        assertDeclarers(state, 1, 0, 2);
        play(fm, state, new StayOut());
        assertDeclarers(state, 2);

        // the race is run if there is nobody after them
        state = sharedLine(3, new int[]{20, 30, 10});
        startRace(fm, state, 42, 66);
        assertDeclarers(state, 1, 0);
        play(fm, state, new StayOut());
        assertGameOver(state);
        assertArrayEquals(new int[]{20, 30, 10}, state.money);
    }

    @Test
    public void runIsOverAtOnceIfNobodyHasARouteOrAnOffer() {
        // three owners of a step each, who may pay nothing: any two of them, together or in exchange, would have to pay the third
        RailwayRivalsGameState state = raceState(3, "maxFeesPerRival", 0);
        layTrack(state, 0, "A55", "B54");
        layTrack(state, 1, "B54", "C54");
        layTrack(state, 2, "C54", "D54");
        layTrack(state, 2, "D3", "D4", "D5", "D6", "E7", "F6");
        state.heldOver.addAll(List.of(new Run(41, 42), new Run(31, 24)));
        endBuilding(fm, state);
        assertEquals(new Run(31, 24), state.getCurrentRun());
        assertEquals(2, state.getRacesRun());
        assertDeclarers(state, 2);
    }

    @Test
    public void exchangeIsAParameter() {
        RailwayRivalsGameState state = sharedLine(3, new int[]{30, 20, 10}, "exchangeOfRunningPowers", false);
        startRace(fm, state, 42, 66);
        // joint runs are still possible
        assertActions(Set.of(new OfferJointRun(toOxford(state, 3, 13), 1), new StayOut()), state);

        // and what a rival pays makes no difference
        state = sharedLine(3, new int[]{20, 30, 10}, "exchangeOfRunningPowers", false);
        startRace(fm, state, 42, 66);
        state.entries[1] = toOxford(state, 3, 13);
        assertEquals(10, state.getMaxFee(0, 1));
        state.entries[1] = null;
        play(fm, state, new EnterRace(toOxford(state, 3, 13)));
        assertGameOver(state);
        assertArrayEquals(new int[]{23, 47, 10}, state.money);          // 20 + 3, 30 - 3 + 20
    }
}
