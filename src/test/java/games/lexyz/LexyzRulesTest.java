package games.lexyz;

import core.CoreConstants.GameResult;
import core.actions.AbstractAction;
import games.lexyz.actions.PlaceLetter;
import org.junit.Test;

import java.util.*;
import java.util.stream.IntStream;

import static games.lexyz.LexyzTestUtils.*;
import static org.junit.Assert.*;

/**
 * The rules on arranged deals. The cells of a 2 by 2 board are 0 and 1 in the top row, and 2 and 3 in the bottom row.
 */
public class LexyzRulesTest {

    private final LexyzForwardModel fm = new LexyzForwardModel();

    private static PlaceLetter place(char letter, int cell) {
        return LexyzTestUtils.place(letter, cell, 2);
    }

    private LexyzGameState smallGame(int nPlayers, String deal) {
        LexyzGameState state = new LexyzGameState(params(2), nPlayers);
        fm.setup(state);
        // the rest of the deck follows the deal
        LexyzParameters params = state.getParams();
        StringBuilder rest = new StringBuilder();
        for (char letter = 'A'; letter <= 'Z'; letter++) {
            char l = letter;
            rest.append(String.valueOf(l).repeat(params.getLetterCount(l) - (int) deal.chars().filter(c -> c == l).count()));
        }
        state.revealed.setComponents(cards(deal.substring(0, 1)));
        state.drawDeck.setComponents(cards(deal.substring(1) + rest));
        return state;
    }

    private void assertActions(LexyzGameState state, AbstractAction... expected) {
        List<AbstractAction> actions = fm.computeAvailableActions(state);
        assertEquals(Set.of(expected), new HashSet<>(actions));
        assertEquals(expected.length, actions.size());
    }

    @Test
    public void playersPlaceTheSameLetterInTheEmptyCellsOfTheirOwnBoards() {
        LexyzGameState state = smallGame(2, "ATCV");
        assertActions(state, place('A', 0), place('A', 1), place('A', 2), place('A', 3));

        fm.next(state, place('A', 0));
        assertEquals(1, state.getCurrentPlayer());
        assertEquals(0, state.getRoundCounter());
        assertActions(state, place('A', 0), place('A', 1), place('A', 2), place('A', 3));

        fm.next(state, place('A', 3));
        assertEquals(0, state.getCurrentPlayer());
        assertEquals(1, state.getRoundCounter());
        assertActions(state, place('T', 1), place('T', 2), place('T', 3));

        fm.next(state, place('T', 1));
        assertActions(state, place('T', 0), place('T', 1), place('T', 2));
        assertEquals("AT..", letters(state, 0));
        assertEquals("...A", letters(state, 1));
    }

    @Test
    public void playerWithTheHigherScoreWins() {
        LexyzGameState state = smallGame(2, "ATCV");
        // Player 0 makes AT across. Player 1 has A and T on a diagonal, which does not score.
        int[][] cells = {{0, 0}, {1, 3}, {2, 1}, {3, 2}};
        String letters = "ATCV";
        for (int round = 0; round < 4; round++) {
            assertTrue(state.isNotTerminal());
            for (int p = 0; p < 2; p++) fm.next(state, place(letters.charAt(round), cells[round][p]));
        }
        assertEquals(GameResult.GAME_END, state.getGameStatus());
        assertEquals(1, state.getGameScore(0), 0);
        assertEquals(0, state.getGameScore(1), 0);
        assertArrayEquals(new GameResult[]{GameResult.WIN_GAME, GameResult.LOSE_GAME}, state.getPlayerResults());
        assertEquals(GameResult.WIN_GAME.value, state.getHeuristicScore(0), 0);
        assertEquals(GameResult.LOSE_GAME.value, state.getHeuristicScore(1), 0);
    }

    @Test
    public void wordsAreReadAcrossAndDownButNotBackwards() {
        LexyzGameState state = smallGame(1, "YBYA");
        // BY is a word, but YB is not
        fm.next(state, place('Y', 0));
        fm.next(state, place('B', 1));
        assertEquals(0, state.getGameScore(0), 0);
        // Y is now at the bottom of the second column, below B
        fm.next(state, place('Y', 3));
        assertEquals(1, state.getGameScore(0), 0);
    }

    @Test
    public void eachWordLengthHasItsOwnPointsParameter() {
        LexyzParameters params = params(6);
        int[] standard = {1, 3, 7, 10, 15};
        for (int length = 2; length <= 6; length++) {
            assertEquals(standard[length - 2], params.getWordPoints(length));
            params.setParameterValue("pointsFor" + length + "Letters", 20 + length);
        }
        for (int length = 2; length <= 6; length++)
            assertEquals(20 + length, params.getWordPoints(length));
    }

    @Test
    public void heuristicOfASoloPlayerIsTheShareOfTheMaximumScore() {
        LexyzGameState state = smallGame(1, "ATCV");
        assertEquals(0, state.getHeuristicScore(0), 0);
        fm.next(state, place('A', 0));
        fm.next(state, place('T', 1));
        // AT scores 1, and the maximum is 1 for each of the 4 lines
        assertEquals(0.25, state.getHeuristicScore(0), 0);
        fm.next(state, place('C', 2));
        fm.next(state, place('V', 3));
        assertFalse(state.isNotTerminal());
        assertEquals(0.25, state.getHeuristicScore(0), 0);
    }

