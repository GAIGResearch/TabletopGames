package core.components.grid;

import java.util.*;

/**
 * A position on a grid of hexes or squares. Each kind of position has its own Direction enum, listing the directions
 * to its neighbours clockwise from east as drawn on screen.
 * <p>
 * Positions are ordered row by row (by second(), then first()).
 * For a square grid, first() is the x-coordinate and second() is the y-coordinate.
 * For a hex grid, first() is the q-coordinate and second() is the r-coordinate (see HexCoord for details).
 */
public interface GridCoord<C extends GridCoord<C>> extends Comparable<C> {

    int first();

    int second();

    @Override
    default int compareTo(C o) {
        return second() != o.second() ? Integer.compare(second(), o.second()) : Integer.compare(first(), o.first());
    }

    /**
     * The number of steps between the positions, moving only between adjacent ones.
     */
    int distance(C other);

    /**
     * The adjacent positions, clockwise from east.
     */
    List<C> neighbours();

    /**
     * The positions split into groups connected by adjacency.
     */
    static <C extends GridCoord<C>> List<Set<C>> connectedGroups(Collection<C> positions) {
        Set<C> all = new HashSet<>(positions);
        List<Set<C>> retValue = new ArrayList<>();
        Set<C> seen = new HashSet<>();
        for (C start : all) {
            if (!seen.add(start))
                continue;
            Set<C> group = new HashSet<>();
            Deque<C> open = new ArrayDeque<>(List.of(start));
            while (!open.isEmpty()) {
                C c = open.pop();
                group.add(c);
                for (C n : c.neighbours())
                    if (all.contains(n) && seen.add(n))
                        open.push(n);
            }
            retValue.add(group);
        }
        return retValue;
    }
}
