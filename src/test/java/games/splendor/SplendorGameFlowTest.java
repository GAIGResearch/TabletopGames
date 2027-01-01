package games.splendor;

import core.AbstractForwardModel;
import core.AbstractPlayer;
import core.CoreConstants.GameResult;
import core.Game;
import core.actions.AbstractAction;
import evaluation.optimisation.TunableParameters;
import games.GameType;
import games.splendor.SplendorParameters.TieBreak;
import games.splendor.actions.BuyCard;
import games.splendor.actions.ExchangeGems;
import games.splendor.actions.ReserveCard;
import games.splendor.components.Gem;
import games.splendor.components.DevelopmentCard;
import gui.RulesPages;
import org.junit.Test;
import players.simple.RandomPlayer;

import java.util.*;

import static core.CoreConstants.GameResult.*;
import static games.splendor.SplendorTestUtils.*;
import static games.splendor.components.Gem.*;
import static org.junit.Assert.*;

public class SplendorGameFlowTest {

    private static Game newGame(int nPlayers, long seed, SplendorParameters params) {
        Game game = GameType.Splendor.createGameInstance(nPlayers, seed, params);
        List<AbstractPlayer> players = new ArrayList<>();
        for (int p = 0; p < nPlayers; p++) players.add(new RandomPlayer(new Random(seed + p)));
        game.reset(players);
        return game;
    }

    private static void assertResults(SplendorGameState state, GameResult... expected) {
        assertEquals(GAME_END, state.getGameStatus());
        assertArrayEquals(expected, state.getPlayerResults());
    }

    @Test
    public void playersTakeReserveExchangeAndBuyInTurn() {
        Game game = newGame(3, 42, exchangeParams());
        SplendorGameState state = (SplendorGameState) game.getGameState();
        AbstractForwardModel fm = game.getForwardModel();
        // the supply starts with 8 of each gem
        DevelopmentCard cheap = card(1, RUBY, 2, 2, 1), dear = card(2, ONYX, 4, 0, 0, 0, 3);
        state.getMarket(1).setComponents(List.of(cheap, dear));

        fm.next(state, take(DIAMOND, DIAMOND));
        fm.next(state, take(RUBY, ONYX));
        fm.next(state, take(SAPPHIRE, SAPPHIRE));
        assertEquals(1, state.getRoundCounter());
        assertEquals(0, state.getCurrentPlayer());

        fm.next(state, take(DIAMOND, SAPPHIRE));
        fm.next(state, new ReserveCard(dear));
        fm.next(state, new ExchangeGems(SAPPHIRE, RUBY));
        assertEquals(2, state.getRoundCounter());
        assertArrayEquals(new int[]{5, 7, 8, 6, 8}, state.supply);

        fm.next(state, new BuyCard(cheap));
        assertArrayEquals(new int[]{1, 0, 0, 0, 0}, held(state, 0));
        assertEquals(1, state.getCurrentPlayer());
        fm.next(state, take(RUBY, RUBY));
        fm.next(state, take(RUBY, ONYX));
        fm.next(state, take(EMERALD, EMERALD));
        fm.next(state, new BuyCard(dear));
        assertArrayEquals(new int[5], held(state, 1));
        assertArrayEquals(new int[]{7, 8, 6, 6, 7}, state.supply);
        assertEquals(2, state.getGameScore(0), 0);
        assertEquals(4, state.getGameScore(1), 0);
        assertEquals(0, state.getGameScore(2), 0);
        assertEquals(2, state.getCurrentPlayer());
        assertTrue(state.isNotTerminal());
    }

    @Test
    public void roundIsFinishedAfterAPlayerReachesTheTarget() {
        SplendorGameState state = newExchangeState(3, "targetPrestige", 5);
        state.getMarket(1).setComponents(List.of(card(1, RUBY, 5), card(2, RUBY, 4), card(3, RUBY, 6)));
        fm.next(state, new BuyCard(card(1, RUBY, 5)));
        assertTrue(state.isNotTerminal());
        fm.next(state, new BuyCard(card(2, RUBY, 4)));
        assertTrue(state.isNotTerminal());
        fm.next(state, new BuyCard(card(3, RUBY, 6)));
        assertResults(state, LOSE_GAME, LOSE_GAME, WIN_GAME);
        assertEquals(2, state.getOrdinalPosition(0));
        assertEquals(3, state.getOrdinalPosition(1));
        assertTrue(fm.computeAvailableActions(state).isEmpty());
    }

    @Test
    public void gameEndsWhenTheTargetIsReachedExactly() {
        SplendorGameState state = newExchangeState(2, "targetPrestige", 5);
        state.getMarket(1).setComponents(List.of(card(1, RUBY, 5)));
        fm.next(state, new BuyCard(card(1, RUBY, 5)));
        fm.next(state, take(DIAMOND, SAPPHIRE));
        assertResults(state, WIN_GAME, LOSE_GAME);
    }

