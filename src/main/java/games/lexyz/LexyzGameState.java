package games.lexyz;

import core.AbstractGameState;
import core.AbstractParameters;
import core.components.Component;
import core.components.Deck;
import core.components.grid.SparseGrid;
import core.components.grid.SquareCoord;
import core.interfaces.IPrintable;
import games.GameType;
import games.lexyz.components.LetterCard;
import games.lexyz.components.LexyzDictionary;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * boards - the letters on each player's board. The top left cell is (0, 0).
 * scores - the points for the words on each player's board
 * drawDeck - the cards that have not been revealed, including those that will not be dealt
 * revealed - the letters revealed so far, with the one to place on top
 */
public class LexyzGameState extends AbstractGameState implements IPrintable {

    List<SparseGrid<SquareCoord, LetterCard>> boards;
    int[] scores;
    Deck<LetterCard> drawDeck;
    Deck<LetterCard> revealed;

    public LexyzGameState(AbstractParameters parameters, int nPlayers) {
        super(parameters, nPlayers);
    }

    @Override
    protected GameType _getGameType() {
        return GameType.Lexyz;
    }

    @Override
    protected List<Component> _getAllComponents() {
        List<Component> components = new ArrayList<>(boards);
        components.add(drawDeck);
        components.add(revealed);
        return components;
    }

    public LexyzParameters getParams() {
        return (LexyzParameters) gameParameters;
    }

    /**
     * The letter to place, or null once the game is over.
     */
    public LetterCard getCurrentLetter() {
        return isNotTerminal() ? revealed.peek() : null;
    }

    public SparseGrid<SquareCoord, LetterCard> getBoard(int player) {
        return boards.get(player);
    }

    /**
     * The number of cards with the letter that have not been revealed, including those that will not be dealt.
     */
    public int getUnseenCount(char letter) {
        return (int) drawDeck.getComponents().stream().filter(c -> c.letter == letter).count();
    }

    public List<LexyzDictionary.WordMatch> getMatches(int player) {
        return getParams().getDictionary().matches(boards.get(player), getParams());
    }

    /**
     * Places the letter on the current player's board, and updates their score.
     */
    public void placeCurrentLetter(SquareCoord cell) {
        int player = getCurrentPlayer();
        SparseGrid<SquareCoord, LetterCard> board = boards.get(player);
        if (!getParams().isOnBoard(cell) || board.contains(cell))
            throw new IllegalArgumentException(cell + " is not an empty cell on the board of player " + player);
        board.set(cell, getCurrentLetter());
        // the cell was empty, so every word through it is new, and no other words change
        scores[player] += getParams().getDictionary().scoreThrough(board, cell, getParams());
    }

    @Override
    protected LexyzGameState _copy(int playerId) {
        LexyzGameState copy = new LexyzGameState(gameParameters, nPlayers);
        copy.boards = new ArrayList<>(nPlayers);
        for (SparseGrid<SquareCoord, LetterCard> board : boards) copy.boards.add(board.copy());
        copy.scores = scores.clone();
        copy.drawDeck = drawDeck.copy();
        copy.revealed = revealed.copy();
        return copy;
    }

    @Override
    public void redeterminise(int playerId) {
        // the order of the draw deck is the only hidden information
        if (revealed.getSize() == getParams().getNCells()) return;
        LexyzUtils.shuffleToAcceptableDeal(revealed.getComponents(), drawDeck.getComponents(), getParams(),
                () -> drawDeck.shuffle(redeterminisationRnd));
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
        return scores[playerId] / (double) getParams().getMaxScore();
    }

    @Override
    protected boolean _equals(Object o) {
        return o instanceof LexyzGameState other && boards.equals(other.boards) && Arrays.equals(scores, other.scores)
                && drawDeck.equals(other.drawDeck) && revealed.equals(other.revealed);
    }

    @Override
    public int hashCode() {
        return 31 * Objects.hash(super.hashCode(), boards, drawDeck, revealed) + Arrays.hashCode(scores);
    }

    @Override
    public String toString() {
        LetterCard current = getCurrentLetter();
        StringBuilder out = new StringBuilder("Letter to place: ").append(current == null ? "." : current);
        for (int p = 0; p < nPlayers; p++) {
            out.append("\nPlayer ").append(p).append(" (score ").append(scores[p]).append(")\n");
            for (SquareCoord cell : getParams().getCells()) {
                LetterCard card = boards.get(p).get(cell);
                out.append(card == null ? "." : card);
                if (cell.x() == getParams().boardSize - 1) out.append('\n');
            }
        }
        return out.toString();
    }
}
