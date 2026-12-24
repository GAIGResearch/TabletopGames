package games.renaissance;

import core.Game;
import games.GameType;
import games.renaissance.actions.BuyWorkshop;
import games.renaissance.actions.ReserveWorkshop;
import games.renaissance.actions.ReservePrivateWorkshop;
import games.renaissance.components.Material;
import games.renaissance.components.WorkshopCard;
import games.renaissance.gui.RenaissanceGUIManager;
import gui.GamePanel;
import org.junit.Test;
import players.human.ActionController;
import players.human.HumanGUIPlayer;
import players.simple.RandomPlayer;

import javax.swing.JLabel;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.*;

public class RenaissanceGUITest {
    @Test
    public void marketClicksSubmitOnlyOfferedActions() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Game game = GameType.Renaissance.createGameInstance(2, 42L);
            ActionController controller = new ActionController();
            game.reset(List.of(new HumanGUIPlayer(controller), new RandomPlayer()));
            RenaissanceGameState state = (RenaissanceGameState) game.getGameState();
            WorkshopCard card = state.getMarket(1).get(0);
            for (Material material : Material.values()) {
                int amount = Math.max(card.getCost(material), material == card.getGuild() ? state.getParams().reservationFee : 0);
                state.transferMaterial(0, material, amount);
            }
            GamePanel panel = new GamePanel();
            RenaissanceGUIManager gui = new RenaissanceGUIManager(panel, game, controller, Set.of(0));
            gui.update(game.getPlayers().getFirst(), state.copy(0), true);
            panel.setSize(panel.getPreferredSize());
            layout(panel);
            BufferedImage image = new BufferedImage(panel.getWidth(), panel.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D graphics = image.createGraphics();
            panel.printAll(graphics);
            graphics.dispose();

            JLabel cardLabel = findLabel(panel, card.getComponentName());
            assertNotNull(cardLabel);
            click(cardLabel, MouseEvent.BUTTON1);
            assertEquals(new BuyWorkshop(card.getCatalogueId()), controller.getActionsQueue().poll());
            click(cardLabel, MouseEvent.BUTTON3);
            assertFalse(controller.hasAction());
            gui.update(game.getPlayers().getFirst(), state.copy(0), true);
            click(cardLabel, MouseEvent.BUTTON3);
            assertEquals(new ReserveWorkshop(card.getCatalogueId()), controller.getActionsQueue().poll());
        });
    }

    @Test
    public void bakeryGalleryAndPrivateReservationsUsePlayersView() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            RenaissanceParameters params = new RenaissanceParameters();
            params.setParameterValue("theme", RenaissanceTheme.BAKERY);
            params.setParameterValue("reservationSource", RenaissanceParameters.ReservationSource.BOTH);
            params.setParameterValue("reservationFee", 0);
            Game game = GameType.Renaissance.createGameInstance(2, 42L, params);
            ActionController controller = new ActionController();
            game.reset(List.of(new HumanGUIPlayer(controller), new RandomPlayer()));
            RenaissanceGameState state = (RenaissanceGameState) game.getGameState();
            game.getForwardModel().next(state, new ReservePrivateWorkshop(1, null));
            game.getForwardModel().next(state, new ReservePrivateWorkshop(1, null));
            WorkshopCard own = state.getPrivateReservations(0, 1).get(0);
            WorkshopCard other = state.getPrivateReservations(1, 1).get(0);
            GamePanel panel = new GamePanel();
            RenaissanceGUIManager gui = new RenaissanceGUIManager(panel, game, controller, Set.of(0));
            gui.update(game.getPlayers().getFirst(), state, true);
            assertNotNull(findLabel(panel, own.getComponentName()));
            assertNull(findLabel(panel, other.getComponentName()));
            assertNotNull(findLabel(panel, "1 private Daily bake"));
            JTabbedPane tabs = (JTabbedPane) panel.getComponent(0);
            tabs.setSelectedIndex(tabs.indexOfTab("Card gallery"));
            panel.setSize(panel.getPreferredSize());
            layout(panel);
            assertTrue(countIcons((Container) tabs.getSelectedComponent()) >= 9);
            BufferedImage image = new BufferedImage(panel.getWidth(), panel.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D graphics = image.createGraphics();
            panel.printAll(graphics);
            graphics.dispose();
        });
    }

    private static int countIcons(Container root) {
        int count = 0;
        for (Component component : root.getComponents()) {
            if (component instanceof JLabel label && label.getIcon() != null) count++;
            if (component instanceof Container child) count += countIcons(child);
        }
        return count;
    }

    private static void click(JLabel label, int button) {
        label.dispatchEvent(new MouseEvent(label, MouseEvent.MOUSE_CLICKED, 0L, 0, 5, 5, 1, false, button));
    }

    private static JLabel findLabel(Container root, String text) {
        for (Component component : root.getComponents()) {
            if (component instanceof JLabel label && label.getText() != null && label.getText().contains(text)) return label;
            if (component instanceof Container child) {
                JLabel label = findLabel(child, text);
                if (label != null) return label;
            }
        }
        return null;
    }

    private static void layout(Container root) {
        root.doLayout();
        for (Component child : root.getComponents()) if (child instanceof Container container) layout(container);
    }
}
