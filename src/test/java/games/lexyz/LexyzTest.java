package games.lexyz;

import core.CoreConstants;
import core.Game;
import games.GameType;
import games.lexyz.actions.PlaceLetter;
import games.lexyz.gui.LexyzGUIManager;
import gui.GamePanel;
import org.junit.Test;
import players.PlayerConstants;
import players.human.ActionController;
import players.mcts.MCTSParams;
import players.mcts.MCTSPlayer;
import players.simple.RandomPlayer;

import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

import static org.junit.Assert.*;

public class LexyzTest {
    private static String letters(byte[] codes) {
        StringBuilder text = new StringBuilder();
        for (byte code : codes) text.append((char) ('A' + code - 1));
        return text.toString();
    }

    private static LexyzGameState state(int size, int players, long seed) {
        LexyzParameters params = new LexyzParameters();
        params.setParameterValue("boardSize", size);
        params.setRandomSeed(seed);
        LexyzGameState state = new LexyzGameState(params, players);
        new LexyzForwardModel().setup(state);
        return state;
    }

    @Test
    public void dealsMatchWebReference() {
        assertEquals("JAGTSSWNFVESMIEHOPTREARAI", letters(LexyzDeal.forSeed(1, 5)));
        assertEquals("LTBORNOEILACFUMITLDDSGDUP", letters(LexyzDeal.forSeed(42, 5)));
        assertEquals("UGKPUTBAEIMQADMXYSORLTDOPEIAFGANROSZ", letters(LexyzDeal.forSeed(999999, 6)));
        assertEquals(73, Arrays.stream(LexyzDeal.deckCounts()).sum());
        for (int size = 2; size <= 6; size++) {
            for (int seed = 0; seed < 200; seed++) {
                byte[] deal = LexyzDeal.forSeed(seed, size);
                assertTrue(LexyzDeal.acceptable(deal));
                int[] counts = LexyzDeal.deckCounts();
                for (byte code : deal) assertTrue(--counts[code] >= 0);
            }
        }
    }

    @Test
    public void overlappingWordsAndDirection() {
        byte[] board = new byte[25];
        for (int i = 0; i < 5; i++) board[i] = (byte) ("STARE".charAt(i) - 'A' + 1);
        LexyzDictionary dict = LexyzDictionary.INSTANCE;
        assertEquals(33, dict.scoreLine(board, 0, 1, 5));
        assertEquals(List.of("STAR", "STARE", "TA", "TAR", "TARE", "AR", "ARE", "RE"),
                dict.matches(board, 5).stream().map(LexyzDictionary.WordMatch::word).toList());
        Arrays.fill(board, (byte) 0);
        for (int i = 0; i < 5; i++) board[i * 5] = (byte) ("STARE".charAt(i) - 'A' + 1);
        assertEquals(33, dict.scoreLine(board, 0, 5, 5));
        assertTrue(dict.matches(board, 5).stream().allMatch(m -> m.stride() == 5));
    }

    @Test
    public void trieAgreesWithIndependentSubstringScorer() throws Exception {
        Set<String> words;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                Objects.requireNonNull(LexyzDictionary.class.getResourceAsStream("words.txt")), StandardCharsets.UTF_8))) {
            words = new HashSet<>(reader.lines().toList());
        }
        assertEquals(28797, words.size());
        assertTrue(words.containsAll(List.of("QI", "ZA", "OK", "VLOG", "EMOJI")));
        assertFalse(words.contains("FUCK"));
        int[] points = {0, 0, 1, 3, 7, 10, 15};
        Random rng = new Random(7);
        LexyzDictionary dictionary = LexyzDictionary.INSTANCE;
        for (int trial = 0; trial < 300; trial++) {
            int size = 2 + rng.nextInt(5);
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
                    actual += dictionary.scoreLine(board, offset, stride, size);
                }
            }
            assertEquals(expected, actual);
            assertEquals(expected, dictionary.matches(board, size).stream().mapToInt(LexyzDictionary.WordMatch::points).sum());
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
            assertTrue(LexyzDeal.acceptable(deal));
            int[] counts = LexyzDeal.deckCounts();
            for (byte code : deal) assertTrue(--counts[code] >= 0);
            sampledDeals.add(letters(deal));
        }
        assertTrue(sampledDeals.size() > 1);
        assertEquals(original, full);
        assertEquals(1, original.getRoundCounter());
        assertThrows(IllegalArgumentException.class, () -> original.place(0, original.getCurrentLetter()));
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
    public void guiAcceptsClickOnCurrentBoard() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Game game = GameType.Lexyz.createGameInstance(2, 42L);
            game.reset(List.of(new RandomPlayer(), new RandomPlayer()));
            LexyzGameState state = (LexyzGameState) game.getGameState();
            GamePanel panel = new GamePanel();
            ActionController controller = new ActionController();
            LexyzGUIManager gui = new LexyzGUIManager(panel, game, controller, Set.of(0));
            panel.setSize(panel.getPreferredSize());
            panel.doLayout();
            Container boards = (Container) ((BorderLayout) panel.getLayout()).getLayoutComponent(BorderLayout.CENTER);
            boards.doLayout();
            gui.update(game.getPlayers().getFirst(), state, true);
            BufferedImage image = new BufferedImage(panel.getWidth(), panel.getHeight(), BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics graphics = image.getGraphics();
            panel.paint(graphics);
            graphics.dispose();
            Component currentBoard = boards.getComponent(0);
            Component otherBoard = boards.getComponent(1);
            int step = Math.min(currentBoard.getWidth() - 12, currentBoard.getHeight() - 48) / 5;
            int x = (currentBoard.getWidth() - step * 5) / 2 + step / 2;
            int y = 36 + step / 2;
            otherBoard.dispatchEvent(new MouseEvent(otherBoard, MouseEvent.MOUSE_PRESSED, 0, 0, x, y, 1, false));
            assertFalse(controller.hasAction());
            currentBoard.dispatchEvent(new MouseEvent(currentBoard, MouseEvent.MOUSE_PRESSED, 0, 0, x, y, 1, false));
            assertEquals(new PlaceLetter(0, state.getCurrentLetter()), controller.getActionsQueue().poll());
            game.getForwardModel().next(state, new PlaceLetter(0, state.getCurrentLetter()));
            gui.update(game.getPlayers().get(1), state, false);
            currentBoard.dispatchEvent(new MouseEvent(currentBoard, MouseEvent.MOUSE_PRESSED, 0, 0, x, y, 1, false));
            assertFalse(controller.hasAction());
        });
    }
}
