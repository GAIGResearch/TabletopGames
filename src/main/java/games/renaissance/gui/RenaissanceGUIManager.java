package games.renaissance.gui;

import core.AbstractGameState;
import core.AbstractPlayer;
import core.Game;
import core.actions.AbstractAction;
import core.actions.DoNothing;
import games.GameType;
import games.renaissance.RenaissanceGameState;
import games.renaissance.RenaissanceParameters;
import games.renaissance.RenaissanceTheme;
import games.renaissance.actions.BuyWorkshop;
import games.renaissance.actions.PetitionNoble;
import games.renaissance.actions.ReserveWorkshop;
import games.renaissance.components.Material;
import games.renaissance.components.NobleCard;
import games.renaissance.components.WorkshopCard;
import games.renaissance.graphics.RenaissanceCardGraphics;
import gui.AbstractGUIManager;
import gui.GamePanel;
import gui.IScreenHighlight;
import gui.views.RulesView;
import players.human.ActionController;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.StringJoiner;

public class RenaissanceGUIManager extends AbstractGUIManager {
    private Color paper;
    private RenaissanceTheme theme;
    private static final Color INK = new Color(40, 39, 51);
    private final JLabel[][] marketCards = new JLabel[3][5];
    private final WorkshopCard[][] displayedCards = new WorkshopCard[3][5];
    private final JLabel[] nobleCards = new JLabel[5];
    private final NobleCard[] displayedNobles = new NobleCard[5];
    private final JLabel[] deckCounts = new JLabel[3];
    private final Map<Integer, ImageIcon> graphicCache = new HashMap<>();
    private final JLabel[][] graphicMarket = new JLabel[3][5];
    private final JLabel[] graphicPatrons = new JLabel[5];
    private JTabbedPane tabs;
    private JPanel gallery;
    private JLabel bank;
    private JLabel activeHolding;
    private JLabel[] playerAreas;
    private RenaissanceGameState shown;

