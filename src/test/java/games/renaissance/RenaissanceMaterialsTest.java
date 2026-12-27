package games.renaissance;

import core.actions.AbstractAction;
import core.actions.DoNothing;
import games.renaissance.RenaissanceParameters.Gathering;
import games.renaissance.actions.ExchangeMaterials;
import games.renaissance.actions.GatherMaterials;
import games.renaissance.components.Material;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static games.renaissance.RenaissanceTestUtils.*;
import static games.renaissance.components.Material.*;
import static org.junit.Assert.*;

/**
 * Gathering and exchanging in 2-player games, where the bank starts with 2 + 2 * 2 = 6 of each material.
 */
public class RenaissanceMaterialsTest {

    private static List<AbstractAction> singles() {
        List<AbstractAction> actions = new ArrayList<>();
        for (Material m : Material.values()) actions.add(gather(m));
        return actions;
    }

    private static List<AbstractAction> pairsOfDifferentMaterials() {
        List<AbstractAction> actions = new ArrayList<>();
        for (Material m : Material.values())
            for (Material n : Material.values())
                if (m.ordinal() < n.ordinal()) actions.add(gather(m, n));
        return actions;
    }

    private static List<AbstractAction> doubles() {
        List<AbstractAction> actions = new ArrayList<>();
        for (Material m : Material.values()) actions.add(gather(m, m));
        return actions;
    }

    private static List<AbstractAction> union(List<AbstractAction> first, List<AbstractAction> second) {
        List<AbstractAction> actions = new ArrayList<>(first);
        actions.addAll(second);
        return actions;
    }

    @Test
    public void playersGatherAsManyAsTheyCan() {
        RenaissanceGameState state = newStateWithoutWorkshops(2);
        assertActions(state, union(pairsOfDifferentMaterials(), doubles()));
        assertIllegal(state, gather(MARBLE));
        assertIllegal(state, gather(MARBLE, TIMBER, SILK));
        assertIllegal(state, gather());
        assertIllegal(state, new GatherMaterials(new int[]{2, 1, -1, 0, 0}));
    }

    @Test
    public void gatheredMaterialsComeFromTheBank() {
        RenaissanceGameState state = newState(2);
        fm.next(state, gather(TIMBER, SILK));
        assertArrayEquals(new int[]{0, 1, 0, 1, 0}, held(state, 0));
        assertArrayEquals(new int[]{6, 5, 6, 5, 6}, state.bank);
        assertEquals(1, state.getCurrentPlayer());

        fm.next(state, gather(SILK, SILK));
        assertArrayEquals(new int[]{0, 0, 0, 2, 0}, held(state, 1));
        assertArrayEquals(new int[]{6, 5, 6, 3, 6}, state.bank);
    }

    @Test
    public void gatheringIsLimitedForEachMaterial() {
        RenaissanceGameState state = newStateWithoutWorkshops(2, "maxSameMaterial", 1);
        assertActions(state, pairsOfDifferentMaterials());
        assertIllegal(state, gather(MARBLE, MARBLE));
    }

    @Test
    public void gatheringIsLimitedByCapacity() {
        // 7 of the 8 that a player may hold
        RenaissanceGameState state = newStateWithoutWorkshops(2, "exchangeEnabled", false);
        state.gainMaterial(0, MARBLE, 5);
        state.gainMaterial(0, TIMBER, 2);
        assertActions(state, singles());
        assertIllegal(state, gather(SILK, BRONZE));

        state.gainMaterial(0, TIMBER, 1);
        assertActions(state, List.of(new DoNothing()));
        assertIllegal(state, gather(SILK));
    }

    @Test
    public void creditsUseCapacity() {
        RenaissanceGameState state = newStateWithoutWorkshops(2, "exchangeEnabled", false, "creditSupply", 8);
        state.gainCredits(0, 7);
        assertActions(state, singles());
    }

