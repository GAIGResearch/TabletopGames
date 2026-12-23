package games.renaissance;

import core.CoreConstants;
import core.Game;
import core.actions.AbstractAction;
import games.GameType;
import games.renaissance.actions.*;
import games.renaissance.components.Material;
import games.renaissance.components.NobleCard;
import games.renaissance.components.WorkshopCard;
import org.junit.Test;
import players.simple.RandomPlayer;

import java.util.*;

import static org.junit.Assert.*;

public class RenaissanceTest {
    private final RenaissanceForwardModel fm = new RenaissanceForwardModel();

    private RenaissanceGameState state(RenaissanceParameters params, int players, long seed) {
        params.setRandomSeed(seed);
        RenaissanceGameState state = new RenaissanceGameState(params, players);
        fm.setup(state);
        return state;
    }

    private void fund(RenaissanceGameState state, WorkshopCard card, int player) {
        int[] payment = state.payment(player, card);
        for (Material material : Material.values()) {
            int required = payment[material.ordinal()] - state.getMaterial(player, material);
            if (required > 0) state.transferMaterial(player, material, required);
        }
        assertTrue(state.canBuy(player, card, state.discounts(player)));
    }

    private void assertConservation(RenaissanceGameState state) {
        RenaissanceParameters params = state.getParams();
        for (Material material : Material.values()) {
            int total = state.getBank(material);
            assertTrue(total >= 0);
            for (int p = 0; p < state.getNPlayers(); p++) {
                assertTrue(state.getMaterial(p, material) >= 0);
                assertTrue(state.getMaterialTotal(p) <= params.materialCapacity);
                total += state.getMaterial(p, material);
            }
            assertEquals(params.supply(state.getNPlayers()), total);
        }
        Set<Integer> workshopIds = new HashSet<>();
        for (int tier = 1; tier <= 3; tier++) {
            for (WorkshopCard card : state.getDrawDeck(tier).getComponents()) assertTrue(workshopIds.add(card.getCatalogueId()));
            for (WorkshopCard card : state.getMarket(tier).getComponents()) assertTrue(workshopIds.add(card.getCatalogueId()));
        }
        int nobles = state.getNobles().getSize();
        for (int p = 0; p < state.getNPlayers(); p++) {
            for (WorkshopCard card : state.getWorkshops(p).getComponents()) assertTrue(workshopIds.add(card.getCatalogueId()));
            for (WorkshopCard card : state.getReservations(p).getComponents()) assertTrue(workshopIds.add(card.getCatalogueId()));
            nobles += state.getPatrons(p).getSize();
        }
        assertEquals(5 * (params.apprenticeCards + params.artisanCards + params.masterCards), workshopIds.size());
        assertEquals(params.nobleCount, nobles);
    }

    @Test public void setupAndGatherRespectTunableParameters() {
        RenaissanceParameters params = new RenaissanceParameters();
        RenaissanceGameState state = state(params, 2, 5);
        assertEquals(6, state.getBank(Material.MARBLE));
        assertEquals(3, state.getMarket(1).getSize());
        assertEquals(27, state.getDrawDeck(1).getSize());
        assertEquals(17, state.getDrawDeck(2).getSize());
        assertEquals(12, state.getDrawDeck(3).getSize());
        assertEquals(4, state.getNobles().getSize());
        List<AbstractAction> actions = fm.computeAvailableActions(state);
        assertEquals(15, actions.size());
        GatherMaterials take = new GatherMaterials(new int[]{2, 0, 0, 0, 0});
        assertTrue(actions.contains(take));
        assertThrows(IllegalArgumentException.class, () -> new GatherMaterials(new int[]{3, 0, 0, 0, 0}).execute(state));
        fm.next(state, take);
        assertEquals(2, state.getMaterial(0, Material.MARBLE));
        assertEquals(4, state.getBank(Material.MARBLE));
        assertEquals(1, state.getCurrentPlayer());
        assertConservation(state);

        params = new RenaissanceParameters();
        params.setParameterValue("gatherLimit", 3);
        params.setParameterValue("maxSameMaterial", 1);
        params.setParameterValue("marketSize", 2);
        params.setParameterValue("nobleCount", 0);
        RenaissanceGameState variant = state(params, 4, 5);
        assertEquals(10, fm.computeAvailableActions(variant).size());
        assertEquals(10, variant.getBank(Material.BRONZE));
        assertEquals(2, variant.getMarket(3).getSize());
        assertEquals(0, variant.getNobles().getSize());
        assertConservation(variant);
    }

