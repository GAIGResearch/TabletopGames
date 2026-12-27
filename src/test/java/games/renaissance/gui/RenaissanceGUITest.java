package games.renaissance.gui;

import core.Game;
import core.actions.AbstractAction;
import games.GameType;
import games.renaissance.RenaissanceGameState;
import games.renaissance.RenaissanceParameters;
import games.renaissance.RenaissanceParameters.ReservationSource;
import games.renaissance.RenaissanceUtils;
import games.renaissance.actions.BuyWorkshop;
import games.renaissance.actions.PetitionPatron;
import games.renaissance.actions.ReservePrivateWorkshop;
import games.renaissance.actions.ReserveWorkshop;
import games.renaissance.components.Material;
import games.renaissance.components.PatronCard;
import games.renaissance.components.RenaissanceTheme;
import games.renaissance.components.WorkshopCard;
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

import static games.renaissance.components.Material.*;
import static org.junit.Assert.*;

public class RenaissanceGUITest {

    Game game;
    RenaissanceGameState state;
    ActionController controller;
    GamePanel panel;
    RenaissanceGUIManager gui;

    // player 0 is a human
    private void createGame(RenaissanceParameters params) {
        game = GameType.Renaissance.createGameInstance(2, 42L, params);
        game.reset(List.of(new RandomPlayer(), new RandomPlayer()));
        state = (RenaissanceGameState) game.getGameState();
    }

    private void createGUI() {
        controller = new ActionController();
        panel = new GamePanel();
        gui = new RenaissanceGUIManager(panel, game, controller, Set.of(0));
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

    // player 0 can buy or reserve the first card of tier 1
    private WorkshopCard createGameWithAffordableCard() {
        createGame(new RenaissanceParameters());
        WorkshopCard card = new WorkshopCard("Test Studio", 1, 1, SILK, new int[]{2, 1, 0, 0, 0}, 1, 1);
        state.getMarket(1).setComponents(List.of(card));
        state.getMarket(2).clear();
        state.getMarket(3).clear();
        state.gainMaterial(0, MARBLE, 2);
        state.gainMaterial(0, TIMBER, 1);
        state.gainMaterial(0, SILK, 1);
        createGUI();
        return card;
    }

    @Test
    public void clicksOnAMarketCardBuyOrReserveItOnce() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            WorkshopCard card = createGameWithAffordableCard();
            assertEquals(Set.of(new BuyWorkshop(card), new ReserveWorkshop(card)), clickableActions());
            JLabel label = labelWith("Test Studio");
            assertEquals("<html>Test Studio<br>Left click to buy. You will pay: Ma 2 · Ti 1"
                    + "<br>Right click to reserve. You will pay: 1 Silk</html>", label.getToolTipText());
            click(label, MouseEvent.BUTTON1);
            assertEquals(new BuyWorkshop(card), controller.getActionsQueue().poll());
            click(label, MouseEvent.BUTTON3);
            assertFalse("a second click", controller.hasAction());
            update();
            click(label, MouseEvent.BUTTON3);
            assertEquals(new ReserveWorkshop(card), controller.getActionsQueue().poll());
        });
    }

    @Test
    public void nothingIsClickableOnATurnOfANonHumanPlayer() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            createGameWithAffordableCard();
            state.gainMaterial(1, SILK, 1);
            state.setTurnOwner(1);
            update();
            assertTrue(clickableActions().isEmpty());
            click(labelWith("Test Studio"), MouseEvent.BUTTON3);
            assertFalse(controller.hasAction());
        });
    }

    @Test
    public void clickOnAnEligiblePatronPetitionsThem() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            createGame(new RenaissanceParameters());
            PatronCard patron = state.getAvailablePatrons().get(0);
            Material[] all = Material.values();
            // 2 workshops from the guild of the patron, and 3 from others
            for (int i = 0; i < 5; i++)
                state.getWorkshops(0).add(new WorkshopCard("Owned", i, 1, all[(patron.focus.ordinal() + i / 2) % all.length], new int[all.length], 1, 0));
            createGUI();
            JLabel label = labelWith(patron.toString());
            assertEquals("Click to petition for 5 prestige", label.getToolTipText());
            click(label, MouseEvent.BUTTON1);
            assertEquals(new PetitionPatron(patron), controller.getActionsQueue().poll());
        });
    }

    @Test
    public void onlyTheirOwnPrivateReservationsAreShownToAPlayer() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            RenaissanceParameters params = new RenaissanceParameters();
            params.setParameterValue("theme", RenaissanceTheme.BAKERY);
            params.setParameterValue("reservationSource", ReservationSource.BOTH);
            params.setParameterValue("reservationFee", 0);
            createGame(params);
            game.getForwardModel().next(state, new ReservePrivateWorkshop(1, null));
            game.getForwardModel().next(state, new ReservePrivateWorkshop(1, null));
            createGUI();
            assertNotNull(labelWith(state.getPrivateReservations(0).get(0).toString()));
            assertNull(labelWith(state.getPrivateReservations(1).get(0).toString()));
            assertNotNull(labelWith("1 private Daily bake"));
        });
    }

    @Test
    public void galleryShowsAPictureOfEachPublicCard() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            createGame(new RenaissanceParameters());
            createGUI();
            JTabbedPane tabs = (JTabbedPane) panel.getComponent(0);
            tabs.setSelectedIndex(tabs.indexOfTab("Card gallery"));
            // 4 patrons and 3 cards in each of the 3 markets
            assertEquals(13, labels((Container) tabs.getSelectedComponent()).stream().filter(l -> l.getIcon() != null).count());
        });
    }

    @Test
    public void illustrationIsDrawnOnlyInTheTopHalfOfACard() {
        RenaissanceParameters params = new RenaissanceParameters();
        BufferedImage illustration = new BufferedImage(32, 64, BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < 32; x++)
            for (int y = 0; y < 64; y++) illustration.setRGB(x, y, Color.MAGENTA.getRGB());
        BufferedImage image = RenaissanceCardGraphics.workshop(RenaissanceUtils.createWorkshops(params, 1).getFirst(), params, illustration);
        assertEquals(Color.MAGENTA.getRGB(), image.getRGB(180, 199));
        assertNotEquals(Color.MAGENTA.getRGB(), image.getRGB(180, 350));
    }
}
