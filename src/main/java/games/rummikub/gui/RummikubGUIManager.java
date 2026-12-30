package games.rummikub.gui;

import core.AbstractGameState;
import core.AbstractPlayer;
import core.Game;
import core.actions.AbstractAction;
import games.GameType;
import games.rummikub.RummikubGameState;
import games.rummikub.actions.DrawTile;
import games.rummikub.actions.EndTurn;
import games.rummikub.actions.Pass;
import games.rummikub.actions.PlayTile;
import games.rummikub.components.RummikubSet;
import games.rummikub.components.RummikubTile;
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
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * The players' racks in a column beside the pool, the tiles played this turn and the sets on the table. A human player
 * may click on a tile of the rack to play it, on the pool to draw or pass, and on the played tiles to end the turn.
 */
public class RummikubGUIManager extends AbstractGUIManager {

    static final Color CLICKABLE = new Color(255, 210, 0);
    private static final int RACK_WIDTH = 480, SEAT_WIDTH = RACK_WIDTH + 20, SEAT_HEIGHT = 112;
    private static final int TABLE_WIDTH = 660, TABLE_HEIGHT = 450;

    private RummikubRackView[] racks;
    private TitledBorder[] seatTitles;
    private JPanel[] seats;
    private RummikubTableView table;
    private final Border activeBorder = BorderFactory.createLineBorder(new Color(47, 132, 220), 3);
    // the state last shown
    private RummikubGameState shown;

