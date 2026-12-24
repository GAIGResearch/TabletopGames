package games.lexyz;

import core.CoreConstants;
import core.Game;
import games.GameType;
import games.lexyz.actions.PlaceLetter;
import games.lexyz.components.LexyzDictionary;
import org.junit.Test;
import players.PlayerConstants;
import players.mcts.MCTSParams;
import players.mcts.MCTSPlayer;
import players.simple.RandomPlayer;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Consumer;

import static org.junit.Assert.*;

public class LexyzTest {
    private static String letters(byte[] codes) {
        StringBuilder text = new StringBuilder();
        for (byte code : codes) text.append(LexyzUtils.letter(code));
        return text.toString();
    }

    private static LexyzParameters params(int size) {
        LexyzParameters params = new LexyzParameters();
        params.setParameterValue("boardSize", size);
        return params;
    }

    private static LexyzGameState state(int size, int players, long seed) {
        LexyzParameters params = params(size);
        params.setRandomSeed(seed);
        LexyzGameState state = new LexyzGameState(params, players);
        new LexyzForwardModel().setup(state);
        return state;
    }

    @Test
    public void dealsMatchWebReference() {
        assertEquals("JAGTSSWNFVESMIEHOPTREARAI", letters(LexyzUtils.dealForSeed(1, params(5))));
        assertEquals("LTBORNOEILACFUMITLDDSGDUP", letters(LexyzUtils.dealForSeed(42, params(5))));
        assertEquals("UGKPUTBAEIMQADMXYSORLTDOPEIAFGANROSZ", letters(LexyzUtils.dealForSeed(999999, params(6))));
        assertEquals(73, Arrays.stream(new LexyzParameters().getLetterCounts()).sum());
        for (int size = 2; size <= 6; size++) {
            for (int seed = 0; seed < 200; seed++) {
                byte[] deal = LexyzUtils.dealForSeed(seed, params(size));
                assertTrue(LexyzUtils.isAcceptable(deal, params(size)));
                int[] counts = new LexyzParameters().getLetterCounts();
                for (byte code : deal) assertTrue(--counts[code] >= 0);
            }
        }
    }

    @Test
    public void overlappingWordsAndDirection() {
        byte[] board = new byte[25];
        for (int i = 0; i < 5; i++) board[i] = LexyzUtils.code("STARE".charAt(i));
        LexyzParameters params = new LexyzParameters();
        LexyzDictionary dict = params.getDictionary();
        // STARE 10, STAR and TARE 7 each, TAR and ARE 3 each, TA, AR and RE 1 each
        assertEquals(33, dict.scoreLine(board, 0, 1, params));
        assertEquals(List.of("STAR", "STARE", "TA", "TAR", "TARE", "AR", "ARE", "RE"),
                dict.matches(board, params).stream().map(LexyzDictionary.WordMatch::word).toList());
        Arrays.fill(board, (byte) 0);
        for (int i = 0; i < 5; i++) board[i * 5] = LexyzUtils.code("STARE".charAt(i));
        assertEquals(33, dict.scoreLine(board, 0, 5, params));
        assertTrue(dict.matches(board, params).stream().allMatch(m -> m.stride() == 5));
    }

    @Test
    public void trieAgreesWithIndependentSubstringScorer() throws Exception {
        Set<String> words = new HashSet<>(Files.readAllLines(Path.of(new LexyzParameters().dictionaryFile)));
        assertEquals(28797, words.size());
        assertTrue(words.containsAll(List.of("QI", "ZA", "OK", "VLOG", "EMOJI")));
        assertFalse(words.contains("FUCK"));
        int[] points = {0, 0, 1, 3, 7, 10, 15};
        Random rng = new Random(7);
        for (int trial = 0; trial < 300; trial++) {
            int size = 2 + rng.nextInt(5);
            LexyzParameters params = params(size);
            LexyzDictionary dictionary = params.getDictionary();
            byte[] board = new byte[size * size];
            for (int i = 0; i < board.length; i++) board[i] = (byte) rng.nextInt(27);
            int expected = 0, actual = 0;
            for (int stride : new int[]{1, size}) {
                for (int line = 0; line < size; line++) {
                    int offset = stride == 1 ? line * size : line;
                    StringBuilder text = new StringBuilder();
                    for (int i = 0; i < size; i++) text.append((char) ('A' + board[offset + i * stride] - 1));
                    for (int start = 0; start < size - 1; start++) {
                        for (int end = start + 2; end <= size; end++) {
                            if (words.contains(text.substring(start, end))) expected += points[end - start];
                        }
                    }
                    actual += dictionary.scoreLine(board, offset, stride, params);
                }
            }
            assertEquals(expected, actual);
            assertEquals(expected, dictionary.matches(board, params).stream().mapToInt(LexyzDictionary.WordMatch::points).sum());
        }
    }

