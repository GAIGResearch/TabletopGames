package games.euchre;

import core.AbstractPlayer;
import core.Game;
import core.actions.AbstractAction;
import core.components.Deck;
import core.components.FrenchCard;
import games.GameType;
import games.euchre.metrics.EuchreTightInfoKey;
import games.tricktaking.PlayCard;
import org.junit.Test;
import players.PlayerConstants;
import players.mcts.MCTSEnums;
import players.mcts.MCTSParams;
import players.mcts.MCTSPlayer;
import players.simple.RandomPlayer;
import utilities.Pair;

import java.util.*;

import static core.components.FrenchCard.Suite.*;
import static games.euchre.EuchreTestUtils.*;
import static games.tricktaking.TrickTakingTestUtils.card;
import static org.junit.Assert.*;

public class EuchreTightInfoKeyTest {

    final EuchreTightInfoKey key = new EuchreTightInfoKey();
    final EuchreForwardModel fm = new EuchreForwardModel();
    EuchreGameState state;

    /**
     * A state reached by random play some way into the first deal of a game to 10.
     */
    EuchreGameState midDealState(long seed) {
        EuchreGameState state = newState(seed, params(10));
        Random rnd = new Random(seed);
        // the shortest deal is 17 actions: a first-round call alone, the dealer's discard, and 5 tricks of 3 cards
        int steps = 1 + rnd.nextInt(16);
        for (int i = 0; i < steps; i++) {
            List<AbstractAction> actions = fm.computeAvailableActions(state);
            fm.next(state, actions.get(rnd.nextInt(actions.size())));
        }
        assertEquals(0, state.getRoundCounter());
        return state;
    }

    static int code(FrenchCard card) {
        return card.suite.ordinal() * 100 + card.number;
    }

    /**
     * The cards each player has played to the completed tricks of the deal, from the history.
     */
    static List<List<Integer>> playedFromHistory(EuchreGameState state, int fromAction) {
        List<FrenchCard> inTrick = state.getCurrentTrick().getComponents();
        List<List<Integer>> expected = new ArrayList<>();
        for (int p = 0; p < 4; p++)
            expected.add(new ArrayList<>());
        List<Pair<Integer, AbstractAction>> history = state.getHistory();
        for (Pair<Integer, AbstractAction> entry : history.subList(fromAction, history.size())) {
            if (entry.b instanceof PlayCard<?> play && !inTrick.contains((FrenchCard) play.card))
                expected.get(entry.a).add(code((FrenchCard) play.card));
        }
        expected.forEach(Collections::sort);
        return expected;
    }

    @Test
    public void keyIsTheSameForEveryRedeterminisation() {
        for (int s = 0; s < 30; s++) {
            EuchreGameState state = midDealState(s);
            for (int p = 0; p < 4; p++) {
                Object expected = key.getKey(state, p);
                for (int i = 0; i < 100; i++)
                    assertEquals("seed " + s + " player " + p, expected, key.getKey(state.copy(p), p));
                // and likewise for a player who forgets the voids and the up-card
                EuchreGameState forgetful = (EuchreGameState) state.copy(p);
                forgetful.restrictKnowledge(false, false, p);
                Object forgetfulKey = key.getKey(forgetful, p);
                for (int i = 0; i < 100; i++)
                    assertEquals("seed " + s + " player " + p, forgetfulKey, key.getKey(forgetful.copy(p), p));
            }
        }
    }

    @Test
    public void cardsPlayedToCompletedTricksAreCreditedToTheirPlayers() {
        for (int s = 0; s < 30; s++) {
            EuchreGameState state = midDealState(s);
            assertEquals("seed " + s, playedFromHistory(state, 0), key.getKey(state, 0).playedCards());
        }
    }

    @Test
    public void cardsAreCreditedCorrectlyWhenTheMakerGoesAlone() {
        int checked = 0;
        for (int s = 0; s < 200 && checked < 10; s++) {
            EuchreGameState state = midDealState(s);
            if (!state.isAlone() || state.getDiscardPile().getSize() == 0) continue;
            assertEquals("seed " + s, playedFromHistory(state, 0), key.getKey(state, 0).playedCards());
            checked++;
        }
        assertTrue("too few deals played alone", checked >= 5);
    }

    @Test
    public void cardsAreCreditedCorrectlyInLaterDeals() {
        int checked = 0;
        for (int s = 0; s < 50; s++) {
            EuchreGameState state = newState(s, params(10));
            Random rnd = new Random(s);
            int dealStart = 0;
            int steps = 30 + rnd.nextInt(60);
            for (int i = 0; i < steps && state.isNotTerminal(); i++) {
                int deal = state.getRoundCounter();
                List<AbstractAction> actions = fm.computeAvailableActions(state);
                fm.next(state, actions.get(rnd.nextInt(actions.size())));
                if (state.getRoundCounter() != deal)
                    dealStart = state.getHistory().size();
            }
            if (!state.isNotTerminal() || state.getRoundCounter() == 0) continue;
            assertEquals("seed " + s, playedFromHistory(state, dealStart), key.getKey(state, 0).playedCards());
            checked++;
        }
        assertTrue(checked > 10);
    }

