package games.renaissance.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.renaissance.RenaissanceGameState;
import games.renaissance.components.Material;
import games.renaissance.components.WorkshopCard;

/**
 * Buys a workshop from a market, or one that the player has reserved.
 */
public class BuyWorkshop extends AbstractAction {

    public final WorkshopCard card;

    public BuyWorkshop(WorkshopCard card) {
        this.card = card;
    }

    @Override
    public boolean execute(AbstractGameState gs) {
        RenaissanceGameState state = (RenaissanceGameState) gs;
        int player = state.getCurrentPlayer();
        int[] discounts = state.getDiscounts(player);
        if (!state.canPayFor(player, card, discounts))
            throw new IllegalStateException("Player " + player + " cannot pay for " + card);
        int[] payment = state.getPayment(player, card, discounts);
        int credits = state.getCreditsRequired(player, card, discounts);

        if (state.getReservations(player).contains(card)) state.getReservations(player).remove(card);
        else if (state.getPrivateReservations(player).contains(card)) state.getPrivateReservations(player).remove(card);
        else if (state.getMarket(card.tier).contains(card)) state.takeFromMarket(card);
        else throw new IllegalStateException(card + " is not for sale to player " + player);
        state.getWorkshops(player).add(card);

        for (Material material : Material.values()) state.gainMaterial(player, material, -payment[material.ordinal()]);
        state.gainCredits(player, -credits);
        return true;
    }

    @Override
    public BuyWorkshop copy() {
        return this;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof BuyWorkshop other && card.equals(other.card);
    }

    @Override
    public int hashCode() {
        return card.hashCode() * 31 + 618311;
    }

    @Override
    public String getString(AbstractGameState gs) {
        return toString();
    }

    @Override
    public String toString() {
        return "Buy " + card;
    }
}
