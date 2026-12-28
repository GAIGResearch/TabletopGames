package games.lexyz;

import games.lexyz.components.LetterCard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class LexyzUtils {

    // after this many shuffles the deal is used even if it breaks the limits in LexyzParameters
    private static final int MAX_DEAL_ATTEMPTS = 1000;

    private LexyzUtils() {
    }

    /**
     * The whole deck. It starts with the deal that the Lexyz website gives for the seed, as long as the limits on the
     * deal in LexyzParameters have their default values.
     */
    static List<LetterCard> deckForSeed(long seed, LexyzParameters params) {
        // The website's seeds have 32 bits, so the higher bits are ignored
        WebRandom rnd = new WebRandom((int) seed);
        List<LetterCard> deck = new ArrayList<>();
        for (char letter = 'A'; letter <= 'Z'; letter++) {
            for (int i = 0; i < params.getLetterCount(letter); i++)
                deck.add(new LetterCard(letter));
        }
        shuffleToAcceptableDeal(List.of(), deck, params, () -> webShuffle(deck, rnd));
        return deck;
    }

    /**
     * Shuffles the draw deck until the deal is within the limits set by LexyzParameters.
     *
     * @param revealed the cards already dealt, with the latest first
     * @param shuffle  shuffles drawDeck
     */
    static void shuffleToAcceptableDeal(List<LetterCard> revealed, List<LetterCard> drawDeck, LexyzParameters params, Runnable shuffle) {
        for (int attempt = 0; attempt < MAX_DEAL_ATTEMPTS; attempt++) {
            shuffle.run();
            if (isAcceptable(revealed, drawDeck, params)) return;
        }
    }

    static boolean isAcceptable(List<LetterCard> revealed, List<LetterCard> drawDeck, LexyzParameters params) {
        int vowels = 0, repeats = 0, nRevealed = revealed.size();
        LetterCard previous = null;
        for (int i = 0; i < params.getNCells(); i++) {
            LetterCard card = i < nRevealed ? revealed.get(nRevealed - 1 - i) : drawDeck.get(i - nRevealed);
            if (card.isVowel()) vowels++;
            if (card.equals(previous)) repeats++;
            previous = card;
        }
        return vowels >= params.getMinVowels() && vowels <= params.getMaxVowels() && repeats <= params.maxAdjacentRepeats;
    }

    // The order of the random draws must stay as it is for the deals to match the website's
    private static void webShuffle(List<LetterCard> cards, WebRandom rnd) {
        for (int i = cards.size() - 1; i > 0; i--)
            Collections.swap(cards, i, rnd.nextInt(i + 1));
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
