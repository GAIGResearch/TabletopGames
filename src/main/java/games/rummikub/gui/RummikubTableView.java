package games.rummikub.gui;

import games.rummikub.RummikubGameState;
import games.rummikub.components.RummikubSet;
import games.rummikub.components.RummikubTile;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import static games.rummikub.gui.TileArt.TILE_HEIGHT;
import static games.rummikub.gui.TileArt.TILE_WIDTH;

/**
 * The pool and the tiles played this turn, above the sets on the table.
 */
class RummikubTableView extends JComponent {

    private static final int MARGIN = 10, LABEL_HEIGHT = 20, SET_GAP = 14, ROW_GAP = 8;
    private static final int SETS_TOP = 2 * LABEL_HEIGHT + TILE_HEIGHT + 2 * MARGIN;
    private static final int PLAYED_LEFT = 130;

    private List<RummikubSet> sets = List.of();
    private List<RummikubTile> played = List.of();
    private int poolSize;
    private boolean poolOutlined, playedOutlined;
    private final Function<MouseEvent, String> toolTips;

    RummikubTableView(int width, int height, Function<MouseEvent, String> toolTips) {
        this.toolTips = toolTips;
        Dimension size = new Dimension(width, height);
        setPreferredSize(size);
        setMinimumSize(size);
        setMaximumSize(size);
        ToolTipManager.sharedInstance().registerComponent(this);
    }

    void update(RummikubGameState state) {
        sets = List.copyOf(state.getTable());
        played = List.copyOf(state.getPlayedTiles().getComponents());
        poolSize = state.getPool().getSize();
    }

    void setOutlined(boolean pool, boolean played) {
        poolOutlined = pool;
        playedOutlined = played;
        repaint();
    }

    Rectangle poolBounds() {
        return new Rectangle(MARGIN, LABEL_HEIGHT + 4, TILE_WIDTH, TILE_HEIGHT);
    }

    /**
     * @return the area of all the tiles played this turn
     */
    Rectangle playedBounds() {
        Rectangle last = playedBounds(Math.max(0, played.size() - 1));
        return new Rectangle(PLAYED_LEFT - 3, last.y - 3, last.x + last.width - PLAYED_LEFT + 6, TILE_HEIGHT + 6);
    }

    private Rectangle playedBounds(int index) {
        int space = getPreferredSize().width - PLAYED_LEFT - MARGIN;
        int width = Math.min(TILE_WIDTH, space / Math.max(1, played.size()) - 2);
        return new Rectangle(PLAYED_LEFT + index * (width + 2), LABEL_HEIGHT + 4, width, TILE_HEIGHT);
    }

    /**
     * @return the set drawn at this point, or null if there is none
     */
    RummikubSet setAt(Point point) {
        List<Rectangle> bounds = setBounds();
        for (int i = 0; i < bounds.size(); i++)
            if (bounds.get(i).contains(point)) return sets.get(i);
        return null;
    }

    /**
     * The area of each set: in rows, with tiles of the usual size, or smaller if the rows would not fit.
     */
    private List<Rectangle> setBounds() {
        for (int tileWidth = TILE_WIDTH; ; tileWidth--) {
            List<Rectangle> bounds = new ArrayList<>();
            int height = TILE_HEIGHT * tileWidth / TILE_WIDTH, x = MARGIN, y = SETS_TOP;
            for (RummikubSet set : sets) {
                int width = set.getComponents().size() * tileWidth;
                if (x > MARGIN && x + width > getPreferredSize().width - MARGIN) {
                    x = MARGIN;
                    y += height + ROW_GAP;
                }
                bounds.add(new Rectangle(x, y, width, height));
                x += width + SET_GAP;
            }
            if (y + height <= getPreferredSize().height || tileWidth == TILE_WIDTH / 2) return bounds;
        }
    }

    @Override
    public String getToolTipText(MouseEvent e) {
        return toolTips.apply(e);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        Font labels = new Font(Font.SANS_SERIF, Font.BOLD, 13);
        g.setFont(labels);
        g.setColor(Color.WHITE);
        g.drawString("Pool: " + poolSize, MARGIN, LABEL_HEIGHT - 4);
        g.drawString("Played this turn", PLAYED_LEFT, LABEL_HEIGHT - 4);
        g.drawString("Sets on the table", MARGIN, SETS_TOP - 8);

        if (poolSize > 0) TileArt.drawBack(g, poolBounds());
        if (poolOutlined) TileArt.drawOutline(g, poolBounds(), RummikubGUIManager.CLICKABLE);
        for (int i = 0; i < played.size(); i++)
            TileArt.drawTile(g, playedBounds(i), played.get(i));
        if (playedOutlined) TileArt.drawOutline(g, playedBounds(), RummikubGUIManager.CLICKABLE);

        List<Rectangle> bounds = setBounds();
        for (int s = 0; s < sets.size(); s++) {
            RummikubSet set = sets.get(s);
            List<RummikubTile> tiles = set.getComponents();
            Rectangle area = bounds.get(s);
            int width = area.width / tiles.size();
            for (int i = 0; i < tiles.size(); i++) {
                Rectangle place = new Rectangle(area.x + i * width, area.y, width, area.height);
                if (tiles.get(i).isJoker()) TileArt.drawJoker(g, place, set.representedBy(i));
                else TileArt.drawTile(g, place, tiles.get(i));
            }
        }
        g.dispose();
    }
}
