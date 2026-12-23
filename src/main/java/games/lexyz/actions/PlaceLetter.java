package games.lexyz.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.lexyz.LexyzGameState;

public class PlaceLetter extends AbstractAction {
    public final int cell;
    public final byte letter;

    public PlaceLetter(int cell, byte letter) {
        this.cell = cell;
        this.letter = letter;
    }

    @Override
    public boolean execute(AbstractGameState gs) {
        ((LexyzGameState) gs).place(cell, letter);
        return true;
    }

    @Override
    public PlaceLetter copy() { return new PlaceLetter(cell, letter); }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof PlaceLetter other && cell == other.cell && letter == other.letter;
    }

    @Override
    public int hashCode() { return 31 * cell + letter; }

    @Override
    public String getString(AbstractGameState gs) {
        int size = ((LexyzGameState) gs).getBoardSize();
        return "Place " + (char) ('A' + letter - 1) + " at row " + (cell / size + 1) + ", column " + (cell % size + 1);
    }

    @Override
    public String toString() { return "Place " + (char) ('A' + letter - 1) + " at cell " + cell; }
}
