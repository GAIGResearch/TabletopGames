package games.splendor;

import games.splendor.SplendorParameters.ReservationSource;
import games.splendor.actions.BuyCard;
import games.splendor.actions.ReserveFromDeck;
import games.splendor.actions.ReserveCard;
import games.splendor.components.DevelopmentCard;
import org.junit.Test;

import java.util.List;

import static games.splendor.SplendorTestUtils.*;
import static games.splendor.components.Gem.*;
import static org.junit.Assert.*;

/**
 * Buying and reserving in 2-player games of the exchange variant, where the supply starts with 6 of each gem.
 * All the cards are in level 1.
 */
public class SplendorCardsTest {

    // costs are in the order Diamond, Sapphire, Emerald, Ruby, Onyx
    private final DevelopmentCard first = card(1, RUBY, 3, 2, 1);
    private final DevelopmentCard other = card(2, SAPPHIRE, 1, 0, 0, 5);
    private final DevelopmentCard next = card(3, ONYX, 2, 6, 6);
    private final DevelopmentCard afterNext = card(4, DIAMOND, 2, 6, 6);

    // first and other are in the market, and next is on top of afterNext in the draw deck
    private SplendorGameState stateWithMarket(Object... namesAndValues) {
        SplendorGameState state = newExchangeStateWithoutCards(2, namesAndValues);
        state.getMarket(1).setComponents(List.of(first, other));
        state.getDrawDeck(1).setComponents(List.of(next, afterNext));
        return state;
    }

    @Test
    public void cardIsPaidForAndReplacedInTheMarket() {
        SplendorGameState state = stateWithMarket();
        state.gainGems(0, DIAMOND, 3);
        state.gainGems(0, SAPPHIRE, 1);
        assertActionsOfType(BuyCard.class, state, new BuyCard(first));

        fm.next(state, new BuyCard(first));
        assertArrayEquals(new int[]{1, 0, 0, 0, 0}, held(state, 0));
        assertArrayEquals(new int[]{5, 6, 6, 6, 6}, state.supply);
        assertEquals(List.of(first), state.getDevelopments(0).getComponents());
        assertEquals(List.of(other, next), state.getMarket(1).getComponents());
        assertEquals(List.of(afterNext), state.getDrawDeck(1).getComponents());
        assertEquals(3, state.getGameScore(0), 0);
        assertEquals(0, state.getGameScore(1), 0);
        assertEquals(1, state.getCurrentPlayer());
    }

    @Test
    public void cardCannotBeBoughtWithoutEveryGem() {
        SplendorGameState state = stateWithMarket();
        state.gainGems(0, DIAMOND, 5);
        assertIllegal(state, new BuyCard(first));
        state.gainGems(0, SAPPHIRE, 1);
        // next is in the draw deck
        assertIllegal(state, new BuyCard(next));
        assertActionsOfType(BuyCard.class, state, new BuyCard(first));
    }

    @Test
    public void affordableCardThatIsNotForSaleCannotBeBought() {
        SplendorGameState state = stateWithMarket();
        DevelopmentCard free = card(5, RUBY, 1);
        assertIllegal(state, new BuyCard(free));
        state.getReservations(1).add(free);
        assertIllegal(state, new BuyCard(free));
    }

    @Test
    public void marketShrinksOnceTheDrawDeckIsEmpty() {
        SplendorGameState state = stateWithMarket();
        state.getDrawDeck(1).clear();
        state.gainGems(0, DIAMOND, 2);
        state.gainGems(0, SAPPHIRE, 1);
        fm.next(state, new BuyCard(first));
        assertEquals(List.of(other), state.getMarket(1).getComponents());
    }

    @Test
    public void ownedCardsReduceTheCost() {
        SplendorGameState state = stateWithMarket();
        // the cost of 2 Diamond and 1 Sapphire is reduced to 1 Diamond, and the second bonus of Sapphire is not used
        giveCards(state, 0, DIAMOND, SAPPHIRE, SAPPHIRE);
        assertArrayEquals(new int[]{1, 2, 0, 0, 0}, state.getBonuses(0));
        assertIllegal(state, new BuyCard(first));
        state.gainGems(0, DIAMOND, 2);
        state.gainGems(0, SAPPHIRE, 1);
        fm.next(state, new BuyCard(first));
        assertArrayEquals(new int[]{1, 1, 0, 0, 0}, held(state, 0));
        assertArrayEquals(new int[]{1, 2, 0, 1, 0}, state.getBonuses(0));
        assertArrayEquals(new int[5], state.getBonuses(1));
    }

    @Test
    public void goldPaysForMissingGems() {
        SplendorGameState state = stateWithMarket("goldSupply", 8);
        state.gainGems(0, DIAMOND, 1);
        state.gainGold(0, 1);
        // 1 Diamond and 1 Sapphire are missing
        assertIllegal(state, new BuyCard(first));
        state.gainGold(0, 2);
        fm.next(state, new BuyCard(first));
        assertArrayEquals(new int[5], held(state, 0));
        assertEquals(1, state.getGold(0));
        assertEquals(7, state.getGoldSupply());
    }

