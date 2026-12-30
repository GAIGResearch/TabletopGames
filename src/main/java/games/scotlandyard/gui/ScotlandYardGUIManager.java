package games.scotlandyard.gui;

import core.AbstractGameState;
import core.AbstractPlayer;
import core.Game;
import core.actions.AbstractAction;
import games.GameType;
import games.scotlandyard.ScotlandYardGameState;
import games.scotlandyard.actions.*;
import games.scotlandyard.components.Ticket;
import games.scotlandyard.components.Transport;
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
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * The map, with Mr X's travel log and everyone's tickets in a column beside it. A human player may click on the station
 * to move to, and on the ticket to use if there is a choice.
 */
public class ScotlandYardGUIManager extends AbstractGUIManager {

    private static final Color CLICKABLE = new Color(255, 120, 0), SELECTED = new Color(0, 220, 80);
    private static final int INFO_HEIGHT = 110;

    /**
     * A type of ticket held by a detective or by ScotlandYardTicketsView.MR_X. The cell is as in that view.
     */
    private record TicketCell(int owner, int cell) {
    }

    private ScotlandYardMapView map;
    private ScotlandYardLogView log;
    private JCheckBox markPossible;
    // by owner: Mr X's, and then each detective's
    private final Map<Integer, ScotlandYardTicketsView> tickets = new LinkedHashMap<>();
    private JPanel[] seats;
    private TitledBorder[] seatTitles;
    private final Border activeBorder = BorderFactory.createLineBorder(new Color(255, 215, 0), 3);
    // the state last shown
    private ScotlandYardGameState shown;
    // the human player's choices so far, or null
    private Integer selectedStation;
    private TicketCell selectedTicket;

