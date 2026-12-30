package games.scotlandyard.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.scotlandyard.ScotlandYardGameState;
import games.scotlandyard.components.LogEntry;
import games.scotlandyard.components.Ticket;

import java.util.Objects;

/**
 * Mr X moves to a station, paying with the ticket.
 */
public class MoveMrX extends AbstractAction {

    public final int to;
    public final Ticket ticket;

    public MoveMrX(int to, Ticket ticket) {
        this.to = to;
        this.ticket = ticket;
    }

    @Override
    public boolean execute(AbstractGameState gs) {
        ScotlandYardGameState state = (ScotlandYardGameState) gs;
        if (!state.getMrXDestinations(ticket).contains(to))
            throw new IllegalStateException("Mr X cannot move from " + state.getMrXStation() + " to " + to + " with a "
                    + ticket + " ticket");
        state.useMrXTicket(ticket);
        state.setMrXStation(to);
        state.countDoubleMoveLeg();
        boolean surfaces = state.isNextMoveSurfacing();
        if (surfaces)
            state.setSeenAt(to);
        else
            state.spreadPossibleStations(ticket);
        state.addToTravelLog(new LogEntry(ticket, surfaces ? to : LogEntry.HIDDEN));
        if (!surfaces && state.getParams().voluntarySurfacing)
            state.setActionInProgress(new VoluntarySurfacing());
        return true;
    }

    @Override
    public MoveMrX copy() {
        return this;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof MoveMrX other && to == other.to && ticket == other.ticket;
    }

    @Override
    public int hashCode() {
        return Objects.hash(to, ticket.ordinal()) + 731201;
    }

    /**
     * What the detectives see, with the station only if Mr X will surface there.
     */
    @Override
    public String getString(AbstractGameState gameState) {
        // this is asked for before the move is made
        return ((ScotlandYardGameState) gameState).isNextMoveSurfacing() ? toString() : "Mr X moves (" + ticket + ")";
    }

    @Override
    public String getString(AbstractGameState gameState, int perspectivePlayer) {
        return perspectivePlayer == ScotlandYardGameState.MR_X ? toString() : getString(gameState);
    }

    @Override
    public String toString() {
        return "Mr X moves to " + to + " (" + ticket + ")";
    }
}
