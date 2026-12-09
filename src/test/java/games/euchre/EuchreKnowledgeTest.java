package games.euchre;

import core.AbstractPlayer;
import core.Game;
import core.actions.AbstractAction;
import core.components.FrenchCard;
import games.GameType;
import games.tricktaking.ForgetVoidsDecorator;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.junit.Before;
import org.junit.Test;
import players.mcts.MCTSParams;
import players.mcts.MCTSPlayer;
import utilities.JSONUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static core.components.FrenchCard.Suite.*;
import static games.euchre.EuchreTestUtils.*;
import static games.tricktaking.TrickTakingTestUtils.*;
import static org.junit.Assert.*;

/**
 * Agents set to forget the known voids, or where the up-card went (EuchreKnowledgeDecorator): their observation,
 * and every copy made from it, does not use them, while the game state keeps them. The tests use the standard deal
 * (up-card 9H, dealer 3).
 */
public class EuchreKnowledgeTest {

    static final int COPIES = 200;

    EuchreGameState state;
    EuchreForwardModel fm;

    @Before
    public void setup() {
        state = newState(42);
        fm = new EuchreForwardModel();
        standardDeal(state);
    }

    private static boolean otherThanTheDealerHolds(EuchreGameState s, FrenchCard card) {
        for (int p = 0; p < 3; p++)
            if (s.getPlayerHand(p).contains(card)) return true;
        return false;
    }

    // ---- voids ----

    @Test
    public void forgettingVoidsLetsACopyGiveAPlayerASuitTheyAreKnownVoidIn() {
        startPlay(state, Diamonds, 1, null);
        state.knownVoids.get(2).add(Spades);
        EuchreGameState obs = (EuchreGameState) state.copy(0);
        obs.forgetVoids(0);
        assertFalse(obs.getKnownVoids().isRemembering());
        boolean spade = false;
        for (int i = 0; i < COPIES && !spade; i++)
            spade = ((EuchreGameState) obs.copy(0)).getPlayerHand(2).getComponents().stream().anyMatch(c -> c.suite == Spades);
        assertTrue("player 2 is given a spade in some copy", spade);
        assertEquals("the game state keeps its voids", Set.of(Spades), state.getKnownVoids().get(2));
    }

    @Test
    public void theGenericDecoratorForgetsEuchreVoids() {
        startPlay(state, Diamonds, 1, null);
        state.knownVoids.get(2).add(Spades);
        EuchreGameState obs = (EuchreGameState) state.copy(0);
        List<AbstractAction> actions = fm.computeAvailableActions(obs);
        assertSame(actions, new ForgetVoidsDecorator().actionFilter(obs, actions));
        assertFalse(obs.getKnownVoids().isRemembering());
        assertTrue(obs.isUpCardRemembered());
    }

    // ---- the up-card ----

    @Test
    public void duringTheFirstBiddingRoundTheUpCardIsInViewAndCannotBeForgotten() {
        EuchreGameState obs = (EuchreGameState) state.copy(0);
        obs.restrictKnowledge(true, false, 0);
        assertFalse(obs.isUpCardRemembered());
        for (int i = 0; i < COPIES; i++) {
            EuchreGameState copy = (EuchreGameState) obs.copy(0);
            assertEquals(card("9H"), copy.getKitty().peek());
            assertAllCardsPresent(copy);
        }
    }

    @Test
    public void aForgottenTurnedDownUpCardMayBeInAnyHiddenPlace() {
        pass(state, fm, 4);                              // the 9H is turned down
        EuchreGameState obs = (EuchreGameState) state.copy(0);
        obs.restrictKnowledge(true, false, 0);
        int inAHand = 0;
        for (int i = 0; i < COPIES; i++) {
            EuchreGameState copy = (EuchreGameState) obs.copy(0);
            assertAllCardsPresent(copy);
            assertEquals(cardsOf(state.getPlayerHand(0)), cardsOf(copy.getPlayerHand(0)));
            if (otherThanTheDealerHolds(copy, card("9H")) || copy.getPlayerHand(3).contains(card("9H")))
                inAHand++;
        }
        assertTrue("the up-card never left the kitty", inAHand > 0);
        // a player remembering it keeps it in the kitty
        for (int i = 0; i < COPIES; i++)
            assertTrue(((EuchreGameState) state.copy(0)).getKitty().contains(card("9H")));
    }

