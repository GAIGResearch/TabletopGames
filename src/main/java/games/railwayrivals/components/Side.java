package games.railwayrivals.components;

/**
 * The side between two adjacent hexes, across which track can be built.
 *
 * @param index       the number of this side on the map
 * @param a           the hex with the lower number
 * @param specialCost the cost printed on the map for building here, or 0 if the usual costs apply
 */
public record Side(int index, int a, int b, boolean river, int specialCost) {

    public int other(int hex) {
        if (hex != a && hex != b)
            throw new IllegalArgumentException("Hex " + hex + " is not on side " + this);
        return hex == a ? b : a;
    }
}
