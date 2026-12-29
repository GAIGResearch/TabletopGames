package games.splendor;

import games.splendor.SplendorParameters.CardSet;
import games.splendor.components.DevelopmentCard;
import games.splendor.components.Gem;
import games.splendor.components.NobleCard;
import games.splendor.components.SplendorTheme;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.stream.IntStream;

import static games.splendor.SplendorTestUtils.*;
import static games.splendor.components.Gem.EMERALD;
import static org.junit.Assert.*;

public class SplendorSetupTest {

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void supplyDependsOnTheNumberOfPlayers() {
        assertArrayEquals(new int[]{6, 6, 6, 6, 6}, newExchangeState(2).supply);
        assertArrayEquals(new int[]{10, 10, 10, 10, 10}, newExchangeState(4).supply);
        // 10 of each, less 1 for each of the 4 players
        SplendorGameState state = newExchangeState(4, "startingGems", 1);
        assertArrayEquals(new int[]{6, 6, 6, 6, 6}, state.supply);
        for (int p = 0; p < 4; p++) assertArrayEquals(new int[]{1, 1, 1, 1, 1}, held(state, p));
    }

    @Test
    public void marketsAreDealtFromTheDrawDecks() {
        SplendorGameState state = newExchangeState(2);
        // 6, 4 and 3 cards for each of the 5 colours, less the 3 in the market
        int[] expected = {27, 17, 12};
        for (int level = 1; level <= 3; level++) {
            int t = level;
            assertEquals(3, state.getMarket(level).getSize());
            assertEquals(expected[level - 1], state.getDrawDeck(level).getSize());
            assertTrue(state.getMarket(level).stream().allMatch(c -> c.level == t));
        }
        assertEquals(4, new HashSet<>(state.getAvailableNobles().getComponents()).size());
        assertNothingLost(state);

        // only 5 cards in level 1, so the market takes them all
        state = newExchangeState(2, "level1Cards", 1, "marketSize", 5, "nobles2P", 0);
        assertEquals(5, state.getMarket(1).getSize());
        assertEquals(0, state.getDrawDeck(1).getSize());
        assertEquals(0, state.getAvailableNobles().getSize());
    }

    @Test
    public void startingGoldAreSharedEqually() {
        SplendorGameState state = newExchangeState(3, "goldSupply", 8, "startingGold", 1);
        assertArrayEquals(new int[]{1, 1, 1}, state.gold);
        assertEquals(5, state.getGoldSupply());
        // 2 gold cannot be shared between 3 players
        state = newExchangeState(3, "goldSupply", 2, "startingGold", 1);
        assertArrayEquals(new int[]{0, 0, 0}, state.gold);
        assertEquals(2, state.getGoldSupply());
        // the starting gems take all of the space
        state = newExchangeState(3, "goldSupply", 8, "startingGold", 1, "startingGems", 1, "tokenLimit", 5);
        assertArrayEquals(new int[]{0, 0, 0}, state.gold);
    }

    @Test
    public void dealDependsOnTheSeedAndTheCardsDoNot() {
        SplendorGameState state = newExchangeState(2);
        SplendorParameters params = exchangeParams();
        params.setRandomSeed(43);
        SplendorGameState other = new SplendorGameState(params, 2);
        fm.setup(other);
        assertNotEquals(state.getDrawDeck(1).getComponents(), other.getDrawDeck(1).getComponents());
        for (int level = 1; level <= 3; level++) {
            state.getDrawDeck(level).add(state.getMarket(level));
            other.getDrawDeck(level).add(other.getMarket(level));
            assertEquals(new HashSet<>(state.getDrawDeck(level).getComponents()), new HashSet<>(other.getDrawDeck(level).getComponents()));
        }
    }

    private static int[] cost(DevelopmentCard card) {
        return Arrays.stream(Gem.values()).mapToInt(card::getCost).toArray();
    }

    @Test
    public void costAndPrestigeIncreaseWithTheLevel() {
        for (CardSet style : List.of(CardSet.RANDOM, CardSet.BALANCED, CardSet.SPECIALISED)) {
            SplendorParameters params = exchangeParams("cardSet", style);
            // the cards of a colour alternate between the base value and one more
            int[] cost = {3, 6, 9}, prestige = {1, 3, 5}, bonus = {1, 1, 2};
            for (int level = 1; level <= 3; level++) {
                List<DevelopmentCard> cards = SplendorUtils.createCards(params, level);
                for (int i = 0; i < cards.size(); i++) {
                    int variant = i % params.cardsPerColour(level) % 2;
                    assertEquals(cost[level - 1] + variant, IntStream.of(cost(cards.get(i))).sum());
                    assertEquals(prestige[level - 1] + variant, cards.get(i).prestige);
                    assertEquals(bonus[level - 1], cards.get(i).bonus);
                }
            }
        }
    }

