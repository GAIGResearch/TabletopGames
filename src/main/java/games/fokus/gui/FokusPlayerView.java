package games.fokus.gui;

import games.fokus.FokusGameState;
import games.fokus.components.FokusColour;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.Function;

/**
 * A player's colour, the stacks they control, their reserve and the pieces they have taken from the board.
 */
class FokusPlayerView extends JComponent {

    static final int WIDTH = 400, HEIGHT = 104;
    // the most reserve pieces that are drawn one by one
    private static final int MAX_DRAWN = 5;
    private static final Rectangle RESERVE = new Rectangle(WIDTH - 196, 24, 190, 50);

    private final int player;
    private final Function<MouseEvent, String> toolTips;
    private FokusGameState state;
    private Color reserveOutline;

    FokusPlayerView(int player, FokusGameState state, Function<MouseEvent, String> toolTips) {
        this.player = player;
        this.state = state;
        this.toolTips = toolTips;
        Dimension size = new Dimension(WIDTH, HEIGHT);
        setPreferredSize(size);
        setMinimumSize(size);
        setMaximumSize(size);
        ToolTipManager.sharedInstance().registerComponent(this);
    }

    void update(FokusGameState state) {
        this.state = state;
    }

    /**
     * @param colour the outline of the reserve, or null for none
     */
    void setReserveOutline(Color colour) {
        reserveOutline = colour;
        repaint();
    }

    Rectangle reserveBounds() {
        return RESERVE;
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
        List<FokusColour> colours = state.getSetup().colours();
        FokusColour own = colours.get(player);
        int reserves = state.getReserves(player);

        PieceArt.drawStack(g, List.of(own), new Point(34, 52));
        g.setColor(Color.WHITE);
        g.drawString("Stacks: " + state.getStacksControlled(player), 70, 34);
        g.drawString("Pieces in them: " + state.getPiecesControlled(player), 70, 52);
        g.drawString("Reserve: " + reserves, RESERVE.x + 6, RESERVE.y - 6);
        for (int i = 0; i < Math.min(reserves, MAX_DRAWN); i++)
            PieceArt.drawStack(g, List.of(own), new Point(RESERVE.x + 28 + i * 36, RESERVE.y + 40));
        if (reserveOutline != null) {
            g.setColor(reserveOutline);
            g.setStroke(new BasicStroke(3));
            g.draw(RESERVE);
            g.setStroke(new BasicStroke(1));
        }

        // the pieces taken, by colour
        g.setColor(Color.WHITE);
        g.drawString("Taken:", 14, 92);
        int x = 66;
        for (int owner = 0; owner < colours.size(); owner++) {
            g.setColor(PieceArt.colour(colours.get(owner)));
            g.fillOval(x, 80, 14, 14);
            g.setColor(Color.BLACK);
            g.drawOval(x, 80, 14, 14);
            g.setColor(Color.WHITE);
            g.drawString(String.valueOf(state.getCaptures(player, owner)), x + 19, 92);
            x += 50;
        }
        g.dispose();
    }
}
