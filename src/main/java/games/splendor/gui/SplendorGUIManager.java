package games.splendor.gui;

import core.AbstractGameState;
import core.AbstractPlayer;
import core.Game;
import core.actions.AbstractAction;
import core.actions.DoNothing;
import core.components.Card;
import core.components.Deck;
import games.GameType;
import games.splendor.SplendorGameState;
import games.splendor.SplendorParameters;
import games.splendor.SplendorParameters.NobleAcquisition;
import games.splendor.actions.BuyCard;
import games.splendor.actions.AttractNoble;
import games.splendor.actions.ReserveCard;
import games.splendor.components.Gem;
import games.splendor.components.NobleCard;
import games.splendor.components.SplendorTheme;
import games.splendor.components.DevelopmentCard;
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

import static games.splendor.SplendorParameters.N_LEVELS;

public class SplendorGUIManager extends AbstractGUIManager {

    private static final int WIDTH = 1220, HEIGHT = 900, ACTIONS_HEIGHT = 155, HOLDINGS_WIDTH = 345;
    private static final int GALLERY_CARD_WIDTH = 216, GALLERY_CARD_HEIGHT = 300;
    private static final Color INK = new Color(40, 39, 51);
    private static final Color NOBLE = new Color(244, 227, 173);
    private static final Color CLICKABLE = new Color(205, 240, 205);
    private static final Color ACTIVE_PLAYER = new Color(225, 242, 224);

    /**
     * A place for a card, which is shown as text on the Game tab and as a picture on the Card gallery tab.
     */
    private static class Slot<C extends Card> {
        final JLabel text = cardLabel();
        final JLabel picture = new JLabel("", SwingConstants.CENTER);
        // null if the place is empty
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

    private final List<Slot<NobleCard>> nobleSlots = new ArrayList<>();
    // indexed by level - 1
    private final List<List<Slot<DevelopmentCard>>> marketSlots = new ArrayList<>();
    private final JLabel[] marketTitles = new JLabel[N_LEVELS];
    // the pictures drawn so far, by the name of the card's illustration
    private final Map<String, ImageIcon> pictures = new HashMap<>();
    private JTabbedPane tabs;
    private JPanel gallery;
    private JLabel supplyLabel;
    private JLabel activeHolding;
    private JLabel[] playerAreas;
    private SplendorGameState shown;

