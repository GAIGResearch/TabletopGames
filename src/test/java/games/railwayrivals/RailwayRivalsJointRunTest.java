package games.railwayrivals;

import games.railwayrivals.actions.AcceptJointRun;
import games.railwayrivals.actions.EnterRace;
import games.railwayrivals.actions.OfferJointRun;
import games.railwayrivals.actions.RefuseOffer;
import games.railwayrivals.actions.StayOut;
import games.railwayrivals.components.Route;
import games.railwayrivals.components.Run;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static games.railwayrivals.RailwayRivalsTestUtils.*;
import static org.junit.Assert.*;

/**
 * Joint runs: the routes for them, offers and replies, and how payments and prizes are shared. Most are from Derby (A55)
 * to Nottingham (D54).
 */
public class RailwayRivalsJointRunTest {

    private static final Run DERBY_TO_NOTTINGHAM = new Run(41, 42), NOTTINGHAM_TO_OXFORD = new Run(42, 66),
            BURNLEY_TO_THE_NORTH = new Run(23, 3), ROUEN_TO_ENGLAND = new Run(15, 1);

    // separate lines, all open
    private static final String THREE = "A55 B54 C54 D54", FOUR = "A55 B55 C56 D55 D54", SIX = "A55 A54 A53 B52 C53 D53 D54";

    private final RailwayRivalsForwardModel fm = new RailwayRivalsForwardModel();

    /**
     * Gives each step of the line to the player with that place in the list.
     */
    private static void layLine(RailwayRivalsGameState state, String line, Integer... players) {
        String[] labels = line.split(" ");
        assertEquals("arrangement", labels.length - 1, players.length);
        for (int i = 0; i < players.length; i++)
            layTrack(state, players[i], labels[i], labels[i + 1]);
    }

    /**
     * Asserts that these are the joint routes, whichever of the two is named first.
     */
    private static void assertJointRoutes(RailwayRivalsGameState state, Run run, int player, int partner, Route... expected) {
        for (List<Route> routes : List.of(state.findJointRoutes(run, player, partner), state.findJointRoutes(run, partner, player))) {
            assertEquals(Set.of(expected), new HashSet<>(routes));
            assertEquals("a route is given twice", expected.length, routes.size());
        }
    }

    // Routes

    @Test
    public void jointRouteUsesTrackOfBothPartners() {
        RailwayRivalsGameState state = newState(3, params());
        layLine(state, THREE, 0, 0, 0);
        assertJointRoutes(state, DERBY_TO_NOTTINGHAM, 0, 1);
        // the only way that has a step of player 1 is by the hill in B53
        layTrack(state, 1, "B54", "B53", "C54");
        assertJointRoutes(state, DERBY_TO_NOTTINGHAM, 0, 1, route(state, "A55 B54 B53 C54 D54", 0, 1, 1, 0));
        assertJointRoutes(state, DERBY_TO_NOTTINGHAM, 0, 2);
    }

    @Test
    public void eitherPartnerCanBeTheOwnerWhereBothHaveTrack() {
        RailwayRivalsGameState state = newState(3, params());
        layLine(state, THREE, 0, 0, 0);
        layLine(state, THREE, 1, 1, 1);
        // all the ways to share the steps are equal, so one is given
        List<Route> routes = state.findJointRoutes(DERBY_TO_NOTTINGHAM, 0, 1);
        assertEquals(1, routes.size());
        assertEquals(route(state, THREE, 0, 0, 0).hexes(), routes.get(0).hexes());
        assertEquals(Set.of(0, 1), new HashSet<>(routes.get(0).owners()));
    }

    @Test
    public void jointRoutesAreComparedByLengthAndPaymentToEachOfTheOthers() {
        RailwayRivalsGameState state = newState(4, params());
        layLine(state, THREE, 0, 1, 2);
        layLine(state, "A55 B55 C55 D54", 0, 1, 3);
        layLine(state, "B55 C56 D55 D54", 1, 1, 1);
        // free as well, but longer than FOUR
        layLine(state, SIX, 0, 1, 1, 1, 1, 1);
        assertJointRoutes(state, DERBY_TO_NOTTINGHAM, 0, 1, route(state, THREE, 0, 1, 2),
                route(state, "A55 B55 C55 D54", 0, 1, 3), route(state, FOUR, 0, 1, 1, 1));
    }

