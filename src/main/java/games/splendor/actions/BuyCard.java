package games.splendor.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.splendor.SplendorGameState;
import games.splendor.components.DevelopmentCard;

import java.util.Arrays;

/**
 * Buys a card from a market, or one that the player has reserved.
 */
public class BuyCard extends AbstractAction {

    public final DevelopmentCard card;

    public BuyCard(DevelopmentCard card) {
        this.card = card;
    }

    @Override
    public boolean execute(AbstractGameState gs) {
        SplendorGameState state = (SplendorGameState) gs;
        int player = state.getCurrentPlayer();
        int[] bonuses = state.getBonuses(player);
        if (!state.canPayFor(player, card, bonuses))
            throw new IllegalStateException("Player " + player + " cannot pay for " + card);
        int[] payment = state.getPayment(player, card, bonuses);
        int gold = state.getGoldRequired(player, card, bonuses);

        if (state.getReservations(player).contains(card)) state.getReservations(player).remove(card);
        else if (state.getPrivateReservations(player).contains(card)) state.getPrivateReservations(player).remove(card);
        else if (state.getMarket(card.level).contains(card)) state.takeFromMarket(card);
        else throw new IllegalStateException(card + " is not for sale to player " + player);
        state.getDevelopments(player).add(card);

        // a player with spare gold decides how to pay
        boolean spareGold = state.getGold(player) > gold && Arrays.stream(payment).sum() > 0;
        if (spareGold && state.getParams().freeGoldPayment)
            state.setActionInProgress(new CardPayment(player, payment, gold));
        else
            state.returnToSupply(player, payment, gold);
        return true;
    }

    @Override
    public BuyCard copy() {
        return this;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof BuyCard other && card.equals(other.card);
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
