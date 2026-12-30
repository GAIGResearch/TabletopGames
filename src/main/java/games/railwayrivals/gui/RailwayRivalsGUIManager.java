package games.railwayrivals.gui;

import core.AbstractGameState;
import core.AbstractPlayer;
import core.Game;
import core.actions.AbstractAction;
import games.GameType;
import games.railwayrivals.RailwayRivalsGameState;
import games.railwayrivals.RailwayRivalsMap;
import games.railwayrivals.RailwayRivalsParameters;
import games.railwayrivals.RailwayRivalsPhase;
import games.railwayrivals.actions.*;
import games.railwayrivals.components.*;
import gui.AbstractGUIManager;
import gui.ClickRegion;
import gui.GamePanel;
import gui.IScreenHighlight;
import gui.views.RulesView;
import players.human.ActionController;
import utilities.ImageIO;

import javax.swing.*;
import javax.swing.border.EtchedBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.*;
import java.util.List;

/**
 * The map, with the race or the building turn, the players and the routes on offer in a column beside it. A human player
 * may click on the hexes to build between, on a ferry to buy it, and on a route to use it.
 */
public class RailwayRivalsGUIManager extends AbstractGUIManager {

    private static final Color CLICKABLE = new Color(255, 120, 0), SELECTED = new Color(0, 200, 80);
    private static final int COLUMN_WIDTH = 400, INFO_HEIGHT = 150, NONE = -1;

    private RailwayRivalsMapView map;
    private JLabel progress;
    private JLabel[] accounts;
    private TitledBorder[] seatTitles;
    private JPanel[] seats;
    private final DefaultListModel<AbstractAction> routes = new DefaultListModel<>();
    private JList<AbstractAction> routeList;
    private final javax.swing.border.Border activeBorder = BorderFactory.createLineBorder(new Color(255, 215, 0), 3);
    // the state last shown
    private RailwayRivalsGameState shown;
    // the hex at one end of the track to build, or NONE
    private int selectedHex = NONE;

