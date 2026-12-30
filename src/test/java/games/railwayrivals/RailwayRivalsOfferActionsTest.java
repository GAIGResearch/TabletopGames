package games.railwayrivals;

import core.actions.AbstractAction;
import games.railwayrivals.actions.AcceptJointRun;
import games.railwayrivals.actions.OfferExchange;
import games.railwayrivals.actions.OfferJointRun;
import games.railwayrivals.actions.RefuseOffer;
import games.railwayrivals.actions.StayOut;
import games.railwayrivals.components.Route;
import org.junit.Before;
import org.junit.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static games.railwayrivals.RailwayRivalsTestUtils.*;
import static org.junit.Assert.*;

/**
 * The offers and replies as actions: equal by value, and rejected if they are not legal. The race is from Nottingham to
 * Oxford, where player 0 would pay player 1 13 and be paid 3, and so can offer them an exchange or a joint run.
 */
public class RailwayRivalsOfferActionsTest {

    private final RailwayRivalsForwardModel fm = new RailwayRivalsForwardModel();
    private RailwayRivalsGameState state;
    private Route route, notJoined;

    @Before
    public void setup() {
        state = raceState(3);
        layToOxford(state, 0, 0, 3);
        layToOxford(state, 1, 3, 16);
        state.money = new int[]{30, 20, 10};
        startRace(fm, state, 42, 66);
        route = toOxford(state, 3, 13);
        // player 0 has no track on the fourth step
        notJoined = toOxford(state, 4, 12);
    }

    private void assertIllegal(AbstractAction... actions) {
        for (AbstractAction action : actions) {
            RailwayRivalsGameState copy = (RailwayRivalsGameState) state.copy();
            assertThrows(action.toString(), IllegalArgumentException.class, () -> action.execute(copy));
        }
    }

    private List<AbstractAction> actions(Route route, int partner) {
        return List.of(new OfferExchange(route, partner), new OfferJointRun(route, partner), new AcceptJointRun(route, partner));
    }

    @Test
    public void actionsAreEqualByValue() {
        List<AbstractAction> actions = actions(route, 1);
        List<AbstractAction> same = actions(toOxford(state, 3, 13), 1);
        assertEquals(actions, same);
        assertEquals(new RefuseOffer(1), new RefuseOffer(1));
        assertEquals(new RefuseOffer(1).hashCode(), new RefuseOffer(1).hashCode());

        Set<AbstractAction> different = new HashSet<>(actions);
        different.addAll(actions(route, 2));
        different.addAll(actions(notJoined, 1));
        different.add(new RefuseOffer(1));
        different.add(new RefuseOffer(2));
        assertEquals(11, different.size());
        Set<Integer> hashCodes = new HashSet<>();
        for (AbstractAction action : different) {
            hashCodes.add(action.hashCode());
            for (AbstractAction other : different)
                assertEquals(action == other, action.equals(other));
            assertEquals(action, action.copy());
            assertEquals(action.hashCode(), action.copy().hashCode());
        }
        assertEquals(11, hashCodes.size());
        for (int i = 0; i < actions.size(); i++)
            assertEquals(actions.get(i).hashCode(), same.get(i).hashCode());
    }

    @Test
    public void offersThatAreNotAvailableAreRejected() {
        // to a player with no track, to themselves, or with a route that cannot be used
        assertIllegal(new OfferExchange(route, 2), new OfferExchange(route, 0), new OfferExchange(notJoined, 1));
        assertIllegal(new OfferJointRun(route, 2), new OfferJointRun(route, 0), new OfferJointRun(notJoined, 1));

        // after a refusal
        play(fm, state, new OfferExchange(route, 1));
        play(fm, state, new RefuseOffer(0));
        assertIllegal(new OfferExchange(route, 1), new OfferJointRun(route, 1));

        // to a player who has declared
        play(fm, state, new StayOut());
        assertIllegal(new OfferJointRun(route, 0));
    }

    @Test
    public void repliesWithoutAnOfferAreRejected() {
        assertIllegal(new AcceptJointRun(route, 1), new RefuseOffer(1));
    }

    @Test
    public void repliesThatDoNotFitTheOfferAreRejected() {
        RailwayRivalsGameState before = state;
        state = (RailwayRivalsGameState) before.copy();
        play(fm, state, new OfferExchange(route, 1));
        assertIllegal(new AcceptJointRun(route, 0), new RefuseOffer(2), new RefuseOffer(1));

        state = (RailwayRivalsGameState) before.copy();
        play(fm, state, new OfferJointRun(route, 1));
        assertIllegal(new AcceptJointRun(notJoined, 0), new AcceptJointRun(route, 2), new RefuseOffer(2), new RefuseOffer(1));
    }
}
