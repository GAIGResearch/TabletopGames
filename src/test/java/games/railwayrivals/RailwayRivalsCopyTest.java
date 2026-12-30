package games.railwayrivals;

import core.actions.AbstractAction;
import games.railwayrivals.actions.AcceptJointRun;
import games.railwayrivals.actions.BuyFerry;
import games.railwayrivals.actions.EnterRace;
import games.railwayrivals.actions.OfferExchange;
import games.railwayrivals.actions.OfferJointRun;
import games.railwayrivals.actions.RefuseOffer;
import games.railwayrivals.actions.StayOut;
import games.railwayrivals.components.Offer;
import games.railwayrivals.components.Route;
import games.railwayrivals.components.Run;
import games.railwayrivals.components.Side;
import org.junit.Before;
import org.junit.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import static games.railwayrivals.RailwayRivalsTestUtils.*;
import static org.junit.Assert.*;

public class RailwayRivalsCopyTest {

    private RailwayRivalsGameState state;

    @Before
    public void setup() {
        state = newState(3, params());
        startAt(state, "D3", "M47", "K44");
        layTrack(state, 0, "D3", "D4", "D5");
        layTrack(state, 1, "M47", "L47");
        state.money = new int[]{12, 23, 25};
        state.savedPoints = new int[]{1, 2, 3};
        beginTurn(state, 0, 1, 4);
        state.buildingPoints = 2;
        state.builtThisRound = true;
    }

    /**
     * A change to each field.
     */
    private static Map<String, Consumer<RailwayRivalsGameState>> changes() {
        Map<String, Consumer<RailwayRivalsGameState>> changes = new LinkedHashMap<>();
        changes.put("money", s -> s.money[2]++);
        changes.put("startHex", s -> startAt(s, "A9"));
        changes.put("track", s -> layTrack(s, 1, "D4", "C4"));
        changes.put("savedPoints", s -> s.savedPoints[1]++);
        changes.put("buildingRoll", s -> s.buildingRoll++);
        changes.put("buildingPoints", s -> s.buildingPoints++);
        changes.put("toAct", s -> s.toAct.remove(0));
        changes.put("builtThisRound", s -> s.builtThisRound = false);
        changes.put("numbersUsed", s -> s.numbersUsed.set(31));
        changes.put("currentRun", s -> s.currentRun = new Run(24, 31));
        changes.put("heldOver", s -> s.heldOver.add(new Run(24, 31)));
        changes.put("runsDrawn", s -> s.runsDrawn++);
        changes.put("racesRun", s -> s.racesRun++);
        changes.put("routeOptions", s -> s.routeOptions.set(1, List.of(route(s, "M47 L47", 1))));
        changes.put("entries", s -> s.entries[1] = route(s, "M47 L47", 1));
        changes.put("partners", s -> s.partners[1] = 2);
        changes.put("refusals", s -> s.refusals.set(2));
        changes.put("offer", s -> s.offer = new Offer(0, 1, route(s, "M47 L47", 1), false));
        return changes;
    }

    @Test
    public void copyIsEqual() {
        for (int player = -1; player < 3; player++) {
            // nothing is hidden, so a copy for a player is the same as any other
            RailwayRivalsGameState copy = (RailwayRivalsGameState) state.copy(player);
            assertEquals(state, copy);
            assertEquals(state.hashCode(), copy.hashCode());
        }
    }

    @Test
    public void statesThatDifferInAnyFieldAreNotEqual() {
        changes().forEach((field, change) -> {
            RailwayRivalsGameState copy = (RailwayRivalsGameState) state.copy();
            change.accept(copy);
            assertNotEquals(field, state, copy);
            assertNotEquals(field, state.hashCode(), copy.hashCode());
        });
    }

    @Test
    public void trackOnAnySideOfTheMapChangesTheHashCode() {
        // BitSet.hashCode ignores some of the bits
        for (Side side : state.getMap().sides()) {
            RailwayRivalsGameState copy = (RailwayRivalsGameState) state.copy();
            copy.track[2].set(side.index());
            assertNotEquals(side.toString(), state.hashCode(), copy.hashCode());
        }
    }

    @Test
    public void copySharesNothingThatChanges() {
        RailwayRivalsGameState before = (RailwayRivalsGameState) state.copy();
        changes().forEach((field, change) -> {
            change.accept((RailwayRivalsGameState) state.copy());
            assertEquals(field, before, state);
        });
    }

