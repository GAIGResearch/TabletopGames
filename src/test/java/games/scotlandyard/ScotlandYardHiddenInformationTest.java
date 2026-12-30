package games.scotlandyard;

import core.actions.AbstractAction;
import games.scotlandyard.actions.Surface;
import games.scotlandyard.actions.TakeTicket;
import org.junit.Test;

import java.util.*;

import static games.scotlandyard.ScotlandYardTestUtils.*;
import static games.scotlandyard.components.Ticket.*;
import static org.junit.Assert.*;

/**
 * The copies of the state made for the detectives, and the descriptions of Mr X's moves that they see.
 */
public class ScotlandYardHiddenInformationTest {

    // Mr X is at 74, and the detectives know that he is there or at 10, 58 or 92
    private static ScotlandYardGameState oneOfFour(ScotlandYardParameters params) {
        ScotlandYardGameState state = position(params, 3, 74, 26, 53, 155);
        setPossibleStations(state, 10, 58, 74, 92);
        return state;
    }

    @Test
    public void copyForADetectivePutsMrXAtAnyPossibleStation() {
        ScotlandYardParameters params = ordinaryParams();
        params.setRedeterminisationSeed(1);
        ScotlandYardGameState state = oneOfFour(params);
        for (int player = 1; player <= 2; player++) {
            Map<Integer, Integer> counts = new TreeMap<>();
            for (int i = 0; i < 4000; i++)
                counts.merge(((ScotlandYardGameState) state.copy(player)).mrXStation, 1, Integer::sum);
            assertEquals(Set.of(10, 58, 74, 92), counts.keySet());
            // 1000 each, with a standard deviation of 27
            for (int count : counts.values())
                assertEquals(counts.toString(), 1000, count, 150);
        }
        assertEquals(74, state.mrXStation);
    }