    @Test
    public void playingACardChangesEveryKey() {
        int checked = 0;
        for (int s = 0; s < 30; s++) {
            EuchreGameState state = midDealState(s);
            AbstractAction action = fm.computeAvailableActions(state).get(0);
            if (!(action instanceof PlayCard<?> play)) continue;
            List<EuchreTightInfoKey.Key> before = new ArrayList<>();
            for (int p = 0; p < 4; p++)
                before.add(key.getKey(state, p));
            int played = code((FrenchCard) play.card);
            fm.next(state, action);
            for (int p = 0; p < 4; p++) {
                EuchreTightInfoKey.Key after = key.getKey(state, p);
                assertNotEquals(before.get(p), after);
                boolean seen = after.currentTrick().stream().anyMatch(c -> c.get(1) == played)
                        || after.playedCards().stream().anyMatch(cards -> cards.contains(played));
                assertTrue("seed " + s + " player " + p, seen);
            }
            checked++;
        }
        assertTrue(checked > 10);
    }

    @Test
    public void swappingCardsBetweenOpponentsDoesNotChangeTheKey() {
        startPlayOn(Diamonds, null);
        Object before = key.getKey(state, 0);
        Object ownerBefore = key.getKey(state, 1);
        swap(state.getPlayerHand(1), card("QS"), state.getPlayerHand(2), card("QD"));
        assertEquals(before, key.getKey(state, 0));
        assertNotEquals(ownerBefore, key.getKey(state, 1));
    }

    @Test
    public void onlyTheDealerKnowsTheirDiscard() {
        startPlayOn(Hearts, "KC");
        Object before = key.getKey(state, 0);
        Object dealerBefore = key.getKey(state, 3);
        // as if the dealer had discarded the JC instead
        swap(state.getPlayerHand(3), card("JC"), state.getKitty(), card("KC"));
        state.setDealerDiscard(card("JC"));
        assertEquals(before, key.getKey(state, 0));
        assertNotEquals(dealerBefore, key.getKey(state, 3));
    }

    @Test
    public void aPlayerForgettingTheUpCardKnowsOnlyItsSuitOnceItIsOutOfView() {
        EuchreGameState fresh = newState(42);
        standardDeal(fresh);
        EuchreGameState forgetful = (EuchreGameState) fresh.copy();
        forgetful.restrictKnowledge(true, false, 0);
        // in view during the first bidding round
        assertEquals(code(card("9H")), key.getKey(forgetful, 0).upCard());
        pass(fresh, fm, 4);
        pass(forgetful, fm, 4);
        assertEquals(code(card("9H")), key.getKey(fresh, 0).upCard());
        assertEquals(Hearts.ordinal() * 100, key.getKey(forgetful, 0).upCard());
    }

    @Test
    public void mcgsAgentPlaysCompleteGames() {
        MCTSParams params = new MCTSParams();
        params.setParameterValue("budgetType", PlayerConstants.BUDGET_ITERATIONS);
        params.setParameterValue("budget", 50);
        params.setParameterValue("opponentTreePolicy", MCTSEnums.OpponentTreePolicy.MCGS);
        params.setParameterValue("MCGSStateKey", key);
        for (int g = 0; g < 10; g++) {
            Game game = GameType.Euchre.createGameInstance(4, g, params(5));
            MCTSPlayer forgetful = new MCTSPlayer((MCTSParams) params.copy());
            forgetful.addDecorator(new EuchreKnowledgeDecorator(false, false));
            List<AbstractPlayer> players = List.of(new MCTSPlayer((MCTSParams) params.copy()), new RandomPlayer(),
                    forgetful, new RandomPlayer());
            game.reset(players);
            game.run();
            assertFalse(game.getGameState().isNotTerminal());
        }
    }

    /**
     * Sets up the standard deal (up-card 9H, dealer 3), with player 1 having called the trumps and play about to start.
     */
    private void startPlayOn(FrenchCard.Suite trumps, String discardCode) {
        state = newState(42);
        standardDeal(state);
        startPlay(state, trumps, 1, discardCode);
    }

    private static void swap(Deck<FrenchCard> deckA, FrenchCard a, Deck<FrenchCard> deckB, FrenchCard b) {
        deckA.remove(a);
        deckB.remove(b);
        deckA.add(b);
        deckB.add(a);
    }
}
