package games.lexyz;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Shared immutable trie, indexed by letter code. No strings or allocations in scoreLine. */
public final class LexyzDictionary {
    private static final int[] POINTS = {0, 0, 1, 3, 7, 10, 15};
    public static final LexyzDictionary INSTANCE = new LexyzDictionary();
    private final int[] children;
    private final boolean[] terminal;

    private LexyzDictionary() {
        List<int[]> nodes = new ArrayList<>();
        BitSet ends = new BitSet();
        nodes.add(new int[27]);
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                Objects.requireNonNull(getClass().getResourceAsStream("words.txt")), StandardCharsets.UTF_8))) {
            String word;
            while ((word = reader.readLine()) != null) {
                if (word.isEmpty()) continue;
                int node = 0;
                for (int i = 0; i < word.length(); i++) {
                    int code = word.charAt(i) - 'A' + 1;
                    int[] edges = nodes.get(node);
                    if (edges[code] == 0) {
                        edges[code] = nodes.size();
                        nodes.add(new int[27]);
                    }
                    node = edges[code];
                }
                ends.set(node);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        children = new int[nodes.size() * 27];
        terminal = new boolean[nodes.size()];
        for (int i = 0; i < nodes.size(); i++) {
            System.arraycopy(nodes.get(i), 0, children, i * 27, 27);
            terminal[i] = ends.get(i);
        }
    }

    int scoreLine(byte[] board, int offset, int stride, int size) {
        int score = 0;
        for (int start = 0; start < size - 1; start++) {
            int node = 0;
            for (int end = start; end < size; end++) {
                node = children[node * 27 + board[offset + end * stride]];
                if (node == 0) break;
                if (terminal[node]) score += POINTS[end - start + 1];
            }
        }
        return score;
    }

    public record WordMatch(String word, int start, int stride, int points) {}

    public List<WordMatch> matches(byte[] board, int size) {
        List<WordMatch> matches = new ArrayList<>();
        for (int stride : new int[]{1, size}) {
            for (int line = 0; line < size; line++) {
                int offset = stride == 1 ? line * size : line;
                for (int start = 0; start < size - 1; start++) {
                    int node = 0;
                    StringBuilder word = new StringBuilder();
                    for (int end = start; end < size; end++) {
                        byte code = board[offset + end * stride];
                        node = children[node * 27 + code];
                        if (node == 0) break;
                        word.append((char) ('A' + code - 1));
                        if (terminal[node]) matches.add(new WordMatch(word.toString(), offset + start * stride,
                                stride, POINTS[end - start + 1]));
                    }
                }
            }
        }
        return matches;
    }

    static int scoreBound(int size) {
        int line = 0;
        for (int length = 2; length <= size; length++) line += (size - length + 1) * POINTS[length];
        return 2 * size * line;
    }
}
