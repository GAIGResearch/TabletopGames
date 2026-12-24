package games.renaissance.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.renaissance.RenaissanceGameState;
import games.renaissance.RenaissanceUtils;
import games.renaissance.components.Material;
import games.renaissance.components.WorkshopCard;

public class BuyWorkshop extends AbstractAction {
    public final int catalogueId;
    public BuyWorkshop(int catalogueId) { this.catalogueId = catalogueId; }

    public WorkshopCard workshop(RenaissanceGameState state) {
        WorkshopCard card = state.findMarketWorkshop(catalogueId);
        return card != null ? card : state.findReservation(state.getCurrentPlayer(), catalogueId);
    }

    @Override public boolean execute(AbstractGameState gs) {
        RenaissanceGameState state = (RenaissanceGameState) gs;
        int player = state.getCurrentPlayer();
        WorkshopCard card = workshop(state);
        if (card == null) throw new IllegalArgumentException("Workshop is unavailable");
        int[] payment = state.payment(player, card);
        if (!state.canPay(player, payment)) throw new IllegalArgumentException("Illegal workshop purchase");
        int credits = state.creditsRequired(player, payment);
        for (Material material : Material.values()) {
            state.transferMaterial(player, material, -Math.min(state.getMaterial(player, material), payment[material.ordinal()]));
        }
        state.transferCredits(player, -credits);
        if (state.findMarketWorkshop(catalogueId) != null) RenaissanceUtils.removeMarketWorkshop(state, card);
        else state.removeReservation(player, card);
        state.getWorkshops(player).add(card);
        return true;
    }

    @Override public BuyWorkshop copy() { return new BuyWorkshop(catalogueId); }
    @Override public boolean equals(Object o) { return o instanceof BuyWorkshop other && catalogueId == other.catalogueId; }
    @Override public int hashCode() { return 31 * catalogueId + 1; }
    @Override public String getString(AbstractGameState gs) {
        RenaissanceGameState state = (RenaissanceGameState) gs;
        WorkshopCard card = state.findVisibleWorkshop(catalogueId);
        if (card == null) card = state.findReservation(state.getCurrentPlayer(), catalogueId);
        return card == null ? toString() : "Buy " + card.getComponentName();
    }
    @Override public String toString() { return "Buy workshop " + catalogueId; }
}
