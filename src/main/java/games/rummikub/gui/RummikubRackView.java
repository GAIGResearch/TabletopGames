package games.rummikub.gui;

import games.rummikub.components.RummikubTile;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

import static games.rummikub.gui.TileArt.TILE_HEIGHT;
import static games.rummikub.gui.TileArt.TILE_WIDTH;

/**
 * A player's rack, in two rows of tiles sorted by colour. The tiles are narrower when there are too many for the rows.
 */
class RummikubRackView extends JComponent {

    static final int GAP = 2;

    private List<RummikubTile> tiles = List.of();
    private boolean faceUp;
    private Set<RummikubTile> outlined = Set.of();
    private final Function<MouseEvent, String> toolTips;

    RummikubRackView(int width, Function<MouseEvent, String> toolTips) {
        this.toolTips = toolTips;
        Dimension size = new Dimension(width, 2 * (TILE_HEIGHT + GAP));
        setPreferredSize(size);
        setMinimumSize(size);
        setMaximumSize(size);
        ToolTipManager.sharedInstance().registerComponent(this);
    }

    void update(List<RummikubTile> rack, boolean faceUp) {
        tiles = rack.stream().sorted().toList();
        this.faceUp = faceUp;
    }

    void setOutlined(Set<RummikubTile> outlined) {
        this.outlined = outlined;
        repaint();
    }

    /**
     * @return the tile drawn at this point, or null if there is none or the rack is face down
     */
    RummikubTile tileAt(Point point) {
        if (faceUp)
            for (int i = 0; i < tiles.size(); i++)
                if (bounds(i).contains(point)) return tiles.get(i);
        return null;
    }

    /**
     * @return the area of the first copy of the tile, or null if it is not on the rack
     */
    Rectangle boundsOf(RummikubTile tile) {
        int index = tiles.indexOf(tile);
        return index < 0 ? null : bounds(index);
    }

    private Rectangle bounds(int index) {
        int fullRow = getPreferredSize().width / (TILE_WIDTH + GAP);
        int perRow = Math.max(fullRow, (tiles.size() + 1) / 2);
        int width = Math.min(TILE_WIDTH, getPreferredSize().width / perRow - GAP);
        return new Rectangle(index % perRow * (width + GAP), index / perRow * (TILE_HEIGHT + GAP), width, TILE_HEIGHT);
    }

    @Override
    public String getToolTipText(MouseEvent e) {
        return toolTips.apply(e);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        for (int i = 0; i < tiles.size(); i++) {
            if (faceUp) TileArt.drawTile(g, bounds(i), tiles.get(i));
            else TileArt.drawBack(g, bounds(i));
            if (faceUp && outlined.contains(tiles.get(i)))
                TileArt.drawOutline(g, bounds(i), RummikubGUIManager.CLICKABLE);
        }
        g.dispose();
    }
}
