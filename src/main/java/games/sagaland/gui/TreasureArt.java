package games.sagaland.gui;

import games.sagaland.components.Treasure;

import java.awt.*;
import java.awt.geom.*;

/**
 * Small pictures of the treasures.
 */
class TreasureArt {

    private static final Color GOLD = new Color(240, 200, 40), DISC = new Color(236, 234, 190);

    private TreasureArt() {
    }

    /**
     * Draws the treasure on a disc.
     */
    static void draw(Graphics2D graphics, Treasure treasure, double x, double y, double diameter) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.translate(x - diameter / 2, y - diameter / 2);
        // the pictures are 100 across
        g.scale(diameter / 100, diameter / 100);
        g.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        paint(g, new Ellipse2D.Double(1, 1, 98, 98), DISC);
        switch (treasure) {
            case SPINDLE -> {
                g.draw(new Line2D.Double(50, 12, 50, 90));
                paint(g, polygon(50, 24, 66, 46, 50, 78, 34, 46), new Color(90, 150, 170));
                g.draw(new Line2D.Double(38, 40, 62, 46));
                g.draw(new Line2D.Double(37, 52, 60, 58));
            }
            case MIRROR -> {
                paint(g, new Ellipse2D.Double(28, 14, 44, 58), new Color(90, 90, 100));
                paint(g, new Ellipse2D.Double(34, 20, 32, 46), new Color(205, 225, 235));
                paint(g, new Rectangle(45, 72, 10, 18), new Color(90, 90, 100));
            }
            case SLIPPERS -> {
                slipper(g, 0);
                slipper(g, 26);
            }
            case DOVES -> {
                paint(g, polygon(44, 48, 34, 14, 66, 42), Color.WHITE);
                paint(g, new Ellipse2D.Double(28, 42, 46, 24), Color.WHITE);
                paint(g, new Ellipse2D.Double(18, 36, 20, 20), Color.WHITE);
                paint(g, polygon(70, 50, 92, 44, 90, 66), Color.WHITE);
                paint(g, polygon(19, 44, 8, 50, 20, 52), Color.ORANGE);
            }
            case CROWN -> {
                paint(g, polygon(22, 76, 16, 34, 35, 52, 50, 24, 65, 52, 84, 34, 78, 76), GOLD);
                for (int[] tip : new int[][]{{16, 32}, {50, 22}, {84, 32}})
                    paint(g, new Ellipse2D.Double(tip[0] - 6, tip[1] - 6, 12, 12), GOLD);
            }
            case GOLDEN_BALL -> {
                for (int i = 0; i < 12; i++) {
                    double angle = i * Math.PI / 6;
                    g.draw(new Line2D.Double(50 + 30 * Math.cos(angle), 50 + 30 * Math.sin(angle),
                            50 + 42 * Math.cos(angle), 50 + 42 * Math.sin(angle)));
                }
                paint(g, new Ellipse2D.Double(28, 28, 44, 44), GOLD);
            }
            case FEATHER_BED -> {
                paint(g, new RoundRectangle2D.Double(16, 26, 68, 34, 22, 22), new Color(80, 160, 220));
                for (int i = 0; i < 6; i++)
                    paint(g, new Ellipse2D.Double(20 + i * 11, 66 + 9 * (i % 2), 7, 7), Color.WHITE);
            }
            case BOOTS -> {
                paint(g, polygon(34, 16, 62, 16, 60, 58, 84, 68, 84, 82, 32, 82), new Color(215, 60, 45));
                paint(g, new Rectangle(31, 14, 34, 14), new Color(250, 225, 200));
            }
            case BELT -> {
                paint(g, new Ellipse2D.Double(12, 32, 76, 40), new Color(200, 70, 40));
                paint(g, new Ellipse2D.Double(20, 34, 60, 24), DISC);
                paint(g, new Ellipse2D.Double(37, 52, 26, 24), Color.WHITE);
                g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
                g.drawString("7", 44, 71);
            }
            case GOOSE -> {
                paint(g, new Ellipse2D.Double(20, 44, 52, 32), GOLD);
                paint(g, polygon(56, 54, 60, 22, 72, 22, 70, 58), GOLD);
                paint(g, new Ellipse2D.Double(56, 12, 20, 18), GOLD);
                paint(g, polygon(75, 18, 90, 23, 75, 27), Color.ORANGE);
                paint(g, polygon(24, 54, 8, 42, 26, 66), GOLD);
                g.draw(new Line2D.Double(42, 76, 42, 90));
                g.draw(new Line2D.Double(54, 76, 54, 90));
            }
            case TABLE -> {
                paint(g, new Ellipse2D.Double(24, 32, 20, 16), new Color(150, 60, 40));
                paint(g, new Rectangle(50, 22, 8, 26), new Color(60, 120, 60));
                paint(g, new Ellipse2D.Double(62, 34, 18, 14), new Color(240, 220, 160));
                paint(g, new Rectangle(14, 48, 72, 10), new Color(225, 125, 40));
                paint(g, new Rectangle(20, 58, 8, 28), new Color(225, 125, 40));
                paint(g, new Rectangle(72, 58, 8, 28), new Color(225, 125, 40));
            }
            case GOLDEN_KEY -> {
                paint(g, new Rectangle(46, 38, 8, 50), GOLD);
                paint(g, new Rectangle(54, 70, 14, 7), GOLD);
                paint(g, new Rectangle(54, 81, 14, 7), GOLD);
                paint(g, new Ellipse2D.Double(34, 10, 32, 32), GOLD);
                paint(g, new Ellipse2D.Double(43, 19, 14, 14), DISC);
            }
            case LAMP -> {
                paint(g, new Ellipse2D.Double(24, 44, 50, 26), new Color(150, 150, 165));
                paint(g, polygon(68, 50, 90, 36, 92, 42, 72, 62), new Color(150, 150, 165));
                paint(g, polygon(36, 82, 44, 69, 54, 69, 62, 82), new Color(150, 150, 165));
                paint(g, new Ellipse2D.Double(42, 34, 14, 12), new Color(150, 150, 165));
                g.draw(new Arc2D.Double(8, 44, 26, 22, 60, 240, Arc2D.OPEN));
                paint(g, polygon(90, 16, 97, 31, 86, 31), Color.ORANGE);
            }
        }
        g.dispose();
    }

    private static void slipper(Graphics2D g, int y) {
        paint(g, polygon(12, 34 + y, 34, 26 + y, 58, 34 + y, 80, 22 + y, 86, 30 + y, 82, 50 + y, 76, 38 + y,
                54, 46 + y, 24, 46 + y), new Color(225, 110, 180));
    }

    private static void paint(Graphics2D g, Shape shape, Color fill) {
        g.setColor(fill);
        g.fill(shape);
        g.setColor(Color.BLACK);
        g.draw(shape);
    }

    private static Polygon polygon(int... coordinates) {
        Polygon polygon = new Polygon();
        for (int i = 0; i < coordinates.length; i += 2)
            polygon.addPoint(coordinates[i], coordinates[i + 1]);
        return polygon;
    }
}
