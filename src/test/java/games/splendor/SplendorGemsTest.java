package games.splendor;

import core.actions.AbstractAction;
import core.actions.DoNothing;
import games.splendor.SplendorParameters.GemTaking;
import games.splendor.actions.ExchangeGems;
import games.splendor.actions.TakeGems;
import games.splendor.components.Gem;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static games.splendor.SplendorTestUtils.*;
import static games.splendor.components.Gem.*;
import static org.junit.Assert.*;

/**
 * Taking and exchanging gems in 2-player games of the exchange variant, where the supply starts with 6 of each gem.
 */
public class SplendorGemsTest {

    private static List<AbstractAction> singles() {
        List<AbstractAction> actions = new ArrayList<>();
        for (Gem m : Gem.values()) actions.add(take(m));
        return actions;
    }

    private static List<AbstractAction> pairsOfDifferentGems() {
        List<AbstractAction> actions = new ArrayList<>();
        for (Gem m : Gem.values())
            for (Gem n : Gem.values())
                if (m.ordinal() < n.ordinal()) actions.add(take(m, n));
        return actions;
    }

    private static List<AbstractAction> doubles() {
        List<AbstractAction> actions = new ArrayList<>();
        for (Gem m : Gem.values()) actions.add(take(m, m));
        return actions;
    }

    private static List<AbstractAction> union(List<AbstractAction> first, List<AbstractAction> second) {
        List<AbstractAction> actions = new ArrayList<>(first);
        actions.addAll(second);
        return actions;
    }

    @Test
    public void playersTakeAsManyAsTheyCan() {
        SplendorGameState state = newExchangeStateWithoutCards(2);
        assertActions(state, union(pairsOfDifferentGems(), doubles()));
        assertIllegal(state, take(DIAMOND));
        assertIllegal(state, take(DIAMOND, SAPPHIRE, RUBY));
        assertIllegal(state, take());
        assertIllegal(state, new TakeGems(new int[]{2, 1, -1, 0, 0}));
    }

    @Test
    public void gemsTakenComeFromTheSupply() {
        SplendorGameState state = newExchangeState(2);
        fm.next(state, take(SAPPHIRE, RUBY));
        assertArrayEquals(new int[]{0, 1, 0, 1, 0}, held(state, 0));
        assertArrayEquals(new int[]{6, 5, 6, 5, 6}, state.supply);
        assertEquals(1, state.getCurrentPlayer());

        fm.next(state, take(RUBY, RUBY));
        assertArrayEquals(new int[]{0, 0, 0, 2, 0}, held(state, 1));
        assertArrayEquals(new int[]{6, 5, 6, 3, 6}, state.supply);
    }

    @Test
    public void takingIsLimitedForEachGem() {
        SplendorGameState state = newExchangeStateWithoutCards(2, "sameColourLimit", 1);
        assertActions(state, pairsOfDifferentGems());
        assertIllegal(state, take(DIAMOND, DIAMOND));
    }

    @Test
    public void takingIsLimitedByTokenLimit() {
        // 7 of the 8 that a player may hold
        SplendorGameState state = newExchangeStateWithoutCards(2, "exchangeEnabled", false);
        state.gainGems(0, DIAMOND, 5);
        state.gainGems(0, SAPPHIRE, 2);
        assertActions(state, singles());
        assertIllegal(state, take(RUBY, ONYX));

        state.gainGems(0, SAPPHIRE, 1);
        assertActions(state, List.of(new DoNothing()));
        assertIllegal(state, take(RUBY));
    }

    @Test
    public void goldUsesTokenLimit() {
        SplendorGameState state = newExchangeStateWithoutCards(2, "exchangeEnabled", false, "goldSupply", 8);
        state.gainGold(0, 7);
        assertActions(state, singles());
    }

    @Test
    public void takingIsLimitedByTheSupply() {
        SplendorGameState state = newExchangeStateWithoutCards(2);
        state.supply = new int[]{1, 0, 0, 2, 0};
        assertActions(state, List.of(take(DIAMOND, RUBY), take(RUBY, RUBY)));
        state.supply = new int[]{1, 0, 0, 0, 0};
        assertActions(state, List.of(take(DIAMOND)));
        state.supply = new int[5];
        assertActions(state, List.of(new DoNothing()));
    }