    public SplendorGUIManager(GamePanel parent, Game game, ActionController ac, Set<Integer> humans) {
        super(parent, game, ac, humans);
        if (game == null || game.getGameState() == null) return;
        shown = (SplendorGameState) game.getGameState().copy();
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
        RulesView.addTabs(tabs, GameType.Splendor, shown.getGameParameters(), height);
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

    private SplendorTheme theme() {
        return shown.getParams().theme;
    }

    private void createSlots() {
        for (int i = 0; i < shown.getParams().nobleCount(shown.getNPlayers()); i++)
            nobleSlots.add(new Slot<>((card, e) -> choose(attraction(card))));
        for (int level = 1; level <= N_LEVELS; level++) {
            List<Slot<DevelopmentCard>> row = new ArrayList<>();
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
        supplyLabel = new JLabel();
        supplyLabel.setFont(supplyLabel.getFont().deriveFont(Font.BOLD, 16f));
        supplyLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        board.add(supplyLabel);
        activeHolding = new JLabel();
        activeHolding.setAlignmentX(Component.CENTER_ALIGNMENT);
        board.add(activeHolding);
        if (!nobleSlots.isEmpty()) {
            board.add(sectionTitle("Available " + theme().noble + "s"));
            board.add(textRow(nobleSlots));
        }
        for (int i = 0; i < N_LEVELS; i++) {
            marketTitles[i] = sectionTitle("");
            board.add(marketTitles[i]);
            board.add(textRow(marketSlots.get(i)));
        }
        return board;
    }

    private JPanel createPlayerAreas() {
        JPanel players = verticalPanel();
        players.add(sectionTitle("Players"));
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
        if (!nobleSlots.isEmpty()) panel.add(pictureRow(nobleSlots));
        for (List<Slot<DevelopmentCard>> row : marketSlots) panel.add(pictureRow(row));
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
        return BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(colour, 2),
                BorderFactory.createEmptyBorder(4, 4, 4, 4));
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
        // With the largest limits in SplendorParameters there are 125 ways to take gems, 20 exchanges, 15 cards to buy
        // or reserve, 15 reservations from the draw decks, 3 reserved cards to buy and 5 nobles to attract. There are
        // at most 126 ways to return tokens, and fewer than that to pay for a card.
        return 200;
    }

    @Override
    protected void _update(AbstractPlayer player, AbstractGameState gameState) {
        if (gameState == null || supplyLabel == null) return;
        shown = (SplendorGameState) gameState;
        StringJoiner supply = new StringJoiner("   ", "Supply    ", "");
        for (Gem gem : Gem.values()) supply.add(theme().gem(gem) + " " + shown.getSupply(gem));
        if (shown.getParams().goldSupply > 0) supply.add("Gold " + shown.getGoldSupply());
        supplyLabel.setText(supply.toString());

        int current = shown.getCurrentPlayer();
        activeHolding.setText("Player " + current + " · Tokens " + holding(current)
                + " · Bonuses " + quantities(shown.getBonuses(current)));
        fill(nobleSlots, shown.getAvailableNobles());
        nobleSlots.forEach(this::showNoble);
        for (int level = 1; level <= N_LEVELS; level++) {
            marketTitles[level - 1].setText(theme().level(level) + " market · "
                    + shown.getDrawDeck(level).getSize() + " cards in draw deck");
            fill(marketSlots.get(level - 1), shown.getMarket(level));
            marketSlots.get(level - 1).forEach(this::showCard);
        }
        for (int p = 0; p < playerAreas.length; p++) showPlayer(p);
    }

    private static <C extends Card> void fill(List<Slot<C>> slots, Deck<C> cards) {
        for (int i = 0; i < slots.size(); i++) slots.get(i).card = i < cards.getSize() ? cards.get(i) : null;
    }

    private void showNoble(Slot<NobleCard> slot) {
        NobleCard card = slot.card;
        SplendorParameters params = shown.getParams();
        slot.text.setBackground(card == null ? new Color(theme().paper) : NOBLE);
        slot.text.setText(card == null ? "—" : "<html><center><b>" + card + "</b><br>"
                + params.noblePrestige + " prestige<br>" + requirement(card) + "</center></html>");
        slot.setToolTip(null);
    }

    private void showCard(Slot<DevelopmentCard> slot) {
        DevelopmentCard card = slot.card;
        slot.text.setBackground(card == null ? new Color(theme().paper) : Color.WHITE);
        slot.text.setBorder(cardBorder(new Color(card == null ? theme().paper : theme().rgb(card.colour))));
        slot.text.setText(card == null ? "—" : "<html><center><b>" + card + "</b><br>"
                + card.prestige + " prestige · Bonus " + theme().gem(card.colour) + " " + card.bonus
                + "<br>Cost " + cost(card) + "</center></html>");
        slot.setToolTip(null);
    }

    private void showPlayer(int player) {
        SplendorParameters params = shown.getParams();
        String agent = player < game.getPlayers().size() ? game.getPlayers().get(player).toString() : "";
        agent = agent.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        playerAreas[player].setText("<html><div style='width:220px'><b>Player " + player + " [" + agent + "]: "
                + (int) shown.getGameScore(player) + " prestige</b>"
                + "<br>Tokens (" + shown.getTokenCount(player) + "/" + params.tokenLimit + "): " + holding(player)
                + "<br>Bonuses: " + quantities(shown.getBonuses(player))
                + "<br>Cards: " + quantities(shown.getColourCounts(player))
                + " · " + theme().noble + "s " + shown.getNobles(player).getSize()
                + "<br>Reserved: " + reserved(player) + "</div></html>");
        playerAreas[player].setMaximumSize(new Dimension(Integer.MAX_VALUE, playerAreas[player].getPreferredSize().height));
        playerAreas[player].setBackground(shown.isNotTerminal() && shown.getCurrentPlayer() == player
                ? ACTIVE_PLAYER : Color.WHITE);
    }

    private String reserved(int player) {
        StringJoiner text = new StringJoiner("; ");
        text.setEmptyValue("None");
        for (DevelopmentCard card : shown.getReservations(player).getComponents())
            text.add(card + " (" + details(card) + ")");
        List<DevelopmentCard> hidden = shown.getPrivateReservations(player).getComponents();
        if (showHiddenInfo(shown, player)) {
            for (DevelopmentCard card : hidden) text.add(card + " (private, " + details(card) + ")");
        } else {
            for (int level = 1; level <= N_LEVELS; level++) {
                int cardLevel = level;
                long count = hidden.stream().filter(c -> c.level == cardLevel).count();
                if (count > 0) text.add(count + " private " + theme().level(level));
            }
        }
        return text.toString();
    }

    private String details(DevelopmentCard card) {
        return card.prestige + " prestige, bonus " + theme().gem(card.colour) + " " + card.bonus + ", cost " + cost(card);
    }

    private String holding(int player) {
        return quantities(gem -> shown.getGems(player, gem))
                + (shown.getParams().goldSupply > 0 ? " · Gold " + shown.getGold(player) : "");
    }

    private String requirement(NobleCard card) {
        StringJoiner text = new StringJoiner(" · ");
        if (card.minCards > 0) text.add(card.minCards + " cards");
        if (card.minColours > 0) text.add(card.minColours + " " + theme().colour + "s");
        return text.add(quantities(card::getRequirement)).toString();
    }

    private String cost(DevelopmentCard card) {
        return quantities(card::getCost);
    }

    private String quantities(int[] quantities) {
        return quantities(gem -> quantities[gem.ordinal()]);
    }

    private String quantities(ToIntFunction<Gem> quantity) {
        StringJoiner text = new StringJoiner(" · ");
        text.setEmptyValue("None");
        for (Gem gem : Gem.values())
            if (quantity.applyAsInt(gem) > 0) text.add(theme().abbreviation(gem) + " " + quantity.applyAsInt(gem));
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
        for (Slot<NobleCard> slot : nobleSlots) {
            if (slot.card == null) continue;
            if (!attraction(slot.card).isEmpty()) slot.text.setBackground(CLICKABLE);
            slot.setToolTip(toolTip(slot.card));
        }
        for (List<Slot<DevelopmentCard>> row : marketSlots) {
            for (Slot<DevelopmentCard> slot : row) {
                if (slot.card == null) continue;
                if (!purchase(slot.card).isEmpty() || !reservation(slot.card).isEmpty()) slot.text.setBackground(CLICKABLE);
                slot.setToolTip(toolTip(slot.card));
            }
        }
        updateGallery();
    }

    private String toolTip(NobleCard card) {
        if (!attraction(card).isEmpty()) return "Click to attract for " + shown.getParams().noblePrestige + " prestige";
        return shown.getParams().nobleAcquisition == NobleAcquisition.AS_ACTION ? "You cannot attract this now"
                : "Attracted at the end of a turn by a player with the required cards";
    }

    private String toolTip(DevelopmentCard card) {
        String buy = "You cannot buy this now", reserve = "You cannot reserve this now";
        if (!purchase(card).isEmpty()) {
            int[] bonuses = shown.getBonuses(clickable.player());
            int gold = shown.getGoldRequired(clickable.player(), card, bonuses);
            buy = "Left click to buy. You will pay: " + quantities(shown.getPayment(clickable.player(), card, bonuses))
                    + (gold > 0 ? " and " + gold + " gold" : "")
                    + (shown.getParams().freeGoldPayment && shown.getGold(clickable.player()) > gold
                    ? ", or use more gold" : "");
        }
        if (!reservation(card).isEmpty()) {
            int fee = shown.getParams().reservationFee;
            reserve = "Right click to reserve" + (fee > 0 ? ". You will pay: " + fee + " " + theme().gem(card.colour) : "");
        }
        return "<html>" + card + "<br>" + buy + "<br>" + reserve + "</html>";
    }

    private List<BuyCard> purchase(DevelopmentCard card) {
        return clickable.matching(BuyCard.class, a -> a.card.equals(card));
    }

    private List<ReserveCard> reservation(DevelopmentCard card) {
        return clickable.matching(ReserveCard.class, a -> a.card.equals(card));
    }

    private List<AttractNoble> attraction(NobleCard card) {
        return clickable.matching(AttractNoble.class, a -> a.noble.equals(card));
    }

    private void choose(List<? extends AbstractAction> actions) {
        if (!actions.isEmpty()) chooseClicked(actions.getFirst());
    }

    @Override
    public List<ClickRegion> getClickRegions() {
        List<ClickRegion> regions = new ArrayList<>();
        for (Slot<NobleCard> slot : nobleSlots) addRegions(regions, slot, attraction(slot.card));
        for (List<Slot<DevelopmentCard>> row : marketSlots) {
            for (Slot<DevelopmentCard> slot : row) {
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
        for (Slot<NobleCard> slot : nobleSlots)
            showPicture(slot, SplendorCardGraphics::artName, SplendorCardGraphics::noble);
        for (List<Slot<DevelopmentCard>> row : marketSlots)
            for (Slot<DevelopmentCard> slot : row)
                showPicture(slot, SplendorCardGraphics::artName, SplendorCardGraphics::card);
        gallery.revalidate();
        gallery.repaint();
    }

    private interface Painter<C extends Card> {
        BufferedImage paint(C card, SplendorParameters params, BufferedImage illustration);
    }

    private <C extends Card> void showPicture(Slot<C> slot, Function<C, String> artName, Painter<C> painter) {
        slot.picture.setVisible(slot.card != null);
        if (slot.card == null) return;
        slot.picture.setIcon(pictures.computeIfAbsent(artName.apply(slot.card), name -> new ImageIcon(
                painter.paint(slot.card, shown.getParams(), illustration(name))
                        .getScaledInstance(GALLERY_CARD_WIDTH, GALLERY_CARD_HEIGHT, Image.SCALE_SMOOTH))));
    }

    private BufferedImage illustration(String name) {
        Path directory = Path.of("data", "splendor", "artworks", theme().name().toLowerCase(Locale.ROOT));
        try {
            return SplendorCardGraphics.readArt(directory, name);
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
