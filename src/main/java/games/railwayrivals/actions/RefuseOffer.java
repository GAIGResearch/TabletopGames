package games.railwayrivals.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.railwayrivals.RailwayRivalsGameState;

import java.util.Objects;

/**
 * The current player refuses the joint run, or the exchange of running powers, that the partner has offered.
 */
public class RefuseOffer extends AbstractAction {

    public final int partner;

    public RefuseOffer(int partner) {
        this.partner = partner;
    }

    @Override
    public boolean execute(AbstractGameState gs) {
        RailwayRivalsGameState state = (RailwayRivalsGameState) gs;
        if (!state.getReplies().contains(this))
            throw new IllegalArgumentException("There is no such offer: " + this);
        state.refuseOffer();
        return true;
    }

    @Override
    public RefuseOffer copy() {
        return this;
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof RefuseOffer other && partner == other.partner;
    }

    @Override
    public int hashCode() {
        return Objects.hash(70330, partner);
    }

    @Override
    public String getString(AbstractGameState gameState) {
        return toString();
    }

    @Override
    public String toString() {
        return "Refuse the offer of player " + partner;
    }
}
