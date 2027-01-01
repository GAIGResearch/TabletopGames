package games.cribbage;

import core.actions.AbstractAction;
import core.actions.SimultaneousAction;
import games.cribbage.actions.DiscardToCrib;
import org.junit.Before;
import org.junit.Test;

import java.util.*;

import static games.cribbage.CribbageGameState.CribbageGamePhase.Discard;
import static games.cribbage.CribbageGameState.CribbageGamePhase.Play;
import static games.cribbage.CribbageTestUtils.*;
import static org.junit.Assert.*;

/**
 * Tests the simultaneous discard to the crib. Player 0 deals, so player 1 is the non-dealer.
 */
public class CribbageSimultaneousTest {

    CribbageGameState state;
    CribbageForwardModel fm = new CribbageForwardModel();

    final DiscardToCrib byNonDealer = new DiscardToCrib(1, card("QC"), card("AH"));
    final DiscardToCrib byDealer = new DiscardToCrib(0, card("6D"), card("2C"));

    @Before
    public void setup() {
        CribbageParameters params = new CribbageParameters();
        params.setRandomSeed(42);
        state = new CribbageGameState(params, 2);
        fm.setup(state);
        giveHand(state, 1, cards("10H", "4C", "8S", "7D", "QC", "AH"));
        giveHand(state, 0, cards("9H", "5C", "3S", "KD", "6D", "2C"));
    }

    @Test
    public void bothPlayersActInTheDiscardAndOneInThePlay() {
        assertEquals(List.of(1, 0), state.getCurrentSimultaneousPlayers());
        assertEquals(15, fm.computeAvailableActions(state, null, 0).size());
        assertEquals(15, fm.computeAvailableActions(state, null, 1).size());

        // the discards may be made in either order
        fm.next(state, byDealer);
        assertEquals(List.of(1), state.getCurrentSimultaneousPlayers());
        assertEquals(1, state.getCurrentPlayer());
        assertTrue(fm.computeAvailableActions(state, null, 0).isEmpty());
        assertEquals(Discard, state.getGamePhase());

        fm.next(state, byNonDealer);
        assertEquals(Play, state.getGamePhase());
        assertEquals(List.of(1), state.getCurrentSimultaneousPlayers());
    }

    @Test
    public void jointDiscardEqualsSequentialDiscards() {
        // copies with the same seed have the same future random events
        CribbageGameState joint = (CribbageGameState) state.copy(-1, 77);
        CribbageGameState sequential = (CribbageGameState) state.copy(-1, 77);
        CribbageGameState dealerFirst = (CribbageGameState) state.copy(-1, 77);
        Map<Integer, AbstractAction> choices = new LinkedHashMap<>();
        choices.put(1, byNonDealer);
        choices.put(0, byDealer);
        fm.next(joint, new SimultaneousAction(choices));
        fm.next(sequential, byNonDealer);
        fm.next(sequential, byDealer);
        fm.next(dealerFirst, byDealer);
        fm.next(dealerFirst, byNonDealer);

        for (CribbageGameState s : List.of(joint, sequential, dealerFirst)) {
            assertEquals(Play, s.getGamePhase());
            assertEquals(1, s.getCurrentPlayer());
            assertEquals(new HashSet<>(cards("QC", "AH", "6D", "2C")), new HashSet<>(s.getCrib().getComponents()));
            assertEquals(new HashSet<>(cards("QC", "AH")), new HashSet<>(cribCardsVisibleTo(s, 1)));
            assertEquals(new HashSet<>(cards("6D", "2C")), new HashSet<>(cribCardsVisibleTo(s, 0)));
            assertEquals(sequential.getStarter(), s.getStarter());
            assertEquals(sequential.getPlayerHand(0), s.getPlayerHand(0));
            assertEquals(sequential.getPlayerHand(1), s.getPlayerHand(1));
            assertAllCardsPresent(s);
        }
    }

    @Test
    public void observationDoesNotShowThatTheOpponentHasDiscarded() {
        fm.next(state, byNonDealer);
        for (int i = 0; i < 20; i++) {
            CribbageGameState seenByDealer = (CribbageGameState) state.copy(0);
            assertEquals(0, seenByDealer.getCurrentPlayer());
            assertEquals(List.of(1, 0), seenByDealer.getCurrentSimultaneousPlayers());
            assertEquals(0, seenByDealer.getCrib().getSize());
            assertEquals(6, seenByDealer.getPlayerHand(1).getSize());
            assertEquals(state.getPlayerHand(0), seenByDealer.getPlayerHand(0));
            assertAllCardsPresent(seenByDealer);

            // a player who has discarded sees their own cards in the crib
            CribbageGameState seenByNonDealer = (CribbageGameState) state.copy(1);
            assertEquals(List.of(0), seenByNonDealer.getCurrentSimultaneousPlayers());
            assertEquals(new HashSet<>(cards("QC", "AH")), new HashSet<>(seenByNonDealer.getCrib().getComponents()));
            assertAllCardsPresent(seenByNonDealer);
        }
        assertEquals("the original is unchanged", 2, state.getCrib().getSize());
        assertEquals(4, state.getPlayerHand(1).getSize());
    }

    @Test
    public void theNonDealerIsFirstInTheActingSetInEveryRound() {
        Random rnd = new Random(5);
        int discards = 0;
        while (state.isNotTerminal()) {
            List<Integer> acting = state.getCurrentSimultaneousPlayers();
            if (state.getGamePhase() == Discard) {
                discards++;
                assertEquals(List.of(state.getNonDealer(), state.getDealer()), acting);
            } else {
                assertEquals(List.of(state.getCurrentPlayer()), acting);
            }
            Map<Integer, AbstractAction> choices = new LinkedHashMap<>();
            for (int p : acting) {
                List<AbstractAction> actions = fm.computeAvailableActions(state, null, p);
                choices.put(p, actions.get(rnd.nextInt(actions.size())));
            }
            fm.next(state, acting.size() == 1 ? choices.get(acting.getFirst()) : new SimultaneousAction(choices));
        }
        assertTrue(discards > 1);
    }
}
