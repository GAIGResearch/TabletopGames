package games.renaissance;

import games.renaissance.RenaissanceParameters.ReservationSource;
import games.renaissance.actions.ReservePrivateWorkshop;
import games.renaissance.components.Material;
import games.renaissance.components.PatronCard;
import games.renaissance.components.RenaissanceTheme;
import games.renaissance.components.WorkshopCard;
import org.junit.Before;
import org.junit.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import static games.renaissance.RenaissanceTestUtils.*;
import static org.junit.Assert.*;

/**
 * Player 0 has private reservations of tiers 1 and 3, and player 1 has two of tier 1.
 */
public class RenaissanceHiddenInformationTest {

    private RenaissanceGameState state;

    @Before
    public void setup() {
        state = newState(2, "reservationSource", ReservationSource.BOTH, "reservationFee", 0, "creditSupply", 8);
        for (int tier : new int[]{1, 1, 3, 1}) fm.next(state, new ReservePrivateWorkshop(tier, null));
    }

    private static List<Integer> tiers(List<WorkshopCard> cards) {
        return cards.stream().map(c -> c.tier).toList();
    }

    @Test
    public void copyIsEqualAndIndependent() {
        RenaissanceGameState copy = (RenaissanceGameState) state.copy();
        assertEquals(state, copy);
        assertEquals(state.hashCode(), copy.hashCode());
        assertSame(state.getParams(), copy.getParams());

        List<Object> before = contents(state);
        for (Consumer<RenaissanceGameState> change : changes()) change.accept(copy);
        assertEquals(before, contents(state));
    }

    @Test
    public void statesThatDifferInOneFieldAreNotEqual() {
        for (Consumer<RenaissanceGameState> change : changes()) {
            RenaissanceGameState copy = (RenaissanceGameState) state.copy();
            change.accept(copy);
            assertNotEquals(state, copy);
        }
    }

    // each changes a different field
    private static List<Consumer<RenaissanceGameState>> changes() {
        WorkshopCard card = workshop(1, Material.SILK, 1);
        PatronCard patron = new PatronCard(Material.SILK, RenaissanceTheme.RENAISSANCE);
        return List.of(s -> s.bank[0]++, s -> s.materials[1][0]++, s -> s.bankCredits++, s -> s.credits[1]++,
                s -> s.drawDecks.get(1).add(card), s -> s.markets.get(1).add(card), s -> s.workshops.get(1).add(card),
                s -> s.reservations.get(1).add(card), s -> s.privateReservations.get(1).add(card),
                s -> s.availablePatrons.add(patron), s -> s.patrons.get(1).add(patron));
    }

    @Test
    public void playerSeesTheirOwnPrivateReservationsAndAllThatIsPublic() {
        for (int player = 0; player < 2; player++) {
            for (int i = 0; i < 20; i++) {
                RenaissanceGameState view = (RenaissanceGameState) state.copy(player);
                assertEquals(state.getPrivateReservations(player), view.getPrivateReservations(player));
                assertEquals(state.markets, view.markets);
                assertEquals(state.availablePatrons, view.availablePatrons);
                assertEquals("the tiers are public", tiers(state.getPrivateReservations(1 - player).getComponents()),
                        tiers(view.getPrivateReservations(1 - player).getComponents()));
                for (int tier = 1; tier <= 3; tier++) assertEquals(state.getDrawDeck(tier).getSize(), view.getDrawDeck(tier).getSize());
                assertNothingLost(view);
            }
        }
    }

    @Test
    public void hiddenCardsDifferBetweenCopies() {
        List<Object> before = contents(state);
        Set<List<WorkshopCard>> reservations = new HashSet<>(), drawDecks = new HashSet<>();
        // 27 of the 30 cards of tier 1 are not in the market, and player 1 knows two of them. So 40 copies give player 0
        // the same card of tier 1 with probability 25^-39.
        for (int i = 0; i < 40; i++) {
            RenaissanceGameState view = (RenaissanceGameState) state.copy(1);
            reservations.add(view.getPrivateReservations(0).getComponents());
            drawDecks.add(view.getDrawDeck(2).getComponents());
        }
        assertTrue(reservations.size() > 1);
        assertTrue(drawDecks.size() > 1);
        assertEquals(before, contents(state));
    }

    @Test
    public void actionDoesNotNameTheCardReserved() {
        assertEquals("Reserve private Artisan", new ReservePrivateWorkshop(2, null).getString(state));
    }
}