    @Test public void reservationsPurchasesAndDiscounts() {
        RenaissanceParameters params = new RenaissanceParameters();
        params.setParameterValue("reservationLimit", 1);
        RenaissanceGameState state = state(params, 2, 42);
        WorkshopCard card = state.getMarket(1).get(0);
        state.transferMaterial(0, card.getGuild(), 1);
        int drawBefore = state.getDrawDeck(1).getSize();
        int bankBefore = state.getBank(card.getGuild());
        ReserveWorkshop reserve = new ReserveWorkshop(card.getCatalogueId());
        assertTrue(fm.computeAvailableActions(state).contains(reserve));
        fm.next(state, reserve);
        assertEquals(bankBefore + 1, state.getBank(card.getGuild()));
        assertEquals(drawBefore - 1, state.getDrawDeck(1).getSize());
        assertEquals(card, state.getReservations(0).get(0));
        assertEquals(3, state.getMarket(1).getSize());
        fm.next(state, fm.computeAvailableActions(state).getFirst());
        assertTrue(fm.computeAvailableActions(state).stream().noneMatch(a -> a instanceof ReserveWorkshop));
        fund(state, card, 0);
        drawBefore = state.getDrawDeck(1).getSize();
        BuyWorkshop buy = new BuyWorkshop(card.getCatalogueId());
        assertTrue(fm.computeAvailableActions(state).contains(buy));
        fm.next(state, buy);
        assertEquals(0, state.getReservations(0).getSize());
        assertEquals(card, state.getWorkshops(0).get(0));
        assertEquals(drawBefore, state.getDrawDeck(1).getSize());
        assertEquals(card.getPrestige(), state.getGameScore(0), 0);
        assertEquals(card.getDiscount(), state.discounts(0)[card.getGuild().ordinal()]);
        fm.next(state, fm.computeAvailableActions(state).getFirst());
        WorkshopCard second = state.getMarket(1).getComponents().stream()
                .filter(c -> c.getCost(card.getGuild()) > 0).findFirst().orElseThrow();
        int expected = Math.max(0, second.getCost(card.getGuild()) - card.getDiscount());
        assertEquals(expected, state.payment(0, second)[card.getGuild().ordinal()]);
        fund(state, second, 0);
        int bankBeforeSecond = state.getBank(card.getGuild());
        fm.next(state, new BuyWorkshop(second.getCatalogueId()));
        assertEquals(bankBeforeSecond + expected, state.getBank(card.getGuild()));
        assertEquals(card.getPrestige() + second.getPrestige(), state.getGameScore(0), 0);
        assertConservation(state);
    }

    private void installWorkshop(RenaissanceGameState state, Material guild) {
        WorkshopCard card = state.getDrawDeck(1).getComponents().stream().filter(c -> c.getGuild() == guild).findFirst().orElseThrow();
        state.getDrawDeck(1).remove(card);
        state.getWorkshops(0).add(card);
    }

    @Test public void petitionUsesCardCountsAndExplicitTurn() {
        RenaissanceParameters params = new RenaissanceParameters();
        params.setParameterValue("nobleRequiredCards", 3);
        params.setParameterValue("nobleRequiredGuilds", 2);
        params.setParameterValue("nobleFocusCards", 2);
        params.setParameterValue("noblePrestige", 7);
        RenaissanceGameState state = state(params, 2, 42);
        NobleCard noble = state.getNobles().get(0);
        Material focus = noble.getFocus();
        Material other = Material.values()[(focus.ordinal() + 1) % Material.values().length];
        PetitionNoble petition = new PetitionNoble(focus);
        installWorkshop(state, focus);
        installWorkshop(state, focus);
        assertFalse(fm.computeAvailableActions(state).contains(petition));
        installWorkshop(state, focus);
        assertFalse(fm.computeAvailableActions(state).contains(petition));
        installWorkshop(state, other);
        assertTrue(fm.computeAvailableActions(state).contains(petition));
        double before = state.getGameScore(0);
        fm.next(state, petition);
        assertEquals(before + 7, state.getGameScore(0), 0);
        assertEquals(noble, state.getPatrons(0).get(0));
        assertNull(state.findNoble(focus));
        assertEquals(1, state.getCurrentPlayer());
        assertConservation(state);
    }

