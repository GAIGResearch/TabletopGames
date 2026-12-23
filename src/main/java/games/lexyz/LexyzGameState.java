package games.lexyz;

import core.AbstractGameState;
import core.AbstractParameters;
import core.components.Component;
import core.interfaces.IPrintable;
import games.GameType;

import java.util.Arrays;
import java.util.List;

public class LexyzGameState extends AbstractGameState implements IPrintable {
    private static final LexyzDictionary DICTIONARY = LexyzDictionary.INSTANCE;

    private byte[][] boards;
    private byte[] deal;
    private int[] scores;
    private int size;
    private int revealedCount;

    public LexyzGameState(AbstractParameters parameters, int nPlayers) {
        super(parameters, nPlayers);
    }

    void initialise() {
        size = ((LexyzParameters) gameParameters).boardSize;
        boards = new byte[nPlayers][size * size];
        scores = new int[nPlayers];
        deal = LexyzDeal.forSeed(gameParameters.getRandomSeed(), size);
        revealedCount = 1;
    }

    public int getBoardSize() { return size; }

    /** Letter codes are 1=A to 26=Z, with zero representing no letter. */
    public byte getCurrentLetter() {
        return isNotTerminal() ? deal[revealedCount - 1] : 0;
    }

    void revealNextLetter() { revealedCount++; }

    /** Contents of a row-major cell on the specified player's board. */
    public byte getCell(int player, int cell) { return boards[player][cell]; }

    /** Independent row-major board array, using the same letter codes as getCurrentLetter(). */
    public byte[] getBoard(int player) { return boards[player].clone(); }

    /** Counts of each letter code still unseen, including cards that will never be dealt. */
    public int[] getUnseenCounts() {
        int[] counts = LexyzDeal.deckCounts();
        for (int i = 0; i < revealedCount; i++) counts[deal[i]]--;
        return counts;
    }

    /** Every scored occurrence, with its starting cell, stride and points. */
    public List<LexyzDictionary.WordMatch> getMatches(int player) {
        return DICTIONARY.matches(boards[player], size);
    }

    public void place(int cell, byte letter) {
        int player = getCurrentPlayer();
        if (!isNotTerminal() || letter == 0 || letter != getCurrentLetter() ||
                cell < 0 || cell >= size * size || boards[player][cell] != 0) {
            throw new IllegalArgumentException("Illegal Lexyz placement");
        }
        byte[] board = boards[player];
        int row = cell / size * size, col = cell % size;
        int before = DICTIONARY.scoreLine(board, row, 1, size) + DICTIONARY.scoreLine(board, col, size, size);
        board[cell] = letter;
        scores[player] += DICTIONARY.scoreLine(board, row, 1, size) + DICTIONARY.scoreLine(board, col, size, size) - before;
    }

    @Override
    protected GameType _getGameType() { return GameType.Lexyz; }

    @Override
    protected List<Component> _getAllComponents() { return List.of(); }

    @Override
    protected LexyzGameState _copy(int playerId) {
        LexyzGameState copy = new LexyzGameState(gameParameters.copy(), nPlayers);
        copy.size = size;
        copy.revealedCount = revealedCount;
        copy.boards = new byte[nPlayers][];
        for (int p = 0; p < nPlayers; p++) copy.boards[p] = boards[p].clone();
        copy.scores = scores.clone();
        copy.deal = playerId >= 0 && getCoreGameParameters().partialObservable
                ? LexyzDeal.resample(deal, revealedCount, redeterminisationRnd)
                : deal.clone();
        return copy;
    }

    @Override
    public double getGameScore(int playerId) { return scores[playerId]; }

    @Override
    protected double _getHeuristicScore(int playerId) {
        // A solo game has no win threshold: retain score differences even at terminal states.
        if (nPlayers > 1 && !isNotTerminal()) return getPlayerResults()[playerId].value;
        return scores[playerId] / (double) LexyzDictionary.scoreBound(size);
    }

    @Override
    protected boolean _equals(Object o) {
        return o instanceof LexyzGameState other && size == other.size && revealedCount == other.revealedCount
                && Arrays.deepEquals(boards, other.boards)
                && Arrays.equals(deal, other.deal) && Arrays.equals(scores, other.scores);
    }

    @Override
    public int hashCode() {
        int hash = 31 * super.hashCode() + size;
        hash = 31 * hash + revealedCount;
        hash = 31 * hash + Arrays.deepHashCode(boards);
        hash = 31 * hash + Arrays.hashCode(deal);
        return 31 * hash + Arrays.hashCode(scores);
    }

    @Override
    public String toString() {
        StringBuilder out = new StringBuilder("Lexyz – current letter: ");
        out.append(getCurrentLetter() == 0 ? '-' : (char) ('A' + getCurrentLetter() - 1));
        for (int p = 0; p < nPlayers; p++) {
            out.append("\nPlayer ").append(p).append(" (score ").append(scores[p]).append(")\n");
            for (int i = 0; i < boards[p].length; i++) {
                out.append(boards[p][i] == 0 ? '.' : (char) ('A' + boards[p][i] - 1));
                if ((i + 1) % size == 0) out.append('\n');
            }
        }
        return out.toString();
    }
}
