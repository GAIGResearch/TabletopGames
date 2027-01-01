package games.lexyz.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import core.components.grid.SquareCoord;
import games.lexyz.LexyzGameState;
import games.lexyz.components.LetterCard;

public class PlaceLetter extends AbstractAction {

    public final SquareCoord cell;
    public final LetterCard card;

    public PlaceLetter(SquareCoord cell, LetterCard card) {
        this.cell = cell;
        this.card = card;
    }

    @Override
    public boolean execute(AbstractGameState gs) {
        LexyzGameState state = (LexyzGameState) gs;
        if (!card.equals(state.getCurrentLetter()))
            throw new IllegalStateException("The letter to place is not " + card);
        state.placeCurrentLetter(cell);
        return true;
    }

    @Override
    public PlaceLetter copy() {
        return this;
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof PlaceLetter other && cell.equals(other.cell) && card.equals(other.card);
    }

    @Override
    public int hashCode() {
        return 31 * cell.hashCode() + card.hashCode() + 517303;
    }

    @Override
    public String getString(AbstractGameState gs) {
        return toString();
    }

    @Override
    public String toString() {
        return "Place " + card.letter + " at row " + (cell.y() + 1) + ", column " + (cell.x() + 1);
    }
}