    public RummikubGUIManager(GamePanel parent, Game game, ActionController ac, Set<Integer> human) {
        super(parent, game, ac, human);
        if (game == null || game.getGameState() == null) return;
        RummikubGameState state = (RummikubGameState) game.getGameState();
        shown = state;
        int nPlayers = state.getNPlayers();

        UIManager.put("TabbedPane.contentOpaque", false);
        UIManager.put("TabbedPane.opaque", false);
        UIManager.put("TabbedPane.tabsOpaque", false);
        parent.setBackground(ImageIO.GetInstance().getImage("data/FrenchCards/table-background.jpg"));

        racks = new RummikubRackView[nPlayers];
        seatTitles = new TitledBorder[nPlayers];
        seats = new JPanel[nPlayers];
        JPanel rackColumn = new JPanel();
        rackColumn.setLayout(new BoxLayout(rackColumn, BoxLayout.Y_AXIS));
        rackColumn.setOpaque(false);
        for (int p = 0; p < nPlayers; p++) {
            int seat = p;
            racks[p] = new RummikubRackView(RACK_WIDTH, e -> rackToolTip(seat, e));
            racks[p].addMouseListener(onLeftClick(e -> clickedRack(seat, e)));
            seatTitles[p] = BorderFactory.createTitledBorder(BorderFactory.createEtchedBorder(EtchedBorder.LOWERED),
                    "Player " + p, TitledBorder.LEFT, TitledBorder.TOP);
            seatTitles[p].setTitleColor(Color.WHITE);
            seats[p] = new JPanel(new GridBagLayout());
            seats[p].setOpaque(false);
            seats[p].add(racks[p]);
            seats[p].setBorder(seatTitles[p]);
            Dimension size = new Dimension(SEAT_WIDTH, SEAT_HEIGHT);
            seats[p].setPreferredSize(size);
            seats[p].setMaximumSize(size);
            rackColumn.add(seats[p]);
        }
        table = new RummikubTableView(TABLE_WIDTH, TABLE_HEIGHT, this::tableToolTip);
        table.addMouseListener(onLeftClick(this::clickedTable));
        JPanel middle = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        middle.setOpaque(false);
        middle.add(table);
        JPanel tableArea = new JPanel(new BorderLayout());
        tableArea.setOpaque(false);
        tableArea.add(rackColumn, BorderLayout.WEST);
        tableArea.add(middle, BorderLayout.CENTER);

        width = SEAT_WIDTH + TABLE_WIDTH + 30;
        int tableHeight = Math.max(nPlayers * SEAT_HEIGHT, TABLE_HEIGHT) + 10;

        JPanel main = new JPanel(new BorderLayout());
        main.setOpaque(false);
        main.add(createGameStateInfoPanel("Rummikub", state, width, defaultInfoPanelHeight), BorderLayout.NORTH);
        main.add(tableArea, BorderLayout.CENTER);
        main.add(createActionPanel(new IScreenHighlight[0], width, defaultActionPanelHeight), BorderLayout.SOUTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setOpaque(false);
        tabs.add("Main", main);
        RulesView.addTabs(tabs, GameType.Rummikub, state.getGameParameters(), tableHeight);

        height = tableHeight + defaultInfoPanelHeight + defaultActionPanelHeight + 60;
        parent.setLayout(new BorderLayout());
        parent.add(tabs, BorderLayout.CENTER);
        parent.setPreferredSize(new Dimension(width, height));
        parent.revalidate();
        parent.repaint();
    }

    @Override
    public int getMaxActionSpace() {
        // each of the 52 different numbered tiles, a joker, and one of drawing, passing and ending the turn
        return 54;
    }

    @Override
    public void update(AbstractPlayer player, AbstractGameState gameState, boolean showActions) {
        super.update(player, gameState, showActions);
        // after the actions are offered (or withdrawn) for this state
        showClickable();
    }

    @Override
    protected void _update(AbstractPlayer player, AbstractGameState gameState) {
        if (racks == null) return;
        RummikubGameState state = (RummikubGameState) gameState;
        shown = state;
        for (int p = 0; p < state.getNPlayers(); p++) {
            racks[p].update(state.getRack(p).getComponents(), !state.isNotTerminal() || showHiddenInfo(state, p));
            seatTitles[p].setTitle(seatTitle(state, p));
            boolean active = state.isNotTerminal() && p == state.getCurrentPlayer();
            seats[p].setBorder(active ? BorderFactory.createCompoundBorder(activeBorder, seatTitles[p]) : seatTitles[p]);
        }
        table.update(state);
        parent.repaint();
    }

    @Override
    protected void updateGameStateInfo(AbstractGameState gameState) {
        super.updateGameStateInfo(gameState);
        RummikubGameState state = (RummikubGameState) gameState;
        playerScores.setText("Games won: " + IntStream.range(0, state.getNPlayers())
                .mapToObj(p -> String.valueOf(state.getGamesWon(p))).collect(Collectors.joining(", ")));
        int nGames = state.getParams().totalGames(state.getNPlayers());
        gamePhase.setText("Game " + (state.getRoundCounter() + 1) + " of " + nGames);
    }

    private String seatTitle(RummikubGameState state, int p) {
        String agent = game.getPlayers() == null ? "" : " [" + game.getPlayers().get(p).toString() + "]";
        return "Player " + p + agent + ": " + count(state.getRack(p).getSize(), "tile") +
                ", won " + state.getGamesWon(p) + ", score " + state.getPlayerScore(p) +
                (state.hasMadeInitialMeld(p) ? "" : ", no initial meld yet");
    }

    private static MouseAdapter onLeftClick(Consumer<MouseEvent> handler) {
        return new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getButton() == MouseEvent.BUTTON1) handler.accept(e);
            }
        };
    }

    private void clickedRack(int seat, MouseEvent e) {
        if (seat != clickable.player()) return;
        RummikubTile tile = racks[seat].tileAt(e.getPoint());
        if (tile != null) choose(plays(tile));
    }

    private void clickedTable(MouseEvent e) {
        if (table.poolBounds().contains(e.getPoint())) choose(drawOrPass());
        else if (table.playedBounds().contains(e.getPoint())) choose(endTurn());
    }

    private void choose(List<? extends AbstractAction> actions) {
        if (!actions.isEmpty() && chooseClicked(actions.get(0))) showClickable();
    }

    private List<PlayTile> plays(RummikubTile tile) {
        return clickable.matching(PlayTile.class, a -> a.tile.equals(tile));
    }

    private List<AbstractAction> drawOrPass() {
        return clickable.matching(a -> a instanceof DrawTile || a instanceof Pass);
    }

    private List<EndTurn> endTurn() {
        return clickable.matching(EndTurn.class, a -> true);
    }

    private void showClickable() {
        if (racks == null) return;
        Set<RummikubTile> playable = clickable.matching(PlayTile.class, a -> true).stream()
                .map(a -> a.tile).collect(Collectors.toSet());
        for (int p = 0; p < racks.length; p++)
            racks[p].setOutlined(p == clickable.player() ? playable : Set.of());
        table.setOutlined(!drawOrPass().isEmpty(), !endTurn().isEmpty());
    }

    @Override
    public List<ClickRegion> getClickRegions() {
        if (racks == null || !clickable.isOffered()) return List.of();
        RummikubRackView rack = racks[clickable.player()];
        List<ClickRegion> regions = new ArrayList<>();
        for (PlayTile play : clickable.matching(PlayTile.class, a -> true)) {
            Rectangle bounds = rack.boundsOf(play.tile);
            if (bounds != null) regions.add(new ClickRegion(rack, bounds, List.of(play)));
        }
        if (!drawOrPass().isEmpty()) regions.add(new ClickRegion(table, table.poolBounds(), drawOrPass()));
        if (!endTurn().isEmpty()) regions.add(new ClickRegion(table, table.playedBounds(), endTurn()));
        return regions;
    }

    private String rackToolTip(int seat, MouseEvent e) {
        RummikubTile tile = racks[seat].tileAt(e.getPoint());
        if (tile == null || seat != clickable.player())
            return "Player " + seat + ": " + count(shown.getRack(seat).getSize(), "tile");
        if (plays(tile).isEmpty())
            return html(tile + " cannot be played now",
                    "It would not fit in valid sets with the other tiles you have or could play this turn.");
        RummikubGameState after = (RummikubGameState) shown.copy();
        after.playTile(tile);
        return html("Click to play " + tile, after.canEndTurn()
                ? after.getRack(seat).getSize() == 0 ? "You could then end your turn and win this game."
                : "You could then end your turn, or play more tiles."
                : "You will have to play more tiles before you can end your turn.");
    }

    private String tableToolTip(MouseEvent e) {
        if (table.poolBounds().contains(e.getPoint())) return poolToolTip();
        if (!endTurn().isEmpty() && table.playedBounds().contains(e.getPoint())) return endTurnToolTip();
        RummikubSet set = table.setAt(e.getPoint());
        return set == null ? null : describe(set);
    }

    private String poolToolTip() {
        String size = "The pool has " + count(shown.getPool().getSize(), "tile");
        List<AbstractAction> actions = drawOrPass();
        if (actions.isEmpty()) return size;
        return actions.get(0) instanceof DrawTile ? html("Click to draw a tile, which ends your turn", size)
                : html("Click to pass", "The game ends when every player passes in succession.");
    }

    /**
     * Lists the sets that ending the turn will make or change.
     */
    private String endTurnToolTip() {
        RummikubGameState after = (RummikubGameState) shown.copy();
        after.layPlayedTiles();
        List<RummikubSet> changed = new ArrayList<>(after.getTable());
        shown.getTable().forEach(changed::remove);
        List<String> lines = new ArrayList<>(List.of("Click to end your turn. These sets will be new or changed:"));
        changed.forEach(set -> lines.add(describe(set)));
        return html(lines.toArray(String[]::new));
    }

    private static String describe(RummikubSet set) {
        List<RummikubTile> tiles = set.getComponents();
        return (set.isRun() ? "Run: " : "Group: ") + IntStream.range(0, tiles.size())
                .mapToObj(i -> !tiles.get(i).isJoker() ? tiles.get(i).toString() : "JOKER (as " +
                        set.representedBy(i).stream().map(RummikubTile::toString).collect(Collectors.joining(" or ")) + ")")
                .collect(Collectors.joining(", "));
    }

    private static String count(int n, String noun) {
        return n + " " + noun + (n == 1 ? "" : "s");
    }

    private static String html(String... lines) {
        return "<html>" + String.join("<br>", lines) + "</html>";
    }
}
