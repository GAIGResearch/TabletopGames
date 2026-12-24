package games.lexyz;

import core.AbstractParameters;
import core.components.grid.SquareCoord;
import evaluation.optimisation.TunableParameters;
import games.lexyz.components.LexyzDictionary;

import java.util.ArrayList;
import java.util.List;

public class LexyzParameters extends TunableParameters<LexyzParameters> {

    public static final int MIN_BOARD_SIZE = 2, MAX_BOARD_SIZE = 6;

    // the letters with one card in the deck, then those with two cards, and so on
    private static final String[] LETTERS_BY_COUNT = {"WVZXJQ", "CYHGBKF", "DUPM", "RLTN", "SEAOI"};

    public int boardSize = 5;
    public int pointsFor2Letters = 1;
    public int pointsFor3Letters = 3;
    public int pointsFor4Letters = 7;
    public int pointsFor5Letters = 10;
    public int pointsFor6Letters = 15;
    // the vowels in a deal, as a proportion of its letters
    public double minVowelProportion = 0.32;
    public double maxVowelProportion = 0.48;
    // the number of times that a letter in the deal may be the same as the one before it
    public int maxAdjacentRepeats = 1;
    public String dictionaryFile = "data/lexyz/words.txt";

    // indexed by word length
    private int[] wordPoints;
    // shared by all the actions and boards, to save creating them again
    private List<SquareCoord> cells;
    private LexyzDictionary dictionary;

    public LexyzParameters() {
        addTunableParameter("boardSize", 5, List.of(2, 3, 4, 5, 6));
        addTunableParameter("pointsFor2Letters", 1, List.of(0, 1, 2));
        addTunableParameter("pointsFor3Letters", 3, List.of(1, 2, 3, 4, 5));
        addTunableParameter("pointsFor4Letters", 7, List.of(3, 5, 7, 9));
        addTunableParameter("pointsFor5Letters", 10, List.of(5, 8, 10, 12, 15));
        addTunableParameter("pointsFor6Letters", 15, List.of(6, 10, 15, 20));
        addTunableParameter("minVowelProportion", 0.32);
        addTunableParameter("maxVowelProportion", 0.48);
        addTunableParameter("maxAdjacentRepeats", 1);
        addTunableParameter("dictionaryFile", "data/lexyz/words.txt");
        _reset();
    }

    @Override
    public void _reset() {
        boardSize = (int) getParameterValue("boardSize");
        if (boardSize < MIN_BOARD_SIZE || boardSize > MAX_BOARD_SIZE)
            throw new IllegalArgumentException("boardSize must be from " + MIN_BOARD_SIZE + " to " + MAX_BOARD_SIZE + ", not " + boardSize);
        pointsFor2Letters = (int) getParameterValue("pointsFor2Letters");
        pointsFor3Letters = (int) getParameterValue("pointsFor3Letters");
        pointsFor4Letters = (int) getParameterValue("pointsFor4Letters");
        pointsFor5Letters = (int) getParameterValue("pointsFor5Letters");
        pointsFor6Letters = (int) getParameterValue("pointsFor6Letters");
        wordPoints = new int[]{0, 0, pointsFor2Letters, pointsFor3Letters, pointsFor4Letters, pointsFor5Letters, pointsFor6Letters};
        minVowelProportion = (double) getParameterValue("minVowelProportion");
        maxVowelProportion = (double) getParameterValue("maxVowelProportion");
        maxAdjacentRepeats = (int) getParameterValue("maxAdjacentRepeats");
        dictionaryFile = (String) getParameterValue("dictionaryFile");
        dictionary = null;
        List<SquareCoord> newCells = new ArrayList<>();
        for (int y = 0; y < boardSize; y++)
            for (int x = 0; x < boardSize; x++)
                newCells.add(new SquareCoord(x, y));
        cells = List.copyOf(newCells);
    }

    public LexyzDictionary getDictionary() {
        // Parameters are often created without a game being played, so the file is loaded on first use.
        // Games on other threads may share these Parameters, so the field is read only once.
        LexyzDictionary result = dictionary;
        if (result == null) {
            result = LexyzDictionary.load(dictionaryFile);
            dictionary = result;
        }
        return result;
    }

    /**
     * The number of cells on a board, which is also the number of letters in a deal.
     */
    public int getNCells() {
        return boardSize * boardSize;
    }

    /**
     * The cells of a board, row by row from the top left.
     */
    public List<SquareCoord> getCells() {
        return cells;
    }

    public boolean isOnBoard(SquareCoord cell) {
        return cell.x() >= 0 && cell.y() >= 0 && cell.x() < boardSize && cell.y() < boardSize;
    }

    public int getWordPoints(int length) {
        return wordPoints[length];
    }

    /**
     * An upper bound on the score of a board.
     */
    public int getMaxScore() {
        // as if every run of two or more cells in a line were a word
        int line = 0;
        for (int length = 2; length <= boardSize; length++)
            line += (boardSize - length + 1) * wordPoints[length];
        return 2 * boardSize * line;
    }

    public int getMinVowels() {
        return (int) Math.round(minVowelProportion * getNCells());
    }

    public int getMaxVowels() {
        return (int) Math.round(maxVowelProportion * getNCells());
    }

    /**
     * The number of cards in the deck with the letter.
     */
    public int getLetterCount(char letter) {
        for (int i = 0; i < LETTERS_BY_COUNT.length; i++)
            if (LETTERS_BY_COUNT[i].indexOf(letter) >= 0) return i + 1;
        return 0;
    }

    @Override
    protected AbstractParameters _copy() {
        return new LexyzParameters();
    }

    @Override
    protected boolean _equals(Object o) {
        return o instanceof LexyzParameters;
    }

    @Override
    public LexyzParameters instantiate() {
        return this;
    }
}
