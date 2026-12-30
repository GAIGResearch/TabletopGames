package games.scotlandyard.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.scotlandyard.ScotlandYardGameState;
import games.scotlandyard.components.Ticket;

import java.util.Objects;

/**
 * A detective moves to a station, and hands the ticket to Mr X.
 */
public class MoveDetective extends AbstractAction {

    public final int detective;
    public final int to;
    public final Ticket ticket;

    public MoveDetective(int detective, int to, Ticket ticket) {
        this.detective = detective;
        this.to = to;
        this.ticket = ticket;
    }

    @Override
    public boolean execute(AbstractGameState gs) {
        ScotlandYardGameState state = (ScotlandYardGameState) gs;
        if (!state.getDestinations(detective, ticket).contains(to))
            throw new IllegalStateException("Detective " + (detective + 1) + " cannot move from "
                    + state.getDetectiveStation(detective) + " to " + to + " with a " + ticket + " ticket");
        state.giveTicketToMrX(detective, ticket);
        state.setDetectiveStation(detective, to);
        state.setMoved(detective);
        if (!state.isMrXCaught()) state.ruleOut(to);
        return true;
    }

    @Override
    public MoveDetective copy() {
        return this;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof MoveDetective other && detective == other.detective && to == other.to
                && ticket == other.ticket;
    }

    @Override
    public int hashCode() {
        return Objects.hash(to, detective, ticket.ordinal()) + 731203;
    }

    @Override
    public String getString(AbstractGameState gameState) {
        return toString();
    }

    @Override
    public String toString() {
        return "Detective " + (detective + 1) + " moves to " + to + " (" + ticket + ")";
    }
}
