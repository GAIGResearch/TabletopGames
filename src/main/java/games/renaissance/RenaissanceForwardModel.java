package games.renaissance;

import core.AbstractGameState;
import core.StandardForwardModel;
import core.actions.AbstractAction;
import core.actions.DoNothing;
import core.components.Deck;
import games.renaissance.RenaissanceParameters.Gathering;
import games.renaissance.RenaissanceParameters.PatronAcquisition;
import games.renaissance.actions.*;
import games.renaissance.components.Material;
import games.renaissance.components.PatronCard;
import games.renaissance.components.WorkshopCard;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static core.CoreConstants.VisibilityMode.*;
import static games.renaissance.RenaissanceParameters.N_TIERS;

public class RenaissanceForwardModel extends StandardForwardModel {

    @Override
    protected void _setup(AbstractGameState firstState) {
        RenaissanceGameState state = (RenaissanceGameState) firstState;
        RenaissanceParameters params = state.getParams();
        int nPlayers = state.getNPlayers();
        params.validate(nPlayers);

        state.bank = new int[Material.values().length];
        Arrays.fill(state.bank, params.materialSupply(nPlayers) - nPlayers * params.startingMaterials);
        state.materials = new int[nPlayers][Material.values().length];
        for (int[] held : state.materials) Arrays.fill(held, params.startingMaterials);
        state.credits = new int[nPlayers];
        Arrays.fill(state.credits, params.initialCredits(nPlayers));
        state.bankCredits = params.creditSupply - nPlayers * params.initialCredits(nPlayers);

        state.workshops = new ArrayList<>();
        state.reservations = new ArrayList<>();
        state.privateReservations = new ArrayList<>();
        state.patrons = new ArrayList<>();
        for (int p = 0; p < nPlayers; p++) {
            state.workshops.add(new Deck<>("Workshops of player " + p, p, VISIBLE_TO_ALL));
            state.reservations.add(new Deck<>("Reservations of player " + p, p, VISIBLE_TO_ALL));
            state.privateReservations.add(new Deck<>("Private reservations of player " + p, p, VISIBLE_TO_OWNER));
            state.patrons.add(new Deck<>("Patrons of player " + p, p, VISIBLE_TO_ALL));
        }

        state.drawDecks = new ArrayList<>();
        state.markets = new ArrayList<>();
        for (int tier = 1; tier <= N_TIERS; tier++) {
            Deck<WorkshopCard> drawDeck = new Deck<>("Tier " + tier + " draw deck", HIDDEN_TO_ALL);
            drawDeck.add(RenaissanceUtils.createWorkshops(params, tier));
            drawDeck.shuffle(state.getRnd());
            Deck<WorkshopCard> market = new Deck<>("Tier " + tier + " market", VISIBLE_TO_ALL);
            while (market.getSize() < params.marketSize && drawDeck.getSize() > 0) market.addToBottom(drawDeck.draw());
            state.drawDecks.add(drawDeck);
            state.markets.add(market);
        }

        List<Material> focuses = new ArrayList<>(List.of(Material.values()));
        Collections.shuffle(focuses, state.getRnd());
        state.availablePatrons = new Deck<>("Available patrons", VISIBLE_TO_ALL);
        for (Material focus : focuses.subList(0, params.patronCount))
            state.availablePatrons.addToBottom(new PatronCard(focus, params.theme));
    }

    @Override
    protected List<AbstractAction> _computeAvailableActions(AbstractGameState gs) {
        RenaissanceGameState state = (RenaissanceGameState) gs;
        List<AbstractAction> actions = new ArrayList<>();
        if (!state.isNotTerminal()) return actions;
        addGathering(state, actions);
        addExchanges(state, actions);
        addPurchases(state, actions);
        addReservations(state, actions);
        if (state.getParams().petitions())
            for (PatronCard patron : state.getEligiblePatrons(state.getCurrentPlayer())) actions.add(new PetitionPatron(patron));
        if (actions.isEmpty()) actions.add(new DoNothing());
        return actions;
    }

    private void addGathering(RenaissanceGameState state, List<AbstractAction> actions) {
        int[] maximums = new int[Material.values().length];
        for (Material material : Material.values()) maximums[material.ordinal()] = state.getGatherMaximum(material);
        int most = state.getGatherCount(state.getCurrentPlayer());
        int fewest = state.getParams().gathering == Gathering.UP_TO_LIMIT ? 1 : most;
        for (int count = Math.max(1, fewest); count <= most; count++)
            addGathering(actions, maximums, new int[maximums.length], 0, count);
    }

    // chooses the amounts of the materials from index onwards, which must add up to remaining
    private void addGathering(List<AbstractAction> actions, int[] maximums, int[] amounts, int index, int remaining) {
        if (index == amounts.length) {
            if (remaining == 0) actions.add(new GatherMaterials(amounts));
            return;
        }
        for (int amount = 0; amount <= Math.min(remaining, maximums[index]); amount++) {
            amounts[index] = amount;
            addGathering(actions, maximums, amounts, index + 1, remaining - amount);
        }
    }

    private void addExchanges(RenaissanceGameState state, List<AbstractAction> actions) {
        int player = state.getCurrentPlayer();
        for (Material give : Material.values())
            for (Material receive : Material.values())
                if (state.canExchange(player, give, receive)) actions.add(new ExchangeMaterials(give, receive));
    }

    private void addPurchases(RenaissanceGameState state, List<AbstractAction> actions) {
        int player = state.getCurrentPlayer();
        int[] discounts = state.getDiscounts(player);
        List<Deck<WorkshopCard>> forSale = new ArrayList<>(state.markets);
        forSale.add(state.getReservations(player));
        forSale.add(state.getPrivateReservations(player));
        for (Deck<WorkshopCard> deck : forSale)
            for (WorkshopCard card : deck.getComponents())
                if (state.canPayFor(player, card, discounts)) actions.add(new BuyWorkshop(card));
    }

    private void addReservations(RenaissanceGameState state, List<AbstractAction> actions) {
        int player = state.getCurrentPlayer();
        if (state.getReservationCount(player) >= state.getParams().reservationLimit) return;
        for (Deck<WorkshopCard> market : state.markets)
            for (WorkshopCard card : market.getComponents())
                if (state.canReserve(player, card)) actions.add(new ReserveWorkshop(card));
        for (int tier = 1; tier <= N_TIERS; tier++) {
            if (state.canReservePrivate(player, tier, null)) actions.add(new ReservePrivateWorkshop(tier, null));
            for (Material fee : Material.values())
                if (state.canReservePrivate(player, tier, fee)) actions.add(new ReservePrivateWorkshop(tier, fee));
        }
    }

    @Override
    protected void _afterAction(AbstractGameState gs, AbstractAction action) {
        RenaissanceGameState state = (RenaissanceGameState) gs;
        int player = state.getCurrentPlayer();
        if (!state.getParams().petitions()) attractPatrons(state, player);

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

    private void attractPatrons(RenaissanceGameState state, int player) {
        for (PatronCard patron : state.getEligiblePatrons(player)) {
            if (state.getPatrons(player).getSize() == state.getParams().patronLimit) return;
            state.attractPatron(player, patron);
            if (state.getParams().patronAcquisition == PatronAcquisition.AUTOMATIC_ONE) return;
        }
    }
}
