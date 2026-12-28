package games.splendor.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.splendor.SplendorGameState;
import games.splendor.SplendorParameters;
import games.splendor.components.Gem;

/**
 * Reserves the top card of a draw deck, which only the player sees.
 */
public class ReserveFromDeck extends AbstractAction {

    public final int level;
    // null if there is no fee
    public final Gem feeGem;

    public ReserveFromDeck(int level, Gem feeGem) {
        this.level = level;
        this.feeGem = feeGem;
    }

    @Override
    public boolean execute(AbstractGameState gs) {
        SplendorGameState state = (SplendorGameState) gs;
        int player = state.getCurrentPlayer();
        if (!state.canReserveFromDeck(player, level, feeGem))
            throw new IllegalStateException("Player " + player + " cannot reserve from level " + level + " using " + feeGem);
        state.payReservationFee(player, feeGem);
        state.getPrivateReservations(player).add(state.getDrawDeck(level).draw());
        return true;
    }

    @Override
    public ReserveFromDeck copy() {
        return this;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ReserveFromDeck other && level == other.level && feeGem == other.feeGem;
    }

    @Override
    public int hashCode() {
        return level * 31 + (feeGem == null ? -1 : feeGem.ordinal()) + 618317;
    }

    @Override
    public String getString(AbstractGameState gs) {
        SplendorParameters params = ((SplendorGameState) gs).getParams();
        return "Reserve from " + params.theme.level(level) + " deck"
                + (feeGem == null ? "" : " for " + params.reservationFee + " " + params.theme.gem(feeGem));
    }

    @Override
    public String toString() {
        return "Reserve from level " + level + " deck" + (feeGem == null ? "" : " using " + feeGem);
    }
}
