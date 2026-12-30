package games.sagaland.gui;

import core.components.Deck;
import games.sagaland.components.TreasureCard;

import javax.swing.*;
import java.awt.*;

/**
 * A player's colour and the cards they have won.
 */
class SagalandPlayerView extends JComponent {

    static final int WIDTH = 270;
    private static final int DISC = 34, PER_ROW = 6, LEFT = 50;

    private final Color colour;
    private Deck<TreasureCard> cards;

    /**
     * @param nCards the most cards the player may win
     */
    SagalandPlayerView(int player, int nCards, Deck<TreasureCard> cards) {
        this.colour = SagalandBoardView.colour(player);
        this.cards = cards;
        int rows = Math.max(1, (nCards + PER_ROW - 1) / PER_ROW);
        Dimension size = new Dimension(WIDTH, rows * (DISC + 2) + 10);
        setPreferredSize(size);
        setMinimumSize(size);
        setMaximumSize(size);
        ToolTipManager.sharedInstance().registerComponent(this);
    }

    void update(Deck<TreasureCard> cards) {
        this.cards = cards;
        setToolTipText(cards.getSize() == 0 ? "No cards won" : "<html>Cards won:<br>" + String.join("<br>",
                cards.stream().map(c -> c.treasure.toString()).toList()) + "</html>");
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        SagalandBoardView.drawPiece(g, colour, 24, 34);
        for (int i = 0; i < cards.getSize(); i++) {
            // the first card won is at the bottom of the deck
            TreasureCard card = cards.get(cards.getSize() - 1 - i);
            TreasureArt.draw(g, card.treasure, LEFT + DISC / 2.0 + i % PER_ROW * (DISC + 2),
                    5 + DISC / 2.0 + i / PER_ROW * (DISC + 2), DISC);
        }
        g.dispose();
    }
}
