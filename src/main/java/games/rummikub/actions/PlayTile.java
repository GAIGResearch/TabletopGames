package games.rummikub.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.rummikub.RummikubGameState;
import games.rummikub.components.RummikubTile;

/**
 * Plays a tile from the rack. It joins a set on the table when the turn ends.
 */
public class PlayTile extends AbstractAction {

    public final RummikubTile tile;

    public PlayTile(RummikubTile tile) {
        this.tile = tile;
    }

    @Override
    public boolean execute(AbstractGameState gs) {
        ((RummikubGameState) gs).playTile(tile);
        return true;
    }

    @Override
    public PlayTile copy() {
        return this; // immutable
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof PlayTile that && tile.equals(that.tile);
    }

    @Override
    public int hashCode() {
        return tile.hashCode() + 727129;
    }

    @Override
    public String toString() {
        return "Play " + tile;
    }

    @Override
    public String getString(AbstractGameState gameState) {
        return toString();
    }
}
