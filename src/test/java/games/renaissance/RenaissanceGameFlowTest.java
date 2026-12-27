package games.renaissance;

import core.AbstractForwardModel;
import core.AbstractPlayer;
import core.CoreConstants.GameResult;
import core.Game;
import core.actions.AbstractAction;
import evaluation.optimisation.TunableParameters;
import games.GameType;
import games.renaissance.actions.BuyWorkshop;
import games.renaissance.actions.ExchangeMaterials;
import games.renaissance.actions.ReserveWorkshop;
import games.renaissance.components.Material;
import games.renaissance.components.WorkshopCard;
import gui.RulesPages;
import org.junit.Test;
import players.simple.RandomPlayer;

import java.util.*;

import static core.CoreConstants.GameResult.*;
import static games.renaissance.RenaissanceTestUtils.*;
import static games.renaissance.components.Material.*;
import static org.junit.Assert.*;

public class RenaissanceGameFlowTest {

    private static Game newGame(int nPlayers, long seed, RenaissanceParameters params) {
        Game game = GameType.Renaissance.createGameInstance(nPlayers, seed, params);
        List<AbstractPlayer> players = new ArrayList<>();
        for (int p = 0; p < nPlayers; p++) players.add(new RandomPlayer(new Random(seed + p)));
        game.reset(players);
        return game;
    }

    private static void assertResults(RenaissanceGameState state, GameResult... expected) {
        assertEquals(GAME_END, state.getGameStatus());
        assertArrayEquals(expected, state.getPlayerResults());
    }

    @Test
    public void playersGatherReserveExchangeAndBuyInTurn() {
        Game game = newGame(3, 42, params());
        RenaissanceGameState state = (RenaissanceGameState) game.getGameState();
        AbstractForwardModel fm = game.getForwardModel();
        // the bank starts with 2 + 2 * 3 = 8 of each material
        WorkshopCard cheap = workshop(1, SILK, 2, 2, 1), dear = workshop(2, BRONZE, 4, 0, 0, 0, 3);
        state.getMarket(1).setComponents(List.of(cheap, dear));

        fm.next(state, gather(MARBLE, MARBLE));
        fm.next(state, gather(SILK, BRONZE));
        fm.next(state, gather(TIMBER, TIMBER));
        assertEquals(1, state.getRoundCounter());
        assertEquals(0, state.getCurrentPlayer());

        fm.next(state, gather(MARBLE, TIMBER));
        fm.next(state, new ReserveWorkshop(dear));
        fm.next(state, new ExchangeMaterials(TIMBER, SILK));
        assertEquals(2, state.getRoundCounter());
        assertArrayEquals(new int[]{5, 7, 8, 6, 8}, state.bank);

        fm.next(state, new BuyWorkshop(cheap));
        assertArrayEquals(new int[]{1, 0, 0, 0, 0}, held(state, 0));
        assertEquals(1, state.getCurrentPlayer());
        fm.next(state, gather(SILK, SILK));
        fm.next(state, gather(SILK, BRONZE));
        fm.next(state, gather(PIGMENT, PIGMENT));
        fm.next(state, new BuyWorkshop(dear));
        assertArrayEquals(new int[5], held(state, 1));
        assertArrayEquals(new int[]{7, 8, 6, 6, 7}, state.bank);
        assertEquals(2, state.getGameScore(0), 0);
        assertEquals(4, state.getGameScore(1), 0);
        assertEquals(0, state.getGameScore(2), 0);
        assertEquals(2, state.getCurrentPlayer());
        assertTrue(state.isNotTerminal());
    }

    @Test
    public void roundIsFinishedAfterAPlayerReachesTheTarget() {
        RenaissanceGameState state = newState(3, "targetPrestige", 5);
        state.getMarket(1).setComponents(List.of(workshop(1, SILK, 5), workshop(2, SILK, 4), workshop(3, SILK, 6)));
        fm.next(state, new BuyWorkshop(workshop(1, SILK, 5)));
        assertTrue(state.isNotTerminal());
        fm.next(state, new BuyWorkshop(workshop(2, SILK, 4)));
        assertTrue(state.isNotTerminal());
        fm.next(state, new BuyWorkshop(workshop(3, SILK, 6)));
        assertResults(state, LOSE_GAME, LOSE_GAME, WIN_GAME);
        assertEquals(2, state.getOrdinalPosition(0));
        assertEquals(3, state.getOrdinalPosition(1));
        assertTrue(fm.computeAvailableActions(state).isEmpty());
    }

    @Test
    public void gameEndsWhenTheTargetIsReachedExactly() {
        RenaissanceGameState state = newState(2, "targetPrestige", 5);
        state.getMarket(1).setComponents(List.of(workshop(1, SILK, 5)));
        fm.next(state, new BuyWorkshop(workshop(1, SILK, 5)));
        fm.next(state, gather(MARBLE, TIMBER));
        assertResults(state, WIN_GAME, LOSE_GAME);
    }