    @Test
    public void aGemIsRepeatedOnlyIfTheSupplyHasEnough() {
        SplendorGameState state = newExchangeStateWithoutCards(2, "sameColourMinimumSupply", 6);
        assertActions(state, union(pairsOfDifferentGems(), doubles()));
        state.supply[RUBY.ordinal()] = 5;
        List<AbstractAction> expected = union(pairsOfDifferentGems(), doubles());
        expected.remove(take(RUBY, RUBY));
        assertActions(state, expected);
        assertIllegal(state, take(RUBY, RUBY));
    }

    @Test
    public void playersMayTakeFewerUnderUpToLimit() {
        SplendorGameState state = newExchangeStateWithoutCards(2, "gemTaking", GemTaking.UP_TO_LIMIT);
        assertActions(state, union(singles(), union(pairsOfDifferentGems(), doubles())));
        assertIllegal(state, take());
        fm.next(state, take(EMERALD));
        assertArrayEquals(new int[]{0, 0, 1, 0, 0}, held(state, 0));
    }

    @Test
    public void playersMayNotTakeFewerUnderExactLimit() {
        SplendorGameState state = newExchangeStateWithoutCards(2, "gemTaking", GemTaking.EXACT_LIMIT, "exchangeEnabled", false);
        state.gainGems(0, DIAMOND, 6);
        assertActions(state, union(pairsOfDifferentGems(), doubles()).stream()
                .filter(a -> ((TakeGems) a).getAmount(DIAMOND) == 0).toList());
        state.gainGems(0, SAPPHIRE, 1);
        assertActions(state, List.of(new DoNothing()));
        assertIllegal(state, take(RUBY));
    }

    @Test
    public void playersExchangeOneGemForAnother() {
        SplendorGameState state = newExchangeState(2);
        state.gainGems(0, DIAMOND, 3);
        state.gainGems(0, SAPPHIRE, 1);
        state.gainGems(1, RUBY, 6);
        // one Sapphire is not enough, and there is no Ruby left in the supply
        assertActionsOfType(ExchangeGems.class, state, new ExchangeGems(DIAMOND, SAPPHIRE),
                new ExchangeGems(DIAMOND, EMERALD), new ExchangeGems(DIAMOND, ONYX));
        assertIllegal(state, new ExchangeGems(SAPPHIRE, DIAMOND));
        assertIllegal(state, new ExchangeGems(DIAMOND, RUBY));
        assertIllegal(state, new ExchangeGems(DIAMOND, DIAMOND));

        fm.next(state, new ExchangeGems(DIAMOND, ONYX));
        assertArrayEquals(new int[]{1, 1, 0, 0, 1}, held(state, 0));
        assertArrayEquals(new int[]{5, 5, 6, 0, 5}, state.supply);
        assertEquals(1, state.getCurrentPlayer());
    }

    @Test
    public void exchangesAreLimitedByTokenLimit() {
        // an exchange increases the number of gems held by 1
        SplendorGameState state = newExchangeState(2, "exchangeCost", 1, "exchangeGain", 2);
        state.gainGems(0, DIAMOND, 6);
        state.gainGems(0, SAPPHIRE, 1);
        assertTrue(fm.computeAvailableActions(state).contains(new ExchangeGems(DIAMOND, RUBY)));
        state.gainGems(0, SAPPHIRE, 1);
        assertActionsOfType(ExchangeGems.class, state);
        assertIllegal(state, new ExchangeGems(DIAMOND, RUBY));
    }

    @Test
    public void exchangesMayBeDisabled() {
        SplendorGameState state = newExchangeState(2, "exchangeEnabled", false);
        state.gainGems(0, DIAMOND, 4);
        assertActionsOfType(ExchangeGems.class, state);
        assertIllegal(state, new ExchangeGems(DIAMOND, RUBY));
    }
}