    @Test public void exchangeAndRoundEnd() {
        RenaissanceParameters params = new RenaissanceParameters();
        params.setParameterValue("targetPrestige", 1);
        RenaissanceGameState state = state(params, 2, 42);
        WorkshopCard card = state.getMarket(1).get(0);
        fund(state, card, 0);
        fm.next(state, new BuyWorkshop(card.getCatalogueId()));
        assertTrue(state.isNotTerminal());
        state.transferMaterial(1, Material.MARBLE, 2);
        ExchangeMaterials exchange = new ExchangeMaterials(Material.MARBLE, Material.SILK);
        assertTrue(fm.computeAvailableActions(state).contains(exchange));
        fm.next(state, exchange);
        assertEquals(0, state.getMaterial(1, Material.MARBLE));
        assertEquals(1, state.getMaterial(1, Material.SILK));
        assertFalse(state.isNotTerminal());
        assertEquals(CoreConstants.GameResult.WIN_GAME, state.getPlayerResults()[0]);
        assertEquals(1, state.getRoundCounter());
        assertConservation(state);
    }

    @Test public void copiesPreservePublicInformationAndResampleFutureDecks() {
        RenaissanceParameters params = new RenaissanceParameters();
        params.setRedeterminisationSeed(123);
        RenaissanceGameState state = state(params, 2, 42);
        RenaissanceGameState copy = (RenaissanceGameState) state.copy();
        Set<Integer> publicCards = new HashSet<>();
        for (int tier = 1; tier <= 3; tier++) {
            for (WorkshopCard card : state.getMarket(tier).getComponents()) publicCards.add(card.getComponentID());
        }
        List<Integer> unknown = state.getUnknownComponentsIds(0);
        assertEquals(27 + 17 + 12, unknown.size());
        assertTrue(Collections.disjoint(publicCards, unknown));
        assertEquals(state, copy);
        assertEquals(state.hashCode(), copy.hashCode());
        Set<List<Integer>> deals = new HashSet<>();
        for (int i = 0; i < 5; i++) {
            RenaissanceGameState view = (RenaissanceGameState) state.copy(0);
            assertEquals(state.getMarket(1), view.getMarket(1));
            assertEquals(state.getNobles(), view.getNobles());
            assertEquals(state.getParams(), view.getParams());
            assertNotEquals(state.getParams().getRandomSeed(), view.getParams().getRandomSeed());
            assertConservation(view);
            deals.add(view.getDrawDeck(1).getComponents().stream().map(WorkshopCard::getCatalogueId).toList());
        }
        assertTrue(deals.size() > 1);
        fm.next(copy, fm.computeAvailableActions(copy).getFirst());
        assertEquals(0, state.getGameTick());
        assertEquals(0, state.getMaterialTotal(0));
        assertConservation(copy);
    }

    @Test public void perspectiveCopiesPreserveTimingAndRoundLimits() {
        RenaissanceParameters params = new RenaissanceParameters();
        params.setParameterValue("roundLimit", 8);
        params.setMaxRounds(6);
        params.setThinkingTimeMins(42);
        params.setTimeoutRounds(10);
        RenaissanceGameState original = state(params, 2, 7);
        RenaissanceGameState view = (RenaissanceGameState) original.copy(0);
        assertEquals(6, view.getParams().getMaxRounds());
        assertEquals(10, view.getParams().getTimeoutRounds());
        assertEquals(42, view.getParams().getThinkingTimeMins());
        assertEquals(params, view.getParams());
        assertEquals(params.hashCode(), view.getParams().hashCode());
        view.getParams().setParameterValue("marketSize", 5);
        assertEquals(3, original.getParams().marketSize);
    }

