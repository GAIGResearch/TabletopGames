package games.scotlandyard.components;

/**
 * An entry in Mr X's travel log, as the detectives see it: the ticket used, and the station only if he surfaced there
 * (otherwise HIDDEN).
 */
public record LogEntry(Ticket ticket, int station) {

    public static final int HIDDEN = -1;

    public boolean surfaced() {
        return station != HIDDEN;
    }

    /**
     * The record's default would hash the enum by identity, which differs from one run to the next.
     */
    @Override
    public int hashCode() {
        return 1009 * ticket.ordinal() + station;
    }
}
