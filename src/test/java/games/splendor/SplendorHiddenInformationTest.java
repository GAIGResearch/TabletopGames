package games.splendor;

import games.splendor.SplendorParameters.ReservationSource;
import games.splendor.actions.ReserveFromDeck;
import games.splendor.components.Gem;
import games.splendor.components.NobleCard;
import games.splendor.components.DevelopmentCard;
import org.junit.Before;
import org.junit.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import static games.splendor.SplendorTestUtils.*;
import static org.junit.Assert.*;

/**
 * Player 0 has private reservations of levels 1 and 3, and player 1 has two of level 1.
 */
public class SplendorHiddenInformationTest {

    private SplendorGameState state;

    @Before
    public void setup() {
        state = newExchangeState(2, "reservationSource", ReservationSource.BOTH, "reservationFee", 0, "goldSupply", 8);
        for (int level : new int[]{1, 1, 3, 1}) fm.next(state, new ReserveFromDeck(level, null));
    }

    private static List<Integer> levels(List<DevelopmentCard> cards) {
        return cards.stream().map(c -> c.level).toList();
    }

    @Test
    public void copyIsEqualAndIndependent() {
        SplendorGameState copy = (SplendorGameState) state.copy();
        assertEquals(state, copy);
        assertEquals(state.hashCode(), copy.hashCode());
        assertSame(state.getParams(), copy.getParams());

        List<Object> before = contents(state);
        for (Consumer<SplendorGameState> change : changes()) change.accept(copy);
        assertEquals(before, contents(state));
    }

    @Test
    public void statesThatDifferInOneFieldAreNotEqual() {
        for (Consumer<SplendorGameState> change : changes()) {
            SplendorGameState copy = (SplendorGameState) state.copy();
            change.accept(copy);
            assertNotEquals(state, copy);
        }
    }

    // each changes a different field
    private static List<Consumer<SplendorGameState>> changes() {
        DevelopmentCard card = card(1, Gem.RUBY, 1);
        NobleCard noble = new NobleCard("Noble", new int[]{0, 0, 0, 1, 0}, 0, 0);
        return List.of(s -> s.supply[0]++, s -> s.gems[1][0]++, s -> s.goldSupply++, s -> s.gold[1]++,
                s -> s.drawDecks.get(1).add(card), s -> s.markets.get(1).add(card), s -> s.developments.get(1).add(card),
                s -> s.reservations.get(1).add(card), s -> s.privateReservations.get(1).add(card),
                s -> s.availableNobles.add(noble), s -> s.nobles.get(1).add(noble));
    }

    @Test
    public void playerSeesTheirOwnPrivateReservationsAndAllThatIsPublic() {
        for (int player = 0; player < 2; player++) {
            for (int i = 0; i < 20; i++) {
                SplendorGameState view = (SplendorGameState) state.copy(player);
                assertEquals(state.getPrivateReservations(player), view.getPrivateReservations(player));
                assertEquals(state.markets, view.markets);
                assertEquals(state.availableNobles, view.availableNobles);
                assertEquals("the levels are public", levels(state.getPrivateReservations(1 - player).getComponents()),
                        levels(view.getPrivateReservations(1 - player).getComponents()));
                for (int level = 1; level <= 3; level++) assertEquals(state.getDrawDeck(level).getSize(), view.getDrawDeck(level).getSize());
                assertNothingLost(view);
            }
        }
    }

    @Test
    public void hiddenCardsDifferBetweenCopies() {
        List<Object> before = contents(state);
        Set<List<DevelopmentCard>> reservations = new HashSet<>(), drawDecks = new HashSet<>();
        // 27 of the 30 cards of level 1 are not in the market, and player 1 knows two of them. So 40 copies give player 0
        // the same card of level 1 with probability 25^-39.
        for (int i = 0; i < 40; i++) {
            SplendorGameState view = (SplendorGameState) state.copy(1);
            reservations.add(view.getPrivateReservations(0).getComponents());
            drawDecks.add(view.getDrawDeck(2).getComponents());
        }
        assertTrue(reservations.size() > 1);
        assertTrue(drawDecks.size() > 1);
        assertEquals(before, contents(state));
    }

    @Test
    public void actionDoesNotNameTheCardReserved() {
        assertEquals("Reserve from Level 2 deck", new ReserveFromDeck(2, null).getString(state));
    }
}
