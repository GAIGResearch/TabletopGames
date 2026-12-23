package games.renaissance;

import core.AbstractGameState;
import core.StandardForwardModel;
import core.actions.AbstractAction;
import core.actions.DoNothing;
import core.components.Deck;
import games.renaissance.actions.*;
import games.renaissance.components.Material;
import games.renaissance.components.NobleCard;
import games.renaissance.components.WorkshopCard;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static core.CoreConstants.VisibilityMode.HIDDEN_TO_ALL;
import static core.CoreConstants.VisibilityMode.VISIBLE_TO_ALL;

public class RenaissanceForwardModel extends StandardForwardModel {
    @Override protected void _setup(AbstractGameState gs) {
        RenaissanceGameState state = (RenaissanceGameState) gs;
        RenaissanceParameters params = state.getParams();
        int players = state.getNPlayers(), materials = Material.values().length;
        params.validate(players);
        state.bank = new int[materials];
        Arrays.fill(state.bank, params.supply(players) - players * params.startingMaterials);
        state.materials = new int[players][materials];
        state.drawDecks = new ArrayList<>();
        state.markets = new ArrayList<>();
        state.workshops = new ArrayList<>();
        state.reservations = new ArrayList<>();
        state.patrons = new ArrayList<>();
        for (int player = 0; player < players; player++) {
            Arrays.fill(state.materials[player], params.startingMaterials);
            state.workshops.add(new Deck<>("Workshops " + player, player, VISIBLE_TO_ALL));
            state.reservations.add(new Deck<>("Reservations " + player, player, VISIBLE_TO_ALL));
            state.patrons.add(new Deck<>("Patrons " + player, player, VISIBLE_TO_ALL));
        }
        for (int tier = 1; tier <= 3; tier++) {
            Deck<WorkshopCard> drawDeck = new Deck<>("Tier " + tier + " draw deck", HIDDEN_TO_ALL);
            drawDeck.add(RenaissanceCatalogue.workshops(params, tier));
            drawDeck.shuffle(state.getRnd());
            Deck<WorkshopCard> market = new Deck<>("Tier " + tier + " market", VISIBLE_TO_ALL);
            for (int slot = 0; slot < params.marketSize && drawDeck.getSize() > 0; slot++) market.addToBottom(drawDeck.draw());
            state.drawDecks.add(drawDeck);
            state.markets.add(market);
        }
        List<Material> guilds = new ArrayList<>(List.of(Material.values()));
        Collections.shuffle(guilds, state.getRnd());
        state.nobles = new Deck<>("Nobles", VISIBLE_TO_ALL);
        for (int i = 0; i < params.nobleCount; i++) state.nobles.addToBottom(new NobleCard(guilds.get(i)));
    }

    @Override protected List<AbstractAction> _computeAvailableActions(AbstractGameState gs) {
        RenaissanceGameState state = (RenaissanceGameState) gs;
        if (!state.isNotTerminal()) return List.of();
        int player = state.getCurrentPlayer();
        List<AbstractAction> actions = new ArrayList<>();
        int materialTotal = state.getMaterialTotal(player);
        int gatherCount = state.gatherCountFromTotal(materialTotal);
        if (gatherCount > 0) gatherOptions(state, actions, Material.values(), new int[Material.values().length], 0, gatherCount);
        for (Material give : Material.values()) {
            for (Material receive : Material.values()) {
                if (state.canExchange(player, give, receive, materialTotal)) actions.add(new ExchangeMaterials(give, receive));
            }
        }
        int[] discounts = state.discounts(player);
        for (Deck<WorkshopCard> market : state.markets) {
            for (WorkshopCard card : market.getComponents()) {
                if (state.canBuy(player, card, discounts)) actions.add(new BuyWorkshop(card.getCatalogueId()));
                if (state.canReserve(player, card)) actions.add(new ReserveWorkshop(card.getCatalogueId()));
            }
        }
        for (WorkshopCard card : state.getReservations(player).getComponents()) {
            if (state.canBuy(player, card, discounts)) actions.add(new BuyWorkshop(card.getCatalogueId()));
        }
        int[] guildCounts = state.guildCounts(player);
        int distinctGuilds = state.distinctGuilds(guildCounts);
        for (NobleCard noble : state.nobles.getComponents()) {
            if (state.canPetition(player, noble, guildCounts, distinctGuilds)) actions.add(new PetitionNoble(noble.getFocus()));
        }
        if (actions.isEmpty()) actions.add(new DoNothing());
        return actions;
    }

    private void gatherOptions(RenaissanceGameState state, List<AbstractAction> actions, Material[] materials,
                               int[] amounts, int index, int remaining) {
        if (index == materials.length) {
            if (remaining == 0) actions.add(new GatherMaterials(amounts));
            return;
        }
        int maximum = Math.min(remaining, Math.min(state.getBank(materials[index]), state.getParams().maxSameMaterial));
        for (int amount = 0; amount <= maximum; amount++) {
            amounts[index] = amount;
            gatherOptions(state, actions, materials, amounts, index + 1, remaining - amount);
        }
    }

    @Override protected void _afterAction(AbstractGameState gs, AbstractAction action) {
        RenaissanceGameState state = (RenaissanceGameState) gs;
        int current = state.getCurrentPlayer();
        int next = (current + 1) % state.getNPlayers();
        while (next != current && !state.isNotTerminalForPlayer(next)) next = (next + 1) % state.getNPlayers();
        if (next <= current) {
            endPlayerTurn(state, current);
            endRound(state, next);
            if (state.isNotTerminal()) {
                for (int player = 0; player < state.getNPlayers(); player++) {
                    if (state.getGameScore(player) >= state.getParams().targetPrestige) {
                        endGame(state);
                        break;
                    }
                }
            }
        } else {
            endPlayerTurn(state, next);
        }
    }
}
