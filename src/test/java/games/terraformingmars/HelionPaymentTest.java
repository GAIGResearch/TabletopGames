package games.terraformingmars;

import core.Game;
import core.actions.AbstractAction;
import core.components.Deck;
import games.GameType;
import games.terraformingmars.actions.ModifyPlayerResource;
import games.terraformingmars.actions.PayForAction;
import games.terraformingmars.components.TMCard;
import games.terraformingmars.rules.Discount;
import games.terraformingmars.rules.requirements.TagsPlayedRequirement;
import org.junit.Before;
import org.junit.Test;
import players.simple.RandomPlayer;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.Random;

import static org.junit.Assert.*;

/**
 * Helion can pay megacredit costs with heat. Local Heat Trapping costs 1 MC, and also needs 5 heat when it is played.
 */
public class HelionPaymentTest {

    TMGameState state;
    TMForwardModel fm;
    TMCard trapping;
    int player;

    @Before
    public void setup() {
        Game game = GameType.TerraformingMars.createGameInstance(2, 42);
        game.reset(List.of(new RandomPlayer(), new RandomPlayer()));
        state = (TMGameState) game.getGameState();
        fm = (TMForwardModel) game.getForwardModel();
        TMCard helion = find(state.getCorpCards(), "Helion");
        trapping = find(state.getProjectCards(), "Local Heat Trapping");

        Random rnd = new Random(1);
        while (state.getGamePhase() != TMGameState.TMPhase.Actions || state.isActionInProgress()) {
            List<AbstractAction> actions = fm.computeAvailableActions(state);
            fm.next(state, actions.get(rnd.nextInt(actions.size())));
        }
        player = state.getCurrentPlayer();
        state.addResourceMappings(helion.resourceMappings, true);
        state.getPlayerHands()[player].clear();
        state.getPlayerHands()[player].add(trapping);
    }

    private TMCard find(Deck<TMCard> deck, String name) {
        List<TMCard> cards = new ArrayList<>(deck.getComponents());
        for (Deck<TMCard> choice : state.getPlayerCardChoice()) cards.addAll(choice.getComponents());
        return cards.stream().filter(c -> c.getComponentName().equals(name)).findFirst().orElseThrow();
    }

    private void setResources(int megaCredits, int heat) {
        state.getPlayerResources()[player].get(TMTypes.Resource.MegaCredit).setValue(megaCredits);
        state.getPlayerResources()[player].get(TMTypes.Resource.Heat).setValue(heat);
    }

    private int heat() {
        return state.getPlayerResources()[player].get(TMTypes.Resource.Heat).getValue();
    }

    private Optional<AbstractAction> playTrapping() {
        return fm.computeAvailableActions(state).stream()
                .filter(a -> a instanceof PayForAction p && p.getPlayCardID() == trapping.getComponentID())
                .findFirst();
    }

    private boolean trappingPlayed() {
        return state.getPlayedCards()[player].contains(trapping);
    }

    // The card spends 5 heat for a choice of benefits; the choice does not matter here
    private void chooseBenefit() {
        assertTrue(trappingPlayed());
        fm.next(state, fm.computeAvailableActions(state).get(0));
        assertFalse(state.isActionInProgress());
    }

    @Test
    public void cardIsNotOfferedWhenItsCostUsesTheHeatItNeeds() {
        setResources(0, 5);
        assertTrue(playTrapping().isEmpty());
    }

    @Test
    public void cardCanBePaidForWithSpareHeat() {
        setResources(0, 6);
        fm.next(state, playTrapping().orElseThrow());

        List<AbstractAction> payments = fm.computeAvailableActions(state);
        assertEquals(List.of(new ModifyPlayerResource(player, -1, TMTypes.Resource.Heat, false)), payments);
        fm.next(state, payments.get(0));
        chooseBenefit();
        assertEquals(0, heat());
    }

    @Test
    public void onlyMegaCreditsAreOfferedWhenAllTheHeatIsNeeded() {
        setResources(1, 5);
        fm.next(state, playTrapping().orElseThrow());

        while (!trappingPlayed()) {
            List<AbstractAction> payments = fm.computeAvailableActions(state);
            assertEquals(1, payments.size());
            fm.next(state, payments.get(0));
        }
        chooseBenefit();
        assertEquals(0, heat());
        assertEquals(0, state.getPlayerResources()[player].get(TMTypes.Resource.MegaCredit).getValue());
    }

    @Test
    public void discountedCardIsOfferedWhenAllTheHeatIsNeeded() {
        setResources(0, 5);
        TagsPlayedRequirement anyWithItsTag = new TagsPlayedRequirement(new TMTypes.Tag[]{trapping.tags[0]}, new int[]{1});
        state.addDiscountEffects(new LinkedList<>(List.of(new Discount(anyWithItsTag, 1))));

        fm.next(state, playTrapping().orElseThrow());
        chooseBenefit();
        assertEquals(0, heat());
    }

    @Test
    public void checkingWhatCanBePaidForLeavesResourcesUnchanged() {
        setResources(3, 7);
        fm.computeAvailableActions(state);
        assertEquals(7, heat());
        assertEquals(3, state.getPlayerResources()[player].get(TMTypes.Resource.MegaCredit).getValue());
    }
}
