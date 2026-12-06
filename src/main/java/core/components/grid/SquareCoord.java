package core.components.grid;

import java.util.ArrayList;
import java.util.List;

/**
 * A square on a grid, with x increasing to the east and y to the south.
 */
public record SquareCoord(int x, int y) implements GridCoord<SquareCoord> {

    /**
     * The four directions from a square to its neighbours, clockwise from east.
     */
    public enum Direction {
        EAST(1, 0), SOUTH(0, 1), WEST(-1, 0), NORTH(0, -1);

        private static final Direction[] VALUES = values();

        // the change in x and y of a step in this direction
        private final int dx, dy;

        Direction(int dx, int dy) {
            this.dx = dx;
            this.dy = dy;
        }

        public Direction opposite() {
            return turn(2);
        }

        /**
         * The direction steps quarter turns clockwise from this one (anticlockwise if steps is negative).
         */
        public Direction turn(int steps) {
            return VALUES[Math.floorMod(ordinal() + steps, VALUES.length)];
        }
    }

    @Override
    public int first() {
        return x;
    }

    @Override
    public int second() {
        return y;
    }

    public SquareCoord neighbour(Direction direction) {
        return new SquareCoord(x + direction.dx, y + direction.dy);
    }

    @Override
    public List<SquareCoord> neighbours() {
        List<SquareCoord> retValue = new ArrayList<>(4);
        for (Direction d : Direction.values())
            retValue.add(neighbour(d));
        return retValue;
    }

    @Override
    public int distance(SquareCoord other) {
        return Math.abs(x - other.x) + Math.abs(y - other.y);
    }

    @Override
    public String toString() {
        return "(" + x + "," + y + ")";
    }
}
