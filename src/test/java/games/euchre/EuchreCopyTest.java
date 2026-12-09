package games.euchre;

import core.components.FrenchCard;
import games.euchre.actions.CallTrump;
import org.junit.Before;
import org.junit.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;

import static core.components.FrenchCard.Suite.*;
import static games.euchre.EuchreTestUtils.*;
import static games.tricktaking.TrickTakingTestUtils.*;
import static org.junit.Assert.*;

/**
 * Copies, equality and redeterminisation. The standard deal (up-card 9H, dealer 3), with the position after the
 * bidding arranged by EuchreTestUtils.startPlay.
 */
public class EuchreCopyTest {

    static final int COPIES = 50;

    EuchreGameState state;
    EuchreForwardModel fm;

    @Before
    public void setup() {
        state = newState(42);
        fm = new EuchreForwardModel();
        standardDeal(state);
    }

    private static Set<FrenchCard> hiddenFrom(EuchreGameState s, int observer) {
        Set<FrenchCard> cards = new HashSet<>(s.getKitty().getComponents());
        for (int p = 0; p < 4; p++)
            if (p != observer) cards.addAll(s.getPlayerHand(p).getComponents());
        return cards;
    }

    private void assertKeepsWhatTheObserverKnows(EuchreGameState copy, int observer) {
        assertEquals(cardsOf(state.getPlayerHand(observer)), cardsOf(copy.getPlayerHand(observer)));
        for (int p = 0; p < 4; p++)
            assertEquals("hand size " + p, state.getPlayerHand(p).getSize(), copy.getPlayerHand(p).getSize());
        assertEquals("kitty size", state.getKitty().getSize(), copy.getKitty().getSize());
        assertEquals(hiddenFrom(state, observer), hiddenFrom(copy, observer));
        assertEquals(cardsOf(state.getCurrentTrick()), cardsOf(copy.getCurrentTrick()));
        assertEquals(cardsOf(state.getDiscardPile()), cardsOf(copy.getDiscardPile()));
        assertEquals(state.getUpCard(), copy.getUpCard());
        // only the dealer can hold the up-card
        for (int p = 0; p < 4; p++)
            if (p != state.getDealer())
                assertFalse("player " + p + " given the up-card", copy.getPlayerHand(p).contains(state.getUpCard()));
        if (observer == state.getDealer() || state.getDealerDiscard() == null) {
            assertEquals(state.getDealerDiscard(), copy.getDealerDiscard());
        } else {
            // the observer does not know the discard, but it must be the up-card if that is in the kitty
            assertTrue("the discard is not in the kitty", copy.getKitty().contains(copy.getDealerDiscard()));
            assertEquals(copy.getKitty().contains(copy.getUpCard()), copy.getUpCard().equals(copy.getDealerDiscard()));
        }
        assertEquals(state.getTrumpSuit(), copy.getTrumpSuit());
        assertAllCardsPresent(copy);
    }

    @Test
    public void aFullCopyIsEqualAndEveryFieldCountsForEquality() {
        startPlay(state, Hearts, 1, "KC");
        // non-zero scores, so a copy that drops them is not equal by chance
        state.teamPoints[0] = 3;
        state.tricksTaken[2] = 1;
        EuchreGameState copy = (EuchreGameState) state.copy();
        assertEquals(state, copy);
        assertEquals(state.hashCode(), copy.hashCode());

        // each change to a fresh full copy makes it differ from the original
        Consumer<Consumer<EuchreGameState>> differs = change -> {
            EuchreGameState c = (EuchreGameState) state.copy();
            change.accept(c);
            assertNotEquals(state, c);
        };
        differs.accept(c -> c.passes++);
        differs.accept(c -> c.maker = 2);
        differs.accept(c -> c.trumpSuit = Spades);
        differs.accept(c -> c.dealerDiscard = card("KD"));
        differs.accept(c -> c.alone = true);
        differs.accept(c -> c.teamPoints[1] = 1);
        differs.accept(c -> c.tricksTaken[0] = 1);
        differs.accept(c -> c.upCard = card("10H"));
        differs.accept(c -> c.knownVoids.get(2).add(Spades));
        // and the change is not shared with the original
        assertEquals(copy, state);
    }

    @Test
    public void duringBiddingTheUpCardStaysOnTopOfTheKitty() {
        int p1Changed = 0;
        for (int i = 0; i < COPIES; i++) {
            for (int observer : new int[]{0, 3}) {   // a non-dealer and the dealer
                EuchreGameState copy = (EuchreGameState) state.copy(observer);
                assertKeepsWhatTheObserverKnows(copy, observer);
                assertEquals(card("9H"), copy.getKitty().peek());
                if (observer == 0 && !Set.copyOf(cardsOf(copy.getPlayerHand(1)))
                        .equals(Set.copyOf(cardsOf(state.getPlayerHand(1)))))
                    p1Changed++;
            }
        }
        assertTrue("player 1's hand was never redeterminised", p1Changed > 0);
    }