    public ScotlandYardGUIManager(GamePanel parent, Game game, ActionController ac, Set<Integer> human) {
        super(parent, game, ac, human);
        if (game == null || game.getGameState() == null) return;
        ScotlandYardGameState state = (ScotlandYardGameState) game.getGameState();
        shown = state;

        UIManager.put("TabbedPane.contentOpaque", false);
        UIManager.put("TabbedPane.opaque", false);
        UIManager.put("TabbedPane.tabsOpaque", false);
        parent.setBackground(ImageIO.GetInstance().getImage("data/FrenchCards/table-background.jpg"));

        map = new ScotlandYardMapView(state, this::stationToolTip);
        onClick(map, point -> stationClicked(map.stationAt(point)));
        JPanel mapPanel = new JPanel(new GridBagLayout());
        mapPanel.setOpaque(false);
        mapPanel.add(map);

        log = new ScotlandYardLogView(state);
        onClick(log, point -> {
            if (!surfacing().isEmpty() && log.lastEntryBounds().contains(point)) chooseClicked(surfacing().get(0));
        });
        markPossible = new JCheckBox("", true);
        markPossible.setOpaque(false);
        markPossible.setForeground(Color.WHITE);
        markPossible.setToolTipText("Marks in purple every station where Mr X may be, from what the detectives know");
        markPossible.addActionListener(e -> showMap());

        seats = new JPanel[state.getNPlayers()];
        seatTitles = new TitledBorder[state.getNPlayers()];
        JPanel seatColumn = new JPanel();
        seatColumn.setLayout(new BoxLayout(seatColumn, BoxLayout.Y_AXIS));
        seatColumn.setOpaque(false);
        for (int p = 0; p < seats.length; p++) {
            seatTitles[p] = BorderFactory.createTitledBorder(BorderFactory.createEtchedBorder(EtchedBorder.LOWERED),
                    seatTitle(p), TitledBorder.LEFT, TitledBorder.TOP);
            seatTitles[p].setTitleColor(Color.WHITE);
            seats[p] = new JPanel();
            seats[p].setLayout(new BoxLayout(seats[p], BoxLayout.Y_AXIS));
            seats[p].setOpaque(false);
            if (p == ScotlandYardGameState.MR_X) {
                addTickets(seats[p], ScotlandYardTicketsView.MR_X);
                add(seats[p], log);
                add(seats[p], markPossible);
            }
            for (int d = 0; d < state.getNDetectives(); d++)
                if (state.getPlayerOf(d) == p) addTickets(seats[p], d);
            seats[p].setBorder(BorderFactory.createCompoundBorder(activeBorder, seatTitles[p]));
            Dimension size = new Dimension(log.getPreferredSize().width + 24, seats[p].getPreferredSize().height);
            seats[p].setPreferredSize(size);
            seats[p].setMaximumSize(size);
            seatColumn.add(seats[p]);
        }

        width = seatColumn.getPreferredSize().width + map.getPreferredSize().width + 40;
        int tableHeight = Math.max(seatColumn.getPreferredSize().height, map.getPreferredSize().height) + 10;

        JPanel main = new JPanel(new BorderLayout());
        main.setOpaque(false);
        main.add(createGameStateInfoPanel("Scotland Yard", state, width, INFO_HEIGHT), BorderLayout.NORTH);
        main.add(seatColumn, BorderLayout.WEST);
        main.add(mapPanel, BorderLayout.CENTER);
        main.add(createActionPanel(new IScreenHighlight[0], width, defaultActionPanelHeight), BorderLayout.SOUTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setOpaque(false);
        tabs.add("Main", main);
        RulesView.addTabs(tabs, GameType.ScotlandYard, state.getGameParameters(), tableHeight);

        height = tableHeight + INFO_HEIGHT + defaultActionPanelHeight + 60;
        parent.setLayout(new BorderLayout());
        parent.add(tabs, BorderLayout.CENTER);
        parent.setPreferredSize(new Dimension(width, height));
        parent.revalidate();
        parent.repaint();
    }

    private void addTickets(JPanel seat, int owner) {
        ScotlandYardTicketsView view = new ScotlandYardTicketsView(owner, shown,
                (o, cell) -> ticketToolTip(new TicketCell(o, cell)));
        onClick(view, point -> {
            if (view.cellAt(point) != -1) ticketClicked(new TicketCell(owner, view.cellAt(point)));
        });
        tickets.put(owner, view);
        add(seat, view);
    }

    private static void add(JPanel seat, JComponent view) {
        view.setAlignmentX(Component.LEFT_ALIGNMENT);
        seat.add(view);
    }

    private void onClick(JComponent view, Consumer<Point> handler) {
        view.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getButton() != MouseEvent.BUTTON1 || !clickable.isOffered()) return;
                handler.accept(e.getPoint());
                showClickable();
            }
        });
    }

    @Override
    public int getMaxActionSpace() {
        // a player with all five detectives, moving them in any order, has at most 64 moves on the London map; Mr X has
        // at most 27
        return 70;
    }

    @Override
    protected void updateGameStateInfo(AbstractGameState gameState) {
        super.updateGameStateInfo(gameState);
        // the game has no scores or phases
        playerScores.setVisible(false);
        gamePhase.setVisible(false);
        playerStatus.setVisible(!gameState.isNotTerminal());
        currentPlayer.setVisible(gameState.isNotTerminal());
    }

    @Override
    public void update(AbstractPlayer player, AbstractGameState gameState, boolean showActions) {
        super.update(player, gameState, showActions);
        // after the actions are offered (or withdrawn) for this state
        showClickable();
    }

    @Override
    protected void _update(AbstractPlayer player, AbstractGameState gameState) {
        if (map == null) return;
        shown = (ScotlandYardGameState) gameState;
        showMap();
        log.update(shown);
        tickets.values().forEach(view -> view.update(shown));
        for (int p = 0; p < seats.length; p++) {
            seatTitles[p].setTitle(seatTitle(p));
            boolean active = shown.isNotTerminal() && p == shown.getCurrentPlayer();
            seats[p].setBorder(BorderFactory.createCompoundBorder(
                    active ? activeBorder : BorderFactory.createEmptyBorder(3, 3, 3, 3), seatTitles[p]));
        }
        parent.repaint();
    }

    private void showMap() {
        int nPossible = shown.getPossibleStations().size();
        markPossible.setText("Mark where Mr X may be (" + nPossible + (nPossible == 1 ? " station)" : " stations)"));
        map.update(shown, isMrXShown(), markPossible.isSelected() && shown.isNotTerminal());
    }

    private boolean isMrXShown() {
        return !shown.isNotTerminal() || showHiddenInfo(shown, ScotlandYardGameState.MR_X);
    }

    private String seatTitle(int p) {
        String agent = game.getPlayers() == null ? "" : " [" + game.getPlayers().get(p).toString() + "]";
        return "Player " + p + (p == ScotlandYardGameState.MR_X ? ": Mr X" : "") + agent;
    }

    /**
     * The station to click on for the action, or null if there is none.
     */
    private static Integer stationOf(AbstractAction action) {
        if (action instanceof MoveMrX move) return move.to;
        return action instanceof MoveDetective move ? move.to : null;
    }

    /**
     * The ticket to click on for the action, or null if there is none.
     */
    private static TicketCell ticketOf(AbstractAction action) {
        if (action instanceof MoveMrX move)
            return new TicketCell(ScotlandYardTicketsView.MR_X, move.ticket.ordinal());
        if (action instanceof PlayDoubleMove)
            return new TicketCell(ScotlandYardTicketsView.MR_X, ScotlandYardTicketsView.DOUBLE);
        if (action instanceof MoveDetective move) return new TicketCell(move.detective, move.ticket.ordinal());
        return action instanceof TakeTicket take ? new TicketCell(take.detective, take.ticket.ordinal()) : null;
    }

    /**
     * The actions offered for the station and ticket, either of which may be null for any.
     */
    private List<AbstractAction> actionsFor(Integer station, TicketCell ticket) {
        return clickable.matching(a -> (station == null || station.equals(stationOf(a)))
                && (ticket == null || ticket.equals(ticketOf(a))));
    }

    private List<Surface> surfacing() {
        return clickable.matching(Surface.class, a -> true);
    }

    private void stationClicked(int station) {
        // a click on the selected station or elsewhere cancels the choice
        List<AbstractAction> chosen = station == -1 || Integer.valueOf(station).equals(selectedStation) ? List.of()
                : actionsFor(station, selectedTicket);
        if (chosen.size() == 1) {
            chooseClicked(chosen.get(0));
        } else {
            selectedStation = chosen.isEmpty() ? null : station;
            if (chosen.isEmpty()) selectedTicket = null;
        }
    }

    private void ticketClicked(TicketCell ticket) {
        List<AbstractAction> chosen = actionsFor(selectedStation, ticket);
        // a move needs a station as well
        if (chosen.size() == 1 && (selectedStation != null || stationOf(chosen.get(0)) == null))
            chooseClicked(chosen.get(0));
        else
            selectedTicket = chosen.isEmpty() || ticket.equals(selectedTicket) ? null : ticket;
    }

    private void showClickable() {
        if (map == null) return;
        if (!clickable.isOffered()) {
            selectedStation = null;
            selectedTicket = null;
        }
        Map<Integer, Color> stations = new LinkedHashMap<>();
        for (AbstractAction action : actionsFor(null, selectedTicket))
            if (stationOf(action) != null) stations.put(stationOf(action), CLICKABLE);
        if (selectedStation != null) stations.put(selectedStation, SELECTED);
        map.setOutlines(stations);

        Map<Integer, Map<Integer, Color>> cells = new HashMap<>();
        for (AbstractAction action : actionsFor(selectedStation, null)) {
            TicketCell ticket = ticketOf(action);
            if (ticket != null)
                cells.computeIfAbsent(ticket.owner, o -> new HashMap<>())
                        .put(ticket.cell, ticket.equals(selectedTicket) ? SELECTED : CLICKABLE);
        }
        tickets.forEach((owner, view) -> view.setOutlines(cells.getOrDefault(owner, Map.of())));
        if (surfacing().isEmpty()) log.setClickable(null, null);
        else log.setClickable(CLICKABLE, "Click to surface at " + shown.getMrXStation()
                + ", and take a ticket from each detective");
    }

    @Override
    public List<ClickRegion> getClickRegions() {
        if (map == null || !clickable.isOffered()) return List.of();
        List<ClickRegion> regions = new ArrayList<>();
        for (int station : shown.getMap().stations())
            if (!actionsFor(station, null).isEmpty())
                regions.add(new ClickRegion(map, map.shapeOf(station), actionsFor(station, null)));
        for (AbstractAction action : actionsFor(null, null))
            if (stationOf(action) == null && ticketOf(action) != null) {
                ScotlandYardTicketsView view = tickets.get(ticketOf(action).owner);
                regions.add(new ClickRegion(view, view.boundsOf(ticketOf(action).cell), List.of(action)));
            }
        if (!surfacing().isEmpty())
            regions.add(new ClickRegion(log, log.lastEntryBounds(), surfacing()));
        return regions;
    }

    private String stationToolTip(int station) {
        if (station == -1) return null;
        List<String> lines = new ArrayList<>(List.of("<b>Station " + station + "</b>"));
        for (Transport transport : Transport.values()) {
            List<Integer> next = shown.getMap().connections(station, transport);
            if (!next.isEmpty())
                lines.add(name(transport) + " to " + next.stream().map(String::valueOf).collect(Collectors.joining(", ")));
        }
        int detective = shown.getDetectiveAt(station);
        if (detective != -1) lines.add("Detective " + (detective + 1) + " is here");
        if (isMrXShown() && shown.getMrXStation() == station) lines.add("Mr X is here");
        boolean possible = shown.isNotTerminal() && shown.getPossibleStations().contains(station);
        if (possible) lines.add("As far as the detectives know, Mr X may be here");
        List<AbstractAction> actions = actionsFor(station, selectedTicket);
        if (actions.size() == 1) {
            lines.add("Click: " + actions.get(0));
            lines.addAll(consequences(actions.get(0), possible));
        } else if (!actions.isEmpty()) {
            lines.add("Click here and then on the ticket to use: " + actions.stream()
                    .map(a -> a instanceof MoveDetective move ? "detective " + (move.detective + 1) + "'s " + move.ticket
                            : ((MoveMrX) a).ticket.toString()).collect(Collectors.joining(" or ")));
        }
        return html(lines);
    }

    private static String name(Transport transport) {
        return transport.name().charAt(0) + transport.key().substring(1);
    }

    private List<String> consequences(AbstractAction action, boolean possible) {
        if (action instanceof MoveMrX move)
            return List.of(shown.isNextMoveSurfacing() ? "You must surface: the detectives will see you at " + move.to
                    : move.ticket == Ticket.BLACK ? "The detectives will not learn how you travelled"
                    : "The detectives will see the " + move.ticket + " ticket, but not where you went");
        if (action instanceof MoveDetective move)
            return List.of("The " + move.ticket + " ticket goes to Mr X, leaving "
                            + (shown.getDetectiveTickets(move.detective, move.ticket) - 1),
                    possible ? "If Mr X is here, he is caught" : "Mr X cannot be here");
        return List.of();
    }

    private String ticketToolTip(TicketCell ticket) {
        boolean isMrX = ticket.owner == ScotlandYardTicketsView.MR_X;
        List<String> lines = new ArrayList<>();
        if (ticket.cell == ScotlandYardTicketsView.DOUBLE)
            lines.add("Double moves left. Each lets Mr X move twice in one turn");
        else {
            Ticket type = Ticket.values()[ticket.cell];
            lines.add((isMrX ? "Mr X's " : "Detective " + (ticket.owner + 1) + "'s ") + type + " tickets");
            if (type == Ticket.BLACK) lines.add("For any transport, and the only ticket for the ferry");
        }
        List<AbstractAction> actions = actionsFor(selectedStation, ticket);
        if (ticket.equals(selectedTicket))
            lines.add("Click to cancel this choice");
        else if (actions.size() == 1 && (selectedStation != null || stationOf(actions.get(0)) == null))
            lines.add("Click: " + actions.get(0));
        else if (!actions.isEmpty())
            lines.add("Click to see where it leads");
        return html(lines);
    }

    private static String html(List<String> lines) {
        return "<html>" + String.join("<br>", lines) + "</html>";
    }
}
