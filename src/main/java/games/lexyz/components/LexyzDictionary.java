package games.lexyz.components;

import games.lexyz.LexyzParameters;
import games.lexyz.LexyzUtils;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static games.lexyz.LexyzUtils.N_CODES;

/**
 * The words that score.
 */
public final class LexyzDictionary {

    private static final Map<String, LexyzDictionary> LOADED = new ConcurrentHashMap<>();

    // The words form a trie, in which each node is a letter and node 0 is the root.
    // the child of node n for a letter code is children[n * N_CODES + code], or 0 if there is none
    private final int[] children;
    // whether the letters on the path to the node are a word
    private final boolean[] isWord;

    /**
     * @param start  the cell of its first letter
     * @param stride the distance between its cells: 1 across, or the size of the board down
     */
    public record WordMatch(String word, int start, int stride, int points) {
    }

    private LexyzDictionary(List<String> words) {
        List<int[]> nodes = new ArrayList<>();
        BitSet ends = new BitSet();
        nodes.add(new int[N_CODES]);
        for (String word : words) {
            int node = 0;
            for (char letter : word.toCharArray()) {
                int code = LexyzUtils.code(letter);
                int[] edges = nodes.get(node);
                if (edges[code] == 0) {
                    edges[code] = nodes.size();
                    nodes.add(new int[N_CODES]);
                }
                node = edges[code];
            }
            ends.set(node);
        }
        children = new int[nodes.size() * N_CODES];
        isWord = new boolean[nodes.size()];
        for (int i = 0; i < nodes.size(); i++) {
            System.arraycopy(nodes.get(i), 0, children, i * N_CODES, N_CODES);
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

    /**
     * The points for the words in one row or column of the board.
     *
     * @param offset the first cell of the line
     * @param stride the distance between its cells: 1 for a row, or the size of the board for a column
     */
    public int scoreLine(byte[] board, int offset, int stride, LexyzParameters params) {
        // Called twice for every letter placed, so this does not use the slower matches()
        int score = 0;
        for (int start = 0; start < params.boardSize - 1; start++) {
            int node = 0;
            for (int end = start; end < params.boardSize; end++) {
                // an empty cell has no child, so also ends the search
                node = children[node * N_CODES + board[offset + end * stride]];
                if (node == 0) break;
                if (isWord[node]) score += params.getWordPoints(end - start + 1);
            }
        }
        return score;
    }

    /**
     * Every appearance of a word on the board.
     */
    public List<WordMatch> matches(byte[] board, LexyzParameters params) {
        int size = params.boardSize;
        List<WordMatch> matches = new ArrayList<>();
        for (int stride : new int[]{1, size}) {
            for (int line = 0; line < size; line++) {
                int offset = stride == 1 ? line * size : line;
                for (int start = 0; start < size - 1; start++) {
                    int node = 0;
                    StringBuilder word = new StringBuilder();
                    for (int end = start; end < size; end++) {
                        byte code = board[offset + end * stride];
                        node = children[node * N_CODES + code];
                        if (node == 0) break;
                        word.append(LexyzUtils.letter(code));
                        if (isWord[node])
                            matches.add(new WordMatch(word.toString(), offset + start * stride, stride,
                                    params.getWordPoints(word.length())));
                    }
                }
            }
        }
        return matches;
    }
}
