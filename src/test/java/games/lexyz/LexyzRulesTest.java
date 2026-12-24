package games.lexyz;

import core.CoreConstants.GameResult;
import core.actions.AbstractAction;
import games.lexyz.actions.PlaceLetter;
import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.*;

/**
 * The rules on arranged deals. The cells of a 2 by 2 board are 0 and 1 in the top row, and 2 and 3 in the bottom row.
 */
public class LexyzRulesTest {

    private final LexyzForwardModel fm = new LexyzForwardModel();

    private static LexyzParameters params(int size) {
        LexyzParameters params = new LexyzParameters();
        params.setParameterValue("boardSize", size);
        return params;
    }

    private static byte[] codes(String letters) {
        byte[] codes = new byte[letters.length()];
        for (int i = 0; i < codes.length; i++) codes[i] = LexyzUtils.code(letters.charAt(i));
        return codes;
    }

    private static PlaceLetter place(char letter, int cell) {
        return new PlaceLetter(cell, LexyzUtils.code(letter));
    }

    private LexyzGameState smallGame(int nPlayers, String deal) {
        LexyzGameState state = new LexyzGameState(params(2), nPlayers);
        fm.setup(state);
        state.deal = codes(deal);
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
        assertArrayEquals(codes("AT"), Arrays.copyOf(state.getBoard(0), 2));
        assertArrayEquals(new byte[]{0, 0, 0, LexyzUtils.code('A')}, state.getBoard(1));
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
        LexyzGameState state = smallGame(1, "ATCV");
        // AX is a word, but XA is not
        state.placeLetter(0, LexyzUtils.code('X'));
        state.placeLetter(1, LexyzUtils.code('A'));
        assertEquals(0, state.getGameScore(0), 0);
        // X is now at the bottom of the second column, below A
        state.placeLetter(3, LexyzUtils.code('X'));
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
        int[] counts = state.getUnseenCounts();
        assertEquals(s, counts[LexyzUtils.code('S')]);
        assertEquals(a, counts[LexyzUtils.code('A')]);
        assertEquals(q, counts[LexyzUtils.code('Q')]);
        assertEquals(total, Arrays.stream(counts).sum());
    }

    @Test
    public void deckHasTheRightNumberOfEachLetter() {
        int[] expected = new int[LexyzUtils.N_CODES];
        for (byte code : codes("SSSSSEEEEEAAAAAOOOOOIIIIIRRRRLLLLTTTTNNNNDDDUUUPPPMMMCCYYHHGGBBKKFFWVZXJQ")) expected[code]++;
        assertArrayEquals(expected, new LexyzParameters().getLetterCounts());
    }

    @Test
    public void dealHasFrom8To12VowelsOnTheStandardBoard() {
        LexyzParameters params = params(5);
        assertFalse(LexyzUtils.isAcceptable(dealWithVowels(7), params));
        assertTrue(LexyzUtils.isAcceptable(dealWithVowels(8), params));
        assertTrue(LexyzUtils.isAcceptable(dealWithVowels(12), params));
        assertFalse(LexyzUtils.isAcceptable(dealWithVowels(13), params));

        params.setParameterValue("minVowelProportion", 0.28); // 7 of 25
        params.setParameterValue("maxVowelProportion", 0.52); // 13 of 25
        assertTrue(LexyzUtils.isAcceptable(dealWithVowels(7), params));
        assertTrue(LexyzUtils.isAcceptable(dealWithVowels(13), params));
    }

    // 25 letters with no adjacent repeats; Y is not a vowel
    private static byte[] dealWithVowels(int n) {
        String vowels = "AEIOUAEIOUAEIOU".substring(0, n);
        String others = "YTYTYTYTYTYTYTYTYTYTYTYTY".substring(0, 25 - n);
        return codes(vowels + others);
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
        assertTrue(LexyzUtils.isAcceptable(codes("AETTIOBCD"), params));
        assertFalse(LexyzUtils.isAcceptable(codes("AETTIOBBD"), params));
        assertFalse(LexyzUtils.isAcceptable(codes("AETTTIOBD"), params));
        params.setParameterValue("maxAdjacentRepeats", 2);
        assertTrue(LexyzUtils.isAcceptable(codes("AETTIOBBD"), params));
    }

    @Test
    public void onlyTheLowerBitsOfTheSeedAreUsed() {
        byte[] deal = LexyzUtils.dealForSeed(42, params(5));
        assertArrayEquals(deal, LexyzUtils.dealForSeed(42 + (1L << 32), params(5)));
        assertFalse(Arrays.equals(deal, LexyzUtils.dealForSeed(43, params(5))));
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
