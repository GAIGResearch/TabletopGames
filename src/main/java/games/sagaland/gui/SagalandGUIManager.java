package games.sagaland.gui;

import core.AbstractGameState;
import core.AbstractPlayer;
import core.Game;
import core.actions.AbstractAction;
import games.GameType;
import games.sagaland.SagalandGameState;
import games.sagaland.SagalandPhase;
import games.sagaland.SagalandSpace;
import games.sagaland.actions.*;
import games.sagaland.components.Treasure;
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
import java.util.*;
import java.util.List;
import java.util.stream.Collectors;

/**
 * The board, with the players in a column beside it. A human player may click on the space to move to, on the tree to
 * name, on the dice and on the card. When both dice (or magic) lead to a space, they click on the one to use as well.
 */
public class SagalandGUIManager extends AbstractGUIManager {

    private static final Color CLICKABLE = new Color(255, 140, 0), SELECTED = new Color(0, 230, 90);

    private SagalandBoardView board;
    private SagalandPlayerView[] seats;
    private TitledBorder[] seatTitles;
    private final Border activeBorder = BorderFactory.createLineBorder(new Color(47, 132, 220), 3);
    // the state last shown
    private SagalandGameState shown;
    // the human player's choices so far, or null
    private SagalandSpace selectedSpace;
    private String selectedTile;

