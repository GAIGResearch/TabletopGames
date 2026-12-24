package games.lexyz;

import core.AbstractGameState;
import core.AbstractParameters;
import core.components.Component;
import core.interfaces.IPrintable;
import games.GameType;
import games.lexyz.components.LexyzDictionary;

import java.util.Arrays;
import java.util.List;

/**
 * Letters are held as codes (see LexyzUtils.code), with LexyzUtils.EMPTY for an empty cell. The cells of a board are
 * numbered row by row from the top left.
 * <p>
 * boards - the letter in each cell of each player's board
 * scores - the points for the words on each player's board
 * deal - the letters to place, in order
 * nRevealed - the number of letters in the deal that have been revealed, including the one to place
 */
public class LexyzGameState extends AbstractGameState implements IPrintable {

    // Arrays rather than Components, as this is much faster to copy and to score
    byte[][] boards;
    int[] scores;
    byte[] deal;
    int nRevealed;

    public LexyzGameState(AbstractParameters parameters, int nPlayers) {
        super(parameters, nPlayers);
    }

    @Override
    protected GameType _getGameType() {
        return GameType.Lexyz;
    }

    @Override
    protected List<Component> _getAllComponents() {
        return List.of();
    }

    private LexyzParameters params() {
        return (LexyzParameters) gameParameters;
    }

    public int getBoardSize() {
        return params().boardSize;
    }

    /**
     * The letter to place, or LexyzUtils.EMPTY once the game is over.
     */
    public byte getCurrentLetter() {
        return isNotTerminal() ? deal[nRevealed - 1] : LexyzUtils.EMPTY;
    }

    /**
     * A copy of the player's board.
     */
    public byte[] getBoard(int player) {
        return boards[player].clone();
    }

    /**
     * The number of cards of each letter that have not been revealed, indexed by letter code. This includes the cards that are not in the deal.
     */
    public int[] getUnseenCounts() {
        int[] counts = params().getLetterCounts();
        for (int i = 0; i < nRevealed; i++) counts[deal[i]]--;
        return counts;
    }

    public List<LexyzDictionary.WordMatch> getMatches(int player) {
        return params().getDictionary().matches(boards[player], params());
    }

    /**
     * Also updates the current player's score.
     */
    public void placeLetter(int cell, byte letter) {
        int player = getCurrentPlayer();
        byte[] board = boards[player];
        if (cell < 0 || cell >= board.length || board[cell] != LexyzUtils.EMPTY)
            throw new IllegalArgumentException("Cell " + cell + " is not an empty cell on the board of player " + player);
        // only the words in the row and column of the cell can change
        int before = scoreThrough(board, cell);
        board[cell] = letter;
        scores[player] += scoreThrough(board, cell) - before;
    }

    // the points for the row and the column that hold the cell
    private int scoreThrough(byte[] board, int cell) {
        LexyzParameters params = params();
        int size = params.boardSize;
        LexyzDictionary dictionary = params.getDictionary();
        return dictionary.scoreLine(board, cell - cell % size, 1, params)
                + dictionary.scoreLine(board, cell % size, size, params);
    }

    @Override
    protected LexyzGameState _copy(int playerId) {
        LexyzGameState copy = new LexyzGameState(gameParameters, nPlayers);
        copy.boards = new byte[nPlayers][];
        for (int p = 0; p < nPlayers; p++) copy.boards[p] = boards[p].clone();
        copy.scores = scores.clone();
        copy.deal = deal.clone();
        copy.nRevealed = nRevealed;
        return copy;
    }

    @Override
    public void redeterminise(int playerId) {
        // the letters still to be revealed are the only hidden information
        deal = LexyzUtils.redealHidden(deal, nRevealed, params(), redeterminisationRnd);
    }

    @Override
    public double getGameScore(int playerId) {
        return scores[playerId];
    }

    @Override
    protected double _getHeuristicScore(int playerId) {
        // A solo player always wins, so only their score separates a good game from a bad one
        if (nPlayers > 1 && !isNotTerminal())
            return getPlayerResults()[playerId].value;
        return scores[playerId] / (double) params().getMaxScore();
    }

    @Override
    protected boolean _equals(Object o) {
        return o instanceof LexyzGameState other && nRevealed == other.nRevealed
                && Arrays.deepEquals(boards, other.boards)
                && Arrays.equals(deal, other.deal) && Arrays.equals(scores, other.scores);
    }

    @Override
    public int hashCode() {
        int hash = 31 * super.hashCode() + nRevealed;
        hash = 31 * hash + Arrays.deepHashCode(boards);
        hash = 31 * hash + Arrays.hashCode(deal);
        return 31 * hash + Arrays.hashCode(scores);
    }

    @Override
    public String toString() {
        int size = getBoardSize();
        StringBuilder out = new StringBuilder("Letter to place: ").append(LexyzUtils.letter(getCurrentLetter()));
        for (int p = 0; p < nPlayers; p++) {
            out.append("\nPlayer ").append(p).append(" (score ").append(scores[p]).append(")\n");
            for (int cell = 0; cell < boards[p].length; cell++) {
                out.append(LexyzUtils.letter(boards[p][cell]));
                if ((cell + 1) % size == 0) out.append('\n');
            }
        }
        return out.toString();
    }
}
