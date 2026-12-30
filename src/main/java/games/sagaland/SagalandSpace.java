package games.sagaland;

import games.sagaland.components.SpaceType;

/**
 * A space of the board.
 *
 * @param index its position in SagalandBoard.spaces()
 * @param tree  the position of its tree in SagalandBoard.trees(), or -1 if it has none
 * @param x     where it is drawn, as is y; the board is 1000 wide
 */
public record SagalandSpace(int index, String name, SpaceType type, int tree, int x, int y) {

    /**
     * By index and name only: the record's default would hash the type by identity, which differs from one run to the
     * next.
     */
    @Override
    public int hashCode() {
        return 31 * index + name.hashCode();
    }

    @Override
    public String toString() {
        return name;
    }
}
