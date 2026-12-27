package games.renaissance;

import games.renaissance.RenaissanceParameters.PatronAcquisition;
import games.renaissance.actions.PetitionPatron;
import games.renaissance.components.Material;
import games.renaissance.components.PatronCard;
import games.renaissance.components.RenaissanceTheme;
import org.junit.Test;

import java.util.List;

import static games.renaissance.RenaissanceTestUtils.*;
import static games.renaissance.components.Material.*;
import static org.junit.Assert.*;

/**
 * A patron requires 4 workshops from 2 guilds, with 2 from the guild that is its focus. The patrons of Marble, Silk
 * and Bronze are available, in that order.
 */
public class RenaissancePatronsTest {

    private static final PatronCard MARBLE_PATRON = patron(MARBLE), SILK_PATRON = patron(SILK), BRONZE_PATRON = patron(BRONZE);

    private static PatronCard patron(Material focus) {
        return new PatronCard(focus, RenaissanceTheme.RENAISSANCE);
    }

    private static RenaissanceGameState newState(PatronAcquisition acquisition, int limit) {
        RenaissanceGameState state = RenaissanceTestUtils.newState(2, "patronAcquisition", acquisition,
                "patronRequiredWorkshops", 4, "patronRequiredGuilds", 2, "patronFocusWorkshops", 2, "patronLimit", limit);
        state.getAvailablePatrons().setComponents(List.of(MARBLE_PATRON, SILK_PATRON, BRONZE_PATRON));
        return state;
    }

    @Test
    public void petitionAttractsAPatronForPrestige() {
        RenaissanceGameState state = newState(PatronAcquisition.PETITION, 2);
        giveWorkshops(state, 0, MARBLE, MARBLE, TIMBER, SILK);
        assertActionsOfType(PetitionPatron.class, state, new PetitionPatron(MARBLE_PATRON));
        assertIllegal(state, new PetitionPatron(SILK_PATRON));

        fm.next(state, new PetitionPatron(MARBLE_PATRON));
        assertEquals(List.of(MARBLE_PATRON), state.getPatrons(0).getComponents());
        assertEquals(List.of(SILK_PATRON, BRONZE_PATRON), state.getAvailablePatrons().getComponents());
        assertEquals(5, state.getGameScore(0), 0);
        assertEquals(1, state.getCurrentPlayer());

        // the patron is no longer available to the other player
        giveWorkshops(state, 1, MARBLE, MARBLE, TIMBER, TIMBER);
        assertActionsOfType(PetitionPatron.class, state);
        assertIllegal(state, new PetitionPatron(MARBLE_PATRON));
    }

    @Test
    public void patronRequiresEnoughWorkshops() {
        RenaissanceGameState state = newState(PatronAcquisition.PETITION, 2);
        giveWorkshops(state, 0, MARBLE, MARBLE, TIMBER);
        assertIllegal(state, new PetitionPatron(MARBLE_PATRON));
        giveWorkshops(state, 0, TIMBER);
        assertActionsOfType(PetitionPatron.class, state, new PetitionPatron(MARBLE_PATRON));
    }

    @Test
    public void patronRequiresEnoughGuilds() {
        RenaissanceGameState state = newState(PatronAcquisition.PETITION, 2);
        giveWorkshops(state, 0, MARBLE, MARBLE, MARBLE, MARBLE);
        assertIllegal(state, new PetitionPatron(MARBLE_PATRON));
        giveWorkshops(state, 0, TIMBER);
        assertActionsOfType(PetitionPatron.class, state, new PetitionPatron(MARBLE_PATRON));
    }

    @Test
    public void patronRequiresEnoughWorkshopsOfItsFocus() {
        RenaissanceGameState state = newState(PatronAcquisition.PETITION, 2);
        giveWorkshops(state, 0, MARBLE, TIMBER, TIMBER, PIGMENT, PIGMENT);
        assertIllegal(state, new PetitionPatron(MARBLE_PATRON));
        giveWorkshops(state, 0, MARBLE);
        assertActionsOfType(PetitionPatron.class, state, new PetitionPatron(MARBLE_PATRON));
    }

    @Test
    public void playerAttractsNoMorePatronsThanTheLimit() {
        RenaissanceGameState state = newState(PatronAcquisition.PETITION, 1);
        giveWorkshops(state, 0, MARBLE, MARBLE, SILK, SILK);
        assertActionsOfType(PetitionPatron.class, state, new PetitionPatron(MARBLE_PATRON), new PetitionPatron(SILK_PATRON));
        fm.next(state, new PetitionPatron(SILK_PATRON));
        fm.next(state, gather(MARBLE, SILK));
        assertActionsOfType(PetitionPatron.class, state);
        assertIllegal(state, new PetitionPatron(MARBLE_PATRON));
    }

    @Test
    public void firstEligiblePatronIsAttractedAtTheEndOfEachTurn() {
        RenaissanceGameState state = newState(PatronAcquisition.AUTOMATIC_ONE, 3);
        giveWorkshops(state, 0, SILK, SILK, BRONZE, BRONZE);
        giveWorkshops(state, 1, BRONZE, BRONZE, TIMBER, TIMBER);
        assertIllegal(state, new PetitionPatron(SILK_PATRON));
        assertActionsOfType(PetitionPatron.class, state);

        fm.next(state, gather(MARBLE, SILK));
        assertEquals(List.of(SILK_PATRON), state.getPatrons(0).getComponents());
        assertEquals("only the player whose turn it was", 0, state.getPatrons(1).getSize());
        fm.next(state, gather(MARBLE, SILK));
        assertEquals(List.of(BRONZE_PATRON), state.getPatrons(1).getComponents());
        assertEquals(List.of(MARBLE_PATRON), state.getAvailablePatrons().getComponents());
    }

    @Test
    public void everyEligiblePatronIsAttractedUpToTheLimit() {
        for (int limit = 2; limit <= 3; limit++) {
            RenaissanceGameState state = newState(PatronAcquisition.AUTOMATIC_ALL, limit);
            giveWorkshops(state, 0, MARBLE, MARBLE, SILK, SILK, BRONZE, BRONZE);
            fm.next(state, gather(MARBLE, SILK));
            // the latest is first
            assertEquals(limit == 2 ? List.of(SILK_PATRON, MARBLE_PATRON) : List.of(BRONZE_PATRON, SILK_PATRON, MARBLE_PATRON),
                    state.getPatrons(0).getComponents());
        }
    }
}
