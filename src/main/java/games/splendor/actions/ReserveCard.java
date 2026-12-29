package games.splendor.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.splendor.SplendorGameState;
import games.splendor.components.DevelopmentCard;

/**
 * Reserves a card from a market.
 */
public class ReserveCard extends AbstractAction {

    public final DevelopmentCard card;

    public ReserveCard(DevelopmentCard card) {
        this.card = card;
    }

    @Override
    public boolean execute(AbstractGameState gs) {
        SplendorGameState state = (SplendorGameState) gs;
        int player = state.getCurrentPlayer();
        if (!state.canReserve(player, card))
            throw new IllegalStateException("Player " + player + " cannot reserve " + card);
        state.payReservationFee(player, card.colour);
        state.takeFromMarket(card);
        state.getReservations(player).add(card);
        return true;
    }

    @Override
    public ReserveCard copy() {
        return this;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ReserveCard other && card.equals(other.card);
    }

    @Override
    public int hashCode() {
        return card.hashCode() * 31 + 618313;
    }

    @Override
    public String getString(AbstractGameState gs) {
        return toString();
    }

    @Override
    public String toString() {
        return "Reserve " + card;
    }
}
