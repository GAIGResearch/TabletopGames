package games.renaissance.gui;

import core.AbstractGameState;
import core.AbstractPlayer;
import core.Game;
import core.actions.AbstractAction;
import core.actions.DoNothing;
import core.components.Card;
import core.components.Deck;
import games.GameType;
import games.renaissance.RenaissanceGameState;
import games.renaissance.RenaissanceParameters;
import games.renaissance.actions.BuyWorkshop;
import games.renaissance.actions.PetitionPatron;
import games.renaissance.actions.ReserveWorkshop;
import games.renaissance.components.Material;
import games.renaissance.components.PatronCard;
import games.renaissance.components.RenaissanceTheme;
import games.renaissance.components.WorkshopCard;
import gui.AbstractGUIManager;
import gui.ClickRegion;
import gui.GamePanel;
import gui.IScreenHighlight;
import gui.views.RulesView;
import players.human.ActionController;

import javax.swing.*;
import javax.swing.border.Border;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.*;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.ToIntFunction;

import static games.renaissance.RenaissanceParameters.N_TIERS;

public class RenaissanceGUIManager extends AbstractGUIManager {

    private static final int WIDTH = 1220, HEIGHT = 900, ACTIONS_HEIGHT = 155, HOLDINGS_WIDTH = 345;
    private static final int GALLERY_CARD_WIDTH = 216, GALLERY_CARD_HEIGHT = 300;
    private static final Color INK = new Color(40, 39, 51);
    private static final Color PATRON = new Color(244, 227, 173);
    private static final Color CLICKABLE = new Color(205, 240, 205);
    private static final Color ACTIVE_PLAYER = new Color(225, 242, 224);

    /**
     * A place for a card, which is shown as text on the Game tab and as a picture on the Card gallery tab. The card is
     * null while the place is empty.
     */
    private static class Slot<C extends Card> {
        final JLabel text = cardLabel();
        final JLabel picture = new JLabel("", SwingConstants.CENTER);
        C card;

