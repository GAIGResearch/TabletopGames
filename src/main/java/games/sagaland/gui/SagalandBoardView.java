package games.sagaland.gui;

import games.sagaland.SagalandBoard;
import games.sagaland.SagalandGameState;
import games.sagaland.SagalandSpace;
import games.sagaland.components.SpaceType;
import games.sagaland.components.Treasure;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.*;
import java.util.List;
import java.util.function.Function;

/**
 * The board, with the pieces, the trees, the top card of the draw deck and the dice.
 */
class SagalandBoardView extends JComponent {

    private static final double SCALE = 0.88;
    private static final int RADIUS = 14, TREE_WIDTH = 26, TREE_HEIGHT = 40, TILE = 46;
    private static final Color[] COLOURS = {new Color(215, 40, 40), new Color(40, 90, 220), new Color(245, 205, 30),
            new Color(20, 160, 60), new Color(150, 60, 180), new Color(225, 170, 110)};
    private static final Color ROAD = new Color(240, 230, 170), FOREST = new Color(30, 78, 46),
            TREE = new Color(170, 215, 255);

    // the names of the tiles beside the dice, besides their numbers
    static final String MAGIC = "Magic", ROLL = "Roll";

    private final SagalandBoard board;
    private final BoardArt art;
    private final Function<MouseEvent, String> toolTips;
    private SagalandGameState state;
    // the treasures to show by their trees
    private Map<SagalandSpace, Treasure> known = Map.of();
    private List<String> tiles = List.of();
    // what is outlined, and in which colour
    private Map<SagalandSpace, Color> spaceOutlines = Map.of();
    private Map<Integer, Color> tileOutlines = Map.of();
    private Color cardOutline;

    SagalandBoardView(SagalandGameState state, Function<MouseEvent, String> toolTips) {
        this.state = state;
        this.board = state.getBoard();
        this.art = new BoardArt(board.fileName);
        this.toolTips = toolTips;
        Dimension size = new Dimension(scaled(art.width), scaled(art.height));
        setPreferredSize(size);
        setMinimumSize(size);
        setMaximumSize(size);
        ToolTipManager.sharedInstance().registerComponent(this);
    }

    static Color colour(int player) {
        return COLOURS[player];
    }

    private static int scaled(double length) {
        return (int) Math.round(length * SCALE);
    }

    private static Point scaled(Point point) {
        return new Point(scaled(point.x), scaled(point.y));
    }

    private static Rectangle scaled(Rectangle r) {
        return new Rectangle(scaled(r.x), scaled(r.y), scaled(r.width), scaled(r.height));
    }

    /**
     * @param tiles the dice still to use, and anything else to show beside them
     */
    void update(SagalandGameState state, Map<SagalandSpace, Treasure> known, List<String> tiles) {
        this.state = state;
        this.known = known;
        this.tiles = tiles;
    }

    void setOutlines(Map<SagalandSpace, Color> spaces, Map<Integer, Color> tiles, Color card) {
        spaceOutlines = spaces;
        tileOutlines = tiles;
        cardOutline = card;
        repaint();
    }

    /**
     * The space at this point, or the space beside the tree there, or null if there is neither.
     */
    SagalandSpace spaceAt(Point point) {
        for (SagalandSpace space : board.spaces())
            if (boundsOf(space).contains(point)) return space;
        for (SagalandSpace tree : board.trees())
            if (state.hidesTreasure(tree) && treeBounds(tree).contains(point)) return tree;
        return null;
    }

    /**
     * The position in the tiles of the one at this point, or -1 if there is none.
     */
    int tileAt(Point point) {
        for (int i = 0; i < tiles.size(); i++)
            if (tileBounds(i).contains(point)) return i;
        return -1;
    }

    Rectangle boundsOf(SagalandSpace space) {
        Point centre = centreOf(space);
        return new Rectangle(centre.x - RADIUS, centre.y - RADIUS, 2 * RADIUS, 2 * RADIUS);
    }

    Rectangle tileBounds(int i) {
        Point corner = scaled(art.dice);
        return new Rectangle(corner.x, corner.y + i * (TILE + 10), TILE, TILE);
    }

