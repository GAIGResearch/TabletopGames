package games.lexyz.gui;

import core.AbstractGameState;
import core.AbstractPlayer;
import core.Game;
import games.lexyz.LexyzDictionary;
import games.lexyz.LexyzGameState;
import games.lexyz.actions.PlaceLetter;
import gui.AbstractGUIManager;
import gui.GamePanel;
import players.human.ActionController;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Set;

/** A clickable board for each player, with scoring words drawn under their letters. */
public class LexyzGUIManager extends AbstractGUIManager {
    private BoardView[] views;
    private JLabel letterLabel;
    private JLabel[] unseenLabels;

    public LexyzGUIManager(GamePanel parent, Game game, ActionController ac, Set<Integer> human) {
        super(parent, game, ac, human);
        if (game == null) return;
        LexyzGameState state = (LexyzGameState) game.getGameState();
        views = new BoardView[state.getNPlayers()];
        JPanel boards = new JPanel(new GridLayout(1, views.length, 12, 0));
        for (int p = 0; p < views.length; p++) {
            views[p] = new BoardView(p, state.getBoardSize());
            boards.add(views[p]);
        }
        width = Math.max(600, 360 * views.length);
        height = 390;
        JPanel header = new JPanel(new BorderLayout());
        header.add(createGameStateInfoPanel("Lexyz", state, width, defaultInfoPanelHeight), BorderLayout.CENTER);
        letterLabel = new JLabel("", SwingConstants.CENTER);
        letterLabel.setFont(letterLabel.getFont().deriveFont(Font.BOLD, 28f));
        header.add(letterLabel, BorderLayout.SOUTH);
        parent.setBgColor(new Color(238, 238, 238));
        parent.setLayout(new BorderLayout(8, 8));
        parent.add(header, BorderLayout.NORTH);
        parent.add(boards, BorderLayout.CENTER);
        JPanel unseen = new JPanel(new BorderLayout());
        unseen.add(new JLabel("Letters still out (including undealt cards)", SwingConstants.CENTER), BorderLayout.NORTH);
        JPanel counts = new JPanel(new GridLayout(2, 13, 4, 4));
        unseenLabels = new JLabel[26];
        for (int i = 0; i < unseenLabels.length; i++) {
            unseenLabels[i] = new JLabel("", SwingConstants.CENTER);
            counts.add(unseenLabels[i]);
        }
        unseen.add(counts, BorderLayout.CENTER);
        parent.add(unseen, BorderLayout.SOUTH);
        parent.setPreferredSize(new Dimension(width, height + defaultInfoPanelHeight + 100));
        _update(null, state);
    }

    @Override
    public int getMaxActionSpace() { return 36; }

    @Override
    protected void _update(AbstractPlayer player, AbstractGameState gameState) {
        LexyzGameState state = (LexyzGameState) gameState;
        letterLabel.setText(state.isNotTerminal() ? "Place " + (char) ('A' + state.getCurrentLetter() - 1) : "Game complete");
        int[] unseen = state.getUnseenCounts();
        for (int i = 0; i < unseenLabels.length; i++) {
            unseenLabels[i].setText((char) ('A' + i) + " ×" + unseen[i + 1]);
            unseenLabels[i].setForeground(unseen[i + 1] == 0 ? Color.GRAY : Color.DARK_GRAY);
        }
        for (BoardView view : views) {
            view.enabled = false;
            byte[] cells = state.getBoard(view.player);
            view.display = new BoardDisplay(cells, LexyzDictionary.INSTANCE.matches(cells, view.size),
                    (int) state.getGameScore(view.player), state.getCurrentLetter());
            view.repaint();
        }
    }

    @Override
    protected void updateActionButtons(AbstractPlayer player, AbstractGameState gameState) {
        if (gameState.isNotTerminal() && humanPlayerIds.contains(gameState.getCurrentPlayer())) {
            views[gameState.getCurrentPlayer()].enabled = true;
            views[gameState.getCurrentPlayer()].repaint();
        }
    }

    @Override
    protected void resetActionButtons() {
        if (views != null) for (BoardView view : views) {
            view.enabled = false;
            view.repaint();
        }
    }

    private record BoardDisplay(byte[] cells, List<LexyzDictionary.WordMatch> words, int score, byte letter) {}

    private class BoardView extends JPanel {
        private final int player, size;
        private volatile BoardDisplay display;
        private volatile boolean enabled;

        BoardView(int player, int size) {
            this.player = player;
            this.size = size;
            setPreferredSize(new Dimension(350, 350));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent event) {
                    BoardDisplay snapshot = display;
                    int step = cellSize();
                    if (!enabled || snapshot == null || step <= 0) return;
                    int x = event.getX() - left(), y = event.getY() - 36;
                    if (x < 0 || y < 0 || x >= size * step || y >= size * step) return;
                    int cell = y / step * size + x / step;
                    if (snapshot.cells()[cell] == 0) {
                        ac.addAction(new PlaceLetter(cell, snapshot.letter()));
                        enabled = false;
                        repaint();
                    }
                }
            });
        }

        private int cellSize() { return Math.max(1, Math.min(getWidth() - 12, getHeight() - 48) / size); }
        private int left() { return (getWidth() - cellSize() * size) / 2; }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            BoardDisplay snapshot = display;
            if (snapshot == null) return;
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int step = cellSize(), x0 = left(), y0 = 36;
            g.setColor(Color.DARK_GRAY);
            g.setFont(getFont().deriveFont(Font.BOLD, 16f));
            g.drawString("Player " + player + " — " + snapshot.score() + " points", x0, 24);
            for (int cell = 0; cell < size * size; cell++) {
                int x = x0 + cell % size * step, y = y0 + cell / size * step;
                g.setColor(snapshot.cells()[cell] == 0 && enabled ? new Color(226, 241, 225) : new Color(244, 241, 231));
                g.fillRoundRect(x + 2, y + 2, step - 4, step - 4, 10, 10);
                g.setColor(new Color(170, 170, 160));
                g.drawRoundRect(x + 2, y + 2, step - 4, step - 4, 10, 10);
            }
            for (LexyzDictionary.WordMatch match : snapshot.words()) {
                int x = x0 + match.start() % size * step, y = y0 + match.start() / size * step;
                boolean across = match.stride() == 1;
                g.setColor(across ? new Color(44, 134, 105, 80) : new Color(67, 111, 188, 80));
                int length = match.word().length() * step;
                int bar = Math.max(3, step / 8);
                g.fillRoundRect(x + (across ? 4 : step - bar - 5), y + (across ? step - bar - 5 : 4),
                        across ? length - 8 : bar, across ? bar : length - 8, bar, bar);
            }
            g.setColor(new Color(37, 48, 45));
            g.setFont(getFont().deriveFont(Font.BOLD, Math.max(12f, step * 0.55f)));
            FontMetrics metrics = g.getFontMetrics();
            for (int cell = 0; cell < size * size; cell++) {
                byte code = snapshot.cells()[cell];
                if (code == 0) continue;
                String letter = String.valueOf((char) ('A' + code - 1));
                int x = x0 + cell % size * step + (step - metrics.stringWidth(letter)) / 2;
                int y = y0 + cell / size * step + (step + metrics.getAscent() - metrics.getDescent()) / 2;
                g.drawString(letter, x, y);
            }
            g.dispose();
        }
    }
}
