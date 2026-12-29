package games.splendor.gui;

import core.Game;
import core.actions.AbstractAction;
import games.GameType;
import games.splendor.SplendorGameState;
import games.splendor.SplendorParameters;
import games.splendor.SplendorUtils;
import games.splendor.actions.BuyCard;
import games.splendor.actions.AttractNoble;
import games.splendor.actions.ReserveFromDeck;
import games.splendor.actions.ReserveCard;
import games.splendor.components.Gem;
import games.splendor.components.NobleCard;
import games.splendor.components.SplendorTheme;
import games.splendor.components.DevelopmentCard;
import gui.ClickRegion;
import gui.GamePanel;
import org.junit.Test;
import players.human.ActionController;
import players.simple.RandomPlayer;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static games.splendor.components.Gem.*;
import static org.junit.Assert.*;

public class SplendorGUITest {

    Game game;
    SplendorGameState state;
    ActionController controller;
    GamePanel panel;
    SplendorGUIManager gui;

    // player 0 is a human
    private void createGame(SplendorParameters params) {
        game = GameType.Splendor.createGameInstance(2, 42L, params);
        game.reset(List.of(new RandomPlayer(), new RandomPlayer()));
        state = (SplendorGameState) game.getGameState();
    }

    private void createGUI() {
        controller = new ActionController();
        panel = new GamePanel();
        gui = new SplendorGUIManager(panel, game, controller, Set.of(0));
        update();
    }

    private void update() {
        gui.update(game.getPlayers().get(state.getCurrentPlayer()), state.copy(), true);
    }

    private static List<JLabel> labels(Container root) {
        List<JLabel> labels = new ArrayList<>();
        for (Component component : root.getComponents()) {
            if (component instanceof JLabel label) labels.add(label);
            if (component instanceof Container child) labels.addAll(labels(child));
        }
        return labels;
    }

    private JLabel labelWith(String text) {
        return labels(panel).stream().filter(l -> l.getText() != null && l.getText().contains(text)).findFirst().orElse(null);
    }

    private static void click(JLabel label, int button) {
        label.dispatchEvent(new MouseEvent(label, MouseEvent.MOUSE_CLICKED, 0, 0, 5, 5, 1, false, button));
    }

    private Set<AbstractAction> clickableActions() {
        Set<AbstractAction> actions = new HashSet<>();
        for (ClickRegion region : gui.getClickRegions()) actions.addAll(region.actions());
        return actions;
    }

    // player 0 can buy or reserve the first card of level 1
    private DevelopmentCard createGameWithAffordableCard() {
        createGame(new SplendorParameters());
        DevelopmentCard card = new DevelopmentCard("Test Studio", 1, 1, RUBY, new int[]{2, 1, 0, 0, 0}, 1, 1);
        state.getMarket(1).setComponents(List.of(card));
        state.getMarket(2).clear();
        state.getMarket(3).clear();
        state.gainGems(0, DIAMOND, 2);
        state.gainGems(0, SAPPHIRE, 1);
        state.gainGems(0, RUBY, 1);
        createGUI();
        return card;
    }

    @Test
    public void clicksOnAMarketCardBuyOrReserveItOnce() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            DevelopmentCard card = createGameWithAffordableCard();
            assertEquals(Set.of(new BuyCard(card), new ReserveCard(card)), clickableActions());
            JLabel label = labelWith("Test Studio");
            assertEquals("<html>Test Studio<br>Left click to buy. You will pay: Di 2 · Sa 1"
                    + "<br>Right click to reserve</html>", label.getToolTipText());
            click(label, MouseEvent.BUTTON1);
            assertEquals(new BuyCard(card), controller.getActionsQueue().poll());
            click(label, MouseEvent.BUTTON3);
            assertFalse("a second click", controller.hasAction());
            update();
            click(label, MouseEvent.BUTTON3);
            assertEquals(new ReserveCard(card), controller.getActionsQueue().poll());
        });
    }

    @Test
    public void nothingIsClickableOnATurnOfANonHumanPlayer() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            createGameWithAffordableCard();
            state.gainGems(1, RUBY, 1);
            state.setTurnOwner(1);
            update();
            assertTrue(clickableActions().isEmpty());
            click(labelWith("Test Studio"), MouseEvent.BUTTON3);
            assertFalse(controller.hasAction());
        });
    }

    @Test
    public void clickOnANobleChoosesThem() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            createGame(new SplendorParameters());
            NobleCard noble = state.getAvailableNobles().get(1);
            // 4 cards of each colour are enough for every noble, so the player has a choice at the end of their turn
            for (int i = 0; i < 20; i++)
                state.getDevelopments(0).add(new DevelopmentCard("Owned", i, 1, Gem.values()[i % 5], new int[5], 1, 0));
            game.getForwardModel().next(state, new ReserveFromDeck(1, null));
            createGUI();
            JLabel label = labelWith(noble.toString());
            assertEquals("Click to attract for 3 prestige", label.getToolTipText());
            click(label, MouseEvent.BUTTON1);
            assertEquals(new AttractNoble(noble), controller.getActionsQueue().poll());
        });
    }

    @Test
    public void onlyTheirOwnPrivateReservationsAreShownToAPlayer() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            SplendorParameters params = new SplendorParameters();
            params.setParameterValue("theme", SplendorTheme.BAKERY);
            createGame(params);
            game.getForwardModel().next(state, new ReserveFromDeck(1, null));
            game.getForwardModel().next(state, new ReserveFromDeck(1, null));
            createGUI();
            assertNotNull(labelWith(state.getPrivateReservations(0).get(0).toString()));
            assertNull(labelWith(state.getPrivateReservations(1).get(0).toString()));
            assertNotNull(labelWith("1 private Daily bake"));
        });
    }

    @Test
    public void galleryShowsAPictureOfEachPublicCard() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            createGame(new SplendorParameters());
            createGUI();
            JTabbedPane tabs = (JTabbedPane) panel.getComponent(0);
            tabs.setSelectedIndex(tabs.indexOfTab("Card gallery"));
            // 3 nobles and 4 cards in each of the 3 markets
            assertEquals(15, labels((Container) tabs.getSelectedComponent()).stream().filter(l -> l.getIcon() != null).count());
        });
    }

    @Test
    public void illustrationIsDrawnOnlyInTheTopHalfOfACard() {
        SplendorParameters params = new SplendorParameters();
        BufferedImage illustration = new BufferedImage(32, 64, BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < 32; x++)
            for (int y = 0; y < 64; y++) illustration.setRGB(x, y, Color.MAGENTA.getRGB());
        BufferedImage image = SplendorCardGraphics.card(SplendorUtils.createCards(params, 1).getFirst(), params, illustration);
        assertEquals(Color.MAGENTA.getRGB(), image.getRGB(180, 199));
        assertNotEquals(Color.MAGENTA.getRGB(), image.getRGB(180, 350));
    }
}
