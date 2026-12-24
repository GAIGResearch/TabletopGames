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
        int credits = state.getBankCredits();
        for (int p = 0; p < state.getNPlayers(); p++) {
            for (WorkshopCard card : state.getWorkshops(p).getComponents()) assertTrue(workshopIds.add(card.getCatalogueId()));
            for (WorkshopCard card : state.getReservations(p).getComponents()) assertTrue(workshopIds.add(card.getCatalogueId()));
            if (params.privateReservations()) for (int tier = 1; tier <= 3; tier++) {
                for (WorkshopCard card : state.getPrivateReservations(p, tier).getComponents()) assertTrue(workshopIds.add(card.getCatalogueId()));
            }
            credits += state.getCredits(p);
            assertTrue(state.getCredits(p) >= 0);
            nobles += state.getPatrons(p).getSize();
        }
        assertEquals(5 * (params.apprenticeCards + params.artisanCards + params.masterCards), workshopIds.size());
        assertEquals(params.nobleCount, nobles);
        assertEquals(params.creditSupply, credits);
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
    @Test public void gatheringPoliciesAndRepeatStockAreConsistent() {
        RenaissanceParameters params = new RenaissanceParameters();
        params.setParameterValue("gathering", RenaissanceParameters.Gathering.UP_TO_LIMIT);
        params.setParameterValue("repeatStockMinimum", 7);
        params.setParameterValue("exchangeEnabled", false);
        RenaissanceGameState state = state(params, 2, 15);
        assertEquals(15, fm.computeAvailableActions(state).size());
        GatherMaterials single = new GatherMaterials(new int[]{1, 0, 0, 0, 0});
        GatherMaterials pair = new GatherMaterials(new int[]{2, 0, 0, 0, 0});
        assertTrue(fm.computeAvailableActions(state).contains(single));
        assertFalse(fm.computeAvailableActions(state).contains(pair));
        assertThrows(IllegalArgumentException.class, () -> pair.execute(state));
        fm.next(state, single);
        assertConservation(state);

        params = new RenaissanceParameters();
        params.setParameterValue("gathering", RenaissanceParameters.Gathering.EXACT_LIMIT);
        RenaissanceGameState exact = state(params, 2, 15);
        exact.transferMaterial(0, Material.MARBLE, 6);
        exact.transferMaterial(0, Material.TIMBER, 1);
        assertFalse(fm.computeAvailableActions(exact).stream().anyMatch(a -> a instanceof GatherMaterials));
        assertThrows(IllegalArgumentException.class, () -> single.execute(exact));
    }

    @Test public void automaticPatronsRespectPerTurnAndPlayerLimits() {
        for (var acquisition : List.of(RenaissanceParameters.PatronAcquisition.AUTOMATIC_ONE,
                RenaissanceParameters.PatronAcquisition.AUTOMATIC_ALL)) {
            RenaissanceParameters params = new RenaissanceParameters();
            params.setParameterValue("patronAcquisition", acquisition);
            params.setParameterValue("nobleRequiredCards", 0);
            params.setParameterValue("nobleRequiredGuilds", 0);
            params.setParameterValue("nobleFocusCards", 0);
            RenaissanceGameState state = state(params, 2, 42);
            List<AbstractAction> actions = fm.computeAvailableActions(state);
            assertFalse(actions.stream().anyMatch(a -> a instanceof PetitionNoble));
            fm.next(state, actions.getFirst());
            assertEquals(acquisition == RenaissanceParameters.PatronAcquisition.AUTOMATIC_ONE ? 1 : 2,
                    state.getPatrons(0).getSize());
            assertEquals(1, state.getCurrentPlayer());
            assertConservation(state);
        }
    }

    @Test public void privateReservationsAreResampledAndCreditsPayShortfalls() {
        RenaissanceParameters params = new RenaissanceParameters();
        params.setParameterValue("reservationSource", RenaissanceParameters.ReservationSource.BOTH);
        params.setParameterValue("reservationFee", 0);
        params.setParameterValue("creditSupply", 8);
        params.setParameterValue("reservationCredit", 3);
        params.setParameterValue("theme", RenaissanceTheme.BAKERY);
        params.setRedeterminisationSeed(55L);
        RenaissanceGameState state = state(params, 2, 42);
        ReservePrivateWorkshop reserve = new ReservePrivateWorkshop(1, null);
        assertTrue(fm.computeAvailableActions(state).contains(reserve));
        fm.next(state, reserve);
        WorkshopCard privateCard = state.getPrivateReservations(0, 1).get(0);
        assertEquals(3, state.getCredits(0));
        assertEquals(5, state.getBankCredits());
        assertFalse(state.getUnknownComponentsIds(0).contains(privateCard.getComponentID()));
        assertTrue(state.getUnknownComponentsIds(1).contains(privateCard.getComponentID()));
        assertEquals(state, state.copy());
        assertEquals(state.hashCode(), state.copy().hashCode());
        Set<Integer> sampled = new HashSet<>();
        for (int i = 0; i < 8; i++) {
            RenaissanceGameState own = (RenaissanceGameState) state.copy(0);
            RenaissanceGameState opponent = (RenaissanceGameState) state.copy(1);
            assertEquals(privateCard, own.getPrivateReservations(0, 1).get(0));
            assertEquals(state.getMarket(1), opponent.getMarket(1));
            sampled.add(opponent.getPrivateReservations(0, 1).get(0).getCatalogueId());
            assertConservation(own);
            assertConservation(opponent);
        }
        assertTrue(sampled.size() > 1);
        fm.next(state, fm.computeAvailableActions(state).getFirst());
        int needed = Arrays.stream(state.payment(0, privateCard)).sum();
        if (needed > state.getCredits(0)) {
            Material material = Arrays.stream(Material.values()).filter(m -> privateCard.getCost(m) > 0).findFirst().orElseThrow();
            state.transferMaterial(0, material, needed - state.getCredits(0));
        }
        int required = state.creditsRequired(0, state.payment(0, privateCard));
        BuyWorkshop buy = new BuyWorkshop(privateCard.getCatalogueId());
        assertTrue(fm.computeAvailableActions(state).contains(buy));
        assertEquals("Buy " + privateCard.getComponentName(), buy.getString(state));
        fm.next(state, buy);
        assertEquals(3 - required, state.getCredits(0));
        assertEquals(0, state.reservationCount(0));
        assertEquals(privateCard, state.getWorkshops(0).get(0));
        assertConservation(state);
    }

    @Test public void themeDoesNotChangeCatalogueMechanics() {
        RenaissanceParameters standard = new RenaissanceParameters();
        RenaissanceParameters bakery = new RenaissanceParameters();
        bakery.setParameterValue("theme", RenaissanceTheme.BAKERY);
        var cards = RenaissanceCatalogue.workshops(standard, 1);
        var baked = RenaissanceCatalogue.workshops(bakery, 1);
        assertEquals(cards.size(), baked.size());
        for (int i = 0; i < cards.size(); i++) {
            WorkshopCard a = cards.get(i), b = baked.get(i);
            assertEquals(a.getCatalogueId(), b.getCatalogueId());
            assertEquals(a.getGuild(), b.getGuild());
            assertEquals(a.getPrestige(), b.getPrestige());
            assertNotEquals(a.getComponentName(), b.getComponentName());
            for (Material material : Material.values()) assertEquals(a.getCost(material), b.getCost(material));
        }
        var image = games.renaissance.graphics.RenaissanceCardGraphics.workshop(baked.getFirst(), bakery, null);
        assertEquals(360, image.getWidth());
        assertEquals(500, image.getHeight());
        assertNotEquals(image.getRGB(2, 30), image.getRGB(200, 200));
    }

    @Test public void mixedRuleVariantsConserveCardsCreditsAndMaterials() {
        Random rng = new Random(13);
        for (var recipeStyle : RenaissanceParameters.RecipeStyle.values()) {
            RenaissanceParameters params = new RenaissanceParameters();
            params.setParameterValue("reservationSource", RenaissanceParameters.ReservationSource.BOTH);
            params.setParameterValue("reservationFee", 1);
            params.setParameterValue("creditSupply", 8);
            params.setParameterValue("startingCredits", 1);
            params.setParameterValue("reservationCredit", 2);
            params.setParameterValue("recipeStyle", recipeStyle);
            params.setParameterValue("gathering", RenaissanceParameters.Gathering.UP_TO_LIMIT);
            params.setParameterValue("gatherLimit", 4);
            params.setParameterValue("maxSameMaterial", 4);
            params.setParameterValue("patronAcquisition", RenaissanceParameters.PatronAcquisition.AUTOMATIC_ALL);
            params.setParameterValue("roundLimit", 15);
            RenaissanceGameState state = state(params, 4, 19);
            while (state.isNotTerminal()) {
                List<AbstractAction> actions = fm.computeAvailableActions(state);
                assertTrue(actions.size() <= 200);
                fm.next(state, actions.get(rng.nextInt(actions.size())));
                assertConservation(state);
                assertConservation((RenaissanceGameState) state.copy(state.getCurrentPlayer()));
            }
        }
    }

    @Test public void privateOnlyReservationsPayChosenFeeAndInitialCreditsAreBounded() {
        RenaissanceParameters params = new RenaissanceParameters();
        params.setParameterValue("reservationSource", RenaissanceParameters.ReservationSource.PRIVATE_STOCK);
        params.setParameterValue("reservationLimit", 1);
        params.setParameterValue("reservationFee", 1);
        params.setParameterValue("startingCredits", 1);
        params.setParameterValue("creditSupply", 0);
        RenaissanceGameState state = state(params, 2, 42);
        assertEquals(0, state.getCredits(0));
        state.transferMaterial(0, Material.SILK, 1);
        int bank = state.getBank(Material.SILK);
        List<AbstractAction> actions = fm.computeAvailableActions(state);
        assertFalse(actions.stream().anyMatch(a -> a instanceof ReserveWorkshop));
        assertTrue(actions.contains(new ReservePrivateWorkshop(2, Material.SILK)));
        assertFalse(actions.contains(new ReservePrivateWorkshop(2, Material.BRONZE)));
        assertThrows(IllegalArgumentException.class, () -> new ReservePrivateWorkshop(2, Material.BRONZE).execute(state));
        fm.next(state, new ReservePrivateWorkshop(2, Material.SILK));
        assertEquals(bank + 1, state.getBank(Material.SILK));
        assertEquals(1, state.reservationCount(0));
        assertEquals(3, state.getMarket(2).getSize());
        assertEquals(1, state.getPrivateReservations(0, 2).getSize());
        assertConservation(state);
    }

    @Test public void customIllustrationIsRenderedInsideCard() {
        RenaissanceParameters params = new RenaissanceParameters();
        params.setParameterValue("theme", RenaissanceTheme.BAKERY);
        WorkshopCard card = RenaissanceCatalogue.workshops(params, 1).getFirst();
        java.awt.image.BufferedImage source = new java.awt.image.BufferedImage(32, 64, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g = source.createGraphics();
        g.setColor(java.awt.Color.MAGENTA);
        g.fillRect(0, 0, 32, 64);
        g.dispose();
        var image = games.renaissance.graphics.RenaissanceCardGraphics.workshop(card, params, source);
        assertEquals(java.awt.Color.MAGENTA.getRGB(), image.getRGB(180, 199));
        assertNotEquals(java.awt.Color.MAGENTA.getRGB(), image.getRGB(180, 350));
    }

}
