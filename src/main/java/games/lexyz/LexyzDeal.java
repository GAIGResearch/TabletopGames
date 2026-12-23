package games.lexyz;

import java.util.Arrays;
import java.util.Random;
import java.util.function.IntUnaryOperator;

/** The original deck and seeded shuffle, including the web game's deal filter. */
public final class LexyzDeal {
    private static final int[] COUNTS = new int[27];
    static {
        String[] groups = {"SEAOI", "RLTN", "DUPM", "CYHGBKF", "WVZXJQ"};
        for (int i = 0; i < groups.length; i++) {
            for (char letter : groups[i].toCharArray()) COUNTS[letter - 'A' + 1] = 5 - i;
        }
    }

    private LexyzDeal() {}

    public static int[] deckCounts() { return COUNTS.clone(); }

    private static byte[] deck(int[] counts) {
        byte[] cards = new byte[Arrays.stream(counts).sum()];
        int index = 0;
        for (byte letter = 1; letter <= 26; letter++) {
            for (int i = 0; i < counts[letter]; i++) cards[index++] = letter;
        }
        return cards;
    }

    private static void shuffle(byte[] cards, IntUnaryOperator randomInt) {
        for (int i = cards.length - 1; i > 0; i--) {
            int j = randomInt.applyAsInt(i + 1);
            byte temp = cards[i];
            cards[i] = cards[j];
            cards[j] = temp;
        }
    }

    public static byte[] forSeed(long seed, int size) {
        if (size < 2 || size > 6) throw new IllegalArgumentException("Board size must be 2–6");
        WebRandom rng = new WebRandom((int) seed);
        byte[] cards = deck(COUNTS);
        byte[] deal = new byte[size * size];
        for (int attempt = 0; attempt < 1000; attempt++) {
            shuffle(cards, rng::nextInt);
            System.arraycopy(cards, 0, deal, 0, deal.length);
            if (acceptable(deal)) break;
        }
        return deal;
    }

    static boolean acceptable(byte[] deal) {
        int vowels = 0, repeats = 0;
        for (int i = 0; i < deal.length; i++) {
            if ("AEIOU".indexOf(deal[i] + 'A' - 1) >= 0) vowels++;
            if (i > 0 && deal[i] == deal[i - 1]) repeats++;
        }
        return vowels >= Math.round(8.0 * deal.length / 25) &&
                vowels <= Math.round(12.0 * deal.length / 25) && repeats <= 1;
    }

    /** Sample a suffix using only the revealed prefix and the original deck composition. */
    static byte[] resample(byte[] source, int revealed, Random rng) {
        byte[] result = new byte[source.length];
        System.arraycopy(source, 0, result, 0, revealed);
        if (revealed == result.length) return result;
        int[] counts = deckCounts();
        for (int i = 0; i < revealed; i++) counts[result[i]]--;
        byte[] unseen = deck(counts);
        for (int attempt = 0; attempt < 1000; attempt++) {
            // Partial Fisher–Yates: only the cards required for this deal are drawn.
            for (int i = 0; i < result.length - revealed; i++) {
                int j = i + rng.nextInt(unseen.length - i);
                byte temp = unseen[i];
                unseen[i] = unseen[j];
                unseen[j] = temp;
                result[revealed + i] = unseen[i];
            }
            if (acceptable(result)) break;
        }
        return result;
    }

    /** Java int overflow and unsigned shifts reproduce splitmix32 and sfc32. */
    private static final class WebRandom {
        private int a, b, c, d, seed;

        WebRandom(int seed) {
            this.seed = seed;
            a = splitmix(); b = splitmix(); c = splitmix(); d = splitmix();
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

        int nextInt(int n) { return (int) ((Integer.toUnsignedLong(next()) * n) >>> 32); }
    }
}