    Rectangle cardBounds() {
        return scaled(art.courtyard);
    }

    private Point centreOf(SagalandSpace space) {
        return new Point(scaled(space.x()), scaled(space.y()));
    }

    private Rectangle treeBounds(SagalandSpace space) {
        Point centre = scaled(art.trees.get(space.name()));
        return new Rectangle(centre.x - TREE_WIDTH / 2, centre.y - TREE_HEIGHT / 2, TREE_WIDTH, TREE_HEIGHT);
    }

    @Override
    public String getToolTipText(MouseEvent e) {
        return toolTips.apply(e);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        drawLand(g);
        g.setStroke(new BasicStroke(4));
        g.setColor(new Color(225, 215, 90));
        for (SagalandSpace space : board.spaces())
            for (SagalandSpace next : board.neighbours(space)) {
                Point a = centreOf(space), b = centreOf(next);
                g.drawLine(a.x, a.y, b.x, b.y);
            }
        g.setStroke(new BasicStroke(1.5f));
        for (SagalandSpace space : board.spaces())
            drawSpace(g, space);
        for (SagalandSpace tree : board.trees())
            if (state.hidesTreasure(tree)) drawTree(g, tree);
        for (int p = 0; p < state.getNPlayers(); p++) {
            SagalandSpace position = state.getPosition(p);
            Point at = position == null ? scaled(art.houses.get(p)) : centreOf(position);
            drawPiece(g, colour(p), at.x, at.y + 6);
        }
        drawCard(g);
        for (int i = 0; i < tiles.size(); i++)
            drawTile(g, i);

        g.setStroke(new BasicStroke(3));
        spaceOutlines.forEach((space, colour) -> {
            g.setColor(colour);
            Rectangle r = boundsOf(space);
            g.drawOval(r.x - 3, r.y - 3, r.width + 6, r.height + 6);
        });
        tileOutlines.forEach((i, colour) -> {
            g.setColor(colour);
            g.draw(tileBounds(i));
        });
        if (cardOutline != null) {
            g.setColor(cardOutline);
            g.draw(cardBounds());
        }
        g.dispose();
    }

