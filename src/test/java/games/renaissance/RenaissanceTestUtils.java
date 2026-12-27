package games.renaissance;

import core.actions.AbstractAction;
import core.components.Deck;
import games.renaissance.actions.GatherMaterials;
import games.renaissance.components.Material;
import games.renaissance.components.PatronCard;
import games.renaissance.components.WorkshopCard;

import java.util.*;

import static games.renaissance.RenaissanceParameters.N_TIERS;
import static org.junit.Assert.*;

class RenaissanceTestUtils {

    static final RenaissanceForwardModel fm = new RenaissanceForwardModel();

    /**
     * Parameters with the values given as name, value, name, value...
     */
    static RenaissanceParameters params(Object... namesAndValues) {
        RenaissanceParameters params = new RenaissanceParameters();
        params.setRandomSeed(42);
        for (int i = 0; i < namesAndValues.length; i += 2)
            params.setParameterValue((String) namesAndValues[i], namesAndValues[i + 1]);
        return params;
    }

    static RenaissanceGameState newState(int nPlayers, Object... namesAndValues) {
        RenaissanceGameState state = new RenaissanceGameState(params(namesAndValues), nPlayers);
        fm.setup(state);
        return state;
    }

    /**
     * A new game with no cards in the markets or draw decks.
     */
    static RenaissanceGameState newStateWithoutWorkshops(int nPlayers, Object... namesAndValues) {
        RenaissanceGameState state = newState(nPlayers, namesAndValues);
        for (int tier = 1; tier <= N_TIERS; tier++) {
            state.getMarket(tier).clear();
            state.getDrawDeck(tier).clear();
        }
        return state;
    }

    /**
     * A card of tier 1, with a discount of 1.
     *
     * @param id   anything that is different for each card in the test
     * @param cost in the order of Material, and 0 for any that are left out
     */
    static WorkshopCard workshop(int id, Material guild, int prestige, int... cost) {
        return new WorkshopCard("Card " + id, id, 1, guild, Arrays.copyOf(cost, Material.values().length), 1, prestige);
    }

    /**
     * Gives the player new workshops without any prestige, one for each guild listed.
     */
    static void giveWorkshops(RenaissanceGameState state, int player, Material... guilds) {
        for (Material guild : guilds)
            state.getWorkshops(player).add(workshop(1000 * player + state.getWorkshops(player).getSize(), guild, 0));
    }

    static GatherMaterials gather(Material... materials) {
        int[] amounts = new int[Material.values().length];
        for (Material material : materials) amounts[material.ordinal()]++;
        return new GatherMaterials(amounts);
    }

    static int[] held(RenaissanceGameState state, int player) {
        return state.materials[player];
    }

    static void assertActions(RenaissanceGameState state, Collection<? extends AbstractAction> expected) {
        assertSameActions(expected, fm.computeAvailableActions(state));
    }

    /**
     * Checks the available actions of one type, whatever else is available.
     */
    static void assertActionsOfType(Class<? extends AbstractAction> type, RenaissanceGameState state, AbstractAction... expected) {
        assertSameActions(List.of(expected), fm.computeAvailableActions(state).stream().filter(type::isInstance).toList());
    }

    private static void assertSameActions(Collection<? extends AbstractAction> expected, List<AbstractAction> actual) {
        assertEquals(new HashSet<>(expected), new HashSet<>(actual));
        assertEquals("duplicated actions", expected.size(), actual.size());
    }

    /**
     * Checks that the action is neither offered nor possible, and that trying it does not change the state.
     */
    static void assertIllegal(RenaissanceGameState state, AbstractAction action) {
        assertFalse(action + " is offered", fm.computeAvailableActions(state).contains(action));
        List<Object> before = contents(state);
        assertThrows(IllegalStateException.class, () -> action.execute(state));
        assertEquals(before, contents(state));
    }

    /**
     * The values of all the fields, which do not change with the state. Comparing these, rather than a copy of the
     * state, also detects a copy that shares data with the original.
     */
    static List<Object> contents(RenaissanceGameState state) {
        List<Object> contents = new ArrayList<>(List.of(Arrays.toString(state.bank), Arrays.deepToString(state.materials),
                state.bankCredits, Arrays.toString(state.credits)));
        for (List<Deck<WorkshopCard>> decks : List.of(state.drawDecks, state.markets, state.workshops, state.reservations, state.privateReservations))
            for (Deck<WorkshopCard> deck : decks) contents.add(List.copyOf(deck.getComponents()));
        contents.add(List.copyOf(state.availablePatrons.getComponents()));
        for (Deck<PatronCard> deck : state.patrons) contents.add(List.copyOf(deck.getComponents()));
        return contents;
    }

    /**
     * Checks that all the materials, credits and cards of the game are still in it. This fails if the test has added or
     * removed any.
     */
    static void assertNothingLost(RenaissanceGameState state) {
        RenaissanceParameters params = state.getParams();
        int nPlayers = state.getNPlayers();
        for (Material material : Material.values()) {
            int total = state.getBank(material);
            for (int p = 0; p < nPlayers; p++) total += state.getMaterial(p, material);
            assertEquals(params.baseSupply + params.supplyPerPlayer * nPlayers, total);
        }
        int credits = state.getBankCredits();
        for (int p = 0; p < nPlayers; p++) {
            credits += state.getCredits(p);
            assertTrue(state.getTotalHeld(p) <= params.materialCapacity);
            assertTrue(state.getReservationCount(p) <= params.reservationLimit);
            assertTrue(state.getPatrons(p).getSize() <= params.patronLimit);
        }
        assertEquals(params.creditSupply, credits);

        List<Deck<WorkshopCard>> decks = new ArrayList<>(state.drawDecks);
        decks.addAll(state.markets);
        decks.addAll(state.workshops);
        decks.addAll(state.reservations);
        decks.addAll(state.privateReservations);
        List<Integer> ids = decks.stream().flatMap(d -> d.stream()).map(c -> c.catalogueId).toList();
        assertEquals("duplicated cards", ids.size(), new HashSet<>(ids).size());
        assertEquals(Material.values().length * (params.apprenticeCards + params.artisanCards + params.masterCards), ids.size());
        assertEquals(params.patronCount,
                state.availablePatrons.getSize() + state.patrons.stream().mapToInt(Deck::getSize).sum());
    }
}
