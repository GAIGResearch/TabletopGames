package games.scotlandyard.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import core.interfaces.IExtendedSequence;
import games.scotlandyard.ScotlandYardGameState;
import games.scotlandyard.components.Ticket;

import java.util.ArrayList;
import java.util.List;

/**
 * After a hidden move, Mr X decides whether to surface. If he does, he takes a ticket from each detective who has one.
 */
public class VoluntarySurfacing implements IExtendedSequence {

    private static final int UNDECIDED = -1;

    // the detective to take a ticket from, or UNDECIDED; past the last detective, Mr X has finished
    private int detective = UNDECIDED;

    @Override
    public List<AbstractAction> _computeAvailableActions(AbstractGameState gs) {
        if (detective == UNDECIDED) return List.of(new StayHidden(), new Surface());
        ScotlandYardGameState state = (ScotlandYardGameState) gs;
        List<AbstractAction> actions = new ArrayList<>();
        for (Ticket ticket : Ticket.values())
            if (state.getDetectiveTickets(detective, ticket) > 0)
                actions.add(new TakeTicket(detective, ticket));
        return actions;
    }

    @Override
    public int getCurrentPlayer(AbstractGameState gs) {
        return ScotlandYardGameState.MR_X;
    }

    @Override
    public void _afterAction(AbstractGameState gs, AbstractAction action) {
        ScotlandYardGameState state = (ScotlandYardGameState) gs;
        if (action instanceof StayHidden) {
            detective = state.getNDetectives();
            return;
        }
        do {
            detective++;
        } while (detective < state.getNDetectives() && !state.hasTickets(detective));
    }

    @Override
    public boolean executionComplete(AbstractGameState gs) {
        return detective >= ((ScotlandYardGameState) gs).getNDetectives();
    }

    @Override
    public VoluntarySurfacing copy() {
        VoluntarySurfacing copy = new VoluntarySurfacing();
        copy.detective = detective;
        return copy;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof VoluntarySurfacing other && detective == other.detective;
    }

    @Override
    public int hashCode() {
        return detective + 731213;
    }

    @Override
    public String toString() {
        return "Mr X may surface";
    }
}
