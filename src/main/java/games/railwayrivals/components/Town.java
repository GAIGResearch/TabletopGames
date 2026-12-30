package games.railwayrivals.components;

import java.util.List;

/**
 * A town on the map.
 *
 * @param numbers the two-digit die numbers that send a run to the town, of which the larger towns have several
 */
public record Town(String name, int hex, List<Integer> numbers) {
}
