package core.components.grid;

/**
 * The side between two adjacent hexes, given by a hex and the direction it faces. It is stored facing E, SE or SW,
 * so the same side given from either hex is an equal HexSide.
 */
public record HexSide(HexCoord hex, HexCoord.Direction direction) {

    public HexSide {
        if (direction.ordinal() >= 3) {
            hex = hex.neighbour(direction);
            direction = direction.opposite();
        }
    }

    // the ordinal, not the enum's own hash code, so that the hash is the same in every run
    @Override
    public int hashCode() {
        return 31 * hex.hashCode() + direction.ordinal();
    }
}