        Slot(BiConsumer<C, MouseEvent> onClick) {
            MouseAdapter listener = new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (card != null) onClick.accept(card, e);
                }
            };
            text.addMouseListener(listener);
            picture.addMouseListener(listener);
        }

        void setToolTip(String toolTip) {
            text.setToolTipText(toolTip);
            picture.setToolTipText(toolTip);
        }
    }

    private final List<Slot<PatronCard>> patronSlots = new ArrayList<>();
    // the slots of each tier
    private final List<List<Slot<WorkshopCard>>> marketSlots = new ArrayList<>();
    private final JLabel[] marketTitles = new JLabel[N_TIERS];
    // the pictures drawn so far, by the name of the card's illustration
    private final Map<String, ImageIcon> pictures = new HashMap<>();
    private JTabbedPane tabs;
    private JPanel gallery;
    private JLabel bank;
    private JLabel activeHolding;
    private JLabel[] playerAreas;
    private RenaissanceGameState shown;

    public RenaissanceGUIManager(GamePanel parent, Game game, ActionController ac, Set<Integer> humans) {
        super(parent, game, ac, humans);
        if (game == null || game.getGameState() == null) return;
        shown = (RenaissanceGameState) game.getGameState().copy();
        width = WIDTH;
        height = HEIGHT;
        createSlots();

        JPanel table = new JPanel(new BorderLayout(5, 0));
        table.add(verticalScroll(createBoard()), BorderLayout.CENTER);
        JScrollPane holdings = verticalScroll(createPlayerAreas());
        holdings.setPreferredSize(new Dimension(HOLDINGS_WIDTH, 0));
        table.add(holdings, BorderLayout.EAST);

        JPanel main = new JPanel(new BorderLayout());
        main.add(createGameStateInfoPanel(theme().title, shown, width, defaultInfoPanelHeight), BorderLayout.NORTH);
        main.add(table, BorderLayout.CENTER);
        main.add(createActionPanel(new IScreenHighlight[0], width, ACTIONS_HEIGHT), BorderLayout.SOUTH);

        tabs = new JTabbedPane();
        tabs.add("Game", main);
        RulesView.addTabs(tabs, GameType.Renaissance, shown.getGameParameters(), height);
        gallery = createGallery();
        tabs.add("Card gallery", verticalScroll(gallery));
        tabs.addChangeListener(e -> updateGallery());

        parent.setLayout(new BorderLayout());
        parent.add(tabs, BorderLayout.CENTER);
        parent.setPreferredSize(new Dimension(width, height));
        _update(null, shown);
        parent.revalidate();
        parent.repaint();
    }

    private RenaissanceTheme theme() {
        return shown.getParams().theme;
    }

    private void createSlots() {
        for (int i = 0; i < shown.getParams().patronCount; i++)
            patronSlots.add(new Slot<>((card, e) -> choose(petition(card))));
        for (int tier = 1; tier <= N_TIERS; tier++) {
            List<Slot<WorkshopCard>> row = new ArrayList<>();
            for (int i = 0; i < shown.getParams().marketSize; i++)
                row.add(new Slot<>((card, e) -> {
                    if (SwingUtilities.isLeftMouseButton(e)) choose(purchase(card));
                    if (SwingUtilities.isRightMouseButton(e)) choose(reservation(card));
                }));
            marketSlots.add(row);
        }
    }

    private JPanel createBoard() {
        JPanel board = verticalPanel();
        bank = new JLabel();
        bank.setFont(bank.getFont().deriveFont(Font.BOLD, 16f));
        bank.setAlignmentX(Component.CENTER_ALIGNMENT);
        board.add(bank);
        activeHolding = new JLabel();
        activeHolding.setAlignmentX(Component.CENTER_ALIGNMENT);
        board.add(activeHolding);
        if (!patronSlots.isEmpty()) {
            board.add(sectionTitle("Available " + theme().patron + "s"));
            board.add(textRow(patronSlots));
        }
        for (int i = 0; i < N_TIERS; i++) {
            marketTitles[i] = sectionTitle("");
            board.add(marketTitles[i]);
            board.add(textRow(marketSlots.get(i)));
        }
        return board;
    }

    private JPanel createPlayerAreas() {
        JPanel players = verticalPanel();
        players.add(sectionTitle("Portfolio and holdings"));
        playerAreas = new JLabel[shown.getNPlayers()];
        for (int p = 0; p < playerAreas.length; p++) {
            playerAreas[p] = cardLabel();
            playerAreas[p].setHorizontalAlignment(SwingConstants.LEFT);
            playerAreas[p].setPreferredSize(null);
            playerAreas[p].setAlignmentX(Component.CENTER_ALIGNMENT);
            players.add(playerAreas[p]);
            players.add(Box.createVerticalStrut(6));
        }
        return players;
    }

    private JPanel createGallery() {
        JPanel panel = verticalPanel();
        if (!patronSlots.isEmpty()) panel.add(pictureRow(patronSlots));
        for (List<Slot<WorkshopCard>> row : marketSlots) panel.add(pictureRow(row));
        return panel;
    }

    private JPanel verticalPanel() {
        JPanel panel = new ScrollablePanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(new Color(theme().paper));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        return panel;
    }

    private static JScrollPane verticalScroll(JPanel panel) {
        return new JScrollPane(panel, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
    }

    private static JPanel textRow(List<? extends Slot<?>> slots) {
        JPanel row = new JPanel(new GridLayout(1, slots.size(), 5, 5));
        row.setOpaque(false);
        for (Slot<?> slot : slots) row.add(slot.text);
        return row;
    }

    private static JPanel pictureRow(List<? extends Slot<?>> slots) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 6));
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, GALLERY_CARD_HEIGHT + 12));
        for (Slot<?> slot : slots) row.add(slot.picture);
        return row;
    }

    private static JLabel cardLabel() {
        JLabel label = new JLabel("", SwingConstants.CENTER);
        label.setOpaque(true);
        label.setBackground(Color.WHITE);
        label.setForeground(INK);
        label.setBorder(cardBorder(new Color(180, 160, 130)));
        label.setPreferredSize(new Dimension(150, 86));
        return label;
    }

    private static Border cardBorder(Color colour) {
        return BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(colour, 2), BorderFactory.createEmptyBorder(4, 4, 4, 4));
    }

    private static JLabel sectionTitle(String title) {
        JLabel label = new JLabel(title);
        label.setForeground(INK);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 14f));
        label.setBorder(BorderFactory.createEmptyBorder(6, 0, 3, 0));
        label.setAlignmentX(Component.CENTER_ALIGNMENT);
        return label;
    }

    @Override
    public int getMaxActionSpace() {
        // With the largest limits in RenaissanceParameters there are 125 ways to gather, 20 exchanges, 15 cards to buy
        // or reserve, 15 private reservations, 3 reserved cards to buy and 5 patrons to petition
        return 200;
    }

    @Override
    protected void _update(AbstractPlayer player, AbstractGameState gameState) {
        if (gameState == null || bank == null) return;
        shown = (RenaissanceGameState) gameState;
        StringJoiner supply = new StringJoiner("   ", "Bank    ", "");
        for (Material material : Material.values()) supply.add(theme().material(material) + " " + shown.getBank(material));
        if (shown.getParams().creditSupply > 0) supply.add("Credits " + shown.getBankCredits());
        bank.setText(supply.toString());

        int current = shown.getCurrentPlayer();
        activeHolding.setText("Player " + current + " · Materials " + holding(current) + " · Discounts " + quantities(shown.getDiscounts(current)));
        fill(patronSlots, shown.getAvailablePatrons());
        patronSlots.forEach(this::showPatron);
        for (int tier = 1; tier <= N_TIERS; tier++) {
            marketTitles[tier - 1].setText(theme().tier(tier) + " market · " + shown.getDrawDeck(tier).getSize() + " cards in draw deck");
            fill(marketSlots.get(tier - 1), shown.getMarket(tier));
            marketSlots.get(tier - 1).forEach(this::showWorkshop);
        }
        for (int p = 0; p < playerAreas.length; p++) showPlayer(p);
    }

    private static <C extends Card> void fill(List<Slot<C>> slots, Deck<C> cards) {
        for (int i = 0; i < slots.size(); i++) slots.get(i).card = i < cards.getSize() ? cards.get(i) : null;
    }

    private void showPatron(Slot<PatronCard> slot) {
        PatronCard card = slot.card;
        RenaissanceParameters params = shown.getParams();
        slot.text.setBackground(card == null ? new Color(theme().paper) : PATRON);
        slot.text.setText(card == null ? "—" : "<html><center><b>" + card + "</b><br>" + params.patronPrestige + " prestige<br>"
                + params.patronRequiredWorkshops + " " + theme().workshop + "s · " + params.patronRequiredGuilds + " " + theme().guild + "s<br>"
                + params.patronFocusWorkshops + " " + theme().material(card.focus) + "</center></html>");
        slot.setToolTip(null);
    }

    private void showWorkshop(Slot<WorkshopCard> slot) {
        WorkshopCard card = slot.card;
        slot.text.setBackground(card == null ? new Color(theme().paper) : Color.WHITE);
        slot.text.setBorder(cardBorder(new Color(card == null ? theme().paper : theme().colour(card.guild))));
        slot.text.setText(card == null ? "—" : "<html><center><b>" + card + "</b><br>" + card.prestige + " prestige · "
                + theme().material(card.guild) + " −" + card.discount + "<br>Cost " + cost(card) + "</center></html>");
        slot.setToolTip(null);
    }

    private void showPlayer(int player) {
        RenaissanceParameters params = shown.getParams();
        String agent = player < game.getPlayers().size() ? game.getPlayers().get(player).toString() : "";
        agent = agent.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        playerAreas[player].setText("<html><div style='width:220px'><b>Player " + player + " [" + agent + "]: "
                + (int) shown.getGameScore(player) + " prestige</b>"
                + "<br>Materials (" + shown.getTotalHeld(player) + "/" + params.materialCapacity + "): " + holding(player)
                + "<br>Discounts: " + quantities(shown.getDiscounts(player))
                + "<br>Portfolio: " + quantities(shown.getGuildCounts(player)) + " · " + theme().patron + "s " + shown.getPatrons(player).getSize()
                + "<br>Reserved: " + reserved(player) + "</div></html>");
        playerAreas[player].setMaximumSize(new Dimension(Integer.MAX_VALUE, playerAreas[player].getPreferredSize().height));
        playerAreas[player].setBackground(shown.isNotTerminal() && shown.getCurrentPlayer() == player ? ACTIVE_PLAYER : Color.WHITE);
    }

    private String reserved(int player) {
        StringJoiner text = new StringJoiner("; ");
        text.setEmptyValue("None");
        for (WorkshopCard card : shown.getReservations(player).getComponents())
            text.add(card + " (" + details(card) + ")");
        List<WorkshopCard> hidden = shown.getPrivateReservations(player).getComponents();
        if (showHiddenInfo(shown, player)) {
            for (WorkshopCard card : hidden) text.add(card + " (private, " + details(card) + ")");
        } else {
            for (int tier = 1; tier <= N_TIERS; tier++) {
                int t = tier;
                long count = hidden.stream().filter(c -> c.tier == t).count();
                if (count > 0) text.add(count + " private " + theme().tier(tier));
            }
        }
        return text.toString();
    }

    private String details(WorkshopCard card) {
        return card.prestige + " prestige, −" + card.discount + " " + theme().material(card.guild) + ", cost " + cost(card);
    }

    private String holding(int player) {
        return quantities(m -> shown.getMaterial(player, m))
                + (shown.getParams().creditSupply > 0 ? " · Credits " + shown.getCredits(player) : "");
    }

    private String cost(WorkshopCard card) {
        return quantities(card::getCost);
    }

    private String quantities(int[] quantities) {
        return quantities(m -> quantities[m.ordinal()]);
    }

    private String quantities(ToIntFunction<Material> quantity) {
        StringJoiner text = new StringJoiner(" · ");
        text.setEmptyValue("None");
        for (Material material : Material.values())
            if (quantity.applyAsInt(material) > 0) text.add(theme().abbreviation(material) + " " + quantity.applyAsInt(material));
        return text.toString();
    }

    @Override
    public String actionLabel(AbstractAction action, AbstractGameState gameState, int playerID) {
        return action instanceof DoNothing ? "Rest" : super.actionLabel(action, gameState, playerID);
    }

    @Override
    public void update(AbstractPlayer player, AbstractGameState gameState, boolean showActions) {
        super.update(player, gameState, showActions);
        if (tabs == null) return;
        // super.update sets the legal actions, which decide what can be clicked
        for (Slot<PatronCard> slot : patronSlots) {
            if (slot.card == null) continue;
            if (!petition(slot.card).isEmpty()) slot.text.setBackground(CLICKABLE);
            slot.setToolTip(toolTip(slot.card));
        }
        for (List<Slot<WorkshopCard>> row : marketSlots) {
            for (Slot<WorkshopCard> slot : row) {
                if (slot.card == null) continue;
                if (!purchase(slot.card).isEmpty() || !reservation(slot.card).isEmpty()) slot.text.setBackground(CLICKABLE);
                slot.setToolTip(toolTip(slot.card));
            }
        }
        updateGallery();
    }

    private String toolTip(PatronCard card) {
        if (!shown.getParams().petitions()) return "Attracted automatically at the end of an eligible player's turn";
        return petition(card).isEmpty() ? "You cannot petition for this now" : "Click to petition for " + shown.getParams().patronPrestige + " prestige";
    }

    private String toolTip(WorkshopCard card) {
        String buy = "You cannot buy this now", reserve = "You cannot reserve this now";
        if (!purchase(card).isEmpty()) {
            int[] discounts = shown.getDiscounts(clickable.player());
            int credits = shown.getCreditsRequired(clickable.player(), card, discounts);
            buy = "Left click to buy. You will pay: " + quantities(shown.getPayment(clickable.player(), card, discounts))
                    + (credits > 0 ? " and " + credits + " credits" : "");
        }
        if (!reservation(card).isEmpty())
            reserve = "Right click to reserve. You will pay: " + shown.getParams().reservationFee + " " + theme().material(card.guild);
        return "<html>" + card + "<br>" + buy + "<br>" + reserve + "</html>";
    }

    private List<BuyWorkshop> purchase(WorkshopCard card) {
        return clickable.matching(BuyWorkshop.class, a -> a.card.equals(card));
    }

    private List<ReserveWorkshop> reservation(WorkshopCard card) {
        return clickable.matching(ReserveWorkshop.class, a -> a.card.equals(card));
    }

    private List<PetitionPatron> petition(PatronCard card) {
        return clickable.matching(PetitionPatron.class, a -> a.patron.equals(card));
    }

    private void choose(List<? extends AbstractAction> actions) {
        if (!actions.isEmpty()) chooseClicked(actions.getFirst());
    }

    @Override
    public List<ClickRegion> getClickRegions() {
        List<ClickRegion> regions = new ArrayList<>();
        for (Slot<PatronCard> slot : patronSlots) addRegions(regions, slot, petition(slot.card));
        for (List<Slot<WorkshopCard>> row : marketSlots) {
            for (Slot<WorkshopCard> slot : row) {
                List<AbstractAction> actions = new ArrayList<>(purchase(slot.card));
                actions.addAll(reservation(slot.card));
                addRegions(regions, slot, actions);
            }
        }
        return regions;
    }

    private static void addRegions(List<ClickRegion> regions, Slot<?> slot, List<? extends AbstractAction> actions) {
        if (actions.isEmpty()) return;
        for (JLabel label : List.of(slot.text, slot.picture))
            regions.add(new ClickRegion(label, new Rectangle(label.getSize()), actions));
    }

    private void updateGallery() {
        // the pictures are slow to draw, so they are only updated while the gallery is open
        if (tabs.getSelectedIndex() != tabs.getTabCount() - 1) return;
        for (Slot<PatronCard> slot : patronSlots)
            showPicture(slot, RenaissanceCardGraphics::artName, RenaissanceCardGraphics::patron);
        for (List<Slot<WorkshopCard>> row : marketSlots)
            for (Slot<WorkshopCard> slot : row)
                showPicture(slot, RenaissanceCardGraphics::artName, RenaissanceCardGraphics::workshop);
        gallery.revalidate();
        gallery.repaint();
    }

    private interface Painter<C extends Card> {
        BufferedImage paint(C card, RenaissanceParameters params, BufferedImage illustration);
    }

    private <C extends Card> void showPicture(Slot<C> slot, Function<C, String> artName, Painter<C> painter) {
        slot.picture.setVisible(slot.card != null);
        if (slot.card == null) return;
        slot.picture.setIcon(pictures.computeIfAbsent(artName.apply(slot.card), name -> new ImageIcon(
                painter.paint(slot.card, shown.getParams(), illustration(name))
                        .getScaledInstance(GALLERY_CARD_WIDTH, GALLERY_CARD_HEIGHT, Image.SCALE_SMOOTH))));
    }

    private BufferedImage illustration(String name) {
        try {
            return RenaissanceCardGraphics.readArt(Path.of("data", "renaissance", "artworks", theme().name().toLowerCase(Locale.ROOT)), name);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // fills the width of its scroll pane, and scrolls vertically
    private static class ScrollablePanel extends JPanel implements Scrollable {
        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 24;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return Math.max(24, visibleRect.height - 24);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }
}