    @Test
    public void gameContinuesIfNobodyReachesTheTarget() {
        SplendorGameState state = newExchangeState(2, "targetPrestige", 5);
        state.getMarket(1).setComponents(List.of(card(1, RUBY, 4), card(2, RUBY, 4)));
        fm.next(state, new BuyCard(card(1, RUBY, 4)));
        fm.next(state, new BuyCard(card(2, RUBY, 4)));
        assertTrue(state.isNotTerminal());
        assertEquals(0, state.getCurrentPlayer());
        // 4 of the 5 prestige needed
        assertEquals(0.8, state.getHeuristicScore(0), 1e-9);
    }

    @Test
    public void gameEndsAtTheRoundLimit() {
        SplendorGameState state = newExchangeState(2, "roundLimit", 2);
        for (int turn = 0; turn < 4; turn++) {
            assertTrue(state.isNotTerminal());
            fm.next(state, take(DIAMOND, SAPPHIRE));
        }
        assertResults(state, DRAW_GAME, DRAW_GAME);
    }

    @Test
    public void tiesAreDecidedByCardsOrColours() {
        for (TieBreak tieBreak : TieBreak.values()) {
            SplendorGameState state = newExchangeState(3, "roundLimit", 1, "tieBreak", tieBreak);
            // the same prestige for players 0 and 1, and more colours but less prestige for player 2
            state.getDevelopments(0).setComponents(List.of(card(1, RUBY, 1), card(2, RUBY, 1), card(3, RUBY, 1)));
            state.getDevelopments(1).setComponents(List.of(card(4, RUBY, 1), card(5, ONYX, 2)));
            state.getDevelopments(2).setComponents(List.of(card(6, RUBY, 0), card(7, ONYX, 1), card(8, SAPPHIRE, 1)));
            for (int p = 0; p < 3; p++) fm.next(state, take(DIAMOND, SAPPHIRE));
            // player 1 has fewer cards than player 0, and more colours
            if (tieBreak == TieBreak.NONE) {
                assertResults(state, DRAW_GAME, DRAW_GAME, LOSE_GAME);
                assertEquals(0.5, state.getHeuristicScore(0), 0);
                assertEquals(0, state.getHeuristicScore(2), 0);
            } else {
                assertResults(state, LOSE_GAME, WIN_GAME, LOSE_GAME);
            }
        }
    }

    // plays at random, checks the state after each action, and returns the final status
    private static GameResult playToTheEnd(SplendorParameters params, int nPlayers, long seed) {
        SplendorGameState state = (SplendorGameState) newGame(nPlayers, seed, params).getGameState();
        Random rnd = new Random(seed);
        while (state.isNotTerminal()) {
            List<AbstractAction> actions = fm.computeAvailableActions(state);
            assertTrue(actions.size() <= 200); // the number of action buttons
            assertEquals("duplicated actions", actions.size(), new HashSet<>(actions).size());
            fm.next(state, actions.get(rnd.nextInt(actions.size())));
            assertNothingLost(state);
            for (int p = 0; p < nPlayers; p++)
                assertTrue(state.getHeuristicScore(p) >= 0 && state.getHeuristicScore(p) <= 1);
            if (state.getGamePhase() != SplendorPhase.RETURN_TOKENS)
                for (int p = 0; p < nPlayers; p++) assertTrue(state.isActionInProgress() || state.getTokenCount(p) <= params.tokenLimit);
        }
        if (state.getGameStatus() == TIMEOUT) {
            assertEquals(SplendorParameters.NO_LIMIT, params.roundLimit);
            return TIMEOUT;
        }
        double best = -1;
        for (int p = 0; p < nPlayers; p++) {
            double score = state.getNobles(p).getSize() * params.noblePrestige;
            for (DevelopmentCard card : state.getDevelopments(p).getComponents()) score += card.prestige;
            assertEquals(score, state.getGameScore(p), 0);
            best = Math.max(best, score);
        }
        for (int p = 0; p < nPlayers; p++)
            if (state.getPlayerResults()[p] != LOSE_GAME) assertEquals(best, state.getGameScore(p), 0);
        assertTrue(best >= params.targetPrestige || state.getRoundCounter() == params.roundLimit);
        return state.getGameStatus();
    }

    @Test
    public void randomGamesFinishWithNothingLost() {
        for (int seed = 0; seed < 30; seed++) assertEquals(GAME_END, playToTheEnd(params(), 2 + seed % 3, seed));
    }

    @Test
    public void randomParameterValuesArePlayableAndHaveRules() {
        for (int seed = 0; seed < 100; seed++) {
            SplendorParameters params = params();
            params.setRandomSeed(seed);
            params.randomize();
            assertEquals(2, RulesPages.load(GameType.Splendor, params).size());
            // some combinations can reach a position where nobody can act, and so time out
            playToTheEnd(params, 2 + seed % 3, seed);
        }
    }

    @Test
    public void variantFilesArePlayable() {
        for (String variant : List.of("exchange", "bakery", "horticulture", "textiles")) {
            SplendorParameters params = params();
            TunableParameters.loadFromJSONFile(params, "data/splendor/variants/" + variant + ".json");
            for (int seed = 0; seed < 10; seed++) assertEquals(GAME_END, playToTheEnd(params, 2 + seed % 3, seed));
        }
    }
}