    @Test
    public void sameDealAndIncrementalScores() {
        LexyzForwardModel fm = new LexyzForwardModel();
        for (int size = 2; size <= 6; size++) {
            LexyzGameState state = state(size, 2, 42);
            for (int round = 0; round < size * size; round++) {
                byte letter = state.getCurrentLetter();
                assertEquals(size * size - round, fm.computeAvailableActions(state).size());
                fm.next(state, new PlaceLetter(round, letter));
                assertEquals(1, state.getCurrentPlayer());
                assertEquals(letter, state.getCurrentLetter());
                fm.next(state, new PlaceLetter(size * size - round - 1, letter));
                for (int p = 0; p < 2; p++) {
                    assertEquals(state.getMatches(p).stream().mapToInt(LexyzDictionary.WordMatch::points).sum(),
                            state.getGameScore(p), 0);
                }
            }
            assertFalse(state.isNotTerminal());
            assertEquals(size * size, state.getRoundCounter());
            assertTrue(fm.computeAvailableActions(state).isEmpty());
            assertEquals(0, state.getCurrentLetter());
        }
    }

    @Test
    public void identicalBoardsTieAndEarlyFinishDoesNotRevealAnotherCard() {
        LexyzForwardModel fm = new LexyzForwardModel();
        LexyzGameState tie = state(2, 2, 42);
        while (tie.isNotTerminal()) fm.next(tie, fm.computeAvailableActions(tie).getFirst());
        assertEquals(CoreConstants.GameResult.DRAW_GAME, tie.getPlayerResults()[0]);
        assertEquals(CoreConstants.GameResult.DRAW_GAME, tie.getPlayerResults()[1]);

        LexyzGameState early = state(5, 1, 42);
        early.getGameParameters().setMaxRounds(1);
        int[] unseen = early.getUnseenCounts();
        LexyzGameState copy = (LexyzGameState) early.copy();
        assertEquals(early, copy);
        fm.next(copy, fm.computeAvailableActions(copy).getFirst());
        assertFalse(copy.isNotTerminal());
        assertArrayEquals(unseen, copy.getUnseenCounts());
    }

    @Test
    public void copiesPreservePrefixAndSampleFuture() {
        LexyzForwardModel fm = new LexyzForwardModel();
        LexyzGameState original = state(5, 1, 42);
        fm.next(original, fm.computeAvailableActions(original).getFirst());
        LexyzGameState full = (LexyzGameState) original.copy();
        assertEquals(original, full);
        assertEquals(original.hashCode(), full.hashCode());
        Set<String> sampledDeals = new HashSet<>();
        for (int trial = 0; trial < 30; trial++) {
            LexyzGameState sample = (LexyzGameState) original.copy(0);
            assertEquals(original.getCurrentLetter(), sample.getCurrentLetter());
            assertArrayEquals(original.getUnseenCounts(), sample.getUnseenCounts());
            assertArrayEquals(original.getBoard(0), sample.getBoard(0));
            while (sample.isNotTerminal()) fm.next(sample, fm.computeAvailableActions(sample).getFirst());
            byte[] deal = sample.getBoard(0);
            assertTrue(LexyzUtils.isAcceptable(deal, params(5)));
            int[] counts = new LexyzParameters().getLetterCounts();
            for (byte code : deal) assertTrue(--counts[code] >= 0);
            sampledDeals.add(letters(deal));
        }
        assertTrue(sampledDeals.size() > 1);
        assertEquals(original, full);
        assertEquals(1, original.getRoundCounter());
        assertThrows(IllegalArgumentException.class, () -> original.placeLetter(0, original.getCurrentLetter()));
        // L was the first letter, and T is the second
        assertThrows(IllegalStateException.class, () -> new PlaceLetter(1, LexyzUtils.code('L')).execute(original));
        while (full.isNotTerminal()) fm.next(full, fm.computeAvailableActions(full).getFirst());
        assertEquals("LTBORNOEILACFUMITLDDSGDUP", letters(full.getBoard(0)));
        assertTrue(full.getHeuristicScore(0) < 1.0);
        original.getCoreGameParameters().partialObservable = false;
        assertEquals(original, original.copy(0));
    }