    @Test
    public void otherRivalsArePaidAtMostTen() {
        RailwayRivalsGameState state = newState(3, params());
        layToOxford(state, 0, 0, 3);
        layToOxford(state, 1, 3, 6);
        layToOxford(state, 2, 6, 16);
        assertJointRoutes(state, NOTTINGHAM_TO_OXFORD, 0, 1, toOxford(state, 3, 3, 10));
        // the partners pay each other nothing, however far they go
        assertJointRoutes(state, NOTTINGHAM_TO_OXFORD, 0, 2, toOxford(state, 3, 3, 10));

        state = newState(3, params());
        layToOxford(state, 0, 0, 3);
        layToOxford(state, 1, 3, 5);
        layToOxford(state, 2, 5, 16);
        assertJointRoutes(state, NOTTINGHAM_TO_OXFORD, 0, 1);
    }

    @Test
    public void rivalWhoHasEnteredIsStillPaidAtMostTenByAJointTrain() {
        RailwayRivalsGameState state = raceState(3);
        layToOxford(state, 0, 0, 3);
        layToOxford(state, 1, 3, 5);
        layToOxford(state, 2, 5, 16);
        state.money = new int[]{20, 10, 30};
        Route route = toOxford(state, 3, 2, 11);
        startRace(fm, state, 42, 66);
        play(fm, state, new EnterRace(route));
        // player 2 is paying 3 and 2, so each of the others can pay them 11, but not the two together
        assertDeclarers(state, 0, 1);
        assertActions(Set.of(new EnterRace(route), new StayOut()), state);
        play(fm, state, new StayOut());
        assertActions(Set.of(new EnterRace(route), new StayOut()), state);
    }

    @Test
    public void jointRouteGoesThroughADestinationHexIfItHasStillToUseThePartnersTrack() {
        RailwayRivalsGameState state = newState(3, params());
        // the North has Preston, D3, and C1
        layLine(state, "H3 G4 F3 E4 D3", 0, 0, 0, 0);
        layLine(state, "D3 C3 C2 C1", 1, 1, 1);
        assertJointRoutes(state, BURNLEY_TO_THE_NORTH, 0, 1, route(state, "H3 G4 F3 E4 D3 C3 C2 C1", 0, 0, 0, 0, 1, 1, 1));
    }

    @Test
    public void ferriesOfBothPartnersAreFreeButAreNotTrack() {
        String line = "J14 I15 H14 G14 C12";
        RailwayRivalsGameState state = newState(3, params("mapFile", FRANCE));
        layLine(state, "J14 I15 H14 G14", 0, 0, 1);
        for (int owner = 0; owner < 3; owner++) {
            state.ferryOwner[DIEPPE] = owner;
            assertJointRoutes(state, ROUEN_TO_ENGLAND, 0, 1, route(state, line, 0, 0, 1, owner));
        }
        // a limit below the fee of 5 rules out only the ferry of another
        state = newState(3, params("mapFile", FRANCE, "maxFeesPerRival", 4));
        layLine(state, "J14 I15 H14 G14", 0, 0, 1);
        state.ferryOwner[DIEPPE] = 1;
        assertJointRoutes(state, ROUEN_TO_ENGLAND, 0, 1, route(state, line, 0, 0, 1, 1));
        state.ferryOwner[DIEPPE] = 2;
        assertJointRoutes(state, ROUEN_TO_ENGLAND, 0, 1);

        // player 1 has only the ferry
        state = newState(3, params("mapFile", FRANCE));
        layLine(state, "J14 I15 H14 G14", 0, 0, 0);
        state.ferryOwner[DIEPPE] = 1;
        assertJointRoutes(state, ROUEN_TO_ENGLAND, 0, 1);
    }

    // Offers

    @Test
    public void jointRunIsOfferedIfThePlayersOwnRoutesAreLongerOrDearer() {
        RailwayRivalsGameState state = raceState(3);
        layLine(state, THREE, 0, 2, 2);
        layLine(state, FOUR, 0, 1, 1, 1);
        state.money = new int[]{30, 20, 10};
        startRace(fm, state, 41, 42);
        Route three = route(state, THREE, 0, 2, 2), four = route(state, FOUR, 0, 1, 1, 1);
        // On their own player 0 would pay 2 for the first, and 3 for the second. With player 2 the first is free, and with
        // player 1 the second.
        assertActions(Set.of(new EnterRace(three), new EnterRace(four), new OfferJointRun(four, 1), new OfferJointRun(three, 2),
                new StayOut()), state);
        play(fm, state, new StayOut());
        // Player 1 has only a route for 1 to player 0, who has declared. With player 2 there is none that uses both.
        assertActions(Set.of(new EnterRace(four), new StayOut()), state);
    }

