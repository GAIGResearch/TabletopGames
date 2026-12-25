package games.lexyz;

import core.CoreConstants;
import core.Game;
import games.GameType;
import core.components.grid.SquareCoord;
import core.components.grid.SquareCoord.Direction;
import games.lexyz.actions.PlaceLetter;
import games.lexyz.components.LetterCard;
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

import static games.lexyz.LexyzTestUtils.*;
import static org.junit.Assert.*;

public class LexyzTest {
    private static LexyzGameState state(int size, int players, long seed) {
        LexyzParameters params = params(size);
        params.setRandomSeed(seed);
        LexyzGameState state = new LexyzGameState(params, players);
        new LexyzForwardModel().setup(state);
        return state;
    }

    @Test
    public void dealsMatchWebReference() {
        assertEquals("JAGTSSWNFVESMIEHOPTREARAI", dealForSeed(1, 5));
        assertEquals("LTBORNOEILACFUMITLDDSGDUP", dealForSeed(42, 5));
        assertEquals("UGKPUTBAEIMQADMXYSORLTDOPEIAFGANROSZ", dealForSeed(999999, 6));
        assertEquals(73, LexyzUtils.deckForSeed(1, params(5)).size());
        for (int size = 2; size <= 6; size++) {
            for (int seed = 0; seed < 200; seed++) {
                String deal = dealForSeed(seed, size);
                assertTrue(isAcceptable(deal, params(size)));
                assertFromOneDeck(deal);
            }
        }
    }

    @Test
    public void overlappingWordsAndDirection() {
        LexyzParameters params = new LexyzParameters();
        LexyzDictionary dict = params.getDictionary();
        // STARE 10, STAR and TARE 7 each, TAR and ARE 3 each, TA, AR and RE 1 each
        var across = board("STARE", 5);
        assertEquals(List.of("STAR", "STARE", "TA", "TAR", "TARE", "AR", "ARE", "RE"),
                dict.matches(across, params).stream().map(LexyzDictionary.WordMatch::word).toList());
        assertEquals(33, dict.matches(across, params).stream().mapToInt(LexyzDictionary.WordMatch::points).sum());
        var down = board("S....T....A....R....E....", 5);
        assertEquals(33, dict.matches(down, params).stream().mapToInt(LexyzDictionary.WordMatch::points).sum());
        assertTrue(dict.matches(down, params).stream().allMatch(m -> m.direction() == Direction.SOUTH));
        for (var board : List.of(across, down)) {
            // all but STAR, TA, TAR and AR include the E
            SquareCoord e = board == across ? new SquareCoord(4, 0) : new SquareCoord(0, 4);
            assertEquals(10 + 7 + 3 + 1, dict.scoreThrough(board, e, params));
        }
        // all but RE include the A
        assertEquals(32, dict.scoreThrough(across, new SquareCoord(2, 0), params));
    }