    @Test
    public void ferryOwnersAreCopied() {
        // there are no ferries on the UK map
        RailwayRivalsGameState france = newState(3, params("mapFile", FRANCE));
        startAt(france, "G14", "M0", "M0");
        beginTurn(france, 0, 0, 2);
        france.ferryOwner[CALAIS] = 1;
        RailwayRivalsGameState before = (RailwayRivalsGameState) france.copy();
        assertEquals(france, before);
        assertEquals(france.hashCode(), before.hashCode());

        RailwayRivalsGameState copy = (RailwayRivalsGameState) france.copy();
        copy.ferryOwner[CALAIS] = 2;
        assertNotEquals(france, copy);
        assertNotEquals(france.hashCode(), copy.hashCode());
        assertEquals(before, france);

        copy = (RailwayRivalsGameState) france.copy();
        play(new RailwayRivalsForwardModel(), copy, new BuyFerry(DIEPPE));
        assertEquals(0, copy.ferryOwner[DIEPPE]);
        assertEquals(before, france);
    }

    @Test
    public void playingOnACopyLeavesTheOriginalAlone() {
        RailwayRivalsForwardModel fm = new RailwayRivalsForwardModel();
        RailwayRivalsGameState before = (RailwayRivalsGameState) state.copy();
        RailwayRivalsGameState copy = (RailwayRivalsGameState) state.copy();
        playBuilds(fm, copy, "M47-L46", "L47-K47");
        assertEquals(2, copy.getCurrentPlayer());
        assertEquals(before, state);
    }

    @Test
    public void racingOnACopyLeavesTheOriginalAlone() {
        RailwayRivalsForwardModel fm = new RailwayRivalsForwardModel();
        RailwayRivalsGameState race = raceState(3);
        layTrack(race, 0, "A55", "B54", "C54", "D54");
        layTrack(race, 2, "A55", "B54", "C54", "D54");
        startRace(fm, race, 41, 42);
        enter(fm, race);
        RailwayRivalsGameState before = (RailwayRivalsGameState) race.copy();
        RailwayRivalsGameState copy = (RailwayRivalsGameState) race.copy();
        enter(fm, copy);
        assertGameOver(copy);
        assertEquals(before, race);
        assertEquals(before.hashCode(), race.hashCode());
    }

    @Test
    public void copyMadeWhileAReplyIsDueGoesOnInTheSameWay() {
        RailwayRivalsForwardModel fm = new RailwayRivalsForwardModel();
        // Player 0 would pay 13 and be paid 3, so can make either kind of offer. The die has one face, as a copy has its own rolls.
        RailwayRivalsGameState race = raceState(3, "averageDie", "5");
        layToOxford(race, 0, 0, 3);
        layToOxford(race, 1, 3, 16);
        race.money = new int[]{30, 20, 10};
        startRace(fm, race, 42, 66);
        Route route = toOxford(race, 3, 13);
        RailwayRivalsGameState exchange = (RailwayRivalsGameState) race.copy();
        play(fm, exchange, new OfferExchange(route, 1));
        RailwayRivalsGameState joint = (RailwayRivalsGameState) race.copy();
        play(fm, joint, new OfferJointRun(route, 1));
        assertNotEquals("the offers are of different kinds", exchange, joint);

        for (RailwayRivalsGameState offered : List.of(exchange, joint)) {
            RailwayRivalsGameState refused = (RailwayRivalsGameState) offered.copy();
            play(fm, refused, new RefuseOffer(0));
            play(fm, refused, new StayOut());
            assertEquals(1, refused.getCurrentPlayer());
            // then player 1 is alone: 20 - 3 + 20
            play(fm, refused, new EnterRace(route));
            assertArrayEquals(new int[]{33, 37, 10}, refused.money);
        }
        // they draw: 30 - 13 + 3 + 15, 20 - 3 + 13 + 15
        assertReplyOnACopy(fm, exchange, new EnterRace(route), 35, 45, 10);
        assertReplyOnACopy(fm, joint, new AcceptJointRun(route, 0), 40, 30, 10);
    }

    /**
     * Plays the reply, after which nobody is left to declare, on copies and then on the state itself.
     */
    private static void assertReplyOnACopy(RailwayRivalsForwardModel fm, RailwayRivalsGameState offered, AbstractAction reply, int... money) {
        RailwayRivalsGameState before = (RailwayRivalsGameState) offered.copy();
        for (int player = -1; player < 3; player++) {
            RailwayRivalsGameState copy = (RailwayRivalsGameState) offered.copy(player);
            assertEquals(offered, copy);
            assertEquals(offered.hashCode(), copy.hashCode());
            assertEquals(1, copy.getCurrentPlayer());
            play(fm, copy, reply);
            assertArrayEquals(money, copy.money);
            assertGameOver(copy);
            assertEquals("the reply on a copy changed the original", before, offered);
            assertEquals(before.hashCode(), offered.hashCode());
        }
        play(fm, offered, reply);
        assertArrayEquals(money, offered.money);
    }
}