    @Test
    public void jointRunIsOfferedIfItIsShorterThanARouteThatIsFree() {
        RailwayRivalsGameState state = raceState(3);
        layLine(state, THREE, 0, 2, 2);
        layLine(state, FOUR, 0, 0, 0, 0);
        state.money = new int[]{30, 20, 10};
        startRace(fm, state, 41, 42);
        Route three = route(state, THREE, 0, 2, 2), four = route(state, FOUR, 0, 0, 0, 0);
        // On their own player 0 would pay 2 for the shorter one
        assertActions(Set.of(new EnterRace(three), new EnterRace(four), new OfferJointRun(three, 2), new StayOut()), state);
    }

    @Test
    public void jointRunIsNotOfferedIfThePlayersOwnRouteIsAsGood() {
        RailwayRivalsGameState state = raceState(3);
        layLine(state, THREE, 0, 2, 0);
        layTrack(state, 1, "A55", "B54");
        state.money = new int[]{30, 20, 10};
        startRace(fm, state, 41, 42);
        // Player 0 pays 1 to player 2 on their own, and would with player 1 too. With player 2 it is free.
        Route own = route(state, THREE, 0, 2, 0);
        assertActions(Set.of(new EnterRace(own), new OfferJointRun(own, 2), new StayOut()), state);
        // with player 0 it would save player 1 the payment of 1 to them, if player 0 were still waiting to declare
        state.toAct = new ArrayList<>(List.of(0, 2));
        assertEquals(List.of(new OfferJointRun(route(state, THREE, 1, 2, 0), 0)),
                state.getJointRunOffers(1).stream().filter(offer -> offer.partner == 0).toList());
    }

    @Test
    public void playersWithNoRouteOfTheirOwnAreAskedIfTheyCanOfferAJointRun() {
        // at 2 a step each would have to pay the other 16
        RailwayRivalsGameState state = raceState(3, "trackFee", 2, "exchangeOfRunningPowers", false);
        layToOxford(state, 0, 0, 8);
        layToOxford(state, 1, 8, 16);
        state.money = new int[]{20, 30, 10};
        startRace(fm, state, 42, 66);
        assertDeclarers(state, 1, 0);
        assertEquals(List.of(), state.getRouteOptions(1));
        assertActions(Set.of(new OfferJointRun(toOxford(state, 8, 8), 0), new StayOut()), state);
        // then there is nobody left for player 0 to run with
        play(fm, state, new StayOut());
        assertGameOver(state);
        assertArrayEquals(new int[]{20, 30, 10}, state.money);
    }

    @Test
    public void jointRunsAreAParameter() {
        RailwayRivalsGameState state = raceState(3, "jointRuns", false);
        layLine(state, THREE, 0, 1, 2);
        startRace(fm, state, 41, 42);
        assertActions(Set.of(new EnterRace(route(state, THREE, 0, 1, 2)), new StayOut()), state);
    }

    // Replies

    /**
     * Players 0, 1 and 2 have a step each of the same line, and player 3 a line of their own. They declare in seat order.
     */
    private RailwayRivalsGameState threeOwnersOfALine() {
        RailwayRivalsGameState state = raceState(4);
        layLine(state, THREE, 0, 1, 2);
        layLine(state, FOUR, 3, 3, 3, 3);
        state.money = new int[]{40, 30, 20, 10};
        startRace(fm, state, 41, 42);
        assertDeclarers(state, 0, 1, 2, 3);
        return state;
    }

    @Test
    public void bothPartnersHaveDeclaredIfTheOfferIsAccepted() {
        RailwayRivalsGameState state = threeOwnersOfALine();
        Route route = route(state, THREE, 0, 1, 2);
        assertActions(Set.of(new EnterRace(route), new OfferJointRun(route, 1), new OfferJointRun(route, 2), new StayOut()), state);
        play(fm, state, new OfferJointRun(route, 2));
        assertEquals(2, state.getCurrentPlayer());
        assertActions(Set.of(new AcceptJointRun(route, 0), new RefuseOffer(0)), state);
        play(fm, state, new AcceptJointRun(route, 0));

        // player 2 is not asked again
        assertDeclarers(state, 1, 3);
        assertArrayEquals(new Route[]{route, null, null, null}, state.entries);
        assertArrayEquals(new int[]{2, -1, 0, -1}, state.partners);
        assertArrayEquals(new int[]{40, 30, 20, 10}, state.money);
        // and the partners pay each other nothing
        assertArrayEquals(new int[]{0, 1, 0, 0}, state.getRaceFees(route, 0));
        assertArrayEquals(new int[]{0, 1, 0, 0}, state.getRaceFees(route, 2));
        assertArrayEquals(new int[]{1, 0, 1, 0}, state.getRaceFees(route, 1));
        // no joint run is offered to either of them
        assertActions(Set.of(new EnterRace(route), new StayOut()), state);
        play(fm, state, new StayOut());
        assertDeclarers(state, 3);
    }

