package games.connect4;

import core.AbstractGameState;
import core.AbstractGameStateRecord;
import core.components.BoardNode;
import core.components.GridBoard;
import utilities.Pair;

import java.util.LinkedList;

/**
 * The board is written as rows of cells ({@code cells[y][x]}), each the name of its player's marker or
 * {@link Connect4Constants#emptyCell}; the markers themselves are the shared {@link Connect4Constants#playerMapping}.
 */
public class Connect4GameStateRecord extends AbstractGameStateRecord {
    final int gridBoardID;
    final String gridBoardName;
    final String[][] cells;
    final LinkedList<Pair<Integer, Integer>> winnerCells;

    public Connect4GameStateRecord(Connect4GameState gs) {
        super(gs);
        GridBoard board = gs.gridBoard;
        gridBoardID = board.getComponentID();
        gridBoardName = board.getComponentName();
        cells = new String[board.getHeight()][board.getWidth()];
        for (int y = 0; y < board.getHeight(); y++)
            for (int x = 0; x < board.getWidth(); x++) {
                BoardNode cell = board.getElement(x, y);
                cells[y][x] = cell == null ? Connect4Constants.emptyCell : cell.getComponentName();
            }
        winnerCells = gs.winnerCells;
    }

    @SuppressWarnings("unused") // for JSON
    private Connect4GameStateRecord() {
        gridBoardID = -1;
        gridBoardName = null;
        cells = null;
        winnerCells = null;
    }

    @Override
    protected void restoreGame(AbstractGameState state) {
        Connect4GameState c4 = (Connect4GameState) state;
        int height = cells.length, width = height == 0 ? 0 : cells[0].length;
        GridBoard board = GridBoard.instantiateWithComponentID(width, height, gridBoardName, gridBoardID);
        for (int y = 0; y < height; y++)
            for (int x = 0; x < width; x++)
                board.setElement(x, y, marker(cells[y][x]));
        c4.gridBoard = board;
        c4.winnerCells = new LinkedList<>(winnerCells);
    }

    /** The player's marker with the name, or null for an empty cell. */
    private static BoardNode marker(String name) {
        for (BoardNode marker : Connect4Constants.playerMapping)
            if (marker.getComponentName().equals(name)) return marker;
        if (!name.equals(Connect4Constants.emptyCell))
            throw new IllegalArgumentException("No Connect4 marker named " + name);
        return null;
    }
}
