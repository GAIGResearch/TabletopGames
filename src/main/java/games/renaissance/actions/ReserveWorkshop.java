package games.renaissance.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.renaissance.RenaissanceGameState;
import games.renaissance.components.WorkshopCard;

/**
 * Reserves a workshop from a market.
 */
public class ReserveWorkshop extends AbstractAction {

    public final WorkshopCard card;

    public ReserveWorkshop(WorkshopCard card) {
        this.card = card;
    }

    @Override
    public boolean execute(AbstractGameState gs) {
        RenaissanceGameState state = (RenaissanceGameState) gs;
        int player = state.getCurrentPlayer();
        if (!state.canReserve(player, card))
            throw new IllegalStateException("Player " + player + " cannot reserve " + card);
        state.payReservationFee(player, card.guild);
        state.takeFromMarket(card);
        state.getReservations(player).add(card);
        return true;
    }

    @Override
    public ReserveWorkshop copy() {
        return this;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ReserveWorkshop other && card.equals(other.card);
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
