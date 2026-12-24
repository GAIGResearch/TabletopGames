package games.lexyz;

import java.util.Arrays;
import java.util.Random;
import java.util.function.IntUnaryOperator;

public final class LexyzUtils {

    public static final byte EMPTY = 0;
    // the letters A to Z, and EMPTY
    public static final int N_CODES = 27;

    // after this many shuffles the deal is used even if it breaks the limits in LexyzParameters
    private static final int MAX_DEAL_ATTEMPTS = 1000;

    private LexyzUtils() {
    }

    /**
     * 1 for A to 26 for Z.
     */
    public static byte code(char letter) {
        return (byte) (letter - 'A' + 1);
    }

    /**
     * The letter with the code, or '.' for EMPTY.
     */
    public static char letter(byte code) {
        return code == EMPTY ? '.' : (char) ('A' + code - 1);
    }

    /**
     * The deal that the Lexyz website gives for the seed, if LexyzParameters has its default limits on the deal.
     */
    static byte[] dealForSeed(long seed, LexyzParameters params) {
        // The website's seeds have 32 bits, so the higher bits are ignored
        WebRandom rnd = new WebRandom((int) seed);
        byte[] deck = deck(params.getLetterCounts());
        byte[] deal = new byte[params.getNCells()];
        for (int attempt = 0; attempt < MAX_DEAL_ATTEMPTS; attempt++) {
            shuffle(deck, rnd::nextInt);
            System.arraycopy(deck, 0, deal, 0, deal.length);
            if (isAcceptable(deal, params)) break;
        }
        return deal;
    }

    /**
     * A deal with the same first nRevealed letters, and the rest drawn at random from the other cards in the deck.
     */
    static byte[] redealHidden(byte[] deal, int nRevealed, LexyzParameters params, Random rnd) {
        byte[] result = deal.clone();
        if (nRevealed == result.length) return result;
        int[] counts = params.getLetterCounts();
        for (int i = 0; i < nRevealed; i++) counts[result[i]]--;
        byte[] unseen = deck(counts);
        for (int attempt = 0; attempt < MAX_DEAL_ATTEMPTS; attempt++) {
            // a Fisher-Yates shuffle that stops once it has the cards needed
            for (int i = 0; i < result.length - nRevealed; i++) {
                swap(unseen, i, i + rnd.nextInt(unseen.length - i));
                result[nRevealed + i] = unseen[i];
            }
            if (isAcceptable(result, params)) break;
        }
        return result;
    }

    /**
     * Whether the deal is within the limits set by LexyzParameters.
     */
    static boolean isAcceptable(byte[] deal, LexyzParameters params) {
        int vowels = 0, repeats = 0;
        for (int i = 0; i < deal.length; i++) {
            if ("AEIOU".indexOf(letter(deal[i])) >= 0) vowels++;
            if (i > 0 && deal[i] == deal[i - 1]) repeats++;
        }
        return vowels >= params.getMinVowels() && vowels <= params.getMaxVowels() && repeats <= params.maxAdjacentRepeats;
    }

    private static byte[] deck(int[] counts) {
        byte[] cards = new byte[Arrays.stream(counts).sum()];
        int index = 0;
        for (byte code = 1; code < N_CODES; code++) {
            for (int i = 0; i < counts[code]; i++) cards[index++] = code;
        }
        return cards;
    }

    // The order of the random draws must stay as it is for the deals to match the website's
    private static void shuffle(byte[] cards, IntUnaryOperator randomInt) {
        for (int i = cards.length - 1; i > 0; i--)
            swap(cards, i, randomInt.applyAsInt(i + 1));
    }

    private static void swap(byte[] cards, int i, int j) {
        byte temp = cards[i];
        cards[i] = cards[j];
        cards[j] = temp;
    }

    /**
     * The website's random number generator: sfc32, seeded by splitmix32.
     */
    private static final class WebRandom {
        private int a, b, c, d, seed;

        WebRandom(int seed) {
            this.seed = seed;
            a = splitmix();
            b = splitmix();
            c = splitmix();
            d = splitmix();
            for (int i = 0; i < 12; i++) next();
        }

        private int splitmix() {
            int z = seed += 0x9e3779b9;
            z = (z ^ (z >>> 16)) * 0x85ebca6b;
            z = (z ^ (z >>> 13)) * 0xc2b2ae35;
            return z ^ (z >>> 16);
        }

        private int next() {
            int t = a + b;
            a = b ^ (b >>> 9);
            b = c + (c << 3);
            c = Integer.rotateLeft(c, 21);
            t += ++d;
            c += t;
            return t;
        }

        int nextInt(int n) {
            return (int) ((Integer.toUnsignedLong(next()) * n) >>> 32);
        }
    }
}