    @Test
    public void wordCoversOnlyTheCellsOfItsLetters() {
        for (Direction direction : List.of(Direction.EAST, Direction.SOUTH)) {
            SquareCoord start = new SquareCoord(1, 1);
            var word = new LexyzDictionary.WordMatch("TAR", start, direction, 3);
            Set<SquareCoord> expected = Set.of(start, start.neighbour(direction), start.neighbour(direction).neighbour(direction));
            for (SquareCoord cell : params(5).getCells())
                assertEquals(expected.contains(cell), word.covers(cell));
        }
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
            StringBuilder letters = new StringBuilder();
            for (int i = 0; i < size * size; i++) letters.append(".ABCDEFGHIJKLMNOPQRSTUVWXYZ".charAt(rng.nextInt(27)));
            int expected = 0;
            for (int stride : new int[]{1, size}) {
                for (int line = 0; line < size; line++) {
                    int offset = stride == 1 ? line * size : line;
                    StringBuilder text = new StringBuilder();
                    for (int i = 0; i < size; i++) text.append(letters.charAt(offset + i * stride));
                    for (int start = 0; start < size - 1; start++) {
                        for (int end = start + 2; end <= size; end++) {
                            if (words.contains(text.substring(start, end))) expected += points[end - start];
                        }
                    }
                }
            }
            // the letters are placed in a random order, scoring the words that each one completes
            var board = board("", size);
            List<SquareCoord> cells = new ArrayList<>(params.getCells());
            Collections.shuffle(cells, rng);
            int actual = 0;
            for (SquareCoord cell : cells) {
                char letter = letters.charAt(cell.y() * size + cell.x());
                if (letter == '.') continue;
                board.set(cell, new LetterCard(letter));
                actual += dictionary.scoreThrough(board, cell, params);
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
                LetterCard letter = state.getCurrentLetter();
                assertEquals(size * size - round, fm.computeAvailableActions(state).size());
                fm.next(state, new PlaceLetter(cell(round, size), letter));
                assertEquals(1, state.getCurrentPlayer());
                assertEquals(letter, state.getCurrentLetter());
                fm.next(state, new PlaceLetter(cell(size * size - round - 1, size), letter));
                for (int p = 0; p < 2; p++) {
                    assertEquals(state.getMatches(p).stream().mapToInt(LexyzDictionary.WordMatch::points).sum(),
                            state.getGameScore(p), 0);
                }
            }
            assertFalse(state.isNotTerminal());
            assertEquals(size * size, state.getRoundCounter());
            assertTrue(fm.computeAvailableActions(state).isEmpty());
            assertNull(state.getCurrentLetter());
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
        int unseen = early.drawDeck.getSize();
        LexyzGameState copy = (LexyzGameState) early.copy();
        assertEquals(early, copy);
        fm.next(copy, fm.computeAvailableActions(copy).getFirst());
        assertFalse(copy.isNotTerminal());
        assertEquals(unseen, copy.drawDeck.getSize());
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
            for (char letter = 'A'; letter <= 'Z'; letter++)
                assertEquals(original.getUnseenCount(letter), sample.getUnseenCount(letter));
            assertEquals(original.getBoard(0), sample.getBoard(0));
            while (sample.isNotTerminal()) fm.next(sample, fm.computeAvailableActions(sample).getFirst());
            String deal = letters(sample, 0);
            assertTrue(isAcceptable(deal, params(5)));
            assertFromOneDeck(deal);
            sampledDeals.add(deal);
        }
        assertTrue(sampledDeals.size() > 1);
        assertEquals(original, full);
        assertEquals(1, original.getRoundCounter());
        assertThrows(IllegalArgumentException.class, () -> original.placeCurrentLetter(cell(0, 5)));
        // L was the first letter, and T is the second
        assertThrows(IllegalStateException.class, () -> place('L', 1, 5).execute(original));
        while (full.isNotTerminal()) fm.next(full, fm.computeAvailableActions(full).getFirst());
        assertEquals("LTBORNOEILACFUMITLDDSGDUP", letters(full, 0));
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
        List<LetterCard> deck = List.copyOf(original.drawDeck.getComponents());
        boolean changed = false;
        for (int trial = 0; trial < 10; trial++)
            changed |= !deck.equals(((LexyzGameState) original.copy(1)).drawDeck.getComponents());
        assertTrue(changed);
        assertEquals(deck, original.drawDeck.getComponents());
    }

    @Test
    public void statesThatDifferInOneFieldAreNotEqual() {
        LexyzGameState original = state(5, 2, 42);
        List<Consumer<LexyzGameState>> changes = List.of(
                s -> s.boards.get(1).set(cell(3, 5), new LetterCard('A')), s -> s.scores[1]++,
                s -> s.drawDeck.setComponent(23, new LetterCard('Q')), s -> s.revealed.add(new LetterCard('Q')));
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
        state.revealed.add(new LetterCard('B'));
        state.placeCurrentLetter(cell(0, 2));
        state.revealed.add(new LetterCard('E'));
        state.placeCurrentLetter(cell(1, 2));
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
