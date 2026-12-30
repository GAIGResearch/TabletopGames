package games.scotlandyard.gui;

import games.scotlandyard.ScotlandYardGameState;
import games.scotlandyard.components.Ticket;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.util.Map;
import java.util.function.BiFunction;

/**
 * The tickets of one detective, or of Mr X with his double move cards. The cells are numbered as the Ticket types, and
 * then DOUBLE.
 */
class ScotlandYardTicketsView extends JComponent {

    static final int MR_X = -1, DOUBLE = Ticket.values().length;
    private static final int CELL_WIDTH = 60, CELL_HEIGHT = 30, GAP = 6, LEFT = 46;
    static final int WIDTH = LEFT + (DOUBLE + 1) * (CELL_WIDTH + GAP), HEIGHT = 38;

    private final int owner;
    private final int nCells;
    private final BiFunction<Integer, Integer, String> toolTips;
    private ScotlandYardGameState state;
    private Map<Integer, Color> outlines = Map.of();

    /**
     * @param owner    the detective, or MR_X
     * @param toolTips the tooltip for an owner and a cell
     */
    ScotlandYardTicketsView(int owner, ScotlandYardGameState state, BiFunction<Integer, Integer, String> toolTips) {
        this.owner = owner;
        this.state = state;
        this.toolTips = toolTips;
        // detectives have neither black tickets nor double moves
        nCells = owner == MR_X ? DOUBLE + 1 : Ticket.BLACK.ordinal();
        Dimension size = new Dimension(WIDTH, HEIGHT);
        setPreferredSize(size);
        setMinimumSize(size);
        setMaximumSize(size);
        ToolTipManager.sharedInstance().registerComponent(this);
    }

    void update(ScotlandYardGameState state) {
        this.state = state;
        repaint();
    }

    void setOutlines(Map<Integer, Color> outlines) {
        this.outlines = outlines;
        repaint();
    }

    /**
     * The cell at this point, or -1 if there is none.
     */
    int cellAt(Point point) {
        for (int cell = 0; cell < nCells; cell++)
            if (boundsOf(cell).contains(point)) return cell;
        return -1;
    }

    Rectangle boundsOf(int cell) {
        return new Rectangle(LEFT + cell * (CELL_WIDTH + GAP), 4, CELL_WIDTH, CELL_HEIGHT);
    }

    @Override
    public String getToolTipText(MouseEvent e) {
        int cell = cellAt(e.getPoint());
        return cell == -1 ? null : toolTips.apply(owner, cell);
    }

    private int count(int cell) {
        if (cell == DOUBLE) return state.getDoubleMoves();
        Ticket ticket = Ticket.values()[cell];
        return owner == MR_X ? state.getMrXTickets(ticket) : state.getDetectiveTickets(owner, ticket);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        boolean moving = state.isNotTerminal() && (owner == MR_X ? state.getCurrentPlayer() == ScotlandYardGameState.MR_X
                : state.getCurrentPlayer() == state.getPlayerOf(owner) && state.isToMove(owner)
                && (state.getParams().freeDetectiveOrder || owner == state.getNextDetective()));
        if (moving) {
            g.setColor(new Color(255, 255, 255, 90));
            g.fillRoundRect(0, 0, LEFT - GAP, HEIGHT, 10, 10);
        }
        if (owner == MR_X) ScotlandYardArt.drawMrX(g, 20, HEIGHT / 2.0, 13);
        else ScotlandYardArt.drawDetective(g, owner, 20, HEIGHT / 2.0, 13);
        for (int cell = 0; cell < nCells; cell++) {
            Rectangle bounds = boundsOf(cell);
            Ticket ticket = cell == DOUBLE ? null : Ticket.values()[cell];
            int count = count(cell);
            Graphics2D cellGraphics = (Graphics2D) g.create();
            if (count == 0) cellGraphics.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.35f));
            cellGraphics.setColor(ticket == null ? Color.WHITE : ScotlandYardArt.colour(ticket));
            cellGraphics.fillRoundRect(bounds.x, bounds.y, bounds.width, bounds.height, 8, 8);
            cellGraphics.setColor(ticket == null ? Color.BLACK : ScotlandYardArt.textColour(ticket));
            cellGraphics.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 10));
            String name = ticket == null ? "Double" : ticket == Ticket.UNDERGROUND ? "Undergr." : ticket.toString();
            ScotlandYardArt.drawCentred(cellGraphics, name, bounds.getCenterX(), bounds.y + 8);
            cellGraphics.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
            ScotlandYardArt.drawCentred(cellGraphics, String.valueOf(count), bounds.getCenterX(), bounds.y + 21);
            cellGraphics.dispose();
            if (outlines.containsKey(cell)) {
                g.setStroke(new BasicStroke(3));
                g.setColor(outlines.get(cell));
                g.drawRoundRect(bounds.x - 1, bounds.y - 1, bounds.width + 2, bounds.height + 2, 9, 9);
            }
        }
        g.dispose();
    }
}
