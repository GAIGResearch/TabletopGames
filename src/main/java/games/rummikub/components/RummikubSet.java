package games.rummikub.components;

import core.CoreConstants;
import core.components.Component;
import core.interfaces.IComponentContainer;

import java.util.Arrays;
import java.util.List;

/**
 * A set on the table: a run (consecutive numbers of one colour, in ascending order) or a group (one number in
 * different colours). A joker stands in the position of the tile it represents. Immutable: rearranging the table
 * makes new sets. Sets are equal when they hold the same tiles in the same places, whatever their component IDs.
 */
public class RummikubSet extends Component implements IComponentContainer<RummikubTile> {

    private final List<RummikubTile> tiles;
    // the colour of a run, which its tiles do not give if they are all jokers; null for a group
    public final TileColour runColour;
    // the lowest number of a run, or the number of a group
    public final int number;

    private RummikubSet(List<RummikubTile> tiles, TileColour runColour, int number) {
        super(CoreConstants.ComponentType.AREA, runColour == null ? "Group" : "Run");
        this.tiles = List.copyOf(tiles);
        this.runColour = runColour;
        this.number = number;
    }

    /**
     * @param tiles in ascending order, each joker in the place of the tile it represents
     */
    public static RummikubSet run(TileColour colour, int lowest, List<RummikubTile> tiles) {
        return new RummikubSet(tiles, colour, lowest);
    }

    public static RummikubSet group(int number, List<RummikubTile> tiles) {
        return new RummikubSet(tiles, null, number);
    }

    public boolean isRun() {
        return runColour != null;
    }

    /**
     * @return the tiles that the joker at this position can represent: one tile in a run or in a full group, and one of
     * each missing colour in a smaller group
     */
    public List<RummikubTile> representedBy(int position) {
        if (isRun())
            return List.of(new RummikubTile(runColour, number + position));
        List<RummikubTile> missing = Arrays.stream(TileColour.values())
                .filter(c -> tiles.stream().noneMatch(t -> t.colour == c))
                .map(c -> new RummikubTile(c, number)).toList();
        // in a full group, the jokers take the missing colours in order; they are its last tiles
        int nNumbered = TileColour.values().length - missing.size();
        return tiles.size() == TileColour.values().length ? List.of(missing.get(position - nNumbered)) : missing;
    }

    @Override
    public List<RummikubTile> getComponents() {
        return tiles;
    }

    @Override
    public CoreConstants.VisibilityMode getVisibilityMode() {
        return CoreConstants.VisibilityMode.VISIBLE_TO_ALL;
    }

    @Override
    public RummikubSet copy() {
        return this;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof RummikubSet s && runColour == s.runColour && number == s.number && tiles.equals(s.tiles);
    }

    @Override
    public int hashCode() {
        return 31 * (31 * tiles.hashCode() + number) + (isRun() ? runColour.ordinal() + 1 : 0) + 727109;
    }

    @Override
    public String toString() {
        return componentName + " " + tiles;
    }
}