    @Test
    public void refusalEndsOffersToThatPlayerUntilTheTurnIsOver() {
        RailwayRivalsGameState state = threeOwnersOfALine();
        Route route = route(state, THREE, 0, 1, 2);
        play(fm, state, new OfferJointRun(route, 2));
        play(fm, state, new RefuseOffer(0));
        assertDeclarers(state, 0, 1, 2, 3);
        assertArrayEquals(new Route[4], state.entries);
        assertArrayEquals(new int[]{-1, -1, -1, -1}, state.partners);
        assertActions(Set.of(new EnterRace(route), new OfferJointRun(route, 1), new StayOut()), state);
        play(fm, state, new OfferJointRun(route, 1));
        play(fm, state, new RefuseOffer(0));
        assertActions(Set.of(new EnterRace(route), new StayOut()), state);
        play(fm, state, new EnterRace(route));

        // player 1 can make an offer to player 2, though they have refused player 0
        assertDeclarers(state, 1, 2, 3);
        assertTrue(state.refusals.isEmpty());
        assertActions(Set.of(new EnterRace(route), new OfferJointRun(route, 2), new StayOut()), state);
        play(fm, state, new StayOut());
        assertActions(Set.of(new EnterRace(route), new StayOut()), state);
    }

    // Payments and prizes

    @Test
    public void partnersShareThePaymentsAndThePrize() {
        // the train pays 1 to each of players 2 and 3, 2 in all, so the partners pay 1 each
        assertArrayEquals(new int[]{49, 19, 21, 21}, moneyAfterJointRun(FOUR, 0, 1, 2, 3));      // 40 - 1 + 10, 10 - 1 + 10
        // it pays 2 to player 2 and 1 to player 3, 3 in all, so the poorer pays 1 and the richer 2
        assertArrayEquals(new int[]{48, 19, 22, 21}, moneyAfterJointRun("A55 A56 B56 C56 D55 D54", 0, 1, 2, 2, 3));
    }

    /**
     * Runs a race where players 0, with 40, and 1, with 10, run the only train. Players 2 and 3 have 20.
     */
    private int[] moneyAfterJointRun(String line, Integer... owners) {
        RailwayRivalsGameState state = raceState(4);
        layLine(state, line, owners);
        state.money = new int[]{40, 10, 20, 20};
        startRace(fm, state, 41, 42);
        Route route = route(state, line, owners);
        play(fm, state, new OfferJointRun(route, 1));
        play(fm, state, new AcceptJointRun(route, 0));
        play(fm, state, new StayOut());
        play(fm, state, new StayOut());
        assertGameOver(state);
        return state.money;
    }

    @Test
    public void poorerPartnerIsJudgedBeforeThePaymentsAndThenAfterThem() {
        // the joint train of players 2 and 0 has FOUR, with 1 to player 1, who pays 4 to player 0 for SIX
        RailwayRivalsGameState state = raceState(3, "averageDie", "6", "firstPrize", 21);
        layLine(state, FOUR, 2, 0, 1, 2);
        layLine(state, SIX, 1, 1, 0, 0, 0, 0);
        state.money = new int[]{20, 10, 21};
        startRace(fm, state, 41, 42);
        assertDeclarers(state, 2, 0, 1);
        Route four = route(state, FOUR, 2, 0, 1, 2);
        play(fm, state, new OfferJointRun(four, 0));
        play(fm, state, new AcceptJointRun(four, 2));
        play(fm, state, new EnterRace(route(state, SIX, 1, 1, 0, 0, 0, 0)));
        // Player 0 is the poorer at first, so player 2 pays the 1. What player 1 pays is for player 0 only. That makes 24, 7 and
        // 20, so player 2 has the odd point of the 21. The joint train takes one place, and player 1 is second.
        assertArrayEquals(new int[]{34, 17, 31}, state.money);          // 24 + 10, 7 + 10, 20 + 11
    }

