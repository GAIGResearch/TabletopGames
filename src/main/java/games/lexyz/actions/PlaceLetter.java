package games.lexyz.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.lexyz.LexyzGameState;
import games.lexyz.LexyzUtils;

import java.util.Objects;

public class PlaceLetter extends AbstractAction {

    // counted row by row from the top left
    public final int cell;
    // a letter code (see LexyzUtils.code)
    public final byte letter;

    public PlaceLetter(int cell, byte letter) {
        this.cell = cell;
        this.letter = letter;
    }

    @Override
    public boolean execute(AbstractGameState gs) {
        LexyzGameState state = (LexyzGameState) gs;
        if (letter != state.getCurrentLetter())
            throw new IllegalStateException("The letter to place is not " + LexyzUtils.letter(letter));
        state.placeLetter(cell, letter);
        return true;
    }

    @Override
    public PlaceLetter copy() {
        return this;
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof PlaceLetter other && cell == other.cell && letter == other.letter;
    }

    @Override
    public int hashCode() {
        return Objects.hash(cell, letter) + 517303;
    }

    @Override
    public String getString(AbstractGameState gs) {
        int size = ((LexyzGameState) gs).getBoardSize();
        return "Place " + LexyzUtils.letter(letter) + " at row " + (cell / size + 1) + ", column " + (cell % size + 1);
    }

    @Override
    public String toString() {
        return "Place " + LexyzUtils.letter(letter) + " at cell " + cell;
    }
}
