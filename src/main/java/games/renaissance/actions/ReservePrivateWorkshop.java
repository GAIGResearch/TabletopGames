package games.renaissance.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.renaissance.RenaissanceGameState;
import games.renaissance.components.Material;

import java.util.Objects;

/** Reserve stock by tier without revealing the drawn card to other players. */
public class ReservePrivateWorkshop extends AbstractAction {
    public final int tier;
    public final Material feeMaterial;

    public ReservePrivateWorkshop(int tier, Material feeMaterial) {
        this.tier = tier;
        this.feeMaterial = feeMaterial;
    }

    @Override public boolean execute(AbstractGameState gs) {
        RenaissanceGameState state = (RenaissanceGameState) gs;
        int player = state.getCurrentPlayer();
        if (!state.canReservePrivate(player, tier, feeMaterial)) throw new IllegalArgumentException("Illegal private reservation");
        state.payReservationFee(player, feeMaterial);
        state.getPrivateReservations(player, tier).add(state.getDrawDeck(tier).draw());
        return true;
    }

    @Override public ReservePrivateWorkshop copy() { return this; }
    @Override public boolean equals(Object o) {
        return o instanceof ReservePrivateWorkshop other && tier == other.tier && feeMaterial == other.feeMaterial;
    }
    @Override public int hashCode() { return Objects.hash(tier, feeMaterial, 827); }
    @Override public String getString(AbstractGameState gs) {
        var params = ((RenaissanceGameState) gs).getParams();
        return "Reserve private " + params.theme.tier(tier) + (feeMaterial == null ? "" : " for " + params.reservationFee + " " + params.theme.material(feeMaterial));
    }
    @Override public String toString() { return "Reserve private tier " + tier + (feeMaterial == null ? "" : " using " + feeMaterial); }
}