    @Test
    public void copyForADetectiveChangesNothingElse() {
        ScotlandYardGameState state = oneOfFour(params());
        state.travelLog = hiddenLog(1);
        detectiveToAct(state, 1);
        // The copies also differ without a redeterminisation seed. The chance that a given station is
        // missing from all 200 is 0.75^200, or 1 in 10^25.
        Set<Integer> stations = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            ScotlandYardGameState copy = (ScotlandYardGameState) state.copy(1);
            stations.add(copy.mrXStation);
            assertPossible(copy, 10, 58, 74, 92);
            copy.mrXStation = 74;
            assertEquals(state, copy);
            assertEquals(state.hashCode(), copy.hashCode());
        }
        assertEquals(Set.of(10, 58, 74, 92), stations);
    }

    @Test
    public void copyForADetectiveHasMrXWhereHeIsKnownToBe() {
        // he surfaces with his third move
        ScotlandYardGameState state = position(3, 74, 26, 53, 155);
        state.travelLog = hiddenLog(2);
        play(state, mrX(58, TAXI));
        assertStationInCopies(state, 1, 58);
    }

    @Test
    public void copyForMrXHasHimWhereHeIs() {
        ScotlandYardGameState state = oneOfFour(params());
        assertStationInCopies(state, 0, 74);
        // -1 is a copy for nobody in particular, as copy() makes
        assertStationInCopies(state, -1, 74);
    }

    @Test
    public void copyHasMrXWhereHeIsOnceTheGameIsOver() {
        ScotlandYardGameState state = position(3, 74, 45, 53, 155);
        play(state, mrX(58, TAXI), detective(0, 58, TAXI));
        assertDetectivesWon(state);
        setPossibleStations(state, 10, 58, 92);
        assertStationInCopies(state, 1, 58);
    }

    @Test
    public void copyHasMrXWhereHeIsIfNothingIsToBeHidden() {
        ScotlandYardGameState state = oneOfFour(params());
        state.getCoreGameParameters().partialObservable = false;
        assertStationInCopies(state, 1, 74);
    }

    private static void assertStationInCopies(ScotlandYardGameState state, int player, int station) {
        for (int i = 0; i < 50; i++)
            assertEquals(station, ((ScotlandYardGameState) state.copy(player)).mrXStation);
    }

    @Test
    public void copiesDoNotDisturbTheRandomEventsOfTheGame() {
        ScotlandYardGameState copied = seeded(), other = seeded();
        for (int i = 0; i < 10; i++)
            copied.copy(1);
        assertEquals(other.getRnd().nextLong(), copied.getRnd().nextLong());
    }

    private static ScotlandYardGameState seeded() {
        ScotlandYardParameters params = params();
        params.setRandomSeed(1);
        return oneOfFour(params);
    }

    // a copy made for a detective at any time is a game that can be played to its end
    @Test(timeout = 20000)
    public void copyForADetectiveCanBePlayedOn() {
        playOnFromCopies(params());
    }

    @Test(timeout = 20000)
    public void copyForADetectiveCanBePlayedOnWithTheOptionalRules() {
        Set<Class<?>> offered = playOnFromCopies(params("voluntarySurfacing", true, "cutOff", true));
        // some copies must be made while Mr X decides whether to surface, and others while he takes tickets
        assertTrue(offered.toString(), offered.containsAll(Set.of(Surface.class, TakeTicket.class)));
    }

    // returns the kinds of action that were on offer when the copies were made
    private static Set<Class<?>> playOnFromCopies(ScotlandYardParameters params) {
        Random rnd = new Random(1);
        int copies = 0;
        Set<Class<?>> offered = new HashSet<>();
        for (int nPlayers : new int[]{2, 3, 6}) {
            ScotlandYardGameState state = (ScotlandYardGameState) newGame(nPlayers, 1, params).getGameState();
            while (state.isNotTerminal()) {
                if (rnd.nextInt(4) == 0) {
                    actions(state).forEach(action -> offered.add(action.getClass()));
                    // while Mr X is to act, the copy is for the first of the others
                    playToTheEnd((ScotlandYardGameState) state.copy(Math.max(1, state.getCurrentPlayer())), rnd);
                    copies++;
                }
                playRandomAction(state, rnd);
            }
        }
        assertTrue(copies + " copies", copies >= 10);
        return offered;
    }

    // 22 rounds of five detectives, and Mr X with two double moves and so 24 moves; each may be followed by surfacing and
    // five tickets
    private static final int MOST_ACTIONS = 22 * 5 + 2 + 24 * 7;

    private static void playToTheEnd(ScotlandYardGameState copy, Random rnd) {
        for (int i = 0; i < MOST_ACTIONS && copy.isNotTerminal(); i++) {
            assertTrue(copy.mrXStation + " is not in " + copy.getPossibleStations(),
                    copy.getPossibleStations().contains(copy.mrXStation));
            playRandomAction(copy, rnd);
        }
        assertFalse("the game has not ended", copy.isNotTerminal());
    }

    private static void playRandomAction(ScotlandYardGameState state, Random rnd) {
        List<AbstractAction> actions = actions(state);
        assertFalse("no actions", actions.isEmpty());
        play(state, actions.get(rnd.nextInt(actions.size())));
    }

    @Test
    public void othersSeeWhereMrXMovesOnlyWhenHeSurfaces() {
        // he surfaces on his third move, but not on the second or the fourth
        assertSeen(2, "Mr X moves to 58 (Taxi)");
        assertSeen(1, "Mr X moves (Taxi)");
        assertSeen(3, "Mr X moves (Taxi)");

        ScotlandYardGameState state = position(params(), 3, 74, 26, 155);
        assertEquals("Mr X moves (Black)", mrX(58, BLACK).getString(state));
    }

    private static void assertSeen(int movesBefore, String seenByOthers) {
        ScotlandYardGameState state = position(3, 74, 26, 155);
        state.travelLog = hiddenLog(movesBefore);
        AbstractAction move = mrX(58, TAXI);
        assertEquals(seenByOthers, move.getString(state));
        assertEquals("Mr X moves to 58 (Taxi)", move.getString(state, 0));
        assertEquals(seenByOthers, move.getString(state, 1));
        assertEquals(seenByOthers, move.getString(state, 2));
    }
}