    @Test
    public void cardSetSetsTheMixtureOfGems() {
        for (int level = 1; level <= 3; level++) {
            for (DevelopmentCard card : SplendorUtils.createCards(exchangeParams("cardSet", CardSet.BALANCED), level)) {
                IntStream cost = IntStream.of(cost(card));
                int max = cost.max().orElseThrow(), min = IntStream.of(cost(card)).min().orElseThrow();
                assertTrue(card + " has costs from " + min + " to " + max, max - min <= 1);
            }
            for (DevelopmentCard card : SplendorUtils.createCards(exchangeParams("cardSet", CardSet.SPECIALISED), level)) {
                // every third unit is of another gem
                int total = IntStream.of(cost(card)).sum();
                assertEquals(total - total / 3, card.getCost(card.colour));
            }
        }
    }

    private String cardFile(String card) throws IOException {
        Path file = folder.newFile().toPath();
        Files.writeString(file, "{\"developmentCards\": [" + card + "], \"nobles\": [{\"requirement\": {\"Ruby\": 2, \"Onyx\": 1}}]}");
        return file.toString();
    }

    @Test
    public void cardsAndNoblesAreReadFromTheCardFile() throws IOException {
        SplendorParameters params = params();
        assertEquals(40, SplendorUtils.createCards(params, 1).size());
        params.setParameterValue("cardFile",
                cardFile("{\"level\": 2, \"bonus\": \"Emerald\", \"prestige\": 3, \"cost\": {\"Onyx\": 4, \"Sapphire\": 1}}"));
        for (SplendorParameters p : List.of(params, (SplendorParameters) params.copy())) {
            assertEquals(List.of(), SplendorUtils.createCards(p, 1));
            DevelopmentCard card = SplendorUtils.createCards(p, 2).getFirst();
            assertEquals(List.of(2, EMERALD, 1, 3), List.of(card.level, card.colour, card.bonus, card.prestige));
            assertArrayEquals(new int[]{0, 1, 0, 0, 4}, cost(card));
            assertEquals(List.of(new NobleCard("Noble", new int[]{0, 0, 0, 2, 1}, 0, 0)), SplendorUtils.createNobles(p));
        }
        assertThrows("there is only 1 noble", IllegalArgumentException.class, () -> setup(2, params));
    }

    @Test
    public void mistakesInTheCardFileAreRejected() throws IOException {
        for (String card : List.of("{\"level\": 4, \"bonus\": \"Ruby\", \"prestige\": 0, \"cost\": {\"Onyx\": 4}}",
                "{\"level\": 1, \"bonus\": \"Rubby\", \"prestige\": 0, \"cost\": {\"Onyx\": 4}}",
                "{\"level\": 1, \"bonus\": \"Ruby\", \"prestige\": 0, \"cost\": {\"Gold\": 4}}")) {
            SplendorParameters params = params("cardFile", cardFile(card));
            assertThrows(IllegalArgumentException.class, () -> SplendorUtils.createCards(params, 1));
        }
    }

    @Test
    public void catalogueSeedChangesTheCosts() {
        List<DevelopmentCard> cards = SplendorUtils.createCards(exchangeParams(), 1);
        assertEquals(cards, SplendorUtils.createCards(exchangeParams(), 1));
        assertNotEquals(cards, SplendorUtils.createCards(exchangeParams("catalogueSeed", 1), 1));
    }

    @Test
    public void themeChangesOnlyTheNames() {
        for (int level = 1; level <= 3; level++) {
            List<DevelopmentCard> cards = SplendorUtils.createCards(exchangeParams(), level);
            List<DevelopmentCard> baked = SplendorUtils.createCards(exchangeParams("theme", SplendorTheme.BAKERY), level);
            assertEquals(cards, baked);
            for (int i = 0; i < cards.size(); i++) assertNotEquals(cards.get(i).toString(), baked.get(i).toString());
        }
    }

    @Test
    public void invalidParametersAreRejected() {
        Object[][] invalid = {{"level1Cards", 10001}, {"marketSize", 6}, {"takeLimit", 5}, {"reservationLimit", 4},
                {"nobles2P", 6}, {"exchangeCost", 0}, {"roundLimit", 0}, {"goldSupply", -1},
                // 2 of each of the 5 gems is more than the token limit of 8
                {"startingGems", 2}};
        for (Object[] parameter : invalid) {
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> newExchangeState(2, parameter));
            assertTrue(e.getMessage(), e.getMessage().startsWith(parameter[0] + " must be from"));
        }
    }
}
