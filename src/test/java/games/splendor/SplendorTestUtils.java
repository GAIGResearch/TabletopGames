package games.splendor;

import core.actions.AbstractAction;
import core.components.Deck;
import evaluation.optimisation.TunableParameters;
import games.splendor.actions.TakeGems;
import games.splendor.components.Gem;
import games.splendor.components.NobleCard;
import games.splendor.components.DevelopmentCard;

import java.util.*;

import static games.splendor.SplendorParameters.N_LEVELS;
import static org.junit.Assert.*;

class SplendorTestUtils {

    static final SplendorForwardModel fm = new SplendorForwardModel();

    /**
     * Parameters with the values given as name, value, name, value...
     */
    static SplendorParameters params(Object... namesAndValues) {
        return with(new SplendorParameters(), namesAndValues);
    }

    /**
     * As params, but the values that are not given are those of the exchange variant.
     */
    static SplendorParameters exchangeParams(Object... namesAndValues) {
        SplendorParameters params = new SplendorParameters();
        TunableParameters.loadFromJSONFile(params, "data/splendor/variants/exchange.json");
        return with(params, namesAndValues);
    }

    private static SplendorParameters with(SplendorParameters params, Object... namesAndValues) {
        params.setRandomSeed(42);
        for (int i = 0; i < namesAndValues.length; i += 2)
            params.setParameterValue((String) namesAndValues[i], namesAndValues[i + 1]);
        return params;
    }

    static SplendorGameState newState(int nPlayers, Object... namesAndValues) {
        return setup(nPlayers, params(namesAndValues));
    }

    static SplendorGameState newExchangeState(int nPlayers, Object... namesAndValues) {
        return setup(nPlayers, exchangeParams(namesAndValues));
    }

    static SplendorGameState setup(int nPlayers, SplendorParameters params) {
        SplendorGameState state = new SplendorGameState(params, nPlayers);
        fm.setup(state);
        return state;
    }

    /**
     * A new game with no cards in the markets or draw decks.
     */
    static SplendorGameState newStateWithoutCards(int nPlayers, Object... namesAndValues) {
        return withoutCards(newState(nPlayers, namesAndValues));
    }

    static SplendorGameState newExchangeStateWithoutCards(int nPlayers, Object... namesAndValues) {
        return withoutCards(newExchangeState(nPlayers, namesAndValues));
    }

    private static SplendorGameState withoutCards(SplendorGameState state) {
        for (int level = 1; level <= N_LEVELS; level++) {
            state.getMarket(level).clear();
            state.getDrawDeck(level).clear();
        }
        return state;
    }

    /**
     * A card of level 1, with a bonus of 1.
     *
     * @param id   anything that is different for each card in the test
     * @param cost in the order of Gem, and 0 for any that are left out
     */
    static DevelopmentCard card(int id, Gem colour, int prestige, int... cost) {
        return new DevelopmentCard("Card " + id, id, 1, colour, Arrays.copyOf(cost, Gem.values().length), 1, prestige);
    }

    /**
     * Gives the player new cards without any prestige, one for each colour listed.
     */
    static void giveCards(SplendorGameState state, int player, Gem... colours) {
        for (Gem colour : colours)
            state.getDevelopments(player).add(card(1000 * player + state.getDevelopments(player).getSize(), colour, 0));
    }

    static TakeGems take(Gem... gems) {
        int[] amounts = new int[Gem.values().length];
        for (Gem gem : gems) amounts[gem.ordinal()]++;
        return new TakeGems(amounts);
    }

    static int[] held(SplendorGameState state, int player) {
        return state.gems[player];
    }

    static void assertActions(SplendorGameState state, Collection<? extends AbstractAction> expected) {
        assertSameActions(expected, fm.computeAvailableActions(state));
    }

    /**
     * Checks the available actions of one type, whatever else is available.
     */
    static void assertActionsOfType(Class<? extends AbstractAction> type, SplendorGameState state, AbstractAction... expected) {
        assertSameActions(List.of(expected), fm.computeAvailableActions(state).stream().filter(type::isInstance).toList());
    }

    private static void assertSameActions(Collection<? extends AbstractAction> expected, List<AbstractAction> actual) {
        assertEquals(new HashSet<>(expected), new HashSet<>(actual));
        assertEquals("duplicated actions", expected.size(), actual.size());
    }

    /**
     * Checks that the action is neither offered nor possible, and that trying it does not change the state.
     */
    static void assertIllegal(SplendorGameState state, AbstractAction action) {
        assertFalse(action + " is offered", fm.computeAvailableActions(state).contains(action));
        List<Object> before = contents(state);
        assertThrows(IllegalStateException.class, () -> action.execute(state));
        assertEquals(before, contents(state));
    }

    /**
     * The values of all the fields, which do not change with the state. Comparing these, rather than a copy of the
     * state, also detects a copy that shares data with the original.
     */
    static List<Object> contents(SplendorGameState state) {
        List<Object> contents = new ArrayList<>(List.of(Arrays.toString(state.supply), Arrays.deepToString(state.gems),
                state.goldSupply, Arrays.toString(state.gold)));
        for (List<Deck<DevelopmentCard>> decks : List.of(state.drawDecks, state.markets, state.developments,
                state.reservations, state.privateReservations))
            for (Deck<DevelopmentCard> deck : decks) contents.add(List.copyOf(deck.getComponents()));
        contents.add(List.copyOf(state.availableNobles.getComponents()));
        for (Deck<NobleCard> deck : state.nobles) contents.add(List.copyOf(deck.getComponents()));
        return contents;
    }

    /**
     * Checks that all the gems, gold and cards of the game are still in it. This fails if the test has added or
     * removed any.
     */
    static void assertNothingLost(SplendorGameState state) {
        SplendorParameters params = state.getParams();
        int nPlayers = state.getNPlayers();
        for (Gem gem : Gem.values()) {
            int total = state.getSupply(gem);
            for (int p = 0; p < nPlayers; p++) total += state.getGems(p, gem);
            assertEquals(params.gemSupply(nPlayers), total);
        }
        int gold = state.getGoldSupply();
        for (int p = 0; p < nPlayers; p++) {
            gold += state.getGold(p);
            assertTrue(state.getReservationCount(p) <= params.reservationLimit);
            assertTrue(state.getNobles(p).getSize() <= params.nobleLimit);
        }
        assertEquals(params.goldSupply, gold);

        List<Deck<DevelopmentCard>> decks = new ArrayList<>(state.drawDecks);
        decks.addAll(state.markets);
        decks.addAll(state.developments);
        decks.addAll(state.reservations);
        decks.addAll(state.privateReservations);
        List<Integer> ids = decks.stream().flatMap(d -> d.stream()).map(c -> c.catalogueId).toList();
        assertEquals("duplicated cards", ids.size(), new HashSet<>(ids).size());
        int perColour = params.cardSet == SplendorParameters.CardSet.FROM_FILE ? 8 + 6 + 4
                : params.level1Cards + params.level2Cards + params.level3Cards;
        assertEquals(Gem.values().length * perColour, ids.size());
        assertEquals(params.nobleCount(nPlayers),
                state.availableNobles.getSize() + state.nobles.stream().mapToInt(Deck::getSize).sum());
    }
}
