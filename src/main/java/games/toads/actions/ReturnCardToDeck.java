package games.toads.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.toads.ToadGameState;
import games.toads.components.ToadCard;

/**
 * At the start of a War, the player puts a card from their hand on the bottom of their deck, where only they
 * know it is.
 */
public class ReturnCardToDeck extends AbstractAction {

    // the player choosing may not be the turn owner, as both players choose at once
    public final int playerId;
    public final ToadCard card;

    public ReturnCardToDeck(int playerId, ToadCard card) {
        this.playerId = playerId;
        this.card = card;
    }

    @Override
    public boolean execute(AbstractGameState gs) {
        ((ToadGameState) gs).chooseCardForBottomOfDeck(playerId, card);
        return true;
    }

    @Override
    public ReturnCardToDeck copy() {
        return this;
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof ReturnCardToDeck other && other.playerId == playerId && other.card.equals(card);
    }

    @Override
    public int hashCode() {
        return 31 * card.hashCode() + playerId + 574241;
    }

    @Override
    public String toString() {
        return "Return " + card + " to the bottom of the deck";
    }

    // the opponent does not see which card was returned
    @Override
    public String getString(AbstractGameState gameState) {
        return "Player " + playerId + " puts a card at the bottom of their deck";
    }

    @Override
    public String getString(AbstractGameState gameState, int perspectivePlayer) {
        return perspectivePlayer == playerId ? toString() : getString(gameState);
    }
}
