package games.railwayrivals.components;

/**
 * A run between two destinations, each given by its number on the map: 11 to 66 for a town, and 1 to 6 for a special
 * destination, which only the second can be.
 */
public record Run(int from, int to) {
}
