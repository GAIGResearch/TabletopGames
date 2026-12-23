package games.renaissance.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.renaissance.RenaissanceGameState;
import games.renaissance.RenaissanceUtils;
import games.renaissance.components.WorkshopCard;

public class ReserveWorkshop extends AbstractAction {
    public final int catalogueId;
    public ReserveWorkshop(int catalogueId) { this.catalogueId = catalogueId; }

    @Override public boolean execute(AbstractGameState gs) {
        RenaissanceGameState state = (RenaissanceGameState) gs;
        int player = state.getCurrentPlayer();
        WorkshopCard card = state.findMarketWorkshop(catalogueId);
        if (card == null || !state.canReserve(player, card)) throw new IllegalArgumentException("Illegal reservation");
        state.transferMaterial(player, card.getGuild(), -state.getParams().reservationFee);
        RenaissanceUtils.removeMarketWorkshop(state, card);
        state.getReservations(player).add(card);
        return true;
    }

    @Override public ReserveWorkshop copy() { return new ReserveWorkshop(catalogueId); }
    @Override public boolean equals(Object o) { return o instanceof ReserveWorkshop other && catalogueId == other.catalogueId; }
    @Override public int hashCode() { return 31 * catalogueId + 2; }
    @Override public String getString(AbstractGameState gs) {
        WorkshopCard card = ((RenaissanceGameState) gs).findVisibleWorkshop(catalogueId);
        return card == null ? toString() : "Reserve " + card.getComponentName();
    }
    @Override public String toString() { return "Reserve workshop " + catalogueId; }
}
