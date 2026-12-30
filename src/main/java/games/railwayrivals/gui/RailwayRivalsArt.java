package games.railwayrivals.gui;

import java.awt.*;

/**
 * The colours of the players' railways, and the drawing of text on the map.
 */
class RailwayRivalsArt {

    private static final Color[] PLAYERS = {new Color(205, 30, 40), new Color(30, 70, 200), new Color(20, 130, 50),
            new Color(130, 40, 160), new Color(20, 20, 20), new Color(225, 110, 0)};

    private RailwayRivalsArt() {
    }

    static Color playerColour(int player) {
        return PLAYERS[player];
    }

    /**
     * The player's name in their colour, for a label or tooltip in HTML.
     */
    static String playerName(int player) {
        Color colour = playerColour(player);
        return String.format("<font color='#%02x%02x%02x'><b>Player %d</b></font>", colour.getRed(), colour.getGreen(),
                colour.getBlue(), player);
    }

    /**
     * Draws the text centred on the point, with an edge that keeps it clear of what is behind it.
     */
    static void drawText(Graphics2D g, String text, double x, double y, Color colour) {
        FontMetrics metrics = g.getFontMetrics();
        float left = (float) (x - metrics.stringWidth(text) / 2.0);
        float base = (float) (y + (metrics.getAscent() - metrics.getDescent()) / 2.0);
        g.setColor(new Color(255, 255, 255, 210));
        for (int dx = -1; dx <= 1; dx++)
            for (int dy = -1; dy <= 1; dy++)
                g.drawString(text, left + dx, base + dy);
        g.setColor(colour);
        g.drawString(text, left, base);
    }
}
