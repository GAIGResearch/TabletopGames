package games.railwayrivals.components;

import java.util.List;

/**
 * The route of a train.
 *
 * @param hexes  the hexes passed through, including both ends
 * @param owners for each step from one hex to the next, the player whose track is used
 */
public record Route(List<Integer> hexes, List<Integer> owners) {

    public Route {
        if (hexes.size() != owners.size() + 1)
            throw new IllegalArgumentException(hexes.size() + " hexes do not match " + owners.size() + " steps");
        hexes = List.copyOf(hexes);
        owners = List.copyOf(owners);
    }
}
