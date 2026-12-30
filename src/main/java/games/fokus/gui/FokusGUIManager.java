package games.fokus.gui;

import core.AbstractGameState;
import core.AbstractPlayer;
import core.Game;
import core.actions.AbstractAction;
import core.components.grid.SquareCoord;
import games.GameType;
import games.fokus.FokusGameState;
import games.fokus.FokusUtils;
import games.fokus.actions.MoveStack;
import games.fokus.actions.PlaceReserve;
import games.fokus.components.FokusColour;
import games.fokus.components.FokusStack;
import gui.AbstractGUIManager;
import gui.ClickRegion;
import gui.GamePanel;
import gui.IScreenHighlight;
import gui.views.RulesView;
import players.human.ActionController;
import utilities.ImageIO;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.EtchedBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * The board, with the players in a column beside it. A human player may click on one of their stacks, or on their
 * reserve, and then on the square to move or place it on.
 */
public class FokusGUIManager extends AbstractGUIManager {

    static final Color CLICKABLE = new Color(255, 140, 0), SELECTED = new Color(0, 150, 60);
    private static final int SEAT_WIDTH = FokusPlayerView.WIDTH + 20, SEAT_HEIGHT = FokusPlayerView.HEIGHT + 30;

    private FokusBoardView board;
    private FokusPlayerView[] seats;
    private TitledBorder[] seatTitles;
    private final Border activeBorder = BorderFactory.createLineBorder(new Color(47, 132, 220), 3);
    // the state last shown
    private FokusGameState shown;
    // the human player's choice of what to move: a stack, their reserve, or neither
    private SquareCoord selectedStack;
    private boolean reserveSelected;