    public RailwayRivalsGUIManager(GamePanel parent, Game game, ActionController ac, Set<Integer> human) {
        super(parent, game, ac, human);
        if (game == null || game.getGameState() == null) return;
        RailwayRivalsGameState state = (RailwayRivalsGameState) game.getGameState();
        shown = state;

        UIManager.put("TabbedPane.contentOpaque", false);
        UIManager.put("TabbedPane.opaque", false);
        UIManager.put("TabbedPane.tabsOpaque", false);
        parent.setBackground(ImageIO.GetInstance().getImage("data/FrenchCards/table-background.jpg"));

        map = new RailwayRivalsMapView(state, this::hexToolTip, this::ferryToolTip);
        map.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (!clickable.isOffered()) return;
                if (e.getButton() == MouseEvent.BUTTON1) mapClicked(e.getPoint());
                else selectedHex = NONE;
                showClickable();
            }
        });
        JPanel mapPanel = new JPanel(new GridBagLayout());
        mapPanel.setOpaque(false);
        mapPanel.add(map);

        JPanel column = new JPanel();
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
        column.setOpaque(false);
        column.add(createGameStateInfoPanel("Railway Rivals", state, COLUMN_WIDTH, INFO_HEIGHT));
        progress = new JLabel();
        progress.setVerticalAlignment(SwingConstants.TOP);
        column.add(titled(progress, state.getMap().getName(), 112));
        int nPlayers = state.getNPlayers();
        accounts = new JLabel[nPlayers];
        seats = new JPanel[nPlayers];
        seatTitles = new TitledBorder[nPlayers];
        for (int p = 0; p < nPlayers; p++) {
            accounts[p] = new JLabel();
            seats[p] = titled(accounts[p], seatTitle(p), 58);
            seatTitles[p] = (TitledBorder) seats[p].getBorder();
            column.add(seats[p]);
        }
        createRouteList();
        JScrollPane routePane = new JScrollPane(routeList);
        routePane.setPreferredSize(new Dimension(COLUMN_WIDTH, 130));
        column.add(routePane);

        width = column.getPreferredSize().width + map.getPreferredSize().width + 40;
        int tableHeight = Math.max(column.getPreferredSize().height, map.getPreferredSize().height) + 10;

        JPanel main = new JPanel(new BorderLayout());
        main.setOpaque(false);
        main.add(column, BorderLayout.WEST);
        main.add(mapPanel, BorderLayout.CENTER);
        main.add(createActionPanel(new IScreenHighlight[0], width, defaultActionPanelHeight, true, null,
                button -> map.highlight(routeOf(button.getButtonAction())), button -> map.highlight(null)),
                BorderLayout.SOUTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setOpaque(false);
        tabs.add("Main", main);
        RulesView.addTabs(tabs, GameType.RailwayRivals, state.getGameParameters(), tableHeight);

        height = tableHeight + defaultActionPanelHeight + 60;
        parent.setLayout(new BorderLayout());
        parent.add(tabs, BorderLayout.CENTER);
        parent.setPreferredSize(new Dimension(width, height));
        parent.revalidate();
        parent.repaint();
    }

    private static JPanel titled(JLabel label, String title, int height) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(new Color(245, 243, 235));
        panel.setBorder(BorderFactory.createTitledBorder(BorderFactory.createEtchedBorder(EtchedBorder.LOWERED), title,
                TitledBorder.LEFT, TitledBorder.TOP));
        label.setFont(label.getFont().deriveFont(Font.PLAIN, 12f));
        panel.add(label);
        Dimension size = new Dimension(COLUMN_WIDTH, height);
        panel.setPreferredSize(size);
        panel.setMinimumSize(size);
        panel.setMaximumSize(size);
        return panel;
    }

    private void createRouteList() {
        routeList = new JList<>(routes) {
            @Override
            public String getToolTipText(MouseEvent e) {
                AbstractAction action = actionAt(e.getPoint());
                return action == null ? null : routeToolTip(action);
            }
        };
        ToolTipManager.sharedInstance().registerComponent(routeList);
        routeList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        routeList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected,
                                                          boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                setText(routeLabel((AbstractAction) value));
                setBorder(BorderFactory.createMatteBorder(1, 4, 1, 1, CLICKABLE));
                return this;
            }
        });
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                AbstractAction action = actionAt(e.getPoint());
                if (e.getButton() != MouseEvent.BUTTON1 || action == null || !clickable.isOffered()) return;
                chooseClicked(action);
                showClickable();
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                map.highlight(routeOf(actionAt(e.getPoint())));
            }

            @Override
            public void mouseExited(MouseEvent e) {
                map.highlight(null);
            }
        };
        routeList.addMouseListener(mouse);
        routeList.addMouseMotionListener(mouse);
    }

    /**
     * The action in the list of routes at this point, or null if there is none.
     */
    private AbstractAction actionAt(Point point) {
        int index = routeList.locationToIndex(point);
        return index == -1 || !routeList.getCellBounds(index, index).contains(point) ? null : routes.get(index);
    }

    /**
     * The route that the action would use, or null if it uses none.
     */
    private static Route routeOf(AbstractAction action) {
        if (action instanceof EnterRace enter) return enter.route;
        if (action instanceof OfferExchange offer) return offer.route;
        if (action instanceof OfferJointRun offer) return offer.route;
        return action instanceof AcceptJointRun accept ? accept.route : null;
    }

    /**
     * The action in fewer words than its button has, to fit the list.
     */
    private String routeLabel(AbstractAction action) {
        Route route = routeOf(action);
        int partner = action instanceof OfferJointRun offer ? offer.partner
                : action instanceof AcceptJointRun accept ? accept.partner : RailwayRivalsGameState.NO_PARTNER;
        String label = action instanceof OfferExchange offer ? "Offer P" + offer.partner + " an exchange"
                : action instanceof OfferJointRun ? "Offer P" + partner + " a joint run"
                : action instanceof AcceptJointRun ? "Accept P" + partner + "'s joint run" : "Enter";
        List<String> payments = new ArrayList<>();
        int[] fees = shown.getRaceFees(route, shown.getCurrentPlayer());
        for (int p = 0; p < fees.length; p++)
            if (fees[p] > 0 && p != partner) payments.add(fees[p] + " to P" + p);
        return label + ": length " + shown.getParams().getRaceLength(route)
                + (payments.isEmpty() ? "" : ", paying " + String.join(", ", payments));
    }

    @Override
    public int getMaxActionSpace() {
        // no player can build across more sides than the largest map has, which is just over 3 for each of its 1,089 hexes
        return 3300;
    }

    @Override
    public void update(AbstractPlayer player, AbstractGameState gameState, boolean showActions) {
        // the buttons would otherwise keep the last actions offered once the game is over
        super.update(player, gameState, showActions && gameState.isNotTerminal());
        // after the actions are offered (or withdrawn) for this state
        showClickable();
    }

    @Override
    protected void _update(AbstractPlayer player, AbstractGameState gameState) {
        if (map == null) return;
        shown = (RailwayRivalsGameState) gameState;
        map.update(shown);
        progress.setText(html(describeProgress()));
        List<String> waiting = shown.getHeldOver().stream().map(this::describe).toList();
        progress.setToolTipText(waiting.isEmpty() ? null : html(waiting));
        for (int p = 0; p < seats.length; p++) {
            seatTitles[p].setTitle(seatTitle(p));
            boolean active = shown.isNotTerminal() && p == shown.getCurrentPlayer();
            seats[p].setBorder(active ? BorderFactory.createCompoundBorder(activeBorder, seatTitles[p]) : seatTitles[p]);
            accounts[p].setText(html(describePlayer(p)));
        }
        parent.repaint();
    }

    private String seatTitle(int p) {
        return "Player " + p + (game.getPlayers() == null ? "" : " [" + game.getPlayers().get(p).toString() + "]");
    }

    private List<String> describeProgress() {
        RailwayRivalsParameters params = shown.getParams();
        List<String> lines = new ArrayList<>();
        if (!shown.isNotTerminal()) {
            lines.add("The game is over, after " + shown.getRacesRun() + " races");
        } else if (shown.getGamePhase() == RailwayRivalsPhase.BUILDING) {
            lines.add("Building, round " + (shown.getRoundCounter() + 1) + " of at most " + params.maxBuildingRounds);
            lines.add("The die shows " + shown.getBuildingRoll() + ". Building points left: " + shown.getBuildingPoints());
            lines.add("Towns with no railway: " + shown.getTownsNotServed() + " (racing starts at " + params.townsLeftOut + ")");
        } else {
            lines.add("Run " + shown.getRunsDrawn() + " of " + params.nRaces + " drawn, " + shown.getRacesRun() + " raced");
            if (shown.getGamePhase() == RailwayRivalsPhase.EXTRA_BUILDING)
                lines.add("Extra building. Points left, paid from the account: " + shown.getBuildingPoints());
            else
                lines.add("<b>" + describe(shown.getCurrentRun()) + "</b>, "
                        + shown.getRunLength(shown.getCurrentRun()) + " hexes");
        }
        if (!shown.getHeldOver().isEmpty())
            lines.add("Runs waiting for track: " + shown.getHeldOver().size() + " (rest the mouse here to see them)");
        return lines;
    }

    private String describe(Run run) {
        RailwayRivalsMap m = shown.getMap();
        return m.destinationName(run.from()) + " (" + run.from() + ") to " + m.destinationName(run.to()) + " (" + run.to() + ")";
    }

    private List<String> describePlayer(int p) {
        String money = RailwayRivalsArt.playerName(p) + ": " + shown.getMoney(p) + " points";
        if (shown.getSavedPoints(p) > 0) money += ", " + shown.getSavedPoints(p) + " building points saved";
        List<String> lines = new ArrayList<>(List.of(money));
        if (shown.getPartner(p) != RailwayRivalsGameState.NO_PARTNER)
            lines.add("In a joint run with player " + shown.getPartner(p));
        else if (shown.getEntry(p) != null)
            lines.add("Entered: length " + shown.getParams().getRaceLength(shown.getEntry(p)));
        return lines;
    }

    /**
     * The builds offered that have the hex at either end.
     */
    private List<BuildTrack> buildsAt(int hex) {
        return clickable.matching(BuildTrack.class, b -> b.from == hex || b.to == hex);
    }

    private List<ChooseStart> startsAt(int hex) {
        return clickable.matching(ChooseStart.class, s -> s.hex == hex);
    }

    private List<BuyFerry> purchasesOf(int ferry) {
        return clickable.matching(BuyFerry.class, b -> b.ferry == ferry);
    }

    /**
     * The action that one click on the hex chooses, or null if it takes two.
     */
    private AbstractAction chosenBy(int hex) {
        if (!startsAt(hex).isEmpty()) return startsAt(hex).get(0);
        List<BuildTrack> builds = buildsAt(hex);
        if (selectedHex != NONE && selectedHex != hex)
            return builds.stream().filter(b -> b.from == selectedHex || b.to == selectedHex).findFirst().orElse(null);
        // the player's own railway is not a place to build to unless both ends are given
        return builds.size() == 1 && !shown.isServedBy(hex, clickable.player()) ? builds.get(0) : null;
    }

    private void mapClicked(Point point) {
        int ferry = map.ferryAt(point), hex = map.hexAt(point);
        if (ferry != -1) {
            if (!purchasesOf(ferry).isEmpty()) chooseClicked(purchasesOf(ferry).get(0));
        } else if (hex == -1 || hex == selectedHex) {
            selectedHex = NONE;
        } else if (chosenBy(hex) != null) {
            chooseClicked(chosenBy(hex));
            selectedHex = NONE;
        } else {
            selectedHex = buildsAt(hex).isEmpty() ? NONE : hex;
        }
    }

    private void showClickable() {
        if (map == null) return;
        if (!clickable.isOffered()) selectedHex = NONE;
        Map<Integer, Color> hexes = new LinkedHashMap<>(), ferries = new HashMap<>();
        Map<Integer, Integer> costs = new HashMap<>();
        for (ChooseStart start : clickable.matching(ChooseStart.class, s -> true))
            hexes.put(start.hex, CLICKABLE);
        for (BuildTrack build : clickable.matching(BuildTrack.class, b -> true)) {
            boolean shownEnds = selectedHex == NONE ? !shown.isServedBy(build.to, clickable.player())
                    : build.from == selectedHex || build.to == selectedHex;
            if (!shownEnds) continue;
            int hex = build.to == selectedHex ? build.from : build.to;
            hexes.put(hex, CLICKABLE);
            costs.merge(hex, cost(build), Math::min);
        }
        if (selectedHex != NONE) hexes.put(selectedHex, SELECTED);
        for (BuyFerry purchase : clickable.matching(BuyFerry.class, b -> true))
            ferries.put(purchase.ferry, CLICKABLE);
        map.setClickable(hexes, costs, ferries);

        List<AbstractAction> offered = clickable.matching(a -> routeOf(a) != null);
        if (!offered.equals(Collections.list(routes.elements()))) {
            routes.clear();
            routes.addAll(offered);
            map.highlight(null);
        }
    }

    private int cost(BuildTrack build) {
        return shown.getParams().buildCost(shown.getMap().side(build.from, build.to));
    }

    @Override
    public List<ClickRegion> getClickRegions() {
        if (map == null || !clickable.isOffered()) return List.of();
        List<ClickRegion> regions = new ArrayList<>();
        for (Ferry ferry : shown.getMap().ferries())
            if (!purchasesOf(ferry.index()).isEmpty())
                regions.add(new ClickRegion(map, map.shapeOf(ferry), purchasesOf(ferry.index())));
        for (int hex = 0; hex < shown.getMap().nHexes(); hex++) {
            List<AbstractAction> actions = new ArrayList<>(startsAt(hex));
            actions.addAll(buildsAt(hex));
            if (!actions.isEmpty()) regions.add(new ClickRegion(map, map.shapeOf(hex), actions));
        }
        for (int i = 0; i < routes.size(); i++)
            regions.add(new ClickRegion(routeList, routeList.getCellBounds(i, i), List.of(routes.get(i))));
        return regions;
    }

    private String hexToolTip(int hex) {
        RailwayRivalsMap m = shown.getMap();
        List<String> lines = new ArrayList<>(List.of("<b>" + m.hexName(hex) + "</b>"
                + (m.isForeign(hex) ? ", " + m.country(hex) : m.isHill(hex) ? ", hill" : "")));
        if (m.isTown(hex))
            lines.add("Town number " + String.join(", ", m.townAt(hex).numbers().stream()
                    .map(n -> n + (shown.isNumberUsed(n) ? " (used)" : "")).toList())
                    + (shown.isServed(hex) ? "" : ". No railway yet"));
        for (int p = 0; p < shown.getNPlayers(); p++)
            if (shown.isServedBy(hex, p)) lines.add(RailwayRivalsArt.playerName(p) + "'s railway");
        AbstractAction chosen = chosenBy(hex);
        if (chosen instanceof BuildTrack build) {
            lines.add("Click: " + build.getString(shown));
            lines.addAll(consequences(build));
        } else if (chosen != null) {
            lines.add("Click: " + chosen.getString(shown));
        } else if (hex == selectedHex) {
            lines.add("Click to cancel this choice");
        } else if (!buildsAt(hex).isEmpty()) {
            lines.add("Click here, and then on the hex to join it to");
        }
        return html(lines);
    }

    private List<String> consequences(BuildTrack build) {
        int player = clickable.player(), cost = cost(build);
        List<String> lines = new ArrayList<>();
        String points = "Uses " + cost + (cost == 1 ? " building point" : " building points");
        lines.add(shown.getGamePhase() == RailwayRivalsPhase.EXTRA_BUILDING ? points + ", paid from your account" : points);
        int[] fees = shown.getBuildingFees(player, build.from, build.to);
        for (int p = 0; p < fees.length; p++)
            if (fees[p] > 0) lines.add("Pays " + fees[p] + " to " + RailwayRivalsArt.playerName(p));
        if (shown.getMap().isTown(build.to) && !shown.isServed(build.to))
            lines.add("The first railway here: you get " + shown.getParams().townBonus);
        return lines;
    }

    private String ferryToolTip(int index) {
        Ferry ferry = shown.getMap().ferries().get(index);
        RailwayRivalsParameters params = shown.getParams();
        int owner = shown.getFerryOwner(ferry);
        List<String> lines = new ArrayList<>();
        lines.add("<b>Ferry from " + ferry.homePort() + " to " + ferry.foreignPort() + "</b>");
        if (owner == RailwayRivalsGameState.NOT_OWNED)
            lines.add("For sale at " + params.ferryCost + " to a player with a railway at " + ferry.homePort());
        else
            lines.add("Owned by " + RailwayRivalsArt.playerName(owner) + ". Others pay " + params.ferryFee + " to use it");
        lines.add("Counts as " + params.getCrossingLength(ferry) + " in a race");
        if (!purchasesOf(index).isEmpty()) lines.add("Click: buy it for " + params.ferryCost + " from your account");
        return html(lines);
    }

    private String routeToolTip(AbstractAction action) {
        Route route = routeOf(action);
        RailwayRivalsMap m = shown.getMap();
        List<String> lines = new ArrayList<>(List.of("Click: " + action.getString(shown)));
        List<String> towns = route.hexes().stream().filter(m::isTown).map(hex -> m.townAt(hex).name()).toList();
        lines.add(route.owners().size() + " steps" + (towns.isEmpty() ? "" : ", through " + String.join(", ", towns)));
        if (action instanceof OfferExchange offer)
            lines.add("Player " + offer.partner + " must agree, and pay you for a route of theirs");
        if (action instanceof OfferJointRun offer)
            lines.add("Player " + offer.partner + " must agree. You share one train, its payments and its prize");
        return html(lines);
    }

    private static String html(List<String> lines) {
        return "<html>" + String.join("<br>", lines) + "</html>";
    }
}