    @Test
    public void aForgottenUpCardTakenByTheDealerMayBeInAnyHiddenPlace() {
        startPlay(state, Hearts, 1, "KC");
        EuchreGameState obs = (EuchreGameState) state.copy(1);
        obs.restrictKnowledge(true, false, 1);
        int withAnother = 0;
        for (int i = 0; i < COPIES; i++) {
            EuchreGameState copy = (EuchreGameState) obs.copy(1);
            assertAllCardsPresent(copy);
            assertEquals(cardsOf(state.getPlayerHand(1)), cardsOf(copy.getPlayerHand(1)));
            assertTrue("the discard is not in the kitty", copy.getKitty().contains(copy.getDealerDiscard()));
            if (otherThanTheDealerHolds(copy, card("9H")))
                withAnother++;
        }
        assertTrue("the up-card was never with a player other than the dealer", withAnother > 0);
    }

    @Test
    public void theDealerForgettingTheUpCardStillKnowsTheirDiscard() {
        startPlay(state, Hearts, 1, "9H");               // the dealer took the 9H and discarded it again
        EuchreGameState obs = (EuchreGameState) state.copy(3);
        obs.restrictKnowledge(true, false, 3);
        for (int i = 0; i < COPIES; i++) {
            EuchreGameState copy = (EuchreGameState) obs.copy(3);
            assertEquals(card("9H"), copy.getDealerDiscard());
            assertTrue(copy.getKitty().contains(card("9H")));
        }
    }

    @Test
    public void forgettingIsKeptByCopiesAndIsPartOfTheState() {
        startPlay(state, Hearts, 1, "KC");
        EuchreGameState before = (EuchreGameState) state.copy();
        EuchreGameState obs = (EuchreGameState) state.copy(1);
        obs.restrictKnowledge(false, false, 1);
        assertEquals("the game state is unchanged", before, state);
        assertTrue(state.isUpCardRemembered());
        assertTrue(state.getKnownVoids().isRemembering());
        for (EuchreGameState copy : List.of((EuchreGameState) obs.copy(), (EuchreGameState) obs.copy(2))) {
            assertFalse(copy.isUpCardRemembered());
            assertFalse(copy.getKnownVoids().isRemembering());
        }
        EuchreGameState remembering = (EuchreGameState) obs.copy();
        remembering.rememberUpCard = true;
        assertNotEquals(obs, remembering);
    }

    @Test
    public void knowledgeOnceForgottenIsNotRegained() {
        startPlay(state, Hearts, 1, "KC");
        EuchreGameState obs = (EuchreGameState) state.copy(1);
        obs.restrictKnowledge(false, true, 1);
        obs.restrictKnowledge(true, false, 1);
        assertFalse(obs.getKnownVoids().isRemembering());
        assertFalse(obs.isUpCardRemembered());
        EuchreGameState again = (EuchreGameState) obs.copy();
        obs.restrictKnowledge(false, false, 1);          // forgets nothing more, so nothing is redeterminised
        assertEquals(again, obs);
    }

    // ---- the decorator ----

    @Test
    public void theDecoratorRestrictsTheObservationAndChangesNoActions() {
        startPlay(state, Hearts, 1, "KC");
        EuchreGameState obs = (EuchreGameState) state.copy(0);
        List<AbstractAction> actions = fm.computeAvailableActions(obs);
        assertSame(actions, new EuchreKnowledgeDecorator(true, false).actionFilter(obs, actions));
        assertTrue(obs.getKnownVoids().isRemembering());
        assertFalse(obs.isUpCardRemembered());
        assertEquals(cardsOf(state.getPlayerHand(0)), cardsOf(obs.getPlayerHand(0)));
    }

    @Test
    public void theDecoratorIsBuiltFromJSON() throws Exception {
        JSONObject json = (JSONObject) new JSONParser().parse(
                "{\"class\" : \"games.euchre.EuchreKnowledgeDecorator\", \"args\" : [false, true]}");
        Object decorator = JSONUtils.loadClassFromJSON(json);
        assertEquals(new EuchreKnowledgeDecorator(false, true), decorator);
        assertNotEquals(new EuchreKnowledgeDecorator(true, false), decorator);
    }

    @Test
    public void gamesWithSomeSearchAgentsForgettingRunToTheEnd() {
        for (long seed = 1; seed <= 2; seed++) {
            Game game = GameType.Euchre.createGameInstance(4, seed, params(5));
            List<AbstractPlayer> players = new ArrayList<>();
            for (int p = 0; p < 4; p++) {
                MCTSParams params = new MCTSParams();
                params.setParameterValue("budget", 50);
                params.setRandomSeed((int) seed + p);
                MCTSPlayer player = new MCTSPlayer(params);
                if (p != 3)
                    player.addDecorator(new EuchreKnowledgeDecorator(p == 1, p == 2));
                players.add(player);
            }
            game.reset(players);
            game.run();
            EuchreGameState end = (EuchreGameState) game.getGameState();
            assertFalse("game " + seed + " ends", end.isNotTerminal());
            assertTrue(end.getKnownVoids().isRemembering());
            assertTrue(end.isUpCardRemembered());
        }
    }
}