    @Test
    public void unseenCountsLeaveOutTheRevealedLettersOnly() {
        LexyzGameState state = smallGame(1, "SASQ");
        // The deck has 5 each of S and A, and 1 Q. It has 73 cards in all.
        assertUnseen(state, 4, 5, 1, 72);
        fm.next(state, place('S', 0));
        assertUnseen(state, 4, 4, 1, 71);
        fm.next(state, place('A', 1));
        assertUnseen(state, 3, 4, 1, 70);
        fm.next(state, place('S', 2));
        assertUnseen(state, 3, 4, 0, 69);
    }

    private void assertUnseen(LexyzGameState state, int s, int a, int q, int total) {
        assertEquals(s, state.getUnseenCount('S'));
        assertEquals(a, state.getUnseenCount('A'));
        assertEquals(q, state.getUnseenCount('Q'));
        assertEquals(total, IntStream.rangeClosed('A', 'Z').map(c -> state.getUnseenCount((char) c)).sum());
    }

    @Test
    public void deckHasTheRightNumberOfEachLetter() {
        char[] deck = letters(LexyzUtils.deckForSeed(42, params(5))).toCharArray();
        Arrays.sort(deck);
        char[] expected = "SSSSSEEEEEAAAAAOOOOOIIIIIRRRRLLLLTTTTNNNNDDDUUUPPPMMMCCYYHHGGBBKKFFWVZXJQ".toCharArray();
        Arrays.sort(expected);
        assertArrayEquals(expected, deck);
    }

    @Test
    public void redeterminisedDealIsAcceptableWithTheLettersAlreadyRevealed() {
        // 2 vowels is the most for 4 cells, so with 2 revealed there can be no more
        LexyzGameState state = smallGame(1, "AETS");
        fm.next(state, place('A', 0));
        for (int trial = 0; trial < 50; trial++) {
            LexyzGameState sample = (LexyzGameState) state.copy(0);
            assertEquals("EA", letters(sample.revealed.getComponents()));
            for (int i = 0; i < 2; i++) assertFalse(sample.drawDeck.get(i).isVowel());
        }
    }

    @Test
    public void dealHasFrom8To12VowelsOnTheStandardBoard() {
        LexyzParameters params = params(5);
        assertFalse(isAcceptable(dealWithVowels(7), params));
        assertTrue(isAcceptable(dealWithVowels(8), params));
        assertTrue(isAcceptable(dealWithVowels(12), params));
        assertFalse(isAcceptable(dealWithVowels(13), params));

        params.setParameterValue("minVowelProportion", 0.28); // 7 of 25
        params.setParameterValue("maxVowelProportion", 0.52); // 13 of 25
        assertTrue(isAcceptable(dealWithVowels(7), params));
        assertTrue(isAcceptable(dealWithVowels(13), params));
    }

    // 25 letters with no adjacent repeats; Y is not a vowel
    private static String dealWithVowels(int n) {
        String vowels = "AEIOUAEIOUAEIOU".substring(0, n);
        String others = "YTYTYTYTYTYTYTYTYTYTYTYTY".substring(0, 25 - n);
        return vowels + others;
    }

    @Test
    public void vowelLimitsAreScaledToTheBoard() {
        // 0.32 and 0.48 of 4 cells are 1.28 and 1.92, and of 36 cells are 11.52 and 17.28
        assertEquals(1, params(2).getMinVowels());
        assertEquals(2, params(2).getMaxVowels());
        assertEquals(12, params(6).getMinVowels());
        assertEquals(17, params(6).getMaxVowels());
    }

    @Test
    public void dealHasAtMostOneAdjacentRepeat() {
        LexyzParameters params = params(3); // 3 or 4 vowels
        assertTrue(isAcceptable("AETTIOBCD", params));
        assertFalse(isAcceptable("AETTIOBBD", params));
        assertFalse(isAcceptable("AETTTIOBD", params));
        params.setParameterValue("maxAdjacentRepeats", 2);
        assertTrue(isAcceptable("AETTIOBBD", params));
    }

    @Test
    public void onlyTheLowerBitsOfTheSeedAreUsed() {
        assertEquals(dealForSeed(42, 5), dealForSeed(42 + (1L << 32), 5));
        assertNotEquals(dealForSeed(42, 5), dealForSeed(43, 5));
    }

    @Test
    public void lettersCannotBePlacedOutsideTheBoardOrOnALetter() {
        LexyzGameState state = smallGame(1, "ATCV");
        assertThrows(IllegalArgumentException.class, () -> place('A', -1).execute(state));
        assertThrows(IllegalArgumentException.class, () -> place('A', 4).execute(state));
        fm.next(state, place('A', 0));
        assertThrows(IllegalArgumentException.class, () -> place('T', 0).execute(state));
        assertThrows(IllegalStateException.class, () -> place('A', 1).execute(state));
    }

    @Test
    public void placementsAreEqualByLetterAndCell() {
        assertEquals(place('A', 3), place('A', 3));
        assertEquals(place('A', 3).hashCode(), place('A', 3).hashCode());
        assertNotEquals(place('A', 3), place('B', 3));
        assertNotEquals(place('A', 3), place('A', 2));
        assertEquals("Place A at row 2, column 1", place('A', 2).getString(smallGame(1, "ATCV")));
    }
}
