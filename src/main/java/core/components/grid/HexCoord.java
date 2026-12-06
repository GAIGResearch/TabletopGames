package core.components.grid;

import java.util.ArrayList;
import java.util.List;

/**
 * A hex on a grid of pointy-topped hexes, in axial coordinates: q increases to the east and r to the south-east.
 * <p>
 * Pointy-topped hexes have a corner at the top and sit in rows, each shifted half a hex from the row above. r is the
 * row, counted down the screen, and q the position along it. Because r increases to the south-east rather than
 * straight down, the hexes with the same q form a line slanting to the south-east, not a column. The origin and its
 * neighbours are:
 * <pre>
 *       (0,-1)  (1,-1)
 *   (-1,0)  (0,0)   (1,0)
 *       (-1,1)  (0,1)
 * </pre>
 * Offset converts to and from the column and row of a rectangular array. See
 * <a href="https://www.redblobgames.com/grids/hexagons/">Red Blob Games</a> for a full account of hex grids.
 * <p>
 * Corners are numbered 0 to 5 clockwise from the top right, so the side facing Direction.E.turn(c) runs from corner c
 * to corner c + 1.
 */
public record HexCoord(int q, int r) implements GridCoord<HexCoord> {

    public static final HexCoord ORIGIN = new HexCoord(0, 0);

    /**
     * The six directions from a hex to its neighbours, clockwise from east.
     */
    public enum Direction {
        EAST(1, 0), SE(0, 1), SW(-1, 1), WEST(-1, 0),
        NW(0, -1), NE(1, -1);

        private static final Direction[] VALUES = values();

        // the change in q and r of a step in this direction
        private final int dq, dr;

        Direction(int dq, int dr) {
            this.dq = dq;
            this.dr = dr;
        }

        public Direction opposite() {
            return turn(3);
        }

        /**
         * The direction steps sixths of a turn clockwise from this one (anticlockwise if steps is negative).
         */
        public Direction turn(int steps) {
            return VALUES[Math.floorMod(ordinal() + steps, VALUES.length)];
        }
    }

    /**
     * The layout of a rectangular array of hexes. Rows are numbered down the screen, and either the even rows
     * (EVEN_R) or the odd rows (ODD_R) are shifted half a hex to the right.
     */
    public enum Offset {EVEN_R, ODD_R}

    /**
     * The hex at the column and row of an array laid out with the offset. The row is r.
     */
    public static HexCoord fromOffset(int col, int row, Offset offset) {
        return new HexCoord(col - (row + shift(row, offset)) / 2, row);
    }

    /**
     * The column of the hex in an array laid out with the offset. The row is r.
     */
    public int offsetCol(Offset offset) {
        return q + (r + shift(r, offset)) / 2;
    }

    private static int shift(int row, Offset offset) {
        // row + shift is even, so halving it is exact for negative rows too
        return offset == Offset.EVEN_R ? (row & 1) : -(row & 1);
    }

    /**
     * Every hex within radius steps of the origin, row by row.
     */
    public static List<HexCoord> hexagon(int radius) {
        List<HexCoord> retValue = new ArrayList<>();
        for (int r = -radius; r <= radius; r++)
            for (int q = Math.max(-radius, -r - radius); q <= Math.min(radius, -r + radius); q++)
                retValue.add(new HexCoord(q, r));
        return retValue;
    }

    /**
     * The hexes exactly radius steps from this one, clockwise, ending with the one radius steps to the north-west.
     * The k-th hex (from 0) is a step in direction E.turn(k / radius) from the one before it.
     */
    public List<HexCoord> ring(int radius) {
        List<HexCoord> retValue = new ArrayList<>(6 * radius);
        HexCoord h = this;
        for (int i = 0; i < radius; i++)
            h = h.neighbour(Direction.NW);
        for (Direction d : Direction.values())
            for (int i = 0; i < radius; i++) {
                h = h.neighbour(d);
                retValue.add(h);
            }
        return retValue;
    }

    @Override
    public int first() {
        return q;
    }

    @Override
    public int second() {
        return r;
    }

    public HexCoord neighbour(Direction direction) {
        return new HexCoord(q + direction.dq, r + direction.dr);
    }

    @Override
    public List<HexCoord> neighbours() {
        List<HexCoord> retValue = new ArrayList<>(6);
        for (Direction d : Direction.values())
            retValue.add(neighbour(d));
        return retValue;
    }

    @Override
    public int distance(HexCoord other) {
        int dq = q - other.q, dr = r - other.r;
        return (Math.abs(dq) + Math.abs(dr) + Math.abs(dq + dr)) / 2;
    }

    @Override
    public String toString() {
        return "(" + q + "," + r + ")";
    }
}
