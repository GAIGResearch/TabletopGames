package games.lexyz.components;

import core.components.Card;

/**
 * An immutable card, equal to any other with the same letter.
 */
public class LetterCard extends Card {

    public final char letter;

    public LetterCard(char letter) {
        super(String.valueOf(letter));
        this.letter = letter;
    }

    public boolean isVowel() {
        return "AEIOU".indexOf(letter) >= 0;
    }

    @Override
    public LetterCard copy() {
        return this;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof LetterCard other && letter == other.letter;
    }

    @Override
    public int hashCode() {
        return letter;
    }
}
