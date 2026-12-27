package games.renaissance;

import games.renaissance.RenaissanceParameters.RecipeStyle;
import games.renaissance.components.Material;
import games.renaissance.components.PatronCard;
import games.renaissance.components.RenaissanceTheme;
import games.renaissance.components.WorkshopCard;
import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.stream.IntStream;

import static games.renaissance.RenaissanceTestUtils.*;
import static org.junit.Assert.*;

public class RenaissanceSetupTest {

    @Test
    public void supplyDependsOnTheNumberOfPlayers() {
        assertArrayEquals(new int[]{6, 6, 6, 6, 6}, newState(2).bank);
        assertArrayEquals(new int[]{10, 10, 10, 10, 10}, newState(4).bank);
        // 10 of each, less 1 for each of the 4 players
        RenaissanceGameState state = newState(4, "startingMaterials", 1);
        assertArrayEquals(new int[]{6, 6, 6, 6, 6}, state.bank);
        for (int p = 0; p < 4; p++) assertArrayEquals(new int[]{1, 1, 1, 1, 1}, held(state, p));
    }

    @Test
    public void marketsAreDealtFromTheDrawDecks() {
        RenaissanceGameState state = newState(2);
        // 6, 4 and 3 cards for each of the 5 guilds, less the 3 in the market
        int[] expected = {27, 17, 12};
        for (int tier = 1; tier <= 3; tier++) {
            int t = tier;
            assertEquals(3, state.getMarket(tier).getSize());
            assertEquals(expected[tier - 1], state.getDrawDeck(tier).getSize());
            assertTrue(state.getMarket(tier).stream().allMatch(c -> c.tier == t));
        }
        assertEquals(4, new HashSet<>(state.getAvailablePatrons().stream().map((PatronCard c) -> c.focus).toList()).size());
        assertNothingLost(state);

        // only 5 cards in tier 1, so the market takes them all
        state = newState(2, "apprenticeCards", 1, "marketSize", 5, "patronCount", 0);
        assertEquals(5, state.getMarket(1).getSize());
        assertEquals(0, state.getDrawDeck(1).getSize());
        assertEquals(0, state.getAvailablePatrons().getSize());
    }

    @Test
    public void startingCreditsAreSharedEqually() {
        RenaissanceGameState state = newState(3, "creditSupply", 8, "startingCredits", 1);
        assertArrayEquals(new int[]{1, 1, 1}, state.credits);
        assertEquals(5, state.getBankCredits());
        // 2 credits cannot be shared between 3 players
        state = newState(3, "creditSupply", 2, "startingCredits", 1);
        assertArrayEquals(new int[]{0, 0, 0}, state.credits);
        assertEquals(2, state.getBankCredits());
        // the starting materials take all of the space
        state = newState(3, "creditSupply", 8, "startingCredits", 1, "startingMaterials", 1, "materialCapacity", 5);
        assertArrayEquals(new int[]{0, 0, 0}, state.credits);
    }

    @Test
    public void dealDependsOnTheSeedAndTheCardsDoNot() {
        RenaissanceGameState state = newState(2);
        RenaissanceParameters params = params();
        params.setRandomSeed(43);
        RenaissanceGameState other = new RenaissanceGameState(params, 2);
        fm.setup(other);
        assertNotEquals(state.getDrawDeck(1).getComponents(), other.getDrawDeck(1).getComponents());
        for (int tier = 1; tier <= 3; tier++) {
            state.getDrawDeck(tier).add(state.getMarket(tier));
            other.getDrawDeck(tier).add(other.getMarket(tier));
            assertEquals(new HashSet<>(state.getDrawDeck(tier).getComponents()), new HashSet<>(other.getDrawDeck(tier).getComponents()));
        }
    }

    private static int[] cost(WorkshopCard card) {
        return Arrays.stream(Material.values()).mapToInt(card::getCost).toArray();
    }

    @Test
    public void costAndPrestigeIncreaseWithTheTier() {
        for (RecipeStyle style : RecipeStyle.values()) {
            RenaissanceParameters params = params("recipeStyle", style);
            // the cards of a guild alternate between the base value and one more
            int[] cost = {3, 6, 9}, prestige = {1, 3, 5}, discount = {1, 1, 2};
            for (int tier = 1; tier <= 3; tier++) {
                List<WorkshopCard> cards = RenaissanceUtils.createWorkshops(params, tier);
                for (int i = 0; i < cards.size(); i++) {
                    int variant = i % params.cardsPerGuild(tier) % 2;
                    assertEquals(cost[tier - 1] + variant, IntStream.of(cost(cards.get(i))).sum());
                    assertEquals(prestige[tier - 1] + variant, cards.get(i).prestige);
                    assertEquals(discount[tier - 1], cards.get(i).discount);
                }
            }
        }
    }

    @Test
    public void recipeStyleSetsTheMixtureOfMaterials() {
        for (int tier = 1; tier <= 3; tier++) {
            for (WorkshopCard card : RenaissanceUtils.createWorkshops(params("recipeStyle", RecipeStyle.BALANCED), tier)) {
                IntStream cost = IntStream.of(cost(card));
                int max = cost.max().orElseThrow(), min = IntStream.of(cost(card)).min().orElseThrow();
                assertTrue(card + " has costs from " + min + " to " + max, max - min <= 1);
            }
            for (WorkshopCard card : RenaissanceUtils.createWorkshops(params("recipeStyle", RecipeStyle.SPECIALISED), tier)) {
                // every third unit is of another material
                int total = IntStream.of(cost(card)).sum();
                assertEquals(total - total / 3, card.getCost(card.guild));
            }
        }
    }

    @Test
    public void catalogueSeedChangesTheCosts() {
        List<WorkshopCard> cards = RenaissanceUtils.createWorkshops(params(), 1);
        assertEquals(cards, RenaissanceUtils.createWorkshops(params(), 1));
        assertNotEquals(cards, RenaissanceUtils.createWorkshops(params("catalogueSeed", 1), 1));
    }

    @Test
    public void themeChangesOnlyTheNames() {
        for (int tier = 1; tier <= 3; tier++) {
            List<WorkshopCard> cards = RenaissanceUtils.createWorkshops(params(), tier);
            List<WorkshopCard> baked = RenaissanceUtils.createWorkshops(params("theme", RenaissanceTheme.BAKERY), tier);
            assertEquals(cards, baked);
            for (int i = 0; i < cards.size(); i++) assertNotEquals(cards.get(i).toString(), baked.get(i).toString());
        }
    }

    @Test
    public void invalidParametersAreRejected() {
        Object[][] invalid = {{"apprenticeCards", 10001}, {"marketSize", 6}, {"gatherLimit", 5}, {"reservationLimit", 4},
                {"patronCount", 6}, {"exchangeCost", 0}, {"creditSupply", -1},
                // 2 of each of the 5 materials is more than the capacity of 8
                {"startingMaterials", 2}};
        for (Object[] parameter : invalid) {
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> newState(2, parameter));
            assertTrue(e.getMessage(), e.getMessage().startsWith(parameter[0] + " must be from"));
        }
    }
}
