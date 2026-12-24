package games.lexyz.gui;

import core.AbstractGameState;
import core.AbstractPlayer;
import core.Game;
import core.actions.AbstractAction;
import games.GameType;
import games.lexyz.LexyzGameState;
import games.lexyz.LexyzParameters;
import games.lexyz.LexyzUtils;
import games.lexyz.actions.PlaceLetter;
import games.lexyz.components.LexyzDictionary.WordMatch;
import gui.AbstractGUIManager;
import gui.ClickRegion;
import gui.GamePanel;
import gui.IScreenHighlight;
import gui.views.RulesView;
import players.human.ActionController;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static java.util.stream.Collectors.joining;
import static java.util.stream.Collectors.toSet;

/**
 * A human player places the letter by clicking on an empty cell of their board.
 */
public class LexyzGUIManager extends AbstractGUIManager {

    private static final int MIN_WIDTH = 720, BOARD_WIDTH = 360, BOARD_HEIGHT = 380;
    private static final int LETTER_HEIGHT = 40, UNSEEN_HEIGHT = 70, TABS_HEIGHT = 40;

    LexyzBoardView[] boardViews;
    private JLabel letterLabel;
    // indexed by letter code
    private JLabel[] unseenLabels;
    private LexyzGameState shown;

    public LexyzGUIManager(GamePanel parent, Game game, ActionController ac, Set<Integer> human) {
        super(parent, game, ac, human);
        if (game == null || game.getGameState() == null) return;

        LexyzGameState state = (LexyzGameState) game.getGameState().copy();
        width = Math.max(MIN_WIDTH, BOARD_WIDTH * state.getNPlayers());
        height = defaultInfoPanelHeight + LETTER_HEIGHT + BOARD_HEIGHT + UNSEEN_HEIGHT + defaultActionPanelHeight;

        letterLabel = new JLabel("", SwingConstants.CENTER);
        letterLabel.setFont(letterLabel.getFont().deriveFont(Font.BOLD, 28f));
        letterLabel.setPreferredSize(new Dimension(width, LETTER_HEIGHT));

        JPanel north = new JPanel(new BorderLayout());
        north.add(createGameStateInfoPanel("Lexyz", state, width, defaultInfoPanelHeight), BorderLayout.CENTER);
        north.add(letterLabel, BorderLayout.SOUTH);
        JPanel south = new JPanel(new BorderLayout());
        south.add(createUnseenPanel(), BorderLayout.CENTER);
        south.add(createActionPanel(new IScreenHighlight[0], width, defaultActionPanelHeight), BorderLayout.SOUTH);

        JPanel main = new JPanel(new BorderLayout());
        main.add(north, BorderLayout.NORTH);
        main.add(createBoards(state), BorderLayout.CENTER);
        main.add(south, BorderLayout.SOUTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.add("Main", main);
        RulesView.addTabs(tabs, GameType.Lexyz, state.getGameParameters(), height);

        parent.setLayout(new BorderLayout());
        parent.add(tabs, BorderLayout.CENTER);
        parent.setPreferredSize(new Dimension(width + 20, height + TABS_HEIGHT));
        parent.revalidate();
        parent.setVisible(true);
        parent.repaint();
        _update(null, state);
    }

    private JPanel createBoards(LexyzGameState state) {
        JPanel boards = new JPanel(new GridLayout(1, state.getNPlayers()));
        boardViews = new LexyzBoardView[state.getNPlayers()];
        for (int p = 0; p < boardViews.length; p++) {
            int player = p;
            LexyzBoardView view = new LexyzBoardView(p, state.getBoardSize());
            view.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    clicked(player, e);
                }
            });
            view.setToolTips(e -> toolTip(player, e));
            boardViews[p] = view;
            boards.add(view);
        }
        return boards;
    }

    private JPanel createUnseenPanel() {
        JPanel counts = new JPanel(new GridLayout(2, 0, 4, 4));
        unseenLabels = new JLabel[LexyzUtils.N_CODES];
        for (int code = 1; code < unseenLabels.length; code++) {
            unseenLabels[code] = new JLabel("", SwingConstants.CENTER);
            counts.add(unseenLabels[code]);
        }
        JPanel unseen = new JPanel(new BorderLayout());
        unseen.setPreferredSize(new Dimension(width, UNSEEN_HEIGHT));
        unseen.add(new JLabel("Unseen letters (not all of them will be dealt)", SwingConstants.CENTER), BorderLayout.NORTH);
        unseen.add(counts, BorderLayout.CENTER);
        return unseen;
    }

    @Override
    public int getMaxActionSpace() {
        // one for each cell of the largest board
        return LexyzParameters.MAX_BOARD_SIZE * LexyzParameters.MAX_BOARD_SIZE;
    }

    @Override
    protected void _update(AbstractPlayer player, AbstractGameState gameState) {
        if (gameState == null || boardViews == null) return;
        shown = (LexyzGameState) gameState;
        letterLabel.setText(shown.isNotTerminal() ? "Letter to place: " + LexyzUtils.letter(shown.getCurrentLetter()) : "Game over");
        int[] unseen = shown.getUnseenCounts();
        for (int code = 1; code < unseenLabels.length; code++) {
            unseenLabels[code].setText(LexyzUtils.letter((byte) code) + ": " + unseen[code]);
            unseenLabels[code].setEnabled(unseen[code] > 0);
        }
        for (int p = 0; p < boardViews.length; p++) {
            boardViews[p].setBorder(BorderFactory.createTitledBorder(
                    "Player " + p + " [" + agentName(p) + "]: " + (int) shown.getGameScore(p) + " points"));
            boardViews[p].update(shown);
        }
    }

    private String agentName(int player) {
        List<AbstractPlayer> players = game.getPlayers();
        return player < players.size() ? players.get(player).toString() : "";
    }

    @Override
    public void update(AbstractPlayer player, AbstractGameState gameState, boolean showActions) {
        super.update(player, gameState, showActions);
        // after the actions are offered (or withdrawn) for this state
        showClickable();
    }

    private void clicked(int player, MouseEvent e) {
        if (e.getButton() != MouseEvent.BUTTON1) return;
        AbstractAction action = actionFor(player, boardViews[player].cellAt(e.getPoint()));
        if (chooseClicked(action))
            showClickable();
    }

    /**
     * The action offered for the cell of the player's board, or null if there is none.
     */
    private PlaceLetter actionFor(int player, int cell) {
        if (player != clickable.player()) return null;
        List<PlaceLetter> actions = clickable.matching(PlaceLetter.class, a -> a.cell == cell);
        return actions.isEmpty() ? null : actions.getFirst();
    }

    private void showClickable() {
        if (boardViews == null) return;
        for (int p = 0; p < boardViews.length; p++)
            boardViews[p].setClickable(p != clickable.player() ? Set.of()
                    : clickable.matching(PlaceLetter.class, a -> true).stream().map(a -> a.cell).collect(toSet()));
    }

    @Override
    public List<ClickRegion> getClickRegions() {
        if (boardViews == null) return List.of();
        List<ClickRegion> regions = new ArrayList<>();
        for (PlaceLetter action : clickable.matching(PlaceLetter.class, a -> true)) {
            LexyzBoardView view = boardViews[clickable.player()];
            regions.add(new ClickRegion(view, view.cellShape(action.cell), List.of(action)));
        }
        return regions;
    }

    private String toolTip(int player, MouseEvent e) {
        int cell = boardViews[player].cellAt(e.getPoint());
        if (shown == null || cell < 0) return null;
        byte[] board = shown.getBoard(player);
        LexyzParameters params = (LexyzParameters) shown.getGameParameters();
        // on a letter, the words that it is part of
        if (board[cell] != LexyzUtils.EMPTY)
            return "<html>" + describe(wordsThrough(cell, shown.getMatches(player)), "Scores", "Not part of a word") + "</html>";

        PlaceLetter action = actionFor(player, cell);
        if (action == null) return null;
        // on an empty cell, the words that the letter would make there
        board[cell] = action.letter;
        List<WordMatch> made = wordsThrough(cell, params.getDictionary().matches(board, params));
        return "<html>Click to " + action.getString(shown).replaceFirst("Place", "place")
                + "<br>" + describe(made, "Will score", "Makes no words yet") + "</html>";
    }

    private static List<WordMatch> wordsThrough(int cell, List<WordMatch> words) {
        return words.stream().filter(w -> {
            int end = w.start() + (w.word().length() - 1) * w.stride();
            return cell >= w.start() && cell <= end && (cell - w.start()) % w.stride() == 0;
        }).toList();
    }

    private static String describe(List<WordMatch> words, String prefix, String none) {
        if (words.isEmpty()) return none;
        return prefix + " " + words.stream().mapToInt(WordMatch::points).sum() + ": "
                + words.stream().map(w -> w.word() + " " + w.points()).collect(joining(", "));
    }
}
