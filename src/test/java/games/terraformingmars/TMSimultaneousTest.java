package games.terraformingmars;

import core.AbstractPlayer;
import core.Game;
import core.actions.AbstractAction;
import core.actions.SimultaneousAction;
import core.components.Deck;
import games.GameType;
import games.terraformingmars.actions.BuyCard;
import games.terraformingmars.actions.ChooseCard;
import games.terraformingmars.actions.PayForAction;
import games.terraformingmars.components.TMCard;
import org.junit.Before;
import org.junit.Test;
import players.simple.RandomPlayer;

import java.util.*;

import static games.terraformingmars.TMGameState.TMPhase.*;
import static org.junit.Assert.*;

/**
 * Tests the simultaneous choice of corporations, and of project cards in the research phase.
 */
public class TMSimultaneousTest {

    TMForwardModel fm = new TMForwardModel();
    TMGameState state;

    @Before
    public void setup() {
        state = newState(3, 4902);
    }

    private TMGameState newState(int nPlayers, long seed) {
        Game game = GameType.TerraformingMars.createGameInstance(nPlayers, seed);
        List<AbstractPlayer> players = new ArrayList<>();
        for (int p = 0; p < nPlayers; p++) players.add(new RandomPlayer(new Random(seed + p)));
        game.reset(players, seed);
        return (TMGameState) game.getGameState();
    }

    private List<AbstractAction> actions(TMGameState s, int player) {
        return fm.computeAvailableActions(s, s.getCoreGameParameters().actionSpace, player);
    }

    /** In the research phase the last option is to discard the card. */
    private void allChooseLast(TMGameState s) {
        for (int p : s.getCurrentSimultaneousPlayers())
            fm.next(s, actions(s, p).getLast());
    }

    private static List<String> names(Deck<TMCard> deck) {
        return deck.getComponents().stream().map(TMCard::getComponentName).toList();
    }

    private static void assertSamePosition(TMGameState expected, TMGameState actual) {
        assertEquals(expected.getGamePhase(), actual.getGamePhase());
        assertEquals(expected.getGeneration(), actual.getGeneration());
        assertEquals(expected.getRoundCounter(), actual.getRoundCounter());
        assertEquals(expected.getTurnCounter(), actual.getTurnCounter());
        assertEquals(expected.getCurrentPlayer(), actual.getCurrentPlayer());
        assertEquals(expected.getActionsInProgress(), actual.getActionsInProgress());
        assertEquals(expected.toString(), actual.toString());
    }

    @Test
    public void corporationsAreRevealedOnceEveryoneHasChosen() {
        assertEquals(CorporationSelect, state.getGamePhase());
        assertEquals(List.of(0, 1, 2), state.getCurrentSimultaneousPlayers());
        for (int p : List.of(2, 0)) {
            List<AbstractAction> choices = actions(state, p);
            assertEquals(state.getPlayerCardChoice()[p].getSize(), choices.size());
            fm.next(state, choices.getFirst());
            assertNull(state.getPlayerCorporations()[p]);
            assertTrue(actions(state, p).isEmpty());
        }
        assertEquals(List.of(1), state.getCurrentSimultaneousPlayers());
        assertEquals(1, state.getCurrentPlayer());
        fm.next(state, actions(state, 1).getFirst());
        for (int p = 0; p < 3; p++)
            assertNotNull(state.getPlayerCorporations()[p]);
        assertEquals(Research, state.getGamePhase());
        assertEquals(List.of(0, 1, 2), state.getCurrentSimultaneousPlayers());
    }

    @Test
    public void observationHidesOtherChoicesAndKeepsOurs() {
        for (TMGameState.TMPhase phase : List.of(CorporationSelect, Research)) {
            assertEquals(phase, state.getGamePhase());
            fm.next(state, actions(state, 0).getFirst());

            TMGameState own = (TMGameState) state.copy(0);
            assertEquals(List.of(1, 2), own.getCurrentSimultaneousPlayers());
            assertEquals(state.playerChoices[0], own.playerChoices[0]);

            TMGameState other = (TMGameState) state.copy(2);
            assertEquals(List.of(0, 1, 2), other.getCurrentSimultaneousPlayers());
            assertEquals(2, other.getCurrentPlayer());
            assertNull(other.playerChoices[0]);

            assertEquals(state, state.copy());
            assertEquals(state.hashCode(), state.copy().hashCode());
            TMGameState copy = (TMGameState) state.copy();
            copy.playerChoices[0] = null;
            assertNotEquals(state, copy);

            allChooseLast(state);
        }
    }

    @Test
    public void projectCardsAreBoughtOneStepAtATime() {
        allChooseLast(state);
        int[] money = new int[3];
        for (int p = 0; p < 3; p++)
            money[p] = state.getPlayerResources()[p].get(TMTypes.Resource.MegaCredit).getValue();
        int cards = state.getPlayerCardChoice()[0].getSize();
        int cost = ((TMGameParameters) state.getGameParameters()).getProjectPurchaseCost();
        int turn = state.getTurnCounter();

        // player 1 buys, and nothing changes until the others have chosen
        fm.next(state, actions(state, 1).getFirst());
        assertEquals(0, state.getPlayerHands()[1].getSize());
        fm.next(state, actions(state, 0).getLast());
        fm.next(state, actions(state, 2).getLast());
        assertEquals(1, state.getPlayerHands()[1].getSize());
        assertEquals(0, state.getPlayerHands()[0].getSize());
        assertEquals(money[1] - cost, (int) state.getPlayerResources()[1].get(TMTypes.Resource.MegaCredit).getValue());
        assertEquals(money[0], (int) state.getPlayerResources()[0].get(TMTypes.Resource.MegaCredit).getValue());
        for (int p = 0; p < 3; p++)
            assertEquals(cards - 1, state.getPlayerCardChoice()[p].getSize());
        assertEquals(turn + 1, state.getTurnCounter());
        assertEquals(List.of(0, 1, 2), state.getCurrentSimultaneousPlayers());

        for (int i = 1; i < cards; i++) {
            assertEquals(Research, state.getGamePhase());
            allChooseLast(state);
        }
        assertEquals(Actions, state.getGamePhase());
        assertEquals(List.of(state.getFirstPlayer()), state.getCurrentSimultaneousPlayers());
    }

