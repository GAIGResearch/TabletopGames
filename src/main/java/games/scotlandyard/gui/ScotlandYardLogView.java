package games.scotlandyard.gui;

import games.scotlandyard.ScotlandYardGameState;
import games.scotlandyard.components.LogEntry;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.util.List;

/**
 * Mr X's travel log: the ticket he used for each move, and the station if he surfaced.
 */
class ScotlandYardLogView extends JComponent {

    private static final int PER_ROW = 6, SLOT_WIDTH = 58, SLOT_HEIGHT = 32, GAP = 4;

    private final int nSlots;
    private ScotlandYardGameState state;
    // the outline of the last entry, or null
    private Color outline;
    private String clickToolTip;

    ScotlandYardLogView(ScotlandYardGameState state) {
        this.state = state;
        // the most moves he can make
        nSlots = state.getParams().getMaxRounds() + state.getParams().doubleMoves;
        int rows = (nSlots + PER_ROW - 1) / PER_ROW;
        Dimension size = new Dimension(PER_ROW * (SLOT_WIDTH + GAP) + GAP, rows * (SLOT_HEIGHT + GAP) + GAP);
        setPreferredSize(size);
        setMinimumSize(size);
        setMaximumSize(size);
        ToolTipManager.sharedInstance().registerComponent(this);
    }

    void update(ScotlandYardGameState state) {
        this.state = state;
        repaint();
    }

    /**
     * @param outline the colour round the last entry, or null for none
     * @param toolTip what a click on it does, or null
     */
    void setClickable(Color outline, String toolTip) {
        this.outline = outline;
        this.clickToolTip = toolTip;
        repaint();
    }

    Rectangle lastEntryBounds() {
        return boundsOf(state.getTravelLog().size() - 1);
    }

    private static Rectangle boundsOf(int slot) {
        return new Rectangle(GAP + slot % PER_ROW * (SLOT_WIDTH + GAP), GAP + slot / PER_ROW * (SLOT_HEIGHT + GAP),
                SLOT_WIDTH, SLOT_HEIGHT);
    }

    @Override
    public String getToolTipText(MouseEvent e) {
        List<LogEntry> log = state.getTravelLog();
        for (int slot = 0; slot < nSlots; slot++) {
            if (!boundsOf(slot).contains(e.getPoint())) continue;
            String text = "Move " + (slot + 1);
            if (slot < log.size()) {
                LogEntry entry = log.get(slot);
                text += ": Mr X used a " + entry.ticket() + " ticket" + (entry.surfaced() ? " and surfaced at " + entry.station() : "");
                if (slot == log.size() - 1 && clickToolTip != null)
                    text = "<html>" + text + "<br>" + clickToolTip + "</html>";
            } else if (state.getParams().surfacingMoves.contains(slot + 1)) {
                text += ": Mr X must surface";
            }
            return text;
        }
        return null;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        List<LogEntry> log = state.getTravelLog();
        for (int slot = 0; slot < nSlots; slot++) {
            Rectangle bounds = boundsOf(slot);
            LogEntry entry = slot < log.size() ? log.get(slot) : null;
            g.setColor(entry == null ? new Color(225, 225, 225) : ScotlandYardArt.colour(entry.ticket()));
            g.fillRoundRect(bounds.x, bounds.y, bounds.width, bounds.height, 8, 8);
            if (state.getParams().surfacingMoves.contains(slot + 1)) {
                g.setStroke(new BasicStroke(2.5f));
                g.setColor(new Color(150, 70, 220));
                g.drawRoundRect(bounds.x + 1, bounds.y + 1, bounds.width - 2, bounds.height - 2, 8, 8);
            }
            g.setColor(entry == null ? Color.DARK_GRAY : ScotlandYardArt.textColour(entry.ticket()));
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 10));
            g.drawString(String.valueOf(slot + 1), bounds.x + 5, bounds.y + 13);
            if (entry != null && entry.surfaced()) {
                g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
                ScotlandYardArt.drawCentred(g, String.valueOf(entry.station()), bounds.getCenterX() + 4, bounds.getCenterY() + 2);
            }
        }
        if (outline != null) {
            Rectangle bounds = lastEntryBounds();
            g.setStroke(new BasicStroke(3));
            g.setColor(outline);
            g.drawRoundRect(bounds.x - 1, bounds.y - 1, bounds.width + 2, bounds.height + 2, 9, 9);
        }
        g.dispose();
    }
}
