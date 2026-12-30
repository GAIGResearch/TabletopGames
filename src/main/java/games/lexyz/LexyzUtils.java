package games.lexyz;

import core.components.Deck;
import games.lexyz.components.LetterCard;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class LexyzUtils {

    // after this many shuffles the deal is used even if it breaks the limits in LexyzParameters
    private static final int MAX_DEAL_ATTEMPTS = 1000;

    private LexyzUtils() {
    }

    /**
     * The whole deck, in alphabetical order.
     */
    static List<LetterCard> createDeck(LexyzParameters params) {
        List<LetterCard> deck = new ArrayList<>();
        for (char letter = 'A'; letter <= 'Z'; letter++) {
            for (int i = 0; i < params.getLetterCount(letter); i++)
                deck.add(new LetterCard(letter));
        }
        return deck;
    }

    /**
     * Shuffles the draw deck until the deal is within the limits set by LexyzParameters.
     *
     * @param revealed the cards already dealt, with the latest first
     */
    static void shuffleToAcceptableDeal(Deck<LetterCard> revealed, Deck<LetterCard> drawDeck, LexyzParameters params, Random rnd) {
        for (int attempt = 0; attempt < MAX_DEAL_ATTEMPTS; attempt++) {
            drawDeck.shuffle(rnd);
            if (isAcceptable(revealed.getComponents(), drawDeck.getComponents(), params)) return;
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
}