    @Test
    public void reservedCardLeavesTheMarketAndCanBeBoughtLater() {
        SplendorGameState state = stateWithMarket();
        // first is a Ruby card
        assertActionsOfType(ReserveCard.class, state);
        assertIllegal(state, new ReserveCard(first));
        state.gainGems(0, RUBY, 2);
        assertActionsOfType(ReserveCard.class, state, new ReserveCard(first));
        assertActionsOfType(ReserveFromDeck.class, state);
        assertIllegal(state, new ReserveCard(card(5, RUBY, 1)));

        fm.next(state, new ReserveCard(first));
        assertArrayEquals(new int[]{0, 0, 0, 1, 0}, held(state, 0));
        assertEquals(List.of(first), state.getReservations(0).getComponents());
        assertEquals(List.of(other, next), state.getMarket(1).getComponents());
        assertEquals(0, state.getGameScore(0), 0);

        state.gainGems(1, DIAMOND, 2);
        state.gainGems(1, SAPPHIRE, 1);
        assertIllegal(state, new BuyCard(first));
        fm.next(state, take(EMERALD, ONYX));

        state.gainGems(0, DIAMOND, 2);
        state.gainGems(0, SAPPHIRE, 1);
        assertActionsOfType(BuyCard.class, state, new BuyCard(first));
        fm.next(state, new BuyCard(first));
        assertEquals(0, state.getReservationCount(0));
        assertEquals(List.of(first), state.getDevelopments(0).getComponents());
        assertEquals("the market is not refilled", List.of(other, next), state.getMarket(1).getComponents());
    }

    @Test
    public void reservationsOfBothKindsCountTowardsTheLimit() {
        SplendorGameState state = stateWithMarket("reservationSource", ReservationSource.BOTH, "reservationFee", 0);
        ReserveFromDeck fromDeck = new ReserveFromDeck(1, null);
        assertActionsOfType(ReserveCard.class, state, new ReserveCard(first), new ReserveCard(other));
        // the draw decks of levels 2 and 3 are empty
        assertActionsOfType(ReserveFromDeck.class, state, fromDeck);

        fm.next(state, new ReserveCard(first));
        fm.next(state, take(EMERALD, ONYX));
        fm.next(state, fromDeck);
        fm.next(state, take(EMERALD, ONYX));
        assertEquals(2, state.getReservationCount(0));
        assertActionsOfType(ReserveCard.class, state);
        assertIllegal(state, new ReserveCard(other));
        state.getDrawDeck(1).add(card(5, RUBY, 1));
        assertIllegal(state, fromDeck);
    }

    @Test
    public void privateReservationTakesTheTopCardOfTheDrawDeck() {
        SplendorGameState state = stateWithMarket("reservationSource", ReservationSource.DRAW_DECK);
        state.gainGems(0, EMERALD, 1);
        state.gainGems(0, RUBY, 1);
        // the player chooses which gem to pay the fee in
        assertActionsOfType(ReserveFromDeck.class, state,
                new ReserveFromDeck(1, EMERALD), new ReserveFromDeck(1, RUBY));
        assertActionsOfType(ReserveCard.class, state);
        assertIllegal(state, new ReserveCard(first));
        assertIllegal(state, new ReserveFromDeck(1, DIAMOND));
        assertIllegal(state, new ReserveFromDeck(1, null));

        fm.next(state, new ReserveFromDeck(1, RUBY));
        assertArrayEquals(new int[]{0, 0, 1, 0, 0}, held(state, 0));
        assertEquals(6, state.getSupply(RUBY));
        assertEquals(List.of(next), state.getPrivateReservations(0).getComponents());
        assertEquals(List.of(afterNext), state.getDrawDeck(1).getComponents());
        assertEquals(List.of(first, other), state.getMarket(1).getComponents());

        fm.next(state, take(EMERALD, ONYX));
        // next costs 6 Diamond and 6 Sapphire
        giveCards(state, 0, DIAMOND, DIAMOND, DIAMOND, SAPPHIRE, SAPPHIRE, SAPPHIRE);
        state.gainGems(0, DIAMOND, 3);
        state.gainGems(0, SAPPHIRE, 3);
        assertActionsOfType(BuyCard.class, state, new BuyCard(next), new BuyCard(first));
        fm.next(state, new BuyCard(next));
        assertEquals(0, state.getReservationCount(0));
        assertEquals(2, state.getGameScore(0), 0);
    }

    @Test
    public void reservationEarnsGoldWithinTheSupplyAndTokenLimit() {
        SplendorGameState state = stateWithMarket("goldSupply", 3, "reservationGold", 2);
        state.gainGems(0, RUBY, 1);
        fm.next(state, new ReserveCard(first));
        assertEquals(2, state.getGold(0));
        assertEquals(1, state.getGoldSupply());

        // only 1 gold is left in the supply
        state.gainGems(1, SAPPHIRE, 1);
        fm.next(state, new ReserveCard(other));
        assertEquals(1, state.getGold(1));
        assertEquals(0, state.getGoldSupply());

        // a player with 8 gems has room for 1 gold after paying the fee
        state = stateWithMarket("goldSupply", 3, "reservationGold", 2);
        state.gainGems(0, RUBY, 6);
        state.gainGems(0, ONYX, 2);
        fm.next(state, new ReserveCard(first));
        assertEquals(1, state.getGold(0));
        assertEquals(8, state.getTokenCount(0));
    }
}
