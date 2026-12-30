package games.scotlandyard.gui;

import games.scotlandyard.components.Ticket;
import games.scotlandyard.components.Transport;

import java.awt.*;
import java.awt.geom.Ellipse2D;

/**
 * The colours and shapes that the map and the players' areas share.
 */
class ScotlandYardArt {

    static final Color TAXI = new Color(250, 208, 60), BUS = new Color(45, 160, 110), UNDERGROUND = new Color(215, 60, 50),
            FERRY = new Color(40, 40, 40);
    private static final Color[] DETECTIVES = {new Color(35, 95, 200), new Color(200, 40, 150), new Color(225, 105, 15),
            new Color(100, 60, 170), new Color(110, 70, 40), new Color(0, 130, 140)};

    private ScotlandYardArt() {
    }

    static Color colour(Transport transport) {
        return switch (transport) {
            case TAXI -> TAXI;
            case BUS -> BUS;
            case UNDERGROUND -> UNDERGROUND;
            case FERRY -> FERRY;
        };
    }

    static Color colour(Ticket ticket) {
        return ticket == Ticket.BLACK ? FERRY : colour(ticket.transports().get(0));
    }

    /**
     * The colour for text on the ticket.
     */
    static Color textColour(Ticket ticket) {
        return ticket == Ticket.TAXI ? Color.BLACK : Color.WHITE;
    }

    static Color detectiveColour(int detective) {
        // the parameters offer no more detectives than this, but a file could ask for them
        return DETECTIVES[detective % DETECTIVES.length];
    }

    static void drawDetective(Graphics2D g, int detective, double x, double y, int radius) {
        drawPawn(g, detectiveColour(detective), Color.WHITE, String.valueOf(detective + 1), x, y, radius);
    }

    static void drawMrX(Graphics2D g, double x, double y, int radius) {
        drawPawn(g, Color.WHITE, Color.BLACK, "X", x, y, radius);
    }

    private static void drawPawn(Graphics2D g, Color colour, Color textColour, String text, double x, double y, int radius) {
        Shape disc = new Ellipse2D.Double(x - radius, y - radius, 2 * radius, 2 * radius);
        g.setColor(colour);
        g.fill(disc);
        g.setStroke(new BasicStroke(1.5f));
        g.setColor(Color.BLACK);
        g.draw(disc);
        g.setColor(textColour);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, radius + 4));
        drawCentred(g, text, x, y);
    }

    static void drawCentred(Graphics2D g, String text, double x, double y) {
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(text, (float) (x - metrics.stringWidth(text) / 2.0),
                (float) (y + (metrics.getAscent() - metrics.getDescent()) / 2.0));
    }
}
