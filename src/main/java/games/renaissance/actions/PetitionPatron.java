package games.renaissance.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.renaissance.RenaissanceGameState;
import games.renaissance.components.PatronCard;

public class PetitionPatron extends AbstractAction {

    public final PatronCard patron;

    public PetitionPatron(PatronCard patron) {
        this.patron = patron;
    }

    @Override
    public boolean execute(AbstractGameState gs) {
        RenaissanceGameState state = (RenaissanceGameState) gs;
        int player = state.getCurrentPlayer();
        if (!state.getParams().petitions() || !state.getEligiblePatrons(player).contains(patron))
            throw new IllegalStateException("Player " + player + " cannot petition " + patron);
        state.attractPatron(player, patron);
        return true;
    }

    @Override
    public PetitionPatron copy() {
        return this;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof PetitionPatron other && patron.equals(other.patron);
    }

    @Override
    public int hashCode() {
        return patron.hashCode() * 31 + 618319;
    }

    @Override
    public String getString(AbstractGameState gs) {
        return toString();
    }

    @Override
    public String toString() {
        return "Petition " + patron;
    }
}
