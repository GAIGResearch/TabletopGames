package games.fokus.components;

import java.util.ArrayList;
import java.util.List;

/**
 * A stack of one or more pieces, as the players who own them from the bottom to the top. Immutable.
 */
public record FokusStack(List<Integer> pieces) {

    public FokusStack {
        if (pieces.isEmpty())
            throw new IllegalArgumentException("A stack has at least one piece");
        pieces = List.copyOf(pieces);
    }

    public static FokusStack of(Integer... pieces) {
        return new FokusStack(List.of(pieces));
    }

    public int size() {
        return pieces.size();
    }

    /**
     * The player whose piece is on top, who controls the stack.
     */
    public int controller() {
        return pieces.get(pieces.size() - 1);
    }

    public FokusStack top(int n) {
        return new FokusStack(pieces.subList(size() - n, size()));
    }

    public FokusStack bottom(int n) {
        return new FokusStack(pieces.subList(0, n));
    }

    public FokusStack withOnTop(FokusStack other) {
        List<Integer> all = new ArrayList<>(pieces);
        all.addAll(other.pieces);
        return new FokusStack(all);
    }
}
