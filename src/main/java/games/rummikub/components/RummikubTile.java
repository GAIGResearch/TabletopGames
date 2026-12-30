package games.rummikub.components;

import core.CoreConstants;
import core.components.Component;

/**
 * A numbered tile of one colour, or a joker. Tiles are equal when they show the same thing, so the two copies of each
 * tile are interchangeable, as are the jokers.
 */
public class RummikubTile extends Component implements Comparable<RummikubTile> {

    // null for a joker
    public final TileColour colour;
    // 0 for a joker
    public final int number;

    private RummikubTile(TileColour colour, int number, String name) {
        super(CoreConstants.ComponentType.TOKEN, name);
        this.colour = colour;
        this.number = number;
    }

    public RummikubTile(TileColour colour, int number) {
        this(colour, number, colour + " " + number);
    }

    public static RummikubTile joker() {
        return new RummikubTile(null, 0, "JOKER");
    }

    public boolean isJoker() {
        return colour == null;
    }

    // immutable in every respect the rules use, so states share tiles; the owner id that Deck.add sets is therefore
    // shared too, and must not be relied on
    @Override
    public RummikubTile copy() {
        return this;
    }

    /**
     * By colour, then number, with jokers last.
     */
    @Override
    public int compareTo(RummikubTile other) {
        return Integer.compare(sortKey(), other.sortKey());
    }

    private int sortKey() {
        return isJoker() ? Integer.MAX_VALUE : colour.ordinal() * 1000 + number;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof RummikubTile t && colour == t.colour && number == t.number;
    }

    @Override
    public int hashCode() {
        return sortKey() + 727103;
    }

    @Override
    public String toString() {
        return componentName;
    }
}
