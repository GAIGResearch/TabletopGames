package games.railwayrivals.components;

/**
 * A ferry from a port on the map to one abroad.
 *
 * @param index  the number of this ferry on the map
 * @param length the distance between the ports in hexes
 */
public record Ferry(int index, String homePort, int homeHex, String foreignPort, int foreignHex, int length) {
}
