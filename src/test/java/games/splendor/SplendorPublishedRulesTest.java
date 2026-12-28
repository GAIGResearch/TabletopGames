package games.splendor;

import core.actions.AbstractAction;
import games.splendor.actions.*;
import games.splendor.components.DevelopmentCard;
import games.splendor.components.Gem;
import games.splendor.components.NobleCard;
import org.junit.Test;

import java.util.*;
import java.util.stream.Stream;

import static core.CoreConstants.GameResult.*;
import static games.splendor.SplendorTestUtils.*;
import static games.splendor.components.Gem.*;
import static org.junit.Assert.*;

/**
 * The rules of the published game, which are given by the default parameters.
 */
public class SplendorPublishedRulesTest {

    // requires 2 cards of the colour
    private static NobleCard noble(Gem colour) {
        int[] requirement = new int[Gem.values().length];
        requirement[colour.ordinal()] = 2;
        return new NobleCard("Noble of " + colour, requirement, 0, 0);
    }

    private static void give(SplendorGameState state, int player, int gold, int... gems) {
        for (int i = 0; i < gems.length; i++) state.gainGems(player, Gem.values()[i], gems[i]);
        state.gainGold(player, gold);
    }

    private static int[] cost(DevelopmentCard card) {
        return Arrays.stream(Gem.values()).mapToInt(card::getCost).toArray();
    }

    private static PayForCard pay(int gold, int... gems) {
        return new PayForCard(Arrays.copyOf(gems, 5), gold);
    }

    private static ReturnTokens giveBack(int gold, int... gems) {
        return new ReturnTokens(Arrays.copyOf(gems, 5), gold);
    }

    @Test
    public void setupDependsOnTheNumberOfPlayers() {
        int[] gems = {4, 5, 7}, nobles = {3, 4, 5};
        for (int nPlayers = 2; nPlayers <= 4; nPlayers++) {
            SplendorGameState state = newState(nPlayers);
            for (Gem gem : Gem.values()) assertEquals(gems[nPlayers - 2], state.getSupply(gem));
            assertEquals(5, state.getGoldSupply());
            assertEquals(nobles[nPlayers - 2], state.getAvailableNobles().getSize());
            int[] drawDeck = {36, 26, 16};
            for (int level = 1; level <= 3; level++) {
                assertEquals(4, state.getMarket(level).getSize());
                assertEquals(drawDeck[level - 1], state.getDrawDeck(level).getSize());
            }
            for (int p = 0; p < nPlayers; p++) assertEquals(0, state.getTokenCount(p));
        }
    }

    @Test
    public void thereAre90Cards() {
        int[] perColour = {8, 6, 4}, totalPrestige = {5, 55, 80};
        Set<List<Object>> distinct = new HashSet<>();
        for (int level = 1; level <= 3; level++) {
            List<DevelopmentCard> cards = SplendorUtils.createCards(params(), level);
            assertEquals(totalPrestige[level - 1], cards.stream().mapToInt(c -> c.prestige).sum());
            int[] totalCost = new int[5];
            for (DevelopmentCard card : cards) {
                assertEquals(1, card.bonus);
                assertEquals(level, card.level);
                for (int i = 0; i < 5; i++) totalCost[i] += cost(card)[i];
                distinct.add(List.of(level, card.colour, card.prestige, Arrays.toString(cost(card))));
            }
            for (Gem colour : Gem.values()) {
                assertEquals(perColour[level - 1], cards.stream().filter(c -> c.colour == colour).count());
                assertEquals("every gem is needed equally", totalCost[0], totalCost[colour.ordinal()]);
            }
        }
        assertEquals(90, distinct.size());
        // the card in the "Card anatomy" section of the rulebook
        assertTrue(distinct.contains(List.of(2, RUBY, 1, Arrays.toString(new int[]{0, 3, 0, 2, 3}))));
    }

