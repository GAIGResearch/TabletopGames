package games.splendor;

import core.AbstractGameState;
import core.CoreConstants.DefaultGamePhase;
import core.StandardForwardModel;
import core.actions.AbstractAction;
import core.actions.DoNothing;
import core.components.Deck;
import games.splendor.SplendorParameters.GemTaking;
import games.splendor.SplendorParameters.NobleAcquisition;
import games.splendor.actions.*;
import games.splendor.components.DevelopmentCard;
import games.splendor.components.Gem;
import games.splendor.components.NobleCard;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static core.CoreConstants.VisibilityMode.*;
import static games.splendor.SplendorParameters.N_LEVELS;

public class SplendorForwardModel extends StandardForwardModel {

    @Override
    protected void _setup(AbstractGameState firstState) {
        SplendorGameState state = (SplendorGameState) firstState;
        SplendorParameters params = state.getParams();
        int nPlayers = state.getNPlayers();
        params.validate(nPlayers);

        state.supply = new int[Gem.values().length];
        Arrays.fill(state.supply, params.gemSupply(nPlayers) - nPlayers * params.startingGems);
        state.gems = new int[nPlayers][Gem.values().length];
        for (int[] held : state.gems) Arrays.fill(held, params.startingGems);
        state.gold = new int[nPlayers];
        Arrays.fill(state.gold, params.initialGold(nPlayers));
        state.goldSupply = params.goldSupply - nPlayers * params.initialGold(nPlayers);

        state.developments = new ArrayList<>();
        state.reservations = new ArrayList<>();
        state.privateReservations = new ArrayList<>();
        state.nobles = new ArrayList<>();
        for (int p = 0; p < nPlayers; p++) {
            state.developments.add(new Deck<>("Development cards of player " + p, p, VISIBLE_TO_ALL));
            state.reservations.add(new Deck<>("Reservations of player " + p, p, VISIBLE_TO_ALL));
            state.privateReservations.add(new Deck<>("Private reservations of player " + p, p, VISIBLE_TO_OWNER));
            state.nobles.add(new Deck<>("Nobles of player " + p, p, VISIBLE_TO_ALL));
        }

        state.drawDecks = new ArrayList<>();
        state.markets = new ArrayList<>();
        for (int level = 1; level <= N_LEVELS; level++) {
            Deck<DevelopmentCard> drawDeck = new Deck<>("Level " + level + " draw deck", HIDDEN_TO_ALL);
            drawDeck.add(SplendorUtils.createCards(params, level));
            drawDeck.shuffle(state.getRnd());
            Deck<DevelopmentCard> market = new Deck<>("Level " + level + " market", VISIBLE_TO_ALL);
            while (market.getSize() < params.marketSize && drawDeck.getSize() > 0) market.addToBottom(drawDeck.draw());
            state.drawDecks.add(drawDeck);
            state.markets.add(market);
        }

        List<NobleCard> nobles = SplendorUtils.createNobles(params);
        Collections.shuffle(nobles, state.getRnd());
        state.availableNobles = new Deck<>("Available nobles", VISIBLE_TO_ALL);
        for (NobleCard noble : nobles.subList(0, params.nobleCount(nPlayers))) state.availableNobles.addToBottom(noble);
    }

    @Override
    protected List<AbstractAction> _computeAvailableActions(AbstractGameState gs) {
        SplendorGameState state = (SplendorGameState) gs;
        List<AbstractAction> actions = new ArrayList<>();
        if (!state.isNotTerminal()) return actions;
        if (state.getGamePhase() == SplendorPhase.RETURN_TOKENS) {
            addReturns(state, actions);
        } else if (state.getGamePhase() == SplendorPhase.CHOOSE_NOBLE) {
            addNobles(state, actions);
        } else {
            addTaking(state, actions);
            addExchanges(state, actions);
            addPurchases(state, actions);
            addReservations(state, actions);
            if (state.getParams().nobleAcquisition == NobleAcquisition.AS_ACTION) addNobles(state, actions);
            if (actions.isEmpty()) actions.add(new DoNothing());
        }
        return actions;
    }

