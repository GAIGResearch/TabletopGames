package games.lexyz.gui;

import core.components.grid.SparseGrid;
import core.components.grid.SquareCoord;
import core.components.grid.SquareCoord.Direction;
import games.lexyz.LexyzGameState;
import games.lexyz.LexyzParameters;
import games.lexyz.components.LetterCard;
import games.lexyz.components.LexyzDictionary.WordMatch;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.geom.Rectangle2D;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * A player's board, with a bar along each word that scores.
 */
class LexyzBoardView extends JPanel {

    private static final int PREFERRED_SIZE = 350, MARGIN = 6;
    private static final Color CELL = new Color(244, 241, 231), CELL_BORDER = new Color(170, 170, 160);
    private static final Color CLICKABLE = new Color(255, 210, 0);
    private static final Color LETTER = new Color(37, 48, 45);
    private static final Color ACROSS = new Color(44, 134, 105, 80), DOWN = new Color(67, 111, 188, 80);

    private final int player;
    private final LexyzParameters params;
    private SparseGrid<SquareCoord, LetterCard> board;
    private List<WordMatch> words = List.of();
    private Set<SquareCoord> clickableCells = Set.of();
    private Function<MouseEvent, String> toolTips = e -> null;

    LexyzBoardView(int player, LexyzGameState state) {
        this.player = player;
        params = state.getParams();
        update(state);
        setPreferredSize(new Dimension(PREFERRED_SIZE, PREFERRED_SIZE));
        setMinimumSize(getPreferredSize());
        ToolTipManager.sharedInstance().registerComponent(this);
    }

    void update(LexyzGameState state) {
        board = state.getBoard(player);
        words = state.getMatches(player);
        repaint();
    }

    void setClickable(Set<SquareCoord> cells) {
        clickableCells = cells;
        repaint();
    }

    void setToolTips(Function<MouseEvent, String> toolTips) {
        this.toolTips = toolTips;
    }

    @Override
    public String getToolTipText(MouseEvent e) {
        return toolTips.apply(e);
    }

    /**
     * The cell at the point, or null if there is none.
     */
    SquareCoord cellAt(Point p) {
        for (SquareCoord cell : params.getCells())
            if (cellShape(cell).contains(p)) return cell;
        return null;
    }

    Rectangle2D cellShape(SquareCoord cell) {
        int size = params.boardSize;
        // the board is centred inside the border
        Insets insets = getInsets();
        int w = getWidth() - insets.left - insets.right, h = getHeight() - insets.top - insets.bottom;
        int step = Math.max(1, (Math.min(w, h) - 2 * MARGIN) / size);
        return new Rectangle(insets.left + (w - step * size) / 2 + cell.x() * step,
                insets.top + (h - step * size) / 2 + cell.y() * step, step, step);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        for (SquareCoord cell : params.getCells()) {
            Rectangle r = cellShape(cell).getBounds();
            g.setColor(CELL);
            g.fillRoundRect(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 10, 10);
            boolean clickable = clickableCells.contains(cell);
            g.setColor(clickable ? CLICKABLE : CELL_BORDER);
            g.setStroke(new BasicStroke(clickable ? 3 : 1));
            g.drawRoundRect(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 10, 10);
        }
        for (WordMatch word : words) drawBar(g, word);
        g.setColor(LETTER);
        for (SquareCoord cell : board.positions()) {
            Rectangle r = cellShape(cell).getBounds();
            g.setFont(getFont().deriveFont(Font.BOLD, Math.max(12f, r.height * 0.55f)));
            FontMetrics metrics = g.getFontMetrics();
            String letter = board.get(cell).toString();
            g.drawString(letter, r.x + (r.width - metrics.stringWidth(letter)) / 2,
                    r.y + (r.height + metrics.getAscent() - metrics.getDescent()) / 2);
        }
        g.dispose();
    }

    private void drawBar(Graphics2D g, WordMatch word) {
        // along the bottom of the cells for a word across, and down their right side for a word down
        Rectangle first = cellShape(word.start()).getBounds();
        int thickness = Math.max(3, first.width / 8);
        int length = word.word().length() * first.width - 8;
        if (word.direction() == Direction.EAST) {
            g.setColor(ACROSS);
            g.fillRoundRect(first.x + 4, first.y + first.height - thickness - 5, length, thickness, thickness, thickness);
        } else {
            g.setColor(DOWN);
            g.fillRoundRect(first.x + first.width - thickness - 5, first.y + 4, thickness, length, thickness, thickness);
        }
    }
}
