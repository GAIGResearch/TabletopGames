package games.wonders7;

import core.actions.AbstractAction;
import core.actions.SimultaneousAction;
import core.components.Deck;
import games.wonders7.actions.BuildFromDiscard;
import games.wonders7.actions.ChooseCard;
import games.wonders7.cards.Wonder7Board;
import games.wonders7.cards.Wonder7Card;
import org.junit.Before;
import org.junit.Test;

import java.util.*;

import static org.junit.Assert.*;

/**
 * Tests the simultaneous choice of an action by all players each round.
 */
public class Wonders7SimultaneousTest {

    Wonders7ForwardModel fm = new Wonders7ForwardModel();
    Wonders7GameState state;

    @Before
    public void setup() {
        Wonders7GameParameters params = new Wonders7GameParameters();
        params.setRandomSeed(4902);
        state = new Wonders7GameState(params, 4);
        fm.setup(state);
    }

    // The states are not equal. A joint action advances the tick only once, and the cards created for each new Age
    // have new component ids.
    private static void assertSamePosition(Wonders7GameState expected, Wonders7GameState actual) {
        for (int p = 0; p < 4; p++) {
            assertEquals(cards(expected.getPlayerHand(p)), cards(actual.getPlayerHand(p)));
            assertEquals(cards(expected.getPlayedCards(p)), cards(actual.getPlayedCards(p)));
            assertEquals(expected.getPlayerResources(p), actual.getPlayerResources(p));
            assertEquals(expected.getPlayerWonderBoard(p).nextStageToBuild(), actual.getPlayerWonderBoard(p).nextStageToBuild());
            assertEquals(expected.getGameScore(p), actual.getGameScore(p), 0.0);
            assertNull(actual.getTurnAction(p));
        }
        assertEquals(cards(expected.getDiscardPile()), cards(actual.getDiscardPile()));
        assertEquals(expected.currentAge, actual.currentAge);
        assertEquals(expected.direction, actual.direction);
        assertEquals(expected.getGameStatus(), actual.getGameStatus());
        assertEquals(expected.getRoundCounter(), actual.getRoundCounter());
        assertEquals(expected.getTurnCounter(), actual.getTurnCounter());
        assertEquals(expected.getCurrentPlayer(), actual.getCurrentPlayer());
        assertEquals(expected.getActionsInProgress(), actual.getActionsInProgress());
    }

    private static List<Wonder7Card.CardType> cards(Deck<Wonder7Card> deck) {
        return deck.getComponents().stream().map(c -> c.cardType).toList();
    }

    private AbstractAction anyChoice(Wonders7GameState s, int player, Random rnd) {
        List<AbstractAction> actions = fm.computeAvailableActions(s, null, player);
        return actions.get(rnd.nextInt(actions.size()));
    }

    @Test
    public void actingSetShrinksAsPlayersChooseAndResetsOnResolution() {
        Random rnd = new Random(1);
        assertEquals(List.of(0, 1, 2, 3), state.getCurrentSimultaneousPlayers());

        // out of turn order
        fm.next(state, anyChoice(state, 2, rnd));
        assertEquals(List.of(0, 1, 3), state.getCurrentSimultaneousPlayers());
        assertEquals(0, state.getCurrentPlayer());
        assertTrue(fm.computeAvailableActions(state, null, 2).isEmpty());
        assertEquals("round resolved early", 7, state.getPlayerHand(2).getSize());

        for (int p : new int[]{0, 1, 3})
            fm.next(state, anyChoice(state, p, rnd));
        assertEquals(List.of(0, 1, 2, 3), state.getCurrentSimultaneousPlayers());
        assertEquals(1, state.getRoundCounter());
        for (int p = 0; p < 4; p++)
            assertEquals(6, state.getPlayerHand(p).getSize());
    }

    @Test
    public void actionsDependOnThePlayerAskedAndNotTheTurnOwner() {
        Random rnd = new Random(2);
        while (state.isNotTerminal()) {
            if (!state.isActionInProgress()) {
                for (int p = 0; p < 4; p++) {
                    state.setTurnOwner(0);
                    List<AbstractAction> asked = fm.computeAvailableActions(state, null, p);
                    state.setTurnOwner(p);
                    assertEquals(fm.computeAvailableActions(state), asked);
                    for (AbstractAction a : asked)
                        assertEquals(p, ((ChooseCard) a).player);
                }
            }
            for (int p : state.getCurrentSimultaneousPlayers())
                fm.next(state, anyChoice(state, p, rnd));
        }
    }

    @Test
    public void jointActionEqualsSequentialApplicationInAnyOrder() {
        Random rnd = new Random(3);
        // one player who sometimes acts alone at the end of a round
        state.playerWonderBoard[1] = new Wonder7Board(Wonder7Board.Wonder.TheMausoleumOfHalicarnassus, 1);
        int buildsFromDiscard = 0;
        while (state.isNotTerminal()) {
            if (state.getRoundCounter() == 3 && state.getPlayerWonderBoard(1).nextStageToBuild() == 1)
                state.getPlayerWonderBoard(1).changeStage();
            List<Integer> acting = state.getCurrentSimultaneousPlayers();
            if (state.isActionInProgress()) {
                assertTrue(state.currentActionInProgress() instanceof BuildFromDiscard);
                assertEquals(List.of(1), acting);
                buildsFromDiscard++;
                fm.next(state, anyChoice(state, 1, rnd));
                continue;
            }
            assertEquals(List.of(0, 1, 2, 3), acting);
            Map<Integer, AbstractAction> choices = new LinkedHashMap<>();
            for (int p : acting)
                choices.put(p, anyChoice(state, p, rnd));

            // copies with the same seed have the same future random events
            Wonders7GameState oneByOne = (Wonders7GameState) state.copy(-1, 77);
            Wonders7GameState reversed = (Wonders7GameState) state.copy(-1, 77);
            state = (Wonders7GameState) state.copy(-1, 77);
            fm.next(state, new SimultaneousAction(choices));
            for (int p = 0; p < 4; p++) {
                fm.next(oneByOne, choices.get(p));
                fm.next(reversed, choices.get(3 - p));
            }
            assertSamePosition(state, oneByOne);
            assertSamePosition(state, reversed);
        }
        assertTrue(buildsFromDiscard > 0);
    }

    @Test
    public void observationKeepsOwnChoiceHidesOthersAndOwnsTheTurn() {
        Random rnd = new Random(4);
        AbstractAction choice0 = anyChoice(state, 0, rnd);
        fm.next(state, choice0);
        fm.next(state, anyChoice(state, 1, rnd));

        Wonders7GameState seenBy3 = (Wonders7GameState) state.copy(3);
        assertEquals(3, seenBy3.getCurrentPlayer());
        assertEquals(List.of(0, 1, 2, 3), seenBy3.getCurrentSimultaneousPlayers());
        assertEquals(new HashSet<>(fm.computeAvailableActions(state, null, 3)),
                new HashSet<>(fm.computeAvailableActions(seenBy3)));

        Wonders7GameState seenBy0 = (Wonders7GameState) state.copy(0);
        assertEquals(((ChooseCard) choice0).actionChosen, seenBy0.getTurnAction(0));
        assertEquals(List.of(1, 2, 3), seenBy0.getCurrentSimultaneousPlayers());

        // the full copy hides nothing
        assertEquals(state, state.copy());
    }
}
