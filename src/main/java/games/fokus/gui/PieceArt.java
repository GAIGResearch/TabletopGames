package games.fokus.gui;

import games.fokus.components.FokusColour;

import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.util.List;

/**
 * Pieces drawn as discs seen from slightly above, so that every piece of a stack shows.
 */
final class PieceArt {

    static final int WIDTH = 46, DEPTH = 18, THICKNESS = 9;

    private PieceArt() {
    }

    static Color colour(FokusColour colour) {
        return switch (colour) {
            case Green -> new Color(52, 168, 83);
            case Red -> new Color(214, 48, 49);
            case Blue -> new Color(52, 108, 214);
            case Yellow -> new Color(245, 205, 47);
        };
    }

    static int height(int nPieces) {
        return DEPTH + nPieces * THICKNESS;
    }

    /**
     * Draws the pieces from the bottom up.
     *
     * @param base the lowest point of the stack, at its centre
     */
    static void drawStack(Graphics2D g, List<FokusColour> pieces, Point base) {
        int left = base.x - WIDTH / 2;
        for (int i = 0; i < pieces.size(); i++) {
            Color colour = colour(pieces.get(i));
            int top = base.y - height(i + 1);
            Ellipse2D face = new Ellipse2D.Double(left, top, WIDTH, DEPTH);
            Ellipse2D underside = new Ellipse2D.Double(left, top + THICKNESS, WIDTH, DEPTH);
            g.setColor(colour.darker());
            g.fill(underside);
            g.fillRect(left, top + DEPTH / 2, WIDTH, THICKNESS);
            g.setColor(Color.BLACK);
            g.drawArc(left, top + THICKNESS, WIDTH, DEPTH, 180, 180);
            g.drawLine(left, top + DEPTH / 2, left, top + DEPTH / 2 + THICKNESS);
            g.drawLine(left + WIDTH, top + DEPTH / 2, left + WIDTH, top + DEPTH / 2 + THICKNESS);
            g.setColor(colour);
            g.fill(face);
            g.setColor(Color.BLACK);
            g.draw(face);
        }
    }
}
