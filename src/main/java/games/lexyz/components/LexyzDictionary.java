package games.lexyz.components;

import core.components.grid.SparseGrid;
import core.components.grid.SquareCoord;
import core.components.grid.SquareCoord.Direction;
import games.lexyz.LexyzParameters;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The words that score.
 */
public final class LexyzDictionary {

    private static final int N_LETTERS = 26;
    private static final Map<String, LexyzDictionary> LOADED = new ConcurrentHashMap<>();

    // The words form a trie, in which each node is a letter and node 0 is the root.
    // the child of node n for a letter is children[n * N_LETTERS + letter - 'A'], or 0 if there is none
    private final int[] children;
    // whether the letters on the path to the node are a word
    private final boolean[] isWord;

    /**
     * @param start     the cell of its first letter
     * @param direction EAST for a word across, or SOUTH for a word down
     */
    public record WordMatch(String word, SquareCoord start, Direction direction, int points) {

        public boolean covers(SquareCoord cell) {
            return direction == Direction.EAST
                    ? cell.y() == start.y() && cell.x() >= start.x() && cell.x() < start.x() + word.length()
                    : cell.x() == start.x() && cell.y() >= start.y() && cell.y() < start.y() + word.length();
        }
    }

    private LexyzDictionary(List<String> words) {
        List<int[]> nodes = new ArrayList<>();
        BitSet ends = new BitSet();
        nodes.add(new int[N_LETTERS]);
        for (String word : words) {
            int node = 0;
            for (char letter : word.toCharArray()) {
                int[] edges = nodes.get(node);
                if (edges[letter - 'A'] == 0) {
                    edges[letter - 'A'] = nodes.size();
                    nodes.add(new int[N_LETTERS]);
                }
                node = edges[letter - 'A'];
            }
            ends.set(node);
        }
        children = new int[nodes.size() * N_LETTERS];
        isWord = new boolean[nodes.size()];
        for (int i = 0; i < nodes.size(); i++) {
            System.arraycopy(nodes.get(i), 0, children, i * N_LETTERS, N_LETTERS);
            isWord[i] = ends.get(i);
        }
    }

    /**
     * @param file a text file with one word to a line, in capitals
     */
    public static LexyzDictionary load(String file) {
        return LOADED.computeIfAbsent(file, f -> {
            try {
                return new LexyzDictionary(Files.readAllLines(Path.of(f)));
            } catch (IOException e) {
                throw new UncheckedIOException("Could not read the Lexyz dictionary " + f, e);
            }
        });
    }

    private int child(int node, char letter) {
        return children[node * N_LETTERS + letter - 'A'];
    }

    /**
     * The points for the words that include the letter in the cell.
     */
    public int scoreThrough(SparseGrid<SquareCoord, LetterCard> board, SquareCoord cell, LexyzParameters params) {
        return scoreThrough(board, cell, 1, 0, params) + scoreThrough(board, cell, 0, 1, params);
    }

    private int scoreThrough(SparseGrid<SquareCoord, LetterCard> board, SquareCoord cell, int dx, int dy, LexyzParameters params) {
        // The first and last cells of the unbroken line of letters that holds the cell, counted from the cell.
        // The line ends at the edge of the board, because get returns null beyond it.
        int first = 0, last = 0;
        while (board.get(new SquareCoord(cell.x() + (first - 1) * dx, cell.y() + (first - 1) * dy)) != null) first--;
        while (board.get(new SquareCoord(cell.x() + (last + 1) * dx, cell.y() + (last + 1) * dy)) != null) last++;

        int score = 0;
        for (int start = first; start <= 0; start++) {
            int node = 0;
            for (int end = start; end <= last; end++) {
                node = child(node, board.get(new SquareCoord(cell.x() + end * dx, cell.y() + end * dy)).letter);
                if (node == 0) break;
                if (end >= 0 && isWord[node]) score += params.getWordPoints(end - start + 1);
            }
        }
        return score;
    }

    /**
     * Every appearance of a word on the board.
     */
    public List<WordMatch> matches(SparseGrid<SquareCoord, LetterCard> board, LexyzParameters params) {
        List<WordMatch> matches = new ArrayList<>();
        for (Direction direction : List.of(Direction.EAST, Direction.SOUTH)) {
            for (SquareCoord start : board.sortedPositions()) {
                int node = 0;
                StringBuilder word = new StringBuilder();
                SquareCoord cell = start;
                while (board.contains(cell)) {
                    char letter = board.get(cell).letter;
                    node = child(node, letter);
                    if (node == 0) break;
                    word.append(letter);
                    if (isWord[node])
                        matches.add(new WordMatch(word.toString(), start, direction, params.getWordPoints(word.length())));
                    cell = cell.neighbour(direction);
                }
            }
        }
        return matches;
    }
}
