package games.scotlandyard.components;

import java.util.List;

/**
 * The tickets that pay for a move, with the transport each can pay for. Only Mr X has black tickets.
 */
public enum Ticket {
    TAXI(Transport.TAXI),
    BUS(Transport.BUS),
    UNDERGROUND(Transport.UNDERGROUND),
    BLACK(Transport.values());

    private final List<Transport> transports;

    Ticket(Transport... transports) {
        this.transports = List.of(transports);
    }

    public List<Transport> transports() {
        return transports;
    }

    @Override
    public String toString() {
        return name().charAt(0) + name().substring(1).toLowerCase();
    }
}