    @Test
    public void afterARoundTwoCallTheUpCardStaysInTheKitty() {
        startPlay(state, Diamonds, 1, null);
        for (int i = 0; i < COPIES; i++) {
            EuchreGameState copy = (EuchreGameState) state.copy(0);
            assertKeepsWhatTheObserverKnows(copy, 0);
            assertEquals(card("9H"), copy.getKitty().peek());
        }
    }

    @Test
    public void untilTheDealerDiscardsEveryoneKnowsTheyHoldTheUpCard() {
        fm.next(state, new CallTrump(Hearts, false));    // dealer 3 has taken the 9H, and is to discard
        assertEquals(6, state.getPlayerHand(3).getSize());
        for (int i = 0; i < COPIES; i++) {
            for (int observer = 0; observer < 4; observer++) {
                EuchreGameState copy = (EuchreGameState) state.copy(observer);
                assertKeepsWhatTheObserverKnows(copy, observer);
                assertTrue(copy.getPlayerHand(3).contains(card("9H")));
            }
        }
    }

    @Test
    public void onlyTheDealerKnowsTheDiscard() {
        startPlay(state, Hearts, 1, "KC");               // dealer 3 took the 9H and discarded the KC
        int discardMovedForOthers = 0, kittyChangedForDealer = 0;
        Set<FrenchCard> discardsForOthers = new HashSet<>();
        for (int i = 0; i < COPIES; i++) {
            EuchreGameState copy = (EuchreGameState) state.copy(1);
            assertKeepsWhatTheObserverKnows(copy, 1);
            discardsForOthers.add(copy.getDealerDiscard());
            if (!copy.getKitty().contains(card("KC")))
                discardMovedForOthers++;

            EuchreGameState dealerCopy = (EuchreGameState) state.copy(3);
            assertKeepsWhatTheObserverKnows(dealerCopy, 3);
            assertTrue(dealerCopy.getKitty().contains(card("KC")));
            if (!Set.copyOf(cardsOf(dealerCopy.getKitty())).equals(Set.copyOf(cardsOf(state.getKitty()))))
                kittyChangedForDealer++;
        }
        // a non-dealer does not know the discard: it can be anywhere hidden
        assertTrue("the discard never left the kitty in a non-dealer's copy", discardMovedForOthers > 0);
        assertTrue("only ever discarded " + discardsForOthers, discardsForOthers.size() > 5);
        // the dealer knows only their own discard in the kitty: the other 3 kitty cards are redeterminised
        assertTrue("the dealer's copy never changed the rest of the kitty", kittyChangedForDealer > 0);
    }

    @Test
    public void theOthersCannotTellWhetherTheDealerKeptTheUpCard() {
        // Dealer 3 took the 9H, and then discarded either the KC or the 9H itself. The other players cannot tell
        // which of the dealer's 6 cards was discarded, so in both cases it is the 9H in 1/6 of their copies.
        int copies = 3000;
        for (String discard : new String[]{"KC", "9H"}) {
            setup();
            startPlay(state, Hearts, 1, discard);
            for (int observer = 0; observer < 3; observer++) {
                int inKitty = 0;
                for (int i = 0; i < copies; i++) {
                    EuchreGameState copy = (EuchreGameState) state.copy(observer);
                    assertKeepsWhatTheObserverKnows(copy, observer);
                    if (copy.getKitty().contains(card("9H")))
                        inKitty++;
                }
                assertEquals("up-card in the kitty for player " + observer + " after discarding " + discard,
                        1 / 6.0, inKitty / (double) copies, 0.04);
            }
            for (int i = 0; i < COPIES; i++) {
                EuchreGameState dealerCopy = (EuchreGameState) state.copy(3);
                assertKeepsWhatTheObserverKnows(dealerCopy, 3);
                assertEquals(discard.equals("9H"), dealerCopy.getKitty().contains(card("9H")));
            }
        }
    }

    @Test
    public void aDealerKnownToBeVoidInTrumpsDiscardedTheUpCard() {
        startPlay(state, Hearts, 1, "9H");
        giveHand(state, 3, "KD", "AC", "KC", "JC");      // the KH has been played, so the dealer has no hearts
        state.knownVoids.get(3).add(Hearts);
        for (int i = 0; i < COPIES; i++) {
            EuchreGameState copy = (EuchreGameState) state.copy(1);
            assertKeepsWhatTheObserverKnows(copy, 1);
            assertEquals(card("9H"), copy.getDealerDiscard());
            for (FrenchCard c : copy.getPlayerHand(3).getComponents())
                assertNotEquals("dealer given " + c, Hearts, copy.getCardOrder().suitOf(c));
        }
    }