    public RenaissanceGUIManager(GamePanel parent, Game game, ActionController ac, Set<Integer> humans) {
        super(parent, game, ac, humans);
        if (game == null || game.getGameState() == null) return;
        shown = (RenaissanceGameState) game.getGameState();
        theme = shown.getParams().theme;
        paper = new Color(theme.paper);
        width = 1220;
        height = 900;

        JPanel board = new ScrollablePanel();
        board.setLayout(new BoxLayout(board, BoxLayout.Y_AXIS));
        board.setBackground(paper);
        board.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        bank = new JLabel();
        bank.setFont(bank.getFont().deriveFont(Font.BOLD, 16f));
        bank.setAlignmentX(Component.CENTER_ALIGNMENT);
        board.add(bank);
        activeHolding = new JLabel();
        activeHolding.setAlignmentX(Component.CENTER_ALIGNMENT);
        board.add(activeHolding);
        board.add(sectionTitle("Available " + theme.patron + "s"));
        JPanel nobles = new JPanel(new GridLayout(1, 5, 5, 5));
        nobles.setOpaque(false);
        for (int i = 0; i < nobleCards.length; i++) {
            JLabel label = cardLabel();
            nobleCards[i] = label;
            nobles.add(label);
            int slot = i;
            label.addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) {
                    NobleCard card = displayedNobles[slot];
                    if (card != null) submit(clickable.matching(PetitionNoble.class, a -> a.guild == card.getFocus()));
                }
            });
        }
        board.add(nobles);
        for (int tier = 0; tier < 3; tier++) {
            deckCounts[tier] = sectionTitle("");
            board.add(deckCounts[tier]);
            JPanel row = new JPanel(new GridLayout(1, shown.getParams().marketSize, 5, 5));
            row.setOpaque(false);
            for (int slot = 0; slot < shown.getParams().marketSize; slot++) {
                JLabel label = cardLabel();
                marketCards[tier][slot] = label;
                row.add(label);
                int t = tier, s = slot;
                label.addMouseListener(new MouseAdapter() {
                    @Override public void mouseClicked(MouseEvent e) {
                        WorkshopCard card = displayedCards[t][s];
                        if (card == null) return;
                        int id = card.getCatalogueId();
                        if (SwingUtilities.isRightMouseButton(e)) submit(clickable.matching(ReserveWorkshop.class, a -> a.catalogueId == id));
                        else submit(clickable.matching(BuyWorkshop.class, a -> a.catalogueId == id));
                    }
                });
            }
            board.add(row);
        }
        JPanel players = new ScrollablePanel();
        players.setLayout(new BoxLayout(players, BoxLayout.Y_AXIS));
        players.setBackground(paper);
        players.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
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
        JScrollPane holdings = new JScrollPane(players, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        holdings.setPreferredSize(new Dimension(345, 0));
        JPanel table = new JPanel(new BorderLayout(5, 0));
        table.add(new JScrollPane(board, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER), BorderLayout.CENTER);
        table.add(holdings, BorderLayout.EAST);

        JPanel main = new JPanel(new BorderLayout());
        main.add(createGameStateInfoPanel(theme.title, shown, width, defaultInfoPanelHeight), BorderLayout.NORTH);
        main.add(table, BorderLayout.CENTER);
        main.add(createActionPanel(new IScreenHighlight[0], width, 155), BorderLayout.SOUTH);
        tabs = new JTabbedPane();
        tabs.add("Game", main);
        RulesView.addTabs(tabs, GameType.Renaissance, shown.getGameParameters(), height);
        gallery = createGallery();
        tabs.add("Card gallery", new JScrollPane(gallery));
        tabs.addChangeListener(e -> {
            if (tabs.getSelectedIndex() == tabs.getTabCount() - 1) updateGallery();
        });
        parent.setLayout(new BorderLayout());
        parent.add(tabs, BorderLayout.CENTER);
        parent.setPreferredSize(new Dimension(width, height));
        _update(null, shown);
        parent.revalidate();
        parent.repaint();
    }

    private JPanel createGallery() {
        JPanel panel = new ScrollablePanel();
        panel.setBackground(paper);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        JPanel patronRow = galleryRow();
        panel.add(patronRow);
        for (int slot = 0; slot < graphicPatrons.length; slot++) {
            JLabel label = new JLabel("", SwingConstants.CENTER);
            graphicPatrons[slot] = label;
            patronRow.add(label);
            int s = slot;
            label.addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) {
                    NobleCard card = displayedNobles[s];
                    if (card != null) submit(clickable.matching(PetitionNoble.class, a -> a.guild == card.getFocus()));
                }
            });
        }
        for (int tier = 0; tier < 3; tier++) {
            JPanel row = galleryRow();
            panel.add(row);
            for (int slot = 0; slot < 5; slot++) {
                JLabel label = new JLabel("", SwingConstants.CENTER);
                graphicMarket[tier][slot] = label;
                row.add(label);
                int t = tier, s = slot;
                label.addMouseListener(new MouseAdapter() {
                    @Override public void mouseClicked(MouseEvent e) {
                        WorkshopCard card = displayedCards[t][s];
                        if (card == null) return;
                        int id = card.getCatalogueId();
                        if (SwingUtilities.isRightMouseButton(e)) submit(clickable.matching(ReserveWorkshop.class, a -> a.catalogueId == id));
                        else submit(clickable.matching(BuyWorkshop.class, a -> a.catalogueId == id));
                    }
                });
            }
        }
        return panel;
    }

    private JPanel galleryRow() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 6));
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 312));
        return row;
    }

    private ImageIcon thumbnail(BufferedImage image) {
        return new ImageIcon(image.getScaledInstance(216, 300, Image.SCALE_SMOOTH));
    }

    private BufferedImage illustration(String name) {
        Path directory = Path.of("data", "renaissance", "artworks", theme.name().toLowerCase(Locale.ROOT));
        try {
            return RenaissanceCardGraphics.readArt(directory, name);
        } catch (IOException e) {
            System.err.println(e.getMessage());
            return null;
        }
    }

    private void updateGallery() {
        if (gallery == null) return;
        for (int slot = 0; slot < graphicPatrons.length; slot++) {
            NobleCard card = displayedNobles[slot];
            graphicPatrons[slot].setIcon(card == null ? null : graphicCache.computeIfAbsent(-1 - card.getFocus().ordinal(),
                    id -> thumbnail(RenaissanceCardGraphics.patron(card, shown.getParams(), illustration("patron-" + card.getFocus().name())))));
            graphicPatrons[slot].setVisible(card != null);
            graphicPatrons[slot].setToolTipText(nobleCards[slot].getToolTipText());
        }
        for (int tier = 0; tier < 3; tier++) for (int slot = 0; slot < 5; slot++) {
            WorkshopCard card = displayedCards[tier][slot];
            graphicMarket[tier][slot].setIcon(card == null ? null : graphicCache.computeIfAbsent(card.getCatalogueId(),
                    id -> thumbnail(RenaissanceCardGraphics.workshop(card, shown.getParams(), illustration(Integer.toString(id))))));
            graphicMarket[tier][slot].setVisible(card != null);
            graphicMarket[tier][slot].setToolTipText(card == null ? null : marketCards[tier][slot].getToolTipText());
        }
        gallery.revalidate();
        gallery.repaint();
    }

    private static class ScrollablePanel extends JPanel implements Scrollable {
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) { return 24; }
        @Override public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) { return Math.max(24, visibleRect.height - 24); }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }

    // Up to 125 nonempty allocations of at most four materials, 20 exchanges,
    // 30 market actions, 15 private reservations, 3 reserved purchases and 5 petitions.
    @Override public int getMaxActionSpace() { return 200; }

    private JLabel cardLabel() {
        JLabel label = new JLabel("", SwingConstants.CENTER);
        label.setOpaque(true);
        label.setBackground(Color.WHITE);
        label.setForeground(INK);
        label.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(180, 160, 130)),
                BorderFactory.createEmptyBorder(5, 7, 5, 7)));
        label.setPreferredSize(new Dimension(150, 86));
        return label;
    }

    private JLabel sectionTitle(String title) {
        JLabel label = new JLabel(title);
        label.setForeground(INK);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 14f));
        label.setBorder(BorderFactory.createEmptyBorder(6, 0, 3, 0));
        label.setAlignmentX(Component.CENTER_ALIGNMENT);
        return label;
    }

    private void submit(List<? extends AbstractAction> matching) {
        if (matching.size() == 1) chooseClicked(matching.getFirst());
    }

    private String quantities(int[] quantities) {
        StringJoiner text = new StringJoiner(" · ");
        for (Material material : Material.values()) if (quantities[material.ordinal()] > 0)
            text.add(theme.abbreviation(material) + " " + quantities[material.ordinal()]);
        return text.length() == 0 ? "None" : text.toString();
    }

    private String cost(WorkshopCard card) {
        int[] cost = new int[Material.values().length];
        for (Material material : Material.values()) cost[material.ordinal()] = card.getCost(material);
        return quantities(cost);
    }

    @Override
    protected void _update(AbstractPlayer player, AbstractGameState gs) {
        if (gs == null || bank == null) return;
        shown = (RenaissanceGameState) gs;
        RenaissanceParameters params = shown.getParams();
        StringJoiner stock = new StringJoiner("   ", "Bank    ", "");
        for (Material material : Material.values()) stock.add(theme.material(material) + " " + shown.getBank(material));
        if (params.creditSupply > 0) stock.add("Credits " + shown.getBankCredits());
        bank.setText(stock.toString());
        int current = shown.getCurrentPlayer();
        int[] currentMaterials = new int[Material.values().length];
        for (Material material : Material.values()) currentMaterials[material.ordinal()] = shown.getMaterial(current, material);
        activeHolding.setText("Player " + current + " · Materials " + quantities(currentMaterials)
                + (params.creditSupply > 0 ? " · Credits " + shown.getCredits(current) : "") + " · Discounts " + quantities(shown.discounts(current)));
        for (int i = 0; i < nobleCards.length; i++) {
            NobleCard card = i < shown.getNobles().getSize() ? shown.getNobles().get(i) : null;
            displayedNobles[i] = card;
            JLabel label = nobleCards[i];
            label.setBackground(card == null ? paper : new Color(244, 227, 173));
            label.setText(card == null ? "—" : "<html><center><b>" + card.getComponentName() + "</b><br>"
                    + params.noblePrestige + " prestige<br>" + params.nobleRequiredCards + " " + theme.workshop + "s · " + params.nobleRequiredGuilds
                    + " types<br>" + params.nobleFocusCards + " " + theme.material(card.getFocus()) + " cards</center></html>");
            label.setToolTipText(card == null ? null : "Petition this patron using the action buttons or a click when eligible.");
        }
        for (int t = 0; t < 3; t++) {
            deckCounts[t].setText(theme.tier(t + 1) + " market · " + shown.getDrawDeck(t + 1).getSize() + " cards undisclosed");
            for (int slot = 0; slot < params.marketSize; slot++) {
                WorkshopCard card = slot < shown.getMarket(t + 1).getSize() ? shown.getMarket(t + 1).get(slot) : null;
                displayedCards[t][slot] = card;
                JLabel label = marketCards[t][slot];
                label.setBackground(card == null ? paper : Color.WHITE);
                label.setText(card == null ? "—" : "<html><center><b>" + card.getComponentName() + "</b><br>"
                        + card.getPrestige() + " prestige · " + theme.material(card.getGuild()) + " −" + card.getDiscount() + "<br>Cost " + cost(card).replaceFirst("((?:[^·]+ · ){2})", "$1<br>") + "</center></html>");
                Color accent = card == null ? paper : new Color(theme.colour(card.getGuild()));
                label.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(accent, 2), BorderFactory.createEmptyBorder(4, 4, 4, 4)));
                label.setToolTipText(card == null ? null : "<html>" + card.getComponentName() + "<br>Left click buys, right click reserves, when offered.</html>");
            }
        }
        for (int p = 0; p < playerAreas.length; p++) {
            String agent = game.getPlayers().size() > p ? game.getPlayers().get(p).toString() : "";
            int[] holding = new int[Material.values().length];
            for (Material material : Material.values()) holding[material.ordinal()] = shown.getMaterial(p, material);
            StringJoiner reserved = new StringJoiner("; ");
            for (WorkshopCard card : shown.getReservations(p).getComponents()) {
                reserved.add(card.getComponentName() + " (" + card.getPrestige() + " pts, −" + card.getDiscount() + " " + theme.material(card.getGuild()) + ", cost " + cost(card) + ")");
            }
            if (params.privateReservations()) {
                for (int tier = 1; tier <= 3; tier++) {
                    var privateDeck = shown.getPrivateReservations(p, tier);
                    if (viewingPlayer(shown) == p || shown.getCoreGameParameters().alwaysDisplayFullObservable) {
                        for (WorkshopCard card : privateDeck.getComponents())
                            reserved.add(card.getComponentName() + " (private, " + card.getPrestige() + " pts, cost " + cost(card) + ")");
                    } else if (privateDeck.getSize() > 0) {
                        reserved.add(privateDeck.getSize() + " private " + theme.tier(tier));
                    }
                }
            }
            String safeAgent = agent.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
            playerAreas[p].setText("<html><div style='width:220px'><b>Player " + p + " · " + safeAgent + " · " + (int) shown.getGameScore(p)
                    + " prestige</b><br>Materials (" + shown.getMaterialTotal(p) + "/" + params.materialCapacity + "): " + quantities(holding) + (params.creditSupply > 0 ? " · Credits " + shown.getCredits(p) : "")
                    + "<br>Discounts: " + quantities(shown.discounts(p)) + "<br>Portfolio: " + quantities(shown.guildCounts(p))
                    + " · " + theme.patron + "s " + shown.getPatrons(p).getSize() + "<br>Reserved: " + (reserved.length() == 0 ? "None" : reserved) + "</div></html>");
            playerAreas[p].setMaximumSize(new Dimension(Integer.MAX_VALUE, playerAreas[p].getPreferredSize().height));
            playerAreas[p].setBackground(shown.isNotTerminal() && shown.getCurrentPlayer() == p ? new Color(225, 242, 224) : Color.WHITE);
        }
    }

    private String purchasePayment(int player, WorkshopCard card) {
        int[] payment = shown.payment(player, card);
        int credits = shown.creditsRequired(player, payment);
        for (Material material : Material.values()) {
            payment[material.ordinal()] = Math.min(payment[material.ordinal()], shown.getMaterial(player, material));
        }
        return quantities(payment) + (credits > 0 ? " + " + credits + " credits" : "");
    }

    @Override
    public String actionLabel(AbstractAction action, AbstractGameState gameState, int playerID) {
        return action instanceof DoNothing ? "Rest" : super.actionLabel(action, gameState, playerID);
    }

    @Override public void update(AbstractPlayer player, AbstractGameState gameState, boolean showActions) {
        super.update(player, gameState, showActions);
        if (shown == null) return;
        for (int t = 0; t < 3; t++) {
            for (int s = 0; s < shown.getParams().marketSize; s++) {
                WorkshopCard card = displayedCards[t][s];
                if (card == null) continue;
                int id = card.getCatalogueId();
                boolean buy = !clickable.matching(BuyWorkshop.class, a -> a.catalogueId == id).isEmpty();
                boolean reserve = !clickable.matching(ReserveWorkshop.class, a -> a.catalogueId == id).isEmpty();
                if (buy || reserve) marketCards[t][s].setBackground(new Color(232, 248, 232));
                marketCards[t][s].setToolTipText("<html>" + card.getComponentName() + "<br>Cost " + cost(card) + "<br>"
                        + (buy ? "Left click to buy. Pay " + purchasePayment(clickable.player(), card) + ".<br>" : "Purchase unavailable.<br>")
                        + (reserve ? "Right click to reserve for " + shown.getParams().reservationFee + " " + theme.material(card.getGuild()) + "." : "Reservation unavailable.") + "</html>");
            }
        }
        for (int i = 0; i < nobleCards.length; i++) {
            NobleCard noble = displayedNobles[i];
            if (noble == null) continue;
            if (!clickable.matching(PetitionNoble.class, a -> a.guild == noble.getFocus()).isEmpty()) {
                nobleCards[i].setBackground(new Color(195, 235, 199));
                nobleCards[i].setToolTipText("Click to petition for " + shown.getParams().noblePrestige + " prestige.");
            } else {
                nobleCards[i].setToolTipText(shown.getParams().explicitPatrons() ? "Petition unavailable for this turn." : "Awarded automatically when eligible.");
            }
        }
        if (tabs != null && tabs.getSelectedIndex() == tabs.getTabCount() - 1) updateGallery();
    }
}
