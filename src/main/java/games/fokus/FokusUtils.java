package games.fokus;

import core.components.grid.SquareCoord;

/**
 * The names of the squares: A1 is the north-west corner of the grid, with letters to the east and numbers to the south.
 */
public final class FokusUtils {

    private FokusUtils() {
    }

    public static String columnName(int x) {
        return String.valueOf((char) ('A' + x));
    }

    public static String rowName(int y) {
        return String.valueOf(y + 1);
    }

    public static String squareName(SquareCoord square) {
        return columnName(square.x()) + rowName(square.y());
    }
}