    private void drawLand(Graphics2D g) {
        g.setColor(new Color(92, 140, 66));
        g.fillRect(0, 0, getWidth(), getHeight());
        Path2D river = new Path2D.Double();
        for (Point p : art.river)
            if (river.getCurrentPoint() == null) river.moveTo(p.x * SCALE, p.y * SCALE);
            else river.lineTo(p.x * SCALE, p.y * SCALE);
        g.setStroke(new BasicStroke(30, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(130, 180, 225));
        g.draw(river);
        g.setStroke(new BasicStroke(2));

        Rectangle castle = scaled(art.castle);
        fillAndDraw(g, castle, new Color(190, 200, 215));
        for (int x : new int[]{castle.x, castle.x + castle.width})
            for (int y : new int[]{castle.y, castle.y + castle.height}) {
                fillAndDraw(g, new Rectangle(x - 9, y - 12, 18, 26), new Color(170, 182, 200));
                fillAndDraw(g, new Polygon(new int[]{x - 13, x, x + 13}, new int[]{y - 12, y - 32, y - 12}, 3),
                        new Color(225, 170, 40));
            }
        for (Point house : art.houses) {
            Point p = scaled(house);
            fillAndDraw(g, new Polygon(new int[]{p.x - 26, p.x, p.x + 26}, new int[]{p.y - 14, p.y - 34, p.y - 14}, 3),
                    new Color(200, 80, 40));
            fillAndDraw(g, new Rectangle(p.x - 20, p.y - 14, 40, 32), new Color(245, 235, 210));
        }
    }

    private static void fillAndDraw(Graphics2D g, Shape shape, Color fill) {
        g.setColor(fill);
        g.fill(shape);
        g.setColor(Color.DARK_GRAY);
        g.draw(shape);
    }

    private void drawSpace(Graphics2D g, SagalandSpace space) {
        Rectangle r = boundsOf(space);
        Ellipse2D circle = new Ellipse2D.Double(r.x, r.y, r.width, r.height);
        fillAndDraw(g, circle, switch (space.type()) {
            case FOREST -> FOREST;
            case TREE, KEY -> TREE;
            default -> ROAD;
        });
        int x = (int) r.getCenterX(), y = (int) r.getCenterY();
        if (space.type() == SpaceType.START) {
            for (int i = 0; i < 4; i++) {
                double dx = 10 * Math.cos(i * Math.PI / 4), dy = 10 * Math.sin(i * Math.PI / 4);
                g.drawLine((int) Math.round(x - dx), (int) Math.round(y - dy), (int) Math.round(x + dx), (int) Math.round(y + dy));
            }
        } else if (space.type() == SpaceType.KEY) {
            g.drawOval(x - 4, y - 10, 8, 8);
            g.drawLine(x, y - 2, x, y + 9);
            g.drawLine(x, y + 9, x + 5, y + 9);
            g.drawLine(x, y + 5, x + 5, y + 5);
        }
    }

    private void drawTree(Graphics2D g, SagalandSpace space) {
        Rectangle r = treeBounds(space);
        int x = r.x + r.width / 2;
        fillAndDraw(g, new Polygon(new int[]{r.x, x, r.x + r.width}, new int[]{r.y + r.height - 6, r.y, r.y + r.height - 6}, 3),
                new Color(12, 100, 45));
        Treasure treasure = known.get(space);
        if (treasure != null)
            TreasureArt.draw(g, treasure, x, r.y + r.height - 14, 30);
        else if (state.getWantedTreasure() != null && state.isRuledOut(state.getWantedTreasure(), space)) {
            g.setColor(new Color(235, 60, 50));
            g.setStroke(new BasicStroke(4));
            g.drawLine(x - 7, r.y + 14, x + 7, r.y + 28);
            g.drawLine(x - 7, r.y + 28, x + 7, r.y + 14);
            g.setStroke(new BasicStroke(1.5f));
        }
        // the players who know what is under the tree
        int dot = 0;
        for (int p = 0; p < state.getNPlayers(); p++)
            if (state.getKnownTreasure(p, space) != null)
                fillAndDraw(g, new Ellipse2D.Double(r.x - 6 + 8 * dot++, r.y + r.height + 1, 7, 7), colour(p));
    }

    static void drawPiece(Graphics2D g, Color colour, int x, int y) {
        fillAndDraw(g, new Polygon(new int[]{x - 9, x - 4, x + 4, x + 9}, new int[]{y + 4, y - 14, y - 14, y + 4}, 4), colour);
        fillAndDraw(g, new Ellipse2D.Double(x - 10, y - 18, 20, 7), colour);
        fillAndDraw(g, new Ellipse2D.Double(x - 6, y - 25, 12, 11), colour);
    }

    private void drawCard(Graphics2D g) {
        Rectangle r = cardBounds();
        Treasure wanted = state.getWantedTreasure();
        if (wanted == null) {
            fillAndDraw(g, r, Color.GRAY);
            return;
        }
        fillAndDraw(g, r, new Color(250, 246, 225));
        TreasureArt.draw(g, wanted, r.getCenterX(), r.y + 38, 62);
        g.setColor(Color.BLACK);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        int y = r.y + 86;
        for (String word : wanted.toString().split(" ")) {
            g.drawString(word, (int) r.getCenterX() - g.getFontMetrics().stringWidth(word) / 2, y);
            y += 14;
        }
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
        String left = state.getDrawDeck().getSize() + (state.getDrawDeck().getSize() == 1 ? " card" : " cards");
        g.drawString(left, (int) r.getCenterX() - g.getFontMetrics().stringWidth(left) / 2, r.y + r.height - 5);
    }

    private void drawTile(Graphics2D g, int i) {
        Rectangle r = tileBounds(i);
        String tile = tiles.get(i);
        boolean die = Character.isDigit(tile.charAt(0));
        fillAndDraw(g, r, die ? Color.WHITE : tile.equals(MAGIC) ? new Color(205, 170, 255) : new Color(255, 230, 150));
        g.setColor(Color.BLACK);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, die ? 26 : 13));
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(tile, (int) r.getCenterX() - metrics.stringWidth(tile) / 2,
                (int) r.getCenterY() + (metrics.getAscent() - metrics.getDescent()) / 2);
    }
}
