package games.fokus.gui;

import core.components.grid.SquareCoord;
import games.fokus.FokusGameState;
import games.fokus.FokusSetup;
import games.fokus.FokusUtils;
import games.fokus.components.FokusColour;
import games.fokus.components.FokusStack;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * The board, with the number of pieces on the top of each stack of more than one.
 */
class FokusBoardView extends JComponent {

    private static final int CELL = 70, MARGIN = 22;
    private static final Color SQUARE = new Color(240, 226, 196), LAST_ACTION = new Color(214, 190, 140);

    private final FokusSetup setup;
    private final Function<MouseEvent, String> toolTips;
    private Map<SquareCoord, FokusStack> stacks = Map.of();
    private Set<SquareCoord> lastAction = Set.of();
    private Set<SquareCoord> clickable = Set.of();
    private SquareCoord selected;

    FokusBoardView(FokusSetup setup, Function<MouseEvent, String> toolTips) {
        this.setup = setup;
        this.toolTips = toolTips;
        Dimension size = new Dimension(setup.width() * CELL + 2 * MARGIN, setup.height() * CELL + 2 * MARGIN);
        setPreferredSize(size);
        setMinimumSize(size);
        setMaximumSize(size);
        ToolTipManager.sharedInstance().registerComponent(this);
    }

    /**
     * @param lastAction the squares of the last action taken
     */
    void update(FokusGameState state, Set<SquareCoord> lastAction) {
        stacks = state.getBoard().copy().asMap();
        this.lastAction = lastAction;
    }

    void setOutlined(Set<SquareCoord> clickable, SquareCoord selected) {
        this.clickable = clickable;
        this.selected = selected;
        repaint();
    }

    /**
     * @return the square of the board at this point, or null if there is none
     */
    SquareCoord squareAt(Point point) {
        SquareCoord square = new SquareCoord(Math.floorDiv(point.x - MARGIN, CELL), Math.floorDiv(point.y - MARGIN, CELL));
        return setup.squares().contains(square) ? square : null;
    }

    Rectangle boundsOf(SquareCoord square) {
        return new Rectangle(MARGIN + square.x() * CELL, MARGIN + square.y() * CELL, CELL, CELL);
    }

    @Override
    public String getToolTipText(MouseEvent e) {
        return toolTips.apply(e);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        g.setColor(Color.WHITE);
        for (int x = 0; x < setup.width(); x++) {
            drawCentred(g, FokusUtils.columnName(x), MARGIN + x * CELL + CELL / 2, MARGIN / 2);
            drawCentred(g, FokusUtils.columnName(x), MARGIN + x * CELL + CELL / 2, getHeight() - MARGIN / 2);
        }
        for (int y = 0; y < setup.height(); y++) {
            drawCentred(g, FokusUtils.rowName(y), MARGIN / 2, MARGIN + y * CELL + CELL / 2);
            drawCentred(g, FokusUtils.rowName(y), getWidth() - MARGIN / 2, MARGIN + y * CELL + CELL / 2);
        }
        for (SquareCoord square : setup.squares()) {
            Rectangle bounds = boundsOf(square);
            g.setColor(lastAction.contains(square) ? LAST_ACTION : SQUARE);
            g.fill(bounds);
            g.setColor(Color.DARK_GRAY);
            g.draw(bounds);
        }
        stacks.forEach((square, stack) -> drawStack(g, boundsOf(square), stack));
        for (SquareCoord square : clickable)
            drawOutline(g, square, FokusGUIManager.CLICKABLE);
        if (selected != null)
            drawOutline(g, selected, FokusGUIManager.SELECTED);
        g.dispose();
    }

    private void drawStack(Graphics2D g, Rectangle bounds, FokusStack stack) {
        List<FokusColour> colours = stack.pieces().stream().map(setup.colours()::get).toList();
        Point base = new Point(bounds.x + CELL / 2, bounds.y + CELL - 4);
        PieceArt.drawStack(g, colours, base);
        if (stack.size() > 1) {
            g.setColor(colours.get(colours.size() - 1) == FokusColour.Yellow ? Color.BLACK : Color.WHITE);
            drawCentred(g, String.valueOf(stack.size()), base.x, base.y - PieceArt.height(stack.size()) + PieceArt.DEPTH / 2);
        }
    }

    private void drawOutline(Graphics2D g, SquareCoord square, Color colour) {
        Rectangle bounds = boundsOf(square);
        g.setColor(colour);
        g.setStroke(new BasicStroke(3));
        g.drawRect(bounds.x + 2, bounds.y + 2, CELL - 4, CELL - 4);
    }

    private static void drawCentred(Graphics2D g, String text, int x, int y) {
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(text, x - metrics.stringWidth(text) / 2, y + (metrics.getAscent() - metrics.getDescent()) / 2);
    }
}