    @Test
    public void thereAre10Nobles() {
        List<NobleCard> nobles = SplendorUtils.createNobles(params());
        assertEquals(10, new HashSet<>(nobles).size());
        int fours = 0;
        for (NobleCard noble : nobles) {
            int[] requirement = Stream.of(Gem.values()).mapToInt(noble::getRequirement).filter(n -> n > 0).sorted().toArray();
            if (requirement.length == 2) fours++;
            assertArrayEquals(requirement.length == 2 ? new int[]{4, 4} : new int[]{3, 3, 3}, requirement);
        }
        assertEquals(5, fours);
        for (Gem gem : Gem.values()) assertEquals(4 * 2 + 3 * 3, nobles.stream().mapToInt(n -> n.getRequirement(gem)).sum());
        // the noble in the rulebook
        assertTrue(nobles.stream().anyMatch(n -> n.getRequirement(SAPPHIRE) == 4 && n.getRequirement(EMERALD) == 4));
    }

    @Test
    public void playersTakeThreeDifferentGemsOrTwoTheSame() {
        SplendorGameState state = newState(2);
        Set<AbstractAction> expected = new HashSet<>();
        for (Gem a : Gem.values()) {
            expected.add(take(a, a));
            for (Gem b : Gem.values())
                for (Gem c : Gem.values())
                    if (a.compareTo(b) < 0 && b.compareTo(c) < 0) expected.add(take(a, b, c));
        }
        assertEquals(15, expected.size());
        assertActionsOfType(TakeGems.class, state, expected.toArray(AbstractAction[]::new));
        for (TakeGems illegal : List.of(take(), take(RUBY), take(RUBY, ONYX), take(RUBY, RUBY, ONYX), take(RUBY, RUBY, RUBY),
                take(RUBY, ONYX, EMERALD, DIAMOND), new TakeGems(new int[]{2, 1, -1, 0, 0})))
            assertIllegal(state, illegal);

        fm.next(state, take(RUBY, ONYX, EMERALD));
        assertArrayEquals(new int[]{4, 4, 3, 3, 3}, state.supply);
        assertIllegal(state, take(RUBY, RUBY)); // only 3 are left
        fm.next(state, take(DIAMOND, DIAMOND));
        assertArrayEquals(new int[]{2, 0, 0, 0, 0}, held(state, 1));
    }

    @Test
    public void playersTakeFewerGemsIfThereAreNotThreeColours() {
        SplendorGameState state = newState(2);
        state.supply = new int[]{4, 0, 0, 1, 0};
        assertActionsOfType(TakeGems.class, state, take(DIAMOND, RUBY), take(DIAMOND, DIAMOND));
        state.supply = new int[]{0, 0, 0, 1, 0};
        assertActionsOfType(TakeGems.class, state, take(RUBY));
        state.supply = new int[5];
        assertActionsOfType(TakeGems.class, state);
    }

    @Test
    public void reservingGivesGoldWhileThereIsSome() {
        SplendorGameState state = newState(2);
        DevelopmentCard card = state.getMarket(3).get(0), top = state.getDrawDeck(1).get(0);
        assertEquals(12, fm.computeAvailableActions(state).stream().filter(ReserveCard.class::isInstance).count());
        assertActionsOfType(ReserveFromDeck.class, state,
                new ReserveFromDeck(1, null), new ReserveFromDeck(2, null), new ReserveFromDeck(3, null));
        fm.next(state, new ReserveCard(card));
        assertEquals(1, state.getGold(0));
        assertEquals(4, state.getMarket(3).getSize());
        fm.next(state, new ReserveFromDeck(1, null));
        assertEquals(List.of(top), state.getPrivateReservations(1).getComponents());
        assertEquals(1, state.getGold(1));

        state.gainGold(1, 3);
        fm.next(state, new ReserveFromDeck(2, null));
        assertEquals("there was none left", 1, state.getGold(0));
        fm.next(state, take(DIAMOND, RUBY, ONYX));
        fm.next(state, new ReserveFromDeck(2, null));
        fm.next(state, take(DIAMOND, RUBY, ONYX));
        assertEquals(3, state.getReservationCount(0));
        assertActionsOfType(ReserveCard.class, state);
        assertActionsOfType(ReserveFromDeck.class, state);
    }

