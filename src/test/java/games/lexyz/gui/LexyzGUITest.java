package games.lexyz.gui;

import core.Game;
import core.components.grid.SquareCoord;
import games.GameType;
import games.lexyz.LexyzGameState;
import games.lexyz.actions.PlaceLetter;
import gui.GamePanel;
import org.junit.Test;
import players.human.ActionController;
import players.simple.RandomPlayer;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.*;

public class LexyzGUITest {

    Game game;
    LexyzGameState state;
    ActionController controller;
    LexyzGUIManager gui;

    // player 0 is a human
    private void createGUI() {
        game = GameType.Lexyz.createGameInstance(2, 42L);
        game.reset(List.of(new RandomPlayer(), new RandomPlayer()));
        state = (LexyzGameState) game.getGameState();
        controller = new ActionController();
        gui = new LexyzGUIManager(new GamePanel(), game, controller, Set.of(0));
        for (LexyzBoardView view : gui.boardViews) view.setSize(view.getPreferredSize());
        update();
    }

    // cells are numbered row by row from 0 at the top left
    private static SquareCoord coord(int cell) {
        return new SquareCoord(cell % 5, cell / 5);
    }

    private void update() {
        int player = state.getCurrentPlayer();
        gui.update(game.getPlayers().get(player), state.copy(), true);
    }

    private MouseEvent mouse(int player, int cell, int id) {
        LexyzBoardView view = gui.boardViews[player];
        Rectangle r = view.cellShape(coord(cell)).getBounds();
        return new MouseEvent(view, id, 0, 0, (int) r.getCenterX(), (int) r.getCenterY(), 1, false, MouseEvent.BUTTON1);
    }

    private void click(int player, int cell) {
        gui.boardViews[player].dispatchEvent(mouse(player, cell, MouseEvent.MOUSE_CLICKED));
    }

    private String toolTip(int player, int cell) {
        return gui.boardViews[player].getToolTipText(mouse(player, cell, MouseEvent.MOUSE_MOVED));
    }

    @Test
    public void clickOnAnEmptyCellPlacesTheLetterOnce() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            createGUI();
            assertEquals(25, gui.getClickRegions().size());
            click(1, 7);
            assertFalse("the board of the other player", controller.hasAction());
            click(0, 7);
            assertEquals(new PlaceLetter(coord(7), state.getCurrentLetter()), controller.getActionsQueue().poll());
            click(0, 8);
            assertFalse("a second click", controller.hasAction());
        });
    }

    @Test
    public void nothingIsClickableOnATurnOfANonHumanPlayer() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            createGUI();
            game.getForwardModel().next(state, new PlaceLetter(coord(7), state.getCurrentLetter()));
            update();
            assertTrue(gui.getClickRegions().isEmpty());
            click(0, 8);
            click(1, 8);
            assertFalse(controller.hasAction());
        });
    }

    @Test
    public void toolTipGivesTheWordsThatALetterWouldMake() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            createGUI();
            // Seed 42 deals L, T, B and then O. B is placed in cell 0, so O in cell 1 will make BO.
            for (int cell : new int[]{24, 12, 0}) {
                game.getForwardModel().next(state, new PlaceLetter(coord(cell), state.getCurrentLetter()));
                game.getForwardModel().next(state, new PlaceLetter(coord(cell), state.getCurrentLetter()));
            }
            update();
            assertEquals("<html>Click to place O at row 1, column 2<br>Will score 1: BO 1</html>", toolTip(0, 1));
            assertEquals("<html>Click to place O at row 5, column 1<br>Makes no words yet</html>", toolTip(0, 20));
            assertEquals("<html>Not part of a word</html>", toolTip(0, 24));
            assertNull(toolTip(1, 1));
        });
    }
}
