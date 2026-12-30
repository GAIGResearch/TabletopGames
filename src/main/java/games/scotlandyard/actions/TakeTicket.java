package games.scotlandyard.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.scotlandyard.ScotlandYardGameState;
import games.scotlandyard.components.Ticket;

import java.util.Objects;

/**
 * Mr X, having surfaced by choice, takes a ticket from a detective.
 */
public class TakeTicket extends AbstractAction {

    public final int detective;
    public final Ticket ticket;

    public TakeTicket(int detective, Ticket ticket) {
        this.detective = detective;
        this.ticket = ticket;
    }

    @Override
    public boolean execute(AbstractGameState gs) {
        ((ScotlandYardGameState) gs).giveTicketToMrX(detective, ticket);
        return true;
    }

    @Override
    public TakeTicket copy() {
        return this;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof TakeTicket other && detective == other.detective && ticket == other.ticket;
    }

    @Override
    public int hashCode() {
        return Objects.hash(detective, ticket.ordinal()) + 731211;
    }

    @Override
    public String getString(AbstractGameState gameState) {
        return toString();
    }

    @Override
    public String toString() {
        return "Mr X takes a " + ticket + " ticket from detective " + (detective + 1);
    }
}
