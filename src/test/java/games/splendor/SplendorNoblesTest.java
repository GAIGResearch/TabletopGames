package games.splendor;

import games.splendor.SplendorParameters.NobleAcquisition;
import games.splendor.actions.AttractNoble;
import games.splendor.components.Gem;
import games.splendor.components.NobleCard;
import org.junit.Test;

import java.util.List;

import static games.splendor.SplendorTestUtils.*;
import static games.splendor.components.Gem.*;
import static org.junit.Assert.*;

/**
 * A noble requires 4 cards of 2 colours, with 2 of the colour that is its focus. The nobles of Diamond, Ruby
 * and Onyx are available, in that order.
 */
public class SplendorNoblesTest {

    private static final NobleCard DIAMOND_NOBLE = noble(DIAMOND), RUBY_NOBLE = noble(RUBY), ONYX_NOBLE = noble(ONYX);

    private static NobleCard noble(Gem focus) {
        int[] requirement = new int[Gem.values().length];
        requirement[focus.ordinal()] = 2;
        return new NobleCard("Noble of " + focus, requirement, 4, 2);
    }

    private static SplendorGameState stateWithNobles(NobleAcquisition acquisition, int limit) {
        SplendorGameState state = newExchangeState(2, "nobleAcquisition", acquisition,
                "nobleRequiredCards", 4, "nobleRequiredColours", 2, "nobleFocusCards", 2, "nobleLimit", limit);
        state.getAvailableNobles().setComponents(List.of(DIAMOND_NOBLE, RUBY_NOBLE, ONYX_NOBLE));
        return state;
    }

    @Test
    public void actionAttractsANobleForPrestige() {
        SplendorGameState state = stateWithNobles(NobleAcquisition.AS_ACTION, 2);
        giveCards(state, 0, DIAMOND, DIAMOND, SAPPHIRE, RUBY);
        assertActionsOfType(AttractNoble.class, state, new AttractNoble(DIAMOND_NOBLE));
        assertIllegal(state, new AttractNoble(RUBY_NOBLE));

        fm.next(state, new AttractNoble(DIAMOND_NOBLE));
        assertEquals(List.of(DIAMOND_NOBLE), state.getNobles(0).getComponents());
        assertEquals(List.of(RUBY_NOBLE, ONYX_NOBLE), state.getAvailableNobles().getComponents());
        assertEquals(5, state.getGameScore(0), 0);
        assertEquals(1, state.getCurrentPlayer());

        // the noble is no longer available to the other player
        giveCards(state, 1, DIAMOND, DIAMOND, SAPPHIRE, SAPPHIRE);
        assertActionsOfType(AttractNoble.class, state);
        assertIllegal(state, new AttractNoble(DIAMOND_NOBLE));
    }

    @Test
    public void nobleRequiresEnoughCards() {
        SplendorGameState state = stateWithNobles(NobleAcquisition.AS_ACTION, 2);
        giveCards(state, 0, DIAMOND, DIAMOND, SAPPHIRE);
        assertIllegal(state, new AttractNoble(DIAMOND_NOBLE));
        giveCards(state, 0, SAPPHIRE);
        assertActionsOfType(AttractNoble.class, state, new AttractNoble(DIAMOND_NOBLE));
    }

    @Test
    public void nobleRequiresEnoughColours() {
        SplendorGameState state = stateWithNobles(NobleAcquisition.AS_ACTION, 2);
        giveCards(state, 0, DIAMOND, DIAMOND, DIAMOND, DIAMOND);
        assertIllegal(state, new AttractNoble(DIAMOND_NOBLE));
        giveCards(state, 0, SAPPHIRE);
        assertActionsOfType(AttractNoble.class, state, new AttractNoble(DIAMOND_NOBLE));
    }

    @Test
    public void nobleRequiresEnoughCardsOfItsFocus() {
        SplendorGameState state = stateWithNobles(NobleAcquisition.AS_ACTION, 2);
        giveCards(state, 0, DIAMOND, SAPPHIRE, SAPPHIRE, EMERALD, EMERALD);
        assertIllegal(state, new AttractNoble(DIAMOND_NOBLE));
        giveCards(state, 0, DIAMOND);
        assertActionsOfType(AttractNoble.class, state, new AttractNoble(DIAMOND_NOBLE));
    }

    @Test
    public void playerAttractsNoMoreNoblesThanTheLimit() {
        SplendorGameState state = stateWithNobles(NobleAcquisition.AS_ACTION, 1);
        giveCards(state, 0, DIAMOND, DIAMOND, RUBY, RUBY);
        assertActionsOfType(AttractNoble.class, state, new AttractNoble(DIAMOND_NOBLE), new AttractNoble(RUBY_NOBLE));
        fm.next(state, new AttractNoble(RUBY_NOBLE));
        fm.next(state, take(DIAMOND, RUBY));
        assertActionsOfType(AttractNoble.class, state);
        assertIllegal(state, new AttractNoble(DIAMOND_NOBLE));
    }

    @Test
    public void firstEligibleNobleIsAttractedAtTheEndOfEachTurn() {
        SplendorGameState state = stateWithNobles(NobleAcquisition.AUTOMATIC_ONE, 3);
        giveCards(state, 0, RUBY, RUBY, ONYX, ONYX);
        giveCards(state, 1, ONYX, ONYX, SAPPHIRE, SAPPHIRE);
        assertIllegal(state, new AttractNoble(RUBY_NOBLE));
        assertActionsOfType(AttractNoble.class, state);

        fm.next(state, take(DIAMOND, RUBY));
        assertEquals(List.of(RUBY_NOBLE), state.getNobles(0).getComponents());
        assertEquals("only the player whose turn it was", 0, state.getNobles(1).getSize());
        fm.next(state, take(DIAMOND, RUBY));
        assertEquals(List.of(ONYX_NOBLE), state.getNobles(1).getComponents());
        assertEquals(List.of(DIAMOND_NOBLE), state.getAvailableNobles().getComponents());
    }

    @Test
    public void everyEligibleNobleIsAttractedUpToTheLimit() {
        for (int limit = 2; limit <= 3; limit++) {
            SplendorGameState state = stateWithNobles(NobleAcquisition.AUTOMATIC_ALL, limit);
            giveCards(state, 0, DIAMOND, DIAMOND, RUBY, RUBY, ONYX, ONYX);
            fm.next(state, take(DIAMOND, RUBY));
            // the latest is first
            assertEquals(limit == 2 ? List.of(RUBY_NOBLE, DIAMOND_NOBLE) : List.of(ONYX_NOBLE, RUBY_NOBLE, DIAMOND_NOBLE),
                    state.getNobles(0).getComponents());
        }
    }
}
