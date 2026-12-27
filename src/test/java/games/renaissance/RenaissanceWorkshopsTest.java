package games.renaissance;

import games.renaissance.RenaissanceParameters.ReservationSource;
import games.renaissance.actions.BuyWorkshop;
import games.renaissance.actions.ReservePrivateWorkshop;
import games.renaissance.actions.ReserveWorkshop;
import games.renaissance.components.WorkshopCard;
import org.junit.Test;

import java.util.List;

import static games.renaissance.RenaissanceTestUtils.*;
import static games.renaissance.components.Material.*;
import static org.junit.Assert.*;

/**
 * Buying and reserving in 2-player games, where the bank starts with 6 of each material. All the cards are in tier 1.
 */
public class RenaissanceWorkshopsTest {

    // costs are in the order Marble, Timber, Pigment, Silk, Bronze
    private final WorkshopCard studio = workshop(1, SILK, 3, 2, 1);
    private final WorkshopCard other = workshop(2, TIMBER, 1, 0, 0, 5);
    private final WorkshopCard next = workshop(3, BRONZE, 2, 6, 6);
    private final WorkshopCard afterNext = workshop(4, MARBLE, 2, 6, 6);

    // studio and other are in the market, and next is on top of afterNext in the draw deck
    private RenaissanceGameState stateWithMarket(Object... namesAndValues) {
        RenaissanceGameState state = newStateWithoutWorkshops(2, namesAndValues);
        state.getMarket(1).setComponents(List.of(studio, other));
        state.getDrawDeck(1).setComponents(List.of(next, afterNext));
        return state;
    }

    @Test
    public void workshopIsPaidForAndReplacedInTheMarket() {
        RenaissanceGameState state = stateWithMarket();
        state.gainMaterial(0, MARBLE, 3);
        state.gainMaterial(0, TIMBER, 1);
        assertActionsOfType(BuyWorkshop.class, state, new BuyWorkshop(studio));

        fm.next(state, new BuyWorkshop(studio));
        assertArrayEquals(new int[]{1, 0, 0, 0, 0}, held(state, 0));
        assertArrayEquals(new int[]{5, 6, 6, 6, 6}, state.bank);
        assertEquals(List.of(studio), state.getWorkshops(0).getComponents());
        assertEquals(List.of(other, next), state.getMarket(1).getComponents());
        assertEquals(List.of(afterNext), state.getDrawDeck(1).getComponents());
        assertEquals(3, state.getGameScore(0), 0);
        assertEquals(0, state.getGameScore(1), 0);
        assertEquals(1, state.getCurrentPlayer());
    }

    @Test
    public void workshopCannotBeBoughtWithoutEveryMaterial() {
        RenaissanceGameState state = stateWithMarket();
        state.gainMaterial(0, MARBLE, 5);
        assertIllegal(state, new BuyWorkshop(studio));
        state.gainMaterial(0, TIMBER, 1);
        // next is in the draw deck
        assertIllegal(state, new BuyWorkshop(next));
        assertActionsOfType(BuyWorkshop.class, state, new BuyWorkshop(studio));
    }

    @Test
    public void affordableCardThatIsNotForSaleCannotBeBought() {
        RenaissanceGameState state = stateWithMarket();
        WorkshopCard free = workshop(5, SILK, 1);
        assertIllegal(state, new BuyWorkshop(free));
        state.getReservations(1).add(free);
        assertIllegal(state, new BuyWorkshop(free));
    }

    @Test
    public void marketShrinksOnceTheDrawDeckIsEmpty() {
        RenaissanceGameState state = stateWithMarket();
        state.getDrawDeck(1).clear();
        state.gainMaterial(0, MARBLE, 2);
        state.gainMaterial(0, TIMBER, 1);
        fm.next(state, new BuyWorkshop(studio));
        assertEquals(List.of(other), state.getMarket(1).getComponents());
    }

    @Test
    public void ownedWorkshopsReduceTheCost() {
        RenaissanceGameState state = stateWithMarket();
        // the cost of 2 Marble and 1 Timber is reduced to 1 Marble, and the second discount on Timber is not used
        giveWorkshops(state, 0, MARBLE, TIMBER, TIMBER);
        assertArrayEquals(new int[]{1, 2, 0, 0, 0}, state.getDiscounts(0));
        assertIllegal(state, new BuyWorkshop(studio));
        state.gainMaterial(0, MARBLE, 2);
        state.gainMaterial(0, TIMBER, 1);
        fm.next(state, new BuyWorkshop(studio));
        assertArrayEquals(new int[]{1, 1, 0, 0, 0}, held(state, 0));
        assertArrayEquals(new int[]{1, 2, 0, 1, 0}, state.getDiscounts(0));
        assertArrayEquals(new int[5], state.getDiscounts(1));
    }

    @Test
    public void creditsPayForMissingMaterials() {
        RenaissanceGameState state = stateWithMarket("creditSupply", 8);
        state.gainMaterial(0, MARBLE, 1);
        state.gainCredits(0, 1);
        // 1 Marble and 1 Timber are missing
        assertIllegal(state, new BuyWorkshop(studio));
        state.gainCredits(0, 2);
        fm.next(state, new BuyWorkshop(studio));
        assertArrayEquals(new int[5], held(state, 0));
        assertEquals(1, state.getCredits(0));
        assertEquals(7, state.getBankCredits());
    }