    @Test
    public void gatheringIsLimitedByTheBank() {
        RenaissanceGameState state = newStateWithoutWorkshops(2);
        state.bank = new int[]{1, 0, 0, 2, 0};
        assertActions(state, List.of(gather(MARBLE, SILK), gather(SILK, SILK)));
        state.bank = new int[]{1, 0, 0, 0, 0};
        assertActions(state, List.of(gather(MARBLE)));
        state.bank = new int[5];
        assertActions(state, List.of(new DoNothing()));
    }

    @Test
    public void aMaterialIsRepeatedOnlyIfTheBankHasEnough() {
        RenaissanceGameState state = newStateWithoutWorkshops(2, "repeatBankMinimum", 6);
        assertActions(state, union(pairsOfDifferentMaterials(), doubles()));
        state.bank[SILK.ordinal()] = 5;
        List<AbstractAction> expected = union(pairsOfDifferentMaterials(), doubles());
        expected.remove(gather(SILK, SILK));
        assertActions(state, expected);
        assertIllegal(state, gather(SILK, SILK));
    }

    @Test
    public void playersMayGatherFewerUnderUpToLimit() {
        RenaissanceGameState state = newStateWithoutWorkshops(2, "gathering", Gathering.UP_TO_LIMIT);
        assertActions(state, union(singles(), union(pairsOfDifferentMaterials(), doubles())));
        assertIllegal(state, gather());
        fm.next(state, gather(PIGMENT));
        assertArrayEquals(new int[]{0, 0, 1, 0, 0}, held(state, 0));
    }

    @Test
    public void playersMayNotGatherFewerUnderExactLimit() {
        RenaissanceGameState state = newStateWithoutWorkshops(2, "gathering", Gathering.EXACT_LIMIT, "exchangeEnabled", false);
        state.gainMaterial(0, MARBLE, 6);
        assertActions(state, union(pairsOfDifferentMaterials(), doubles()).stream()
                .filter(a -> ((GatherMaterials) a).getAmount(MARBLE) == 0).toList());
        state.gainMaterial(0, TIMBER, 1);
        assertActions(state, List.of(new DoNothing()));
        assertIllegal(state, gather(SILK));
    }

    @Test
    public void playersExchangeOneMaterialForAnother() {
        RenaissanceGameState state = newState(2);
        state.gainMaterial(0, MARBLE, 3);
        state.gainMaterial(0, TIMBER, 1);
        state.gainMaterial(1, SILK, 6);
        // one Timber is not enough, and there is no Silk left in the bank
        assertActionsOfType(ExchangeMaterials.class, state, new ExchangeMaterials(MARBLE, TIMBER),
                new ExchangeMaterials(MARBLE, PIGMENT), new ExchangeMaterials(MARBLE, BRONZE));
        assertIllegal(state, new ExchangeMaterials(TIMBER, MARBLE));
        assertIllegal(state, new ExchangeMaterials(MARBLE, SILK));
        assertIllegal(state, new ExchangeMaterials(MARBLE, MARBLE));

        fm.next(state, new ExchangeMaterials(MARBLE, BRONZE));
        assertArrayEquals(new int[]{1, 1, 0, 0, 1}, held(state, 0));
        assertArrayEquals(new int[]{5, 5, 6, 0, 5}, state.bank);
        assertEquals(1, state.getCurrentPlayer());
    }

    @Test
    public void exchangesAreLimitedByCapacity() {
        // an exchange increases the number of materials held by 1
        RenaissanceGameState state = newState(2, "exchangeCost", 1, "exchangeGain", 2);
        state.gainMaterial(0, MARBLE, 6);
        state.gainMaterial(0, TIMBER, 1);
        assertTrue(fm.computeAvailableActions(state).contains(new ExchangeMaterials(MARBLE, SILK)));
        state.gainMaterial(0, TIMBER, 1);
        assertActionsOfType(ExchangeMaterials.class, state);
        assertIllegal(state, new ExchangeMaterials(MARBLE, SILK));
    }

    @Test
    public void exchangesMayBeDisabled() {
        RenaissanceGameState state = newState(2, "exchangeEnabled", false);
        state.gainMaterial(0, MARBLE, 4);
        assertActionsOfType(ExchangeMaterials.class, state);
        assertIllegal(state, new ExchangeMaterials(MARBLE, SILK));
    }
}
