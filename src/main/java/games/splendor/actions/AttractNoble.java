package games.splendor.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.splendor.SplendorGameState;
import games.splendor.components.NobleCard;

public class AttractNoble extends AbstractAction {

    public final NobleCard noble;

    public AttractNoble(NobleCard noble) {
        this.noble = noble;
    }

    @Override
    public boolean execute(AbstractGameState gs) {
        SplendorGameState state = (SplendorGameState) gs;
        int player = state.getCurrentPlayer();
        if (!state.canAttractNoble(player, noble))
            throw new IllegalStateException("Player " + player + " cannot attract " + noble);
        state.attractNoble(player, noble);
        return true;
    }

    @Override
    public AttractNoble copy() {
        return this;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof AttractNoble other && noble.equals(other.noble);
    }

    @Override
    public int hashCode() {
        return noble.hashCode() * 31 + 618319;
    }

    @Override
    public String getString(AbstractGameState gs) {
        return toString();
    }

    @Override
    public String toString() {
        return "Attract " + noble;
    }
}