    @Test public void invalidActionsFailWithoutChangingState() {
        RenaissanceGameState state = state(new RenaissanceParameters(), 2, 42);
        RenaissanceGameState before = (RenaissanceGameState) state.copy();
        WorkshopCard card = state.getMarket(1).get(0);
        NobleCard noble = state.getNobles().get(0);
        assertThrows(IllegalArgumentException.class, () -> new BuyWorkshop(card.getCatalogueId()).execute(state));
        assertThrows(IllegalArgumentException.class, () -> new ReserveWorkshop(card.getCatalogueId()).execute(state));
        assertThrows(IllegalArgumentException.class, () -> new ExchangeMaterials(Material.SILK, Material.BRONZE).execute(state));
        assertThrows(IllegalArgumentException.class, () -> new PetitionNoble(noble.getFocus()).execute(state));
        assertEquals(before, state);
        assertEquals(before.hashCode(), state.hashCode());
    }

    @Test public void allNobleRequirementsAndLimitAreEnforced() {
        RenaissanceParameters params = new RenaissanceParameters();
        params.setParameterValue("nobleRequiredCards", 3);
        params.setParameterValue("nobleRequiredGuilds", 2);
        params.setParameterValue("nobleFocusCards", 2);
        params.setParameterValue("nobleLimit", 1);
        RenaissanceGameState state = state(params, 2, 42);
        NobleCard noble = state.getNobles().get(0);
        NobleCard second = state.getNobles().get(1);
        installWorkshop(state, noble.getFocus());
        installWorkshop(state, second.getFocus());
        installWorkshop(state, second.getFocus());
        assertFalse(state.canPetition(0, noble)); // total and diversity met, only one focus workshop
        installWorkshop(state, noble.getFocus());
        assertTrue(state.canPetition(0, noble));
        assertTrue(state.canPetition(0, second));
        fm.next(state, new PetitionNoble(noble.getFocus()));
        assertFalse(state.canPetition(0, second));
        assertConservation(state);
    }

    @Test public void roundLimitEndsTiedGame() {
        RenaissanceParameters params = new RenaissanceParameters();
        params.setParameterValue("roundLimit", 1);
        RenaissanceGameState state = state(params, 2, 42);
        fm.next(state, fm.computeAvailableActions(state).getFirst());
        assertTrue(state.isNotTerminal());
        fm.next(state, fm.computeAvailableActions(state).getFirst());
        assertFalse(state.isNotTerminal());
        assertEquals(CoreConstants.GameResult.DRAW_GAME, state.getPlayerResults()[0]);
        assertEquals(CoreConstants.GameResult.DRAW_GAME, state.getPlayerResults()[1]);
        assertEquals(1, state.getRoundCounter());
    }

    @Test public void excessiveCatalogueCountIsRejectedBeforeSetup() {
        RenaissanceParameters params = new RenaissanceParameters();
        params.setParameterValue("apprenticeCards", 10001);
        assertThrows(IllegalArgumentException.class, () -> state(params, 2, 42));
    }

    @Test public void randomGamesConserveAllCardsAndMaterialsAndEnd() {
        Random rng = new Random(7);
        for (int players = 2; players <= 4; players++) {
            RenaissanceParameters params = new RenaissanceParameters();
            params.setParameterValue("roundLimit", 12);
            RenaissanceGameState state = state(params, players, players);
            while (state.isNotTerminal()) {
                List<AbstractAction> actions = fm.computeAvailableActions(state);
                fm.next(state, actions.get(rng.nextInt(actions.size())));
                assertConservation(state);
                assertTrue(state.getGameTick() <= 12 * players);
            }
        }
        Game game = GameType.Renaissance.createGameInstance(2, 42);
        game.reset(List.of(new RandomPlayer(), new RandomPlayer()));
        game.run();
        assertFalse(game.getGameState().isNotTerminal());
    }
}