    public SagalandGUIManager(GamePanel parent, Game game, ActionController ac, Set<Integer> human) {
        super(parent, game, ac, human);
        if (game == null || game.getGameState() == null) return;
        SagalandGameState state = (SagalandGameState) game.getGameState();
        shown = state;
        int nPlayers = state.getNPlayers();

        UIManager.put("TabbedPane.contentOpaque", false);
        UIManager.put("TabbedPane.opaque", false);
        UIManager.put("TabbedPane.tabsOpaque", false);
        parent.setBackground(ImageIO.GetInstance().getImage("data/FrenchCards/table-background.jpg"));

        board = new SagalandBoardView(state, this::toolTip);
        board.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getButton() == MouseEvent.BUTTON1) clicked(e.getPoint());
            }
        });
        JPanel boardPanel = new JPanel(new GridBagLayout());
        boardPanel.setOpaque(false);
        boardPanel.add(board);

        seats = new SagalandPlayerView[nPlayers];
        seatTitles = new TitledBorder[nPlayers];
        JPanel seatColumn = new JPanel();
        seatColumn.setLayout(new BoxLayout(seatColumn, BoxLayout.Y_AXIS));
        seatColumn.setOpaque(false);
        int mostCards = state.getParams().isPlayedToLastCard() ? state.getDrawDeck().getSize() : state.getParams().cardsToWin;
        int seatWidth = SagalandPlayerView.WIDTH + 20;
        for (int p = 0; p < nPlayers; p++) {
            seats[p] = new SagalandPlayerView(p, mostCards, state.getWonCards(p));
            seatTitles[p] = BorderFactory.createTitledBorder(BorderFactory.createEtchedBorder(EtchedBorder.LOWERED),
                    seatTitle(p), TitledBorder.LEFT, TitledBorder.TOP);
            seatTitles[p].setTitleColor(Color.WHITE);
            JPanel seatPanel = new JPanel(new GridBagLayout());
            seatPanel.setOpaque(false);
            seatPanel.add(seats[p]);
            seatPanel.setBorder(seatTitles[p]);
            Dimension size = new Dimension(seatWidth, seats[p].getPreferredSize().height + 30);
            seatPanel.setPreferredSize(size);
            seatPanel.setMaximumSize(size);
            seatColumn.add(seatPanel);
        }

        Dimension boardSize = board.getPreferredSize();
        width = seatWidth + boardSize.width + 40;
        int tableHeight = Math.max(seatColumn.getPreferredSize().height, boardSize.height) + 10;

        JPanel main = new JPanel(new BorderLayout());
        main.setOpaque(false);
        main.add(createGameStateInfoPanel("Sagaland", state, width, defaultInfoPanelHeight), BorderLayout.NORTH);
        main.add(seatColumn, BorderLayout.WEST);
        main.add(boardPanel, BorderLayout.CENTER);
        main.add(createActionPanel(new IScreenHighlight[0], width, defaultActionPanelHeight), BorderLayout.SOUTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setOpaque(false);
        tabs.add("Main", main);
        RulesView.addTabs(tabs, GameType.Sagaland, state.getGameParameters(), tableHeight);

        height = tableHeight + defaultInfoPanelHeight + defaultActionPanelHeight + 60;
        parent.setLayout(new BorderLayout());
        parent.add(tabs, BorderLayout.CENTER);
        parent.setPreferredSize(new Dimension(width, height));
        parent.revalidate();
        parent.repaint();
    }

    @Override
    public int getMaxActionSpace() {
        // the most on the standard board is 27, after a double that may be used for magic (32 if the dice have 8 sides)
        return 50;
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
        SagalandGameState state = (SagalandGameState) gameState;
        shown = state;
        board.update(state, treasuresToShow(), tiles());
        for (int p = 0; p < state.getNPlayers(); p++) {
            seats[p].update(state.getWonCards(p));
            seatTitles[p].setTitle(seatTitle(p));
            boolean active = state.isNotTerminal() && p == state.getCurrentPlayer();
            ((JComponent) seats[p].getParent()).setBorder(active ?
                    BorderFactory.createCompoundBorder(activeBorder, seatTitles[p]) : seatTitles[p]);
        }
        parent.repaint();
    }

    private String seatTitle(int p) {
        String agent = game.getPlayers() == null ? "" : " [" + game.getPlayers().get(p).toString() + "]";
        return "Player " + p + agent;
    }

    private Map<SagalandSpace, Treasure> treasuresToShow() {
        Map<SagalandSpace, Treasure> known = new HashMap<>();
        for (int p = 0; p < shown.getNPlayers(); p++)
            if (showHiddenInfo(shown, p))
                for (SagalandSpace tree : shown.getBoard().trees())
                    if (shown.getKnownTreasure(p, tree) != null)
                        known.put(tree, shown.getKnownTreasure(p, tree));
        return known;
    }

    private List<String> tiles() {
        if (!shown.isNotTerminal()) return List.of();
        if (shown.getGamePhase() == SagalandPhase.AT_KEY) return List.of(SagalandBoardView.ROLL);
        List<String> tiles = new ArrayList<>(shown.getDice().stream().map(String::valueOf).toList());
        if (shown.mayUseMagic()) tiles.add(SagalandBoardView.MAGIC);
        return tiles;
    }

    /**
     * The space to click on for the action, or null if there is none.
     */
    private SagalandSpace spaceOf(AbstractAction action) {
        if (action instanceof MovePiece move) return move.to;
        if (action instanceof MagicMove magic) return magic.to;
        if (action instanceof NameTree name) return name.tree;
        return action instanceof StayAtKey ? shown.getBoard().key() : null;
    }

    /**
     * The tile to click on for the action, or null if there is none.
     */
    private static String tileOf(AbstractAction action) {
        if (action instanceof MovePiece move) return String.valueOf(move.die);
        if (action instanceof MagicMove) return SagalandBoardView.MAGIC;
        return action instanceof RollDice ? SagalandBoardView.ROLL : null;
    }

    /**
     * The actions offered for the space and tile, either of which may be null for any.
     */
    private List<AbstractAction> actionsFor(SagalandSpace space, String tile) {
        return clickable.matching(a -> (space == null || space.equals(spaceOf(a))) && (tile == null || tile.equals(tileOf(a))));
    }

    private List<ChangeCard> cardChanges() {
        return clickable.matching(ChangeCard.class, a -> true);
    }

    private void clicked(Point point) {
        SagalandSpace space = board.spaceAt(point);
        int tile = board.tileAt(point);
        if (board.cardBounds().contains(point) && !cardChanges().isEmpty()) {
            chooseClicked(cardChanges().get(0));
        } else if (tile != -1) {
            String name = tiles().get(tile);
            List<AbstractAction> chosen = actionsFor(selectedSpace, name);
            if (chosen.size() == 1 && (selectedSpace != null || spaceOf(chosen.get(0)) == null))
                chooseClicked(chosen.get(0));
            else
                selectedTile = chosen.isEmpty() || name.equals(selectedTile) ? null : name;
        } else if (space != null && !space.equals(selectedSpace)) {
            List<AbstractAction> chosen = actionsFor(space, selectedTile);
            if (chosen.size() == 1)
                chooseClicked(chosen.get(0));
            else
                selectedSpace = chosen.isEmpty() ? null : space;
        } else {
            // a click on the selected space or elsewhere cancels the choice
            selectedSpace = null;
            selectedTile = null;
        }
        showClickable();
    }

    private void showClickable() {
        if (board == null) return;
        if (!clickable.isOffered()) {
            selectedSpace = null;
            selectedTile = null;
        }
        Map<SagalandSpace, Color> spaces = new LinkedHashMap<>();
        for (AbstractAction action : actionsFor(null, selectedTile))
            if (spaceOf(action) != null) spaces.put(spaceOf(action), CLICKABLE);
        if (selectedSpace != null) spaces.put(selectedSpace, SELECTED);
        Map<Integer, Color> outlinedTiles = new LinkedHashMap<>();
        List<String> tiles = tiles();
        for (int i = 0; i < tiles.size(); i++)
            if (tiles.get(i).equals(selectedTile))
                outlinedTiles.put(i, SELECTED);
            else if (!actionsFor(selectedSpace, tiles.get(i)).isEmpty())
                outlinedTiles.put(i, CLICKABLE);
        board.setOutlines(spaces, outlinedTiles, cardChanges().isEmpty() ? null : CLICKABLE);
    }

    @Override
    public List<ClickRegion> getClickRegions() {
        if (board == null || !clickable.isOffered()) return List.of();
        List<ClickRegion> regions = new ArrayList<>();
        for (SagalandSpace space : shown.getBoard().spaces())
            if (!actionsFor(space, null).isEmpty())
                regions.add(new ClickRegion(board, board.boundsOf(space), actionsFor(space, null)));
        List<RollDice> rolls = clickable.matching(RollDice.class, a -> true);
        if (!rolls.isEmpty())
            regions.add(new ClickRegion(board, board.tileBounds(0), rolls));
        if (!cardChanges().isEmpty())
            regions.add(new ClickRegion(board, board.cardBounds(), cardChanges()));
        return regions;
    }

    private String toolTip(MouseEvent e) {
        SagalandSpace space = board.spaceAt(e.getPoint());
        if (space != null) return spaceToolTip(space);
        int tile = board.tileAt(e.getPoint());
        if (tile != -1) return tileToolTip(tiles().get(tile));
        if (board.cardBounds().contains(e.getPoint()) && shown.getWantedTreasure() != null)
            return html("The king asks for: " + shown.getWantedTreasure(),
                    cardChanges().isEmpty() ? null : "Click to use the double to shuffle the cards and end your turn");
        return null;
    }

    private String tileToolTip(String tile) {
        if (tile.equals(SagalandBoardView.ROLL))
            return actionsFor(null, tile).isEmpty() ? "The dice have not been rolled"
                    : "Click to roll the dice and move away, instead of naming a tree";
        String what = tile.equals(SagalandBoardView.MAGIC) ? "Magic, which uses both dice" : "A " + tile + " to move with";
        return html(what, actionsFor(selectedSpace, tile).isEmpty() ? null : tile.equals(selectedTile)
                ? "Click to cancel this choice" : selectedSpace != null ? "Click to use it to go to " + selectedSpace
                : "Click to see where it can take you");
    }

    private String spaceToolTip(SagalandSpace space) {
        List<String> lines = new ArrayList<>(List.of(space.toString()));
        for (int p = 0; p < shown.getNPlayers(); p++)
            if (space.equals(shown.getPosition(p))) lines.add("Player " + p + " is here");
        if (shown.hidesTreasure(space)) {
            Treasure known = treasuresToShow().get(space);
            if (known != null) lines.add("Under the tree: " + known);
            String lookers = players(space);
            lines.add(lookers.isEmpty() ? "Nobody has looked under the tree" : "Seen by: " + lookers);
            String ruledOut = Arrays.stream(Treasure.values()).filter(t -> shown.isRuledOut(t, space))
                    .map(Treasure::toString).collect(Collectors.joining(", "));
            if (known == null && !ruledOut.isEmpty()) lines.add("Known not to hide: " + ruledOut);
        }
        List<AbstractAction> actions = actionsFor(space, selectedTile);
        if (actions.size() == 1)
            lines.add("Click to " + consequences(actions.get(0), space));
        else if (!actions.isEmpty())
            lines.add("Click here and then on " + actions.stream().map(SagalandGUIManager::tileOf).distinct()
                    .collect(Collectors.joining(" or ")) + " to go here");
        return html(lines.toArray(String[]::new));
    }

    private String players(SagalandSpace tree) {
        List<String> names = new ArrayList<>();
        for (int p = 0; p < shown.getNPlayers(); p++)
            if (shown.getKnownTreasure(p, tree) != null) names.add("player " + p);
        return String.join(", ", names);
    }

    private String consequences(AbstractAction action, SagalandSpace space) {
        int player = shown.getCurrentPlayer();
        String text = Character.toLowerCase(action.toString().charAt(0)) + action.toString().substring(1);
        if (action instanceof NameTree)
            return shown.getKnownTreasure(player, space) != null ? text : text + "<br>If you are wrong, your piece goes back to the village";
        if (action instanceof StayAtKey) return text;
        for (int p = 0; p < shown.getNPlayers(); p++)
            if (p != player && space.equals(shown.getPosition(p)))
                text += "<br>Player " + p + " goes back to the village";
        if (shown.hidesTreasure(space) && shown.getKnownTreasure(player, space) == null)
            text += "<br>You will see what is under the tree";
        if (space.equals(shown.getBoard().key()))
            text += "<br>You may then name a tree";
        return text;
    }

    /**
     * Joins the lines that are not null.
     */
    private static String html(String... lines) {
        return Arrays.stream(lines).filter(Objects::nonNull).collect(Collectors.joining("<br>", "<html>", "</html>"));
    }
}