    @Test
    public void gameContinuesIfNobodyReachesTheTarget() {
        RenaissanceGameState state = newState(2, "targetPrestige", 5);
        state.getMarket(1).setComponents(List.of(workshop(1, SILK, 4), workshop(2, SILK, 4)));
        fm.next(state, new BuyWorkshop(workshop(1, SILK, 4)));
        fm.next(state, new BuyWorkshop(workshop(2, SILK, 4)));
        assertTrue(state.isNotTerminal());
        assertEquals(0, state.getCurrentPlayer());
        // 4 of the 5 prestige needed
        assertEquals(0.8, state.getHeuristicScore(0), 1e-9);
    }

    @Test
    public void gameEndsAtTheRoundLimit() {
        RenaissanceGameState state = newState(2, "roundLimit", 2);
        for (int turn = 0; turn < 4; turn++) {
            assertTrue(state.isNotTerminal());
            fm.next(state, gather(MARBLE, TIMBER));
        }
        assertResults(state, DRAW_GAME, DRAW_GAME);
    }

    @Test
    public void playerWithMoreGuildsWinsATie() {
        for (boolean tieBreak : List.of(true, false)) {
            RenaissanceGameState state = newState(3, "roundLimit", 1, "tieBreakByGuilds", tieBreak);
            // the same prestige for players 0 and 1, and more guilds but less prestige for player 2
            state.getWorkshops(0).setComponents(List.of(workshop(1, SILK, 1), workshop(2, SILK, 1), workshop(3, SILK, 1)));
            state.getWorkshops(1).setComponents(List.of(workshop(4, SILK, 1), workshop(5, BRONZE, 2)));
            state.getWorkshops(2).setComponents(List.of(workshop(6, SILK, 0), workshop(7, BRONZE, 1), workshop(8, TIMBER, 1)));
            for (int p = 0; p < 3; p++) fm.next(state, gather(MARBLE, TIMBER));
            if (tieBreak) assertResults(state, LOSE_GAME, WIN_GAME, LOSE_GAME);
            else assertResults(state, DRAW_GAME, DRAW_GAME, LOSE_GAME);
        }
    }

    // plays at random, and checks the state after each action
    private static void playToTheEnd(RenaissanceParameters params, int nPlayers, long seed) {
        RenaissanceGameState state = (RenaissanceGameState) newGame(nPlayers, seed, params).getGameState();
        Random rnd = new Random(seed);
        int turns = 0;
        while (state.isNotTerminal()) {
            List<AbstractAction> actions = fm.computeAvailableActions(state);
            assertTrue(actions.size() <= 200); // the number of action buttons
            assertEquals("duplicated actions", actions.size(), new HashSet<>(actions).size());
            fm.next(state, actions.get(rnd.nextInt(actions.size())));
            assertNothingLost(state);
            assertTrue(++turns <= params.roundLimit * nPlayers);
        }
        double best = -1;
        for (int p = 0; p < nPlayers; p++) {
            double score = state.getPatrons(p).getSize() * params.patronPrestige;
            for (WorkshopCard card : state.getWorkshops(p).getComponents()) score += card.prestige;
            assertEquals(score, state.getGameScore(p), 0);
            best = Math.max(best, score);
        }
        for (int p = 0; p < nPlayers; p++)
            if (state.getPlayerResults()[p] != LOSE_GAME) assertEquals(best, state.getGameScore(p), 0);
        assertTrue(best >= params.targetPrestige || turns == params.roundLimit * nPlayers);
    }

    @Test
    public void randomGamesFinishWithNothingLost() {
        for (int seed = 0; seed < 30; seed++) playToTheEnd(params(), 2 + seed % 3, seed);
    }

    @Test
    public void randomParameterValuesArePlayableAndHaveRules() {
        for (int seed = 0; seed < 100; seed++) {
            RenaissanceParameters params = params();
            params.setRandomSeed(seed);
            params.randomize();
            assertEquals(2, RulesPages.load(GameType.Renaissance, params).size());
            playToTheEnd(params, 2 + seed % 3, seed);
        }
    }

    @Test
    public void variantFilesArePlayable() {
        for (String variant : List.of("bakery", "horticulture", "textiles")) {
            RenaissanceParameters params = params();
            TunableParameters.loadFromJSONFile(params, "data/renaissance/variants/" + variant + ".json");
            assertEquals(variant.toUpperCase(), params.theme.name());
            for (int seed = 0; seed < 10; seed++) playToTheEnd(params, 2 + seed % 3, seed);
        }
    }
}