    public FokusGUIManager(GamePanel parent, Game game, ActionController ac, Set<Integer> human) {
        super(parent, game, ac, human);
        if (game == null || game.getGameState() == null) return;
        FokusGameState state = (FokusGameState) game.getGameState();
        shown = state;
        int nPlayers = state.getNPlayers();

        UIManager.put("TabbedPane.contentOpaque", false);
        UIManager.put("TabbedPane.opaque", false);
        UIManager.put("TabbedPane.tabsOpaque", false);
        parent.setBackground(ImageIO.GetInstance().getImage("data/FrenchCards/table-background.jpg"));

        board = new FokusBoardView(state.getSetup(), this::boardToolTip);
        board.addMouseListener(onLeftClick(this::clickedBoard));
        JPanel boardPanel = new JPanel(new GridBagLayout());
        boardPanel.setOpaque(false);
        boardPanel.add(board);

        seats = new FokusPlayerView[nPlayers];
        seatTitles = new TitledBorder[nPlayers];
        JPanel seatColumn = new JPanel();
        seatColumn.setLayout(new BoxLayout(seatColumn, BoxLayout.Y_AXIS));
        seatColumn.setOpaque(false);
        for (int p = 0; p < nPlayers; p++) {
            int seat = p;
            seats[p] = new FokusPlayerView(p, state, e -> reserveToolTip(seat, e));
            seats[p].addMouseListener(onLeftClick(e -> clickedSeat(seat, e)));
            seatTitles[p] = BorderFactory.createTitledBorder(BorderFactory.createEtchedBorder(EtchedBorder.LOWERED),
                    seatTitle(state, p), TitledBorder.LEFT, TitledBorder.TOP);
            seatTitles[p].setTitleColor(Color.WHITE);
            JPanel seatPanel = new JPanel(new GridBagLayout());
            seatPanel.setOpaque(false);
            seatPanel.add(seats[p]);
            seatPanel.setBorder(seatTitles[p]);
            Dimension size = new Dimension(SEAT_WIDTH, SEAT_HEIGHT);
            seatPanel.setPreferredSize(size);
            seatPanel.setMaximumSize(size);
            seatColumn.add(seatPanel);
        }

        Dimension boardSize = board.getPreferredSize();
        width = SEAT_WIDTH + boardSize.width + 40;
        int tableHeight = Math.max(nPlayers * SEAT_HEIGHT, boardSize.height) + 10;

        JPanel main = new JPanel(new BorderLayout());
        main.setOpaque(false);
        main.add(createGameStateInfoPanel("Fokus", state, width, defaultInfoPanelHeight), BorderLayout.NORTH);
        main.add(seatColumn, BorderLayout.WEST);
        main.add(boardPanel, BorderLayout.CENTER);
        main.add(createActionPanel(new IScreenHighlight[0], width, defaultActionPanelHeight), BorderLayout.SOUTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setOpaque(false);
        tabs.add("Main", main);
        RulesView.addTabs(tabs, GameType.Fokus, state.getGameParameters(), tableHeight);

        height = tableHeight + defaultInfoPanelHeight + defaultActionPanelHeight + 60;
        parent.setLayout(new BorderLayout());
        parent.add(tabs, BorderLayout.CENTER);
        parent.setPreferredSize(new Dimension(width, height));
        parent.revalidate();
        parent.repaint();
    }

    @Override
    public int getMaxActionSpace() {
        // each of the 52 pieces moves with those above it in at most 4 directions, and a reserve piece may go on any
        // of the 52 squares
        return 5 * 52;
    }

    @Override
    public void update(AbstractPlayer player, AbstractGameState gameState, boolean showActions) {
        super.update(player, gameState, showActions);
        // after the actions are offered (or withdrawn) for this state
        showClickable();
    }

    @Override
    protected void _update(AbstractPlayer player, AbstractGameState gameState) {
        if (board == null) return;
        FokusGameState state = (FokusGameState) gameState;
        shown = state;
        board.update(state, lastActionSquares(state));
        for (int p = 0; p < state.getNPlayers(); p++) {
            seats[p].update(state);
            seatTitles[p].setTitle(seatTitle(state, p));
            boolean active = state.isNotTerminal() && p == state.getCurrentPlayer();
            ((JComponent) seats[p].getParent()).setBorder(active ?
                    BorderFactory.createCompoundBorder(activeBorder, seatTitles[p]) : seatTitles[p]);
        }
        parent.repaint();
    }

    private static Set<SquareCoord> lastActionSquares(FokusGameState state) {
        if (state.getHistory().isEmpty()) return Set.of();
        AbstractAction last = state.getHistory().get(state.getHistory().size() - 1).b;
        if (last instanceof MoveStack move) return Set.of(move.from, move.to);
        return last instanceof PlaceReserve place ? Set.of(place.to) : Set.of();
    }

    private String seatTitle(FokusGameState state, int p) {
        String agent = game.getPlayers() == null ? "" : " [" + game.getPlayers().get(p).toString() + "]";
        String team = state.getNTeams() < state.getNPlayers() ? ", team " + (state.getTeam(p) + 1) : "";
        String stuck = state.isNotTerminal() && !state.canAct(p) ? ", cannot act" : "";
        return "Player " + p + agent + ": " + colour(p) + team + stuck;
    }

    private FokusColour colour(int player) {
        return shown.getSetup().colours().get(player);
    }

    private static MouseAdapter onLeftClick(Consumer<MouseEvent> handler) {
        return new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getButton() == MouseEvent.BUTTON1) handler.accept(e);
            }
        };
    }

    private void clickedBoard(MouseEvent e) {
        SquareCoord square = board.squareAt(e.getPoint());
        List<AbstractAction> chosen = square == null ? List.of() : selectedActionsTo(square);
        if (!chosen.isEmpty()) {
            chooseClicked(chosen.get(0));
        } else {
            // the first click of another choice, or a click on the selected stack or elsewhere to cancel this one
            boolean select = square != null && !square.equals(selectedStack) && !movesFrom(square).isEmpty();
            selectedStack = select ? square : null;
            reserveSelected = false;
        }
        showClickable();
    }

    private void clickedSeat(int seat, MouseEvent e) {
        if (seat != clickable.player()) return;
        reserveSelected = !reserveSelected && !placements().isEmpty()
                && seats[seat].reserveBounds().contains(e.getPoint());
        selectedStack = null;
        showClickable();
    }

    private List<MoveStack> movesFrom(SquareCoord square) {
        return clickable.matching(MoveStack.class, a -> a.from.equals(square));
    }

    private List<PlaceReserve> placements() {
        return clickable.matching(PlaceReserve.class, a -> true);
    }

    private List<AbstractAction> selectedActionsTo(SquareCoord square) {
        return clickable.matching(a -> a instanceof MoveStack move && move.from.equals(selectedStack) && move.to.equals(square)
                || a instanceof PlaceReserve place && reserveSelected && place.to.equals(square));
    }

    private void showClickable() {
        if (board == null) return;
        List<MoveStack> moves = clickable.matching(MoveStack.class, a -> true);
        List<PlaceReserve> placements = placements();
        if (!clickable.isOffered()) {
            selectedStack = null;
            reserveSelected = false;
        } else if (moves.isEmpty()) {
            // there is nothing else to choose
            reserveSelected = true;
        }

        Set<SquareCoord> outlined = new LinkedHashSet<>();
        if (selectedStack != null)
            movesFrom(selectedStack).forEach(a -> outlined.add(a.to));
        else if (reserveSelected)
            placements.forEach(a -> outlined.add(a.to));
        else
            moves.forEach(a -> outlined.add(a.from));
        board.setOutlined(outlined, selectedStack);
        for (int p = 0; p < seats.length; p++)
            seats[p].setReserveOutline(p != clickable.player() || placements.isEmpty() ? null :
                    reserveSelected ? SELECTED : CLICKABLE);
    }

    /**
     * The first click of each choice: a stack that can move, and the reserve.
     */
    @Override
    public List<ClickRegion> getClickRegions() {
        if (board == null || !clickable.isOffered()) return List.of();
        List<ClickRegion> regions = new ArrayList<>();
        for (SquareCoord square : shown.getBoard().sortedPositions())
            if (!movesFrom(square).isEmpty())
                regions.add(new ClickRegion(board, board.boundsOf(square), movesFrom(square)));
        if (!placements().isEmpty()) {
            FokusPlayerView seat = seats[clickable.player()];
            regions.add(new ClickRegion(seat, seat.reserveBounds(), placements()));
        }
        return regions;
    }

    private String boardToolTip(MouseEvent e) {
        SquareCoord square = board.squareAt(e.getPoint());
        if (square == null) return null;
        List<AbstractAction> chosen = selectedActionsTo(square);
        if (!chosen.isEmpty()) return consequences(chosen.get(0), square);
        FokusStack stack = shown.getBoard().get(square);
        if (stack == null) return FokusUtils.squareName(square) + " is empty";
        List<MoveStack> moves = movesFrom(square);
        String click = square.equals(selectedStack) ? "Click to cancel the choice of this stack"
                : moves.isEmpty() ? null : "Click to choose this stack, then click where to move it";
        String lands = moves.isEmpty() ? null : "Moving " + (stack.size() == 1 ? "1 piece takes it 1 square"
                : "1 to " + stack.size() + " pieces from the top takes them as many squares");
        return html(FokusUtils.squareName(square) + ", controlled by " + colour(stack.controller()),
                "From the bottom: " + describe(stack), lands, click);
    }

    private String consequences(AbstractAction action, SquareCoord to) {
        int player = shown.getCurrentPlayer();
        FokusGameState after = (FokusGameState) shown.copy();
        action.execute(after);
        List<String> lines = new ArrayList<>();
        lines.add("Click to " + Character.toLowerCase(action.toString().charAt(0)) + action.toString().substring(1));
        lines.add(FokusUtils.squareName(to) + " from the bottom will be: " + describe(after.getBoard().get(to)));
        if (action instanceof MoveStack move && after.getBoard().contains(move.from)) {
            FokusStack left = after.getBoard().get(move.from);
            lines.add(FokusUtils.squareName(move.from) + " will be controlled by " + colour(left.controller()));
        }
        for (int owner = 0; owner < shown.getNPlayers(); owner++) {
            int taken = after.getCaptures(player, owner) - shown.getCaptures(player, owner);
            if (taken == 0) continue;
            boolean kept = after.getTeam(owner) == after.getTeam(player);
            lines.add(taken + " " + colour(owner) + (kept ? " to the " + colour(owner) + " reserve" : " captured"));
        }
        if (after.getWinningTeam() == after.getTeam(player)) lines.add("This wins the game");
        return html(lines.toArray(String[]::new));
    }

    private String describe(FokusStack stack) {
        return stack.pieces().stream().map(p -> colour(p).toString()).collect(Collectors.joining(", "));
    }

    private String reserveToolTip(int seat, MouseEvent e) {
        if (!seats[seat].reserveBounds().contains(e.getPoint())) return null;
        int n = shown.getReserves(seat);
        String size = colour(seat) + " has " + n + (n == 1 ? " piece" : " pieces") + " in reserve";
        if (seat != clickable.player() || placements().isEmpty()) return size;
        return html(size, reserveSelected ? "Click on a square of the board to place one" :
                "Click to choose a piece, then click where to place it");
    }

    /**
     * Joins the lines that are not null.
     */
    private static String html(String... lines) {
        StringBuilder text = new StringBuilder("<html>");
        for (String line : lines)
            if (line != null) text.append(text.length() > 6 ? "<br>" : "").append(line);
        return text.append("</html>").toString();
    }
}