    @Test
    public void aDealerWhoCanOnlyHoldTheUpCardKeptIt() {
        // the dealer's last card must be a heart, and the 9H is the only heart that has not been played
        arrangeDeal(state, "9H",
                cards("9S", "10S", "JS", "AH", "9D"),
                cards("QS", "KS", "AS", "10H", "10D"),
                cards("QD", "AD", "QH", "JH", "JD"),
                cards("KD", "KH", "AC", "KC", "JC"));
        startPlay(state, Hearts, 1, "KC");
        arrangeLastTrick(state, 0, new int[]{1, 1, 1, 1}, "9S", "10S", "QD", "9H");
        state.knownVoids.get(3).addAll(Set.of(Spades, Diamonds, Clubs));
        for (int i = 0; i < COPIES; i++) {
            EuchreGameState copy = (EuchreGameState) state.copy(1);
            assertKeepsWhatTheObserverKnows(copy, 1);
            assertTrue(copy.getPlayerHand(3).contains(card("9H")));
        }
    }

    @Test
    public void onceTheDealerPlaysTheUpCardTheDiscardIsAnotherCard() {
        startPlay(state, Hearts, 1, "KC");
        arrangeTrick(state, 3, "9H");
        for (int i = 0; i < COPIES; i++) {
            EuchreGameState copy = (EuchreGameState) state.copy(1);
            assertKeepsWhatTheObserverKnows(copy, 1);
            assertNotEquals(card("9H"), copy.getDealerDiscard());
        }
    }

    @Test
    public void theDealersViewOfAnotherPlayersCopyKeepsThatCopysDiscard() {
        startPlay(state, Hearts, 1, "KC");
        for (int i = 0; i < COPIES; i++) {
            EuchreGameState copy = (EuchreGameState) state.copy(1);
            EuchreGameState dealerCopy = (EuchreGameState) copy.copy(3);
            assertEquals(cardsOf(copy.getPlayerHand(3)), cardsOf(dealerCopy.getPlayerHand(3)));
            assertEquals(copy.getDealerDiscard(), dealerCopy.getDealerDiscard());
            assertTrue(dealerCopy.getKitty().contains(copy.getDealerDiscard()));
        }
    }

    @Test
    public void aKnownVoidIsRespectedAndOtherwiseAnySuitCanArrive() {
        startPlay(state, Diamonds, 1, null);
        // player 2 holds no spades. With nothing known, a copy for player 0 sometimes gives them one
        int spadesToPlayer2 = 0;
        for (int i = 0; i < COPIES; i++) {
            EuchreGameState copy = (EuchreGameState) state.copy(0);
            if (copy.getPlayerHand(2).getComponents().stream().anyMatch(c -> c.suite == Spades))
                spadesToPlayer2++;
        }
        assertTrue("player 2 never given a spade", spadesToPlayer2 > 0);

        state.knownVoids.get(2).add(Spades);
        int p2Changed = 0;
        for (int i = 0; i < COPIES; i++) {
            EuchreGameState copy = (EuchreGameState) state.copy(0);
            assertKeepsWhatTheObserverKnows(copy, 0);
            for (FrenchCard c : copy.getPlayerHand(2).getComponents())
                assertNotEquals("player 2 given " + c, Spades, c.suite);
            if (!Set.copyOf(cardsOf(copy.getPlayerHand(2))).equals(Set.copyOf(cardsOf(state.getPlayerHand(2)))))
                p2Changed++;
        }
        // the allowed (non-spade) cards still reach player 2
        assertTrue("player 2's hand was never redeterminised", p2Changed > 0);
    }

    @Test
    public void aLoneDealCopiesEquallyAndKeepsThePlayerSittingOut() {
        startPlayAlone(state, Diamonds, 2, null);        // player 0 sits out
        EuchreGameState copy = (EuchreGameState) state.copy();
        assertEquals(state, copy);
        assertEquals(state.hashCode(), copy.hashCode());
        assertTrue(copy.isAlone());
        assertEquals(0, copy.getSittingOut());
        assertEquals(0, copy.getCurrentTrick().getSittingOut());
        EuchreGameState redeterminised = (EuchreGameState) state.copy(1);
        assertEquals(0, redeterminised.getCurrentTrick().getSittingOut());
    }

    @Test
    public void theSittingOutPartnersHandIsStillHiddenFromTheOthers() {
        startPlayAlone(state, Diamonds, 2, null);        // player 0 sits out, holding 9S 10S JS AH 9D
        int p0Changed = 0;
        for (int i = 0; i < COPIES; i++) {
            EuchreGameState copy = (EuchreGameState) state.copy(1);
            assertKeepsWhatTheObserverKnows(copy, 1);
            if (!Set.copyOf(cardsOf(copy.getPlayerHand(0))).equals(Set.copyOf(cardsOf(state.getPlayerHand(0)))))
                p0Changed++;
            // the partner sitting out keeps their own hand
            assertKeepsWhatTheObserverKnows((EuchreGameState) state.copy(0), 0);
        }
        assertTrue("the sitting-out partner's hand was never redeterminised", p0Changed > 0);
    }
}