    @Test
    public void jointActionReachesTheSamePositionAsAnyOrder() {
        Random rnd = new Random(3);
        for (long seed = 1; seed <= 3; seed++) {
            state = newState(3, seed);
            int jointChoices = 0;
            while (state.getGeneration() <= 3 && state.isNotTerminal()) {
                List<Integer> acting = state.getCurrentSimultaneousPlayers();
                if (acting.size() == 1) {
                    List<AbstractAction> available = actions(state, acting.getFirst());
                    fm.next(state, available.get(rnd.nextInt(available.size())));
                    continue;
                }
                Map<Integer, AbstractAction> choices = new LinkedHashMap<>();
                for (int p : acting) {
                    List<AbstractAction> available = actions(state, p);
                    choices.put(p, available.get(rnd.nextInt(available.size())));
                }
                // copies with the same seed have the same future random events
                TMGameState oneByOne = (TMGameState) state.copy(-1, 77);
                TMGameState reversed = (TMGameState) state.copy(-1, 77);
                state = (TMGameState) state.copy(-1, 77);
                fm.next(state, new SimultaneousAction(choices));
                for (int p : acting) fm.next(oneByOne, choices.get(p));
                for (int p : acting.reversed()) fm.next(reversed, choices.get(p));
                assertSamePosition(state, oneByOne);
                assertSamePosition(state, reversed);
                jointChoices++;
            }
            assertTrue(jointChoices >= 15);
        }
    }

    /** Adds the named corporation to those dealt to the player (if it is not one of them), and chooses it. */
    private void chooseCorporation(TMGameState s, int player, String name) {
        List<TMCard> all = new ArrayList<>(s.getCorpCards().getComponents());
        for (int p = 0; p < s.getNPlayers(); p++) all.addAll(s.getPlayerCardChoice()[p].getComponents());
        TMCard wanted = all.stream().filter(c -> c.getComponentName().equalsIgnoreCase(name)).findFirst().orElseThrow();
        s.getCorpCards().remove(wanted);
        for (int p = 0; p < s.getNPlayers(); p++)
            if (s.getPlayerCardChoice()[p].contains(wanted) && p != player) s.getPlayerCardChoice()[p].remove(wanted);
        if (!s.getPlayerCardChoice()[player].contains(wanted))
            s.getPlayerCardChoice()[player].add(wanted);
        fm.next(s, new ChooseCard(player, new BuyCard(player, wanted.getComponentID(), 0)));
    }

    @Test
    public void helionDecidesHowToPayAfterAllChoicesAreCarriedOut() {
        // player 0 would go first in player order
        chooseCorporation(state, 0, "Helion");
        allChooseLast(state);
        assertEquals("Helion", state.getPlayerCorporations()[0].getComponentName());
        state.getPlayerResources()[0].get(TMTypes.Resource.Heat).setValue(5);
        int cards = state.getPlayerCardChoice()[0].getSize();

        Map<Integer, AbstractAction> choices = new LinkedHashMap<>();
        for (int p = 0; p < 3; p++) {
            ChooseCard buy = (ChooseCard) actions(state, p).getFirst();
            assertTrue(buy.choice instanceof PayForAction);
            choices.put(p, buy);
        }
        fm.next(state, new SimultaneousAction(choices));
        // everyone else has their card, and only Helion acts
        assertTrue(state.isActionInProgress());
        assertEquals(List.of(0), state.getCurrentSimultaneousPlayers());
        assertEquals(1, state.getPlayerHands()[1].getSize());
        assertEquals(1, state.getPlayerHands()[2].getSize());
        assertEquals(0, state.getPlayerHands()[0].getSize());
        assertEquals(List.of(0), state.copy(1).getCurrentSimultaneousPlayers());

        while (state.isActionInProgress())
            fm.next(state, fm.computeAvailableActions(state).getFirst());
        assertEquals(1, state.getPlayerHands()[0].getSize());
        assertEquals(List.of(0, 1, 2), state.getCurrentSimultaneousPlayers());
        for (int p = 0; p < 3; p++)
            assertEquals(cards - 1, state.getPlayerCardChoice()[p].getSize());
    }

    @Test
    public void wholeGamesFinishAndHistoryRecordsThePlayer() {
        for (int nPlayers = 1; nPlayers <= 5; nPlayers++) {
            for (long seed = 1; seed <= 3; seed++) {
                Game game = GameType.TerraformingMars.createGameInstance(nPlayers, seed);
                List<AbstractPlayer> players = new ArrayList<>();
                for (int p = 0; p < nPlayers; p++) players.add(new RandomPlayer(new Random(seed + p)));
                game.reset(players, seed);
                game.run();
                TMGameState s = (TMGameState) game.getGameState();
                assertFalse(s.isNotTerminal());
                assertTrue(Arrays.stream(s.playerChoices).allMatch(Objects::isNull));
                long[] chosen = new long[nPlayers];
                s.getHistory().forEach(h -> {
                    if (h.b instanceof ChooseCard c) {
                        assertEquals((int) h.a, c.player);
                        assertEquals(c.player, c.choice.player);
                        chosen[c.player]++;
                    }
                });
                for (long n : chosen) assertTrue(n > 10);
            }
        }
    }
}
