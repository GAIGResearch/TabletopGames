package games.lexyz;

import core.components.grid.SparseGrid;
import core.components.grid.SquareCoord;
import games.lexyz.actions.PlaceLetter;
import games.lexyz.components.LetterCard;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.Assert.assertTrue;

/**
 * Cells are numbered row by row from 0 at the top left, and '.' is an empty cell.
 */
class LexyzTestUtils {

    static LexyzParameters params(int size) {
        LexyzParameters params = new LexyzParameters();
        params.setParameterValue("boardSize", size);
        return params;
    }

    static SquareCoord cell(int cell, int size) {
        return new SquareCoord(cell % size, cell / size);
    }

    static PlaceLetter place(char letter, int cell, int size) {
        return new PlaceLetter(cell(cell, size), new LetterCard(letter));
    }

    static List<LetterCard> cards(String letters) {
        return letters.chars().mapToObj(c -> new LetterCard((char) c)).collect(Collectors.toCollection(ArrayList::new));
    }

    static String letters(List<LetterCard> cards) {
        return cards.stream().map(LetterCard::toString).collect(Collectors.joining());
    }

    static SparseGrid<SquareCoord, LetterCard> board(String letters, int size) {
        SparseGrid<SquareCoord, LetterCard> board = SparseGrid.instantiateFullyObservable("Board");
        for (int i = 0; i < letters.length(); i++)
            if (letters.charAt(i) != '.') board.set(cell(i, size), new LetterCard(letters.charAt(i)));
        return board;
    }

    static String letters(LexyzGameState state, int player) {
        return state.getParams().getCells().stream().map(c -> state.getBoard(player).get(c))
                .map(c -> c == null ? "." : c.toString()).collect(Collectors.joining());
    }

    static LexyzGameState state(int size, int players, long seed) {
        LexyzParameters params = params(size);
        params.setRandomSeed(seed);
        LexyzGameState state = new LexyzGameState(params, players);
        new LexyzForwardModel().setup(state);
        return state;
    }

    static String dealForSeed(long seed, int size) {
        LexyzGameState state = state(size, 1, seed);
        return letters(state.revealed.getComponents()) + letters(state.drawDeck.getComponents().subList(0, size * size - 1));
    }

    static boolean isAcceptable(String deal, LexyzParameters params) {
        return LexyzUtils.isAcceptable(List.of(), cards(deal), params);
    }

    static void assertFromOneDeck(String deal) {
        LexyzParameters params = new LexyzParameters();
        for (char letter : deal.toCharArray())
            assertTrue(deal.chars().filter(c -> c == letter).count() <= params.getLetterCount(letter));
    }
}