    @Test
    public void lowerSeatCountsAsPoorerIfThePartnersHaveTheSame() {
        // the payment of 1 to player 1
        RailwayRivalsGameState state = raceState(3);
        layLine(state, THREE, 0, 1, 2);
        startRace(fm, state, 41, 42);
        Route route = route(state, THREE, 0, 1, 2);
        play(fm, state, new OfferJointRun(route, 2));
        play(fm, state, new AcceptJointRun(route, 0));
        play(fm, state, new StayOut());
        assertArrayEquals(new int[]{30, 21, 29}, state.money);          // 20 + 10, 20 + 1, 20 - 1 + 10

        // the odd point of a prize of 21
        state = raceState(3, "firstPrize", 21);
        layLine(state, THREE, 0, 1, 1);
        startRace(fm, state, 41, 42);
        route = route(state, THREE, 0, 1, 1);
        play(fm, state, new OfferJointRun(route, 1));
        play(fm, state, new AcceptJointRun(route, 0));
        assertArrayEquals(new int[]{31, 30, 20}, state.money);
    }

    /**
     * Runs a race where the train of players 0 and 1 draws with that of player 2, for prizes of 21 and 10.
     */
    private int[] moneyAfterADraw(int... money) {
        RailwayRivalsGameState state = raceState(3, "averageDie", "5", "firstPrize", 21);
        layLine(state, FOUR, 0, 1, 1, 1);
        layLine(state, FOUR, 2, 2, 2, 2);
        state.money = money;
        startRace(fm, state, 41, 42);
        Route route = route(state, FOUR, 0, 1, 1, 1);
        play(fm, state, new OfferJointRun(route, 1));
        play(fm, state, new AcceptJointRun(route, 0));
        play(fm, state, new EnterRace(route(state, FOUR, 2, 2, 2, 2)));
        assertGameOver(state);
        return state.money;
    }

    @Test
    public void jointTrainIsAsPoorAsItsPoorerPartner() {
        // 31 for the two trains. With 10, player 1 is the poorest, so theirs has 16.
        assertArrayEquals(new int[]{38, 18, 35}, moneyAfterADraw(30, 10, 20));      // 30 + 8, 10 + 8, 20 + 15
        // here player 2 is, and the 15 of the joint train are 8 for player 1 and 7 for player 0
        assertArrayEquals(new int[]{37, 33, 36}, moneyAfterADraw(30, 25, 20));
    }

    @Test
    public void jointTrainCanGoByFerry() {
        RailwayRivalsGameState state = raceState(3, "mapFile", FRANCE, "averageDie", "3");
        layLine(state, "J14 I15 H14 G14", 0, 0, 1);
        layLine(state, "J14 I14 I13 I12", 2, 2, 2);
        state.ferryOwner[DIEPPE] = 2;
        state.ferryOwner[LE_HAVRE] = 2;
        state.money = new int[]{30, 20, 10};
        startRace(fm, state, 15, 1);
        Route route = route(state, "J14 I15 H14 G14 C12", 0, 0, 1, 2);
        play(fm, state, new OfferJointRun(route, 1));
        play(fm, state, new AcceptJointRun(route, 0));
        enter(fm, state);
        // The joint train has 3 + 6 to go, and player 2 has 3 + 10. The 5 for the ferry are 3 and 2.
        assertArrayEquals(new int[]{37, 28, 25}, state.money);          // 30 - 3 + 10, 20 - 2 + 10, 10 + 5 + 10
    }

    @Test
    public void partnersAndRefusalsAreForgottenAfterTheRace() {
        RailwayRivalsGameState state = raceState(3);
        layLine(state, THREE, 0, 1, 2);
        state.money = new int[]{30, 20, 10};
        state.heldOver.add(new Run(42, 41));
        startRace(fm, state, 41, 42);
        Route route = route(state, THREE, 0, 1, 2);
        play(fm, state, new OfferJointRun(route, 1));
        play(fm, state, new RefuseOffer(0));
        play(fm, state, new OfferJointRun(route, 2));
        play(fm, state, new AcceptJointRun(route, 0));
        play(fm, state, new StayOut());

        assertEquals(new Run(42, 41), state.getCurrentRun());
        assertArrayEquals(new int[]{-1, -1, -1}, state.partners);
        assertTrue(state.refusals.isEmpty());
        // 30 - 1 + 10, 20 + 1, 10 - 0 + 10
        assertArrayEquals(new int[]{39, 21, 20}, state.money);
        assertDeclarers(state, 0, 1, 2);
        Route back = route(state, "D54 C54 B54 A55", 2, 1, 0);
        assertActions(Set.of(new EnterRace(back), new OfferJointRun(back, 1), new OfferJointRun(back, 2), new StayOut()), state);
    }
}