    @Test
    public void playersReturnTokensOfTheirChoiceDownToTen() {
        SplendorGameState state = newState(4);
        give(state, 0, 1, 6, 2);
        assertIllegal(state, giveBack(0, 1));
        fm.next(state, take(EMERALD, RUBY, ONYX));
        assertEquals(12, state.getTokenCount(0));
        assertEquals(0, state.getCurrentPlayer());
        // the ways to choose 2 tokens from 1 gold, 6 Diamond, 2 Sapphire and 1 each of the others:
        // 15 pairs of different types, and 2 of the same
        assertEquals(17, fm.computeAvailableActions(state).size());
        assertTrue(fm.computeAvailableActions(state).stream().allMatch(ReturnTokens.class::isInstance));
        assertIllegal(state, giveBack(0, 1));
        assertIllegal(state, giveBack(2));
        assertIllegal(state, giveBack(0, 0, 0, 2));
        assertIllegal(state, giveBack(0, 3, -1));

        fm.next(state, giveBack(1, 0, 0, 0, 1));
        assertArrayEquals(new int[]{6, 2, 1, 0, 1}, held(state, 0));
        assertEquals(0, state.getGold(0));
        assertEquals(5, state.getGoldSupply());
        assertEquals(1, state.getCurrentPlayer());
        assertNothingLost(state);
    }

    @Test
    public void goldFromAReservationCountsTowardsTheLimit() {
        SplendorGameState state = newState(4);
        give(state, 0, 0, 5, 5);
        fm.next(state, new ReserveFromDeck(1, null));
        assertActions(state, List.of(giveBack(1), giveBack(0, 1), giveBack(0, 0, 1)));
    }

    @Test
    public void goldMayBePaidInPlaceOfGemsThatThePlayerHas() {
        SplendorGameState state = newStateWithoutCards(4);
        DevelopmentCard card = card(1, RUBY, 1, 2, 1, 1);
        state.getMarket(1).add(card);
        // 1 Emerald is missing
        give(state, 0, 3, 3, 1);
        fm.next(state, new BuyCard(card));
        assertEquals(0, state.getCurrentPlayer());
        assertActions(state, List.of(pay(1, 2, 1), pay(2, 1, 1), pay(2, 2, 0), pay(3, 0, 1), pay(3, 1, 0)));
        assertIllegal(state, pay(0, 2, 1));
        assertIllegal(state, pay(4));
        assertIllegal(state, pay(1, 3, 0));

        SplendorGameState copy = (SplendorGameState) state.copy();
        assertEquals(state, copy);
        fm.next(copy, pay(1, 2, 1));
        assertEquals(1, copy.getCurrentPlayer());
        assertEquals("the copy is independent", 0, state.getCurrentPlayer());

        fm.next(state, pay(3, 0, 1));
        assertArrayEquals(new int[]{3, 0, 0, 0, 0}, held(state, 0));
        assertEquals(5, state.getGoldSupply());
        assertEquals(1, state.getCurrentPlayer());
        assertNotEquals(state, copy);
    }

    @Test
    public void paymentIsNotADecisionWithoutSpareGold() {
        SplendorGameState state = newStateWithoutCards(4);
        DevelopmentCard card = card(1, RUBY, 1, 1, 1);
        state.getMarket(1).add(card);
        give(state, 0, 1, 1);
        fm.next(state, new BuyCard(card));
        assertEquals(0, state.getTokenCount(0));
        assertEquals(1, state.getCurrentPlayer());
    }

    @Test
    public void bonusesReduceTheCost() {
        // the example in the "Bonuses" section of the rulebook: 2 red bonuses and 1 black, for a card that costs 3 blue,
        // 2 red and 3 black
        SplendorGameState state = newStateWithoutCards(4);
        DevelopmentCard card = card(1, RUBY, 1, 0, 3, 0, 2, 3);
        state.getMarket(1).add(card);
        giveCards(state, 0, RUBY, RUBY, ONYX);
        give(state, 0, 0, 0, 3, 0, 0, 1);
        assertIllegal(state, new BuyCard(card));
        give(state, 0, 0, 0, 0, 0, 0, 1);
        fm.next(state, new BuyCard(card));
        assertEquals(0, state.getTokenCount(0));
        assertArrayEquals(new int[]{0, 0, 0, 3, 1}, state.getBonuses(0));
    }