    @Test
    public void reservedWorkshopLeavesTheMarketAndCanBeBoughtLater() {
        RenaissanceGameState state = stateWithMarket();
        // studio is of the Silk guild
        assertActionsOfType(ReserveWorkshop.class, state);
        assertIllegal(state, new ReserveWorkshop(studio));
        state.gainMaterial(0, SILK, 2);
        assertActionsOfType(ReserveWorkshop.class, state, new ReserveWorkshop(studio));
        assertActionsOfType(ReservePrivateWorkshop.class, state);
        assertIllegal(state, new ReserveWorkshop(workshop(5, SILK, 1)));

        fm.next(state, new ReserveWorkshop(studio));
        assertArrayEquals(new int[]{0, 0, 0, 1, 0}, held(state, 0));
        assertEquals(List.of(studio), state.getReservations(0).getComponents());
        assertEquals(List.of(other, next), state.getMarket(1).getComponents());
        assertEquals(0, state.getGameScore(0), 0);

        state.gainMaterial(1, MARBLE, 2);
        state.gainMaterial(1, TIMBER, 1);
        assertIllegal(state, new BuyWorkshop(studio));
        fm.next(state, gather(PIGMENT, BRONZE));

        state.gainMaterial(0, MARBLE, 2);
        state.gainMaterial(0, TIMBER, 1);
        assertActionsOfType(BuyWorkshop.class, state, new BuyWorkshop(studio));
        fm.next(state, new BuyWorkshop(studio));
        assertEquals(0, state.getReservationCount(0));
        assertEquals(List.of(studio), state.getWorkshops(0).getComponents());
        assertEquals("the market is not refilled", List.of(other, next), state.getMarket(1).getComponents());
    }

    @Test
    public void reservationsOfBothKindsCountTowardsTheLimit() {
        RenaissanceGameState state = stateWithMarket("reservationSource", ReservationSource.BOTH, "reservationFee", 0);
        ReservePrivateWorkshop fromDeck = new ReservePrivateWorkshop(1, null);
        assertActionsOfType(ReserveWorkshop.class, state, new ReserveWorkshop(studio), new ReserveWorkshop(other));
        // the draw decks of tiers 2 and 3 are empty
        assertActionsOfType(ReservePrivateWorkshop.class, state, fromDeck);

        fm.next(state, new ReserveWorkshop(studio));
        fm.next(state, gather(PIGMENT, BRONZE));
        fm.next(state, fromDeck);
        fm.next(state, gather(PIGMENT, BRONZE));
        assertEquals(2, state.getReservationCount(0));
        assertActionsOfType(ReserveWorkshop.class, state);
        assertIllegal(state, new ReserveWorkshop(other));
        state.getDrawDeck(1).add(workshop(5, SILK, 1));
        assertIllegal(state, fromDeck);
    }

    @Test
    public void privateReservationTakesTheTopCardOfTheDrawDeck() {
        RenaissanceGameState state = stateWithMarket("reservationSource", ReservationSource.DRAW_DECK);
        state.gainMaterial(0, PIGMENT, 1);
        state.gainMaterial(0, SILK, 1);
        // the player chooses which material to pay the fee in
        assertActionsOfType(ReservePrivateWorkshop.class, state,
                new ReservePrivateWorkshop(1, PIGMENT), new ReservePrivateWorkshop(1, SILK));
        assertActionsOfType(ReserveWorkshop.class, state);
        assertIllegal(state, new ReserveWorkshop(studio));
        assertIllegal(state, new ReservePrivateWorkshop(1, MARBLE));
        assertIllegal(state, new ReservePrivateWorkshop(1, null));

        fm.next(state, new ReservePrivateWorkshop(1, SILK));
        assertArrayEquals(new int[]{0, 0, 1, 0, 0}, held(state, 0));
        assertEquals(6, state.getBank(SILK));
        assertEquals(List.of(next), state.getPrivateReservations(0).getComponents());
        assertEquals(List.of(afterNext), state.getDrawDeck(1).getComponents());
        assertEquals(List.of(studio, other), state.getMarket(1).getComponents());

        fm.next(state, gather(PIGMENT, BRONZE));
        // next costs 6 Marble and 6 Timber
        giveWorkshops(state, 0, MARBLE, MARBLE, MARBLE, TIMBER, TIMBER, TIMBER);
        state.gainMaterial(0, MARBLE, 3);
        state.gainMaterial(0, TIMBER, 3);
        assertActionsOfType(BuyWorkshop.class, state, new BuyWorkshop(next), new BuyWorkshop(studio));
        fm.next(state, new BuyWorkshop(next));
        assertEquals(0, state.getReservationCount(0));
        assertEquals(2, state.getGameScore(0), 0);
    }

    @Test
    public void reservationEarnsCreditsWithinTheBankAndCapacity() {
        RenaissanceGameState state = stateWithMarket("creditSupply", 3, "reservationCredit", 2);
        state.gainMaterial(0, SILK, 1);
        fm.next(state, new ReserveWorkshop(studio));
        assertEquals(2, state.getCredits(0));
        assertEquals(1, state.getBankCredits());

        // only 1 credit is left in the bank
        state.gainMaterial(1, TIMBER, 1);
        fm.next(state, new ReserveWorkshop(other));
        assertEquals(1, state.getCredits(1));
        assertEquals(0, state.getBankCredits());

        // a player with 8 materials has room for 1 credit after paying the fee
        state = stateWithMarket("creditSupply", 3, "reservationCredit", 2);
        state.gainMaterial(0, SILK, 6);
        state.gainMaterial(0, BRONZE, 2);
        fm.next(state, new ReserveWorkshop(studio));
        assertEquals(1, state.getCredits(0));
        assertEquals(8, state.getTotalHeld(0));
    }
}
