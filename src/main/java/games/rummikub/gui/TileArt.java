package games.rummikub.gui;

import games.rummikub.components.RummikubTile;
import games.rummikub.components.TileColour;

import java.awt.*;
import java.util.List;

class TileArt {

    static final int TILE_WIDTH = 28, TILE_HEIGHT = 38;

    private static final Color FACE = new Color(250, 244, 226), EDGE = new Color(120, 110, 90), BACK = new Color(196, 178, 140);
    private static final Color JOKER = new Color(150, 40, 150);

    static Color colourOf(TileColour colour) {
        return switch (colour) {
            case BLACK -> Color.BLACK;
            case RED -> new Color(205, 25, 25);
            case BLUE -> new Color(25, 70, 215);
            case ORANGE -> new Color(235, 130, 0);
        };
    }

    static void drawBack(Graphics2D g, Rectangle r) {
        drawBlank(g, r, BACK);
    }

    static void drawTile(Graphics2D g, Rectangle r, RummikubTile tile) {
        drawBlank(g, r, FACE);
        if (tile.isJoker())
            drawText(g, r, "J", JOKER, 20, 0);
        else
            drawText(g, r, String.valueOf(tile.number), colourOf(tile.colour), 18, 0);
    }

    /**
     * A joker in a set, with the number it stands for beneath: in the colour of the tile, or in grey if it can stand for
     * more than one colour.
     */
    static void drawJoker(Graphics2D g, Rectangle r, List<RummikubTile> represented) {
        drawBlank(g, r, FACE);
        drawText(g, r, "J", JOKER, 17, -7);
        RummikubTile tile = represented.get(0);
        drawText(g, r, String.valueOf(tile.number), represented.size() == 1 ? colourOf(tile.colour) : Color.GRAY, 12, 10);
    }

    static void drawOutline(Graphics2D g, Rectangle r, Color colour) {
        g.setColor(colour);
        g.setStroke(new BasicStroke(3));
        g.drawRoundRect(r.x, r.y, r.width - 1, r.height - 1, 6, 6);
    }

    private static void drawBlank(Graphics2D g, Rectangle r, Color fill) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(fill);
        g.fillRoundRect(r.x, r.y, r.width - 1, r.height - 1, 6, 6);
        g.setColor(EDGE);
        g.setStroke(new BasicStroke(1));
        g.drawRoundRect(r.x, r.y, r.width - 1, r.height - 1, 6, 6);
    }

    /**
     * Text in the middle of the tile, moved down by dy, in a smaller font if the tile is too narrow for it.
     */
    private static void drawText(Graphics2D g, Rectangle r, String text, Color colour, int size, int dy) {
        Font font = new Font(Font.SANS_SERIF, Font.BOLD, size);
        while (font.getSize() > 8 && g.getFontMetrics(font).stringWidth(text) > r.width - 3)
            font = font.deriveFont(font.getSize() - 1f);
        g.setFont(font);
        g.setColor(colour);
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(text, r.x + (r.width - metrics.stringWidth(text)) / 2,
                r.y + (r.height - metrics.getHeight()) / 2 + metrics.getAscent() + dy);
    }
}