    @Test
    public void playerChoosesOneNobleAtTheEndOfTheirTurn() {
        SplendorGameState state = newState(2);
        NobleCard diamond = noble(DIAMOND), ruby = noble(RUBY), onyx = noble(ONYX);
        state.getAvailableNobles().setComponents(List.of(diamond, ruby, onyx));
        giveCards(state, 0, DIAMOND, DIAMOND, RUBY, RUBY, ONYX);
        assertActionsOfType(AttractNoble.class, state);
        assertIllegal(state, new AttractNoble(ruby));

        fm.next(state, take(DIAMOND, RUBY, ONYX));
        assertEquals(0, state.getCurrentPlayer());
        assertActions(state, List.of(new AttractNoble(diamond), new AttractNoble(ruby)));
        assertIllegal(state, new AttractNoble(onyx));
        fm.next(state, new AttractNoble(ruby));
        assertEquals("only one in a turn", List.of(ruby), state.getNobles(0).getComponents());
        assertEquals(3, state.getGameScore(0), 0);
        assertEquals(1, state.getCurrentPlayer());

        fm.next(state, take(DIAMOND, RUBY, ONYX));
        assertEquals(0, state.getNobles(1).getSize());
        // there is only one left that the player can have, so there is no choice to make
        fm.next(state, take(DIAMOND, RUBY, ONYX));
        assertEquals(List.of(diamond, ruby), state.getNobles(0).getComponents());
        assertEquals(1, state.getCurrentPlayer());
    }

    @Test
    public void playerMayReturnTokensAndThenChooseANoble() {
        SplendorGameState state = newState(4);
        state.getAvailableNobles().setComponents(List.of(noble(DIAMOND), noble(RUBY)));
        giveCards(state, 0, DIAMOND, DIAMOND, RUBY, RUBY);
        give(state, 0, 0, 5, 5);
        fm.next(state, new ReserveFromDeck(1, null));
        fm.next(state, giveBack(0, 1));
        assertActions(state, List.of(new AttractNoble(noble(DIAMOND)), new AttractNoble(noble(RUBY))));
        fm.next(state, new AttractNoble(noble(DIAMOND)));
        assertEquals(1, state.getCurrentPlayer());
        assertTrue(fm.computeAvailableActions(state).contains(take(DIAMOND, RUBY, ONYX)));
    }

    private static SplendorGameState finish(int[]... prestige) {
        SplendorGameState state = newState(prestige.length);
        int id = 0;
        for (int p = 0; p < prestige.length; p++)
            for (int value : prestige[p]) state.getDevelopments(p).add(card(++id, Gem.values()[id % 5], value));
        state.getAvailableNobles().clear();
        for (int p = 0; p < prestige.length; p++) {
            assertTrue(state.isNotTerminal());
            fm.next(state, new ReserveFromDeck(1, null));
        }
        return state;
    }

    @Test
    public void gameEndsAfterTheRoundInWhichAPlayerHas15Prestige() {
        assertTrue(finish(new int[]{5, 5, 4}, new int[]{5}).isNotTerminal());
        assertArrayEquals(new Object[]{WIN_GAME, LOSE_GAME}, finish(new int[]{5, 5, 5}, new int[]{5}).getPlayerResults());
        assertArrayEquals(new Object[]{LOSE_GAME, WIN_GAME}, finish(new int[]{5, 5, 5}, new int[]{5, 5, 5, 1}).getPlayerResults());
    }

    @Test
    public void tieIsWonByThePlayerWithFewestCards() {
        assertArrayEquals(new Object[]{LOSE_GAME, WIN_GAME, LOSE_GAME},
                finish(new int[]{5, 5, 5, 0}, new int[]{5, 5, 5}, new int[]{5}).getPlayerResults());
        assertArrayEquals(new Object[]{DRAW_GAME, DRAW_GAME, LOSE_GAME},
                finish(new int[]{5, 5, 5}, new int[]{5, 5, 5}, new int[]{5}).getPlayerResults());
    }

    @Test
    public void thereIsNoRoundLimit() {
        assertEquals(SplendorParameters.NO_LIMIT, params().getMaxRounds());
        assertEquals(SplendorParameters.TIMEOUT_ROUNDS, params().getTimeoutRounds());
    }
}