    @Test
    public void registeredGameRunsThroughNormalGameLoop() {
        Game game = GameType.Lexyz.createGameInstance(1, 1L);
        game.reset(List.of(new RandomPlayer()));
        game.run();
        LexyzGameState state = (LexyzGameState) game.getGameState();
        assertEquals(CoreConstants.GameResult.GAME_END, state.getGameStatus());
        assertEquals(25, state.getGameTick());
        assertEquals(state.getMatches(0).stream().mapToInt(LexyzDictionary.WordMatch::points).sum(), state.getGameScore(0), 0);
    }

    @Test
    public void informationSetMctsCompletesGame() {
        MCTSParams params = new MCTSParams();
        params.setParameterValue("budgetType", PlayerConstants.BUDGET_ITERATIONS);
        params.setParameterValue("budget", 30);
        Game game = GameType.Lexyz.createGameInstance(2, 42L);
        game.reset(List.of(new MCTSPlayer(params), new RandomPlayer()));
        game.run();
        assertEquals(CoreConstants.GameResult.GAME_END, game.getGameState().getGameStatus());
        assertEquals(50, game.getGameState().getGameTick());
    }

    @Test
    public void redeterminisationLeavesTheOriginalDealAlone() {
        LexyzGameState original = state(5, 2, 42);
        byte[] deal = original.deal.clone();
        boolean changed = false;
        for (int trial = 0; trial < 10; trial++)
            changed |= !Arrays.equals(deal, ((LexyzGameState) original.copy(1)).deal);
        assertTrue(changed);
        assertArrayEquals(deal, original.deal);
    }

    @Test
    public void statesThatDifferInOneFieldAreNotEqual() {
        LexyzGameState original = state(5, 2, 42);
        List<Consumer<LexyzGameState>> changes = List.of(
                s -> s.boards[1][3] = 1, s -> s.scores[1]++, s -> s.deal[24] = LexyzUtils.code('Q'), s -> s.nRevealed++);
        for (var change : changes) {
            LexyzGameState copy = (LexyzGameState) original.copy();
            assertEquals(original, copy);
            assertEquals(original.hashCode(), copy.hashCode());
            change.accept(copy);
            assertNotEquals(original, copy);
            assertNotEquals(original.hashCode(), copy.hashCode());
        }
    }

    @Test
    public void wordPointsComeFromTheParameters() {
        LexyzParameters params = params(2);
        params.setParameterValue("pointsFor2Letters", 4);
        params.setRandomSeed(42);
        LexyzGameState state = new LexyzGameState(params, 1);
        new LexyzForwardModel().setup(state);
        state.placeLetter(0, LexyzUtils.code('B'));
        state.placeLetter(1, LexyzUtils.code('E'));
        assertEquals(4, state.getGameScore(0), 0);
        // two rows and two columns, each of one word
        assertEquals(16, params.getMaxScore());
        // each of the 10 lines has 4 words of 2 letters, 3 of 3, 2 of 4 and 1 of 5: 10 * (4*1 + 3*3 + 2*7 + 10)
        assertEquals(370, new LexyzParameters().getMaxScore());
    }

    @Test
    public void parametersKeepTheirValuesWhenCopied() {
        LexyzParameters params = params(4);
        params.setParameterValue("pointsFor3Letters", 5);
        LexyzParameters copy = (LexyzParameters) params.copy();
        assertEquals(params, copy);
        assertEquals(4, copy.boardSize);
        assertEquals(5, copy.getWordPoints(3));
        assertNotEquals(params, new LexyzParameters());
        assertThrows(IllegalArgumentException.class, () -> params(LexyzParameters.MAX_BOARD_SIZE + 1));
    }
}