    private void addTaking(SplendorGameState state, List<AbstractAction> actions) {
        int player = state.getCurrentPlayer();
        int[] maximums = new int[Gem.values().length];
        for (Gem gem : Gem.values()) maximums[gem.ordinal()] = state.getTakeMaximum(gem);
        int most = state.getTakeCount(player);
        int fewest = state.getParams().gemTaking == GemTaking.UP_TO_LIMIT ? 1 : most;
        for (int count = Math.max(1, fewest); count <= most; count++)
            for (int[] amounts : SplendorUtils.selections(maximums, count)) actions.add(new TakeGems(amounts));
        for (Gem gem : Gem.values()) {
            if (!state.canTakeSame(player, gem)) continue;
            int[] amounts = new int[Gem.values().length];
            amounts[gem.ordinal()] = state.getParams().sameColourLimit;
            actions.add(new TakeGems(amounts));
        }
    }

    private void addExchanges(SplendorGameState state, List<AbstractAction> actions) {
        int player = state.getCurrentPlayer();
        for (Gem give : Gem.values())
            for (Gem receive : Gem.values())
                if (state.canExchange(player, give, receive)) actions.add(new ExchangeGems(give, receive));
    }

    private void addPurchases(SplendorGameState state, List<AbstractAction> actions) {
        int player = state.getCurrentPlayer();
        int[] bonuses = state.getBonuses(player);
        List<Deck<DevelopmentCard>> forSale = new ArrayList<>(state.markets);
        forSale.add(state.getReservations(player));
        forSale.add(state.getPrivateReservations(player));
        for (Deck<DevelopmentCard> deck : forSale)
            for (DevelopmentCard card : deck.getComponents())
                if (state.canPayFor(player, card, bonuses)) actions.add(new BuyCard(card));
    }

    private void addReservations(SplendorGameState state, List<AbstractAction> actions) {
        int player = state.getCurrentPlayer();
        if (state.getReservationCount(player) >= state.getParams().reservationLimit) return;
        for (Deck<DevelopmentCard> market : state.markets)
            for (DevelopmentCard card : market.getComponents())
                if (state.canReserve(player, card)) actions.add(new ReserveCard(card));
        for (int level = 1; level <= N_LEVELS; level++) {
            if (state.canReserveFromDeck(player, level, null)) actions.add(new ReserveFromDeck(level, null));
            for (Gem fee : Gem.values())
                if (state.canReserveFromDeck(player, level, fee)) actions.add(new ReserveFromDeck(level, fee));
        }
    }

    private void addNobles(SplendorGameState state, List<AbstractAction> actions) {
        for (NobleCard noble : state.getEligibleNobles(state.getCurrentPlayer())) actions.add(new AttractNoble(noble));
    }

    private void addReturns(SplendorGameState state, List<AbstractAction> actions) {
        int player = state.getCurrentPlayer();
        int excess = state.getExcessTokens(player);
        for (int gold = 0; gold <= Math.min(excess, state.getGold(player)); gold++)
            for (int[] gems : SplendorUtils.selections(state.gems[player], excess - gold))
                actions.add(new ReturnTokens(gems, gold));
    }

    @Override
    protected void _afterAction(AbstractGameState gs, AbstractAction action) {
        SplendorGameState state = (SplendorGameState) gs;
        int player = state.getCurrentPlayer();
        // this is also called after the player returns tokens or chooses a noble, as these are part of the same turn
        if (state.getExcessTokens(player) > 0) {
            state.setGamePhase(SplendorPhase.RETURN_TOKENS);
            return;
        }
        // in the CHOOSE_NOBLE phase the player has just attracted their one noble for this turn
        if (state.getGamePhase() != SplendorPhase.CHOOSE_NOBLE) {
            List<NobleCard> eligible = state.getEligibleNobles(player);
            NobleAcquisition acquisition = state.getParams().nobleAcquisition;
            if (acquisition == NobleAcquisition.CHOOSE_ONE && eligible.size() > 1) {
                state.setGamePhase(SplendorPhase.CHOOSE_NOBLE);
                return;
            }
            if (acquisition != NobleAcquisition.AS_ACTION) attractNobles(state, player, eligible);
        }
        state.setGamePhase(DefaultGamePhase.Main);

        endPlayerTurn(state);
        if (state.getCurrentPlayer() > player) return;

        endRound(state);
        if (!state.isNotTerminal()) return; // the round limit has been reached
        for (int p = 0; p < state.getNPlayers(); p++) {
            if (state.getGameScore(p) >= state.getParams().targetPrestige) {
                endGame(state);
                return;
            }
        }
    }

    private void attractNobles(SplendorGameState state, int player, List<NobleCard> eligible) {
        for (NobleCard noble : eligible) {
            if (state.getNobles(player).getSize() == state.getParams().nobleLimit) return;
            state.attractNoble(player, noble);
            if (state.getParams().nobleAcquisition != NobleAcquisition.AUTOMATIC_ALL) return;
        }
    }
}
