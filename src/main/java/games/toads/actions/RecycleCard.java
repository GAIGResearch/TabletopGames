package games.toads.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.toads.ToadGameState;
import games.toads.components.ToadCard;

import java.util.Objects;

public class RecycleCard extends AbstractAction {

    // the player choosing may not be the turn owner, as both players choose at once
    public final int playerId;
    public final ToadCard discardedCard; // null to recycle nothing

    public RecycleCard(int playerId, ToadCard discardedCard) {
        this.playerId = playerId;
        this.discardedCard = discardedCard;
    }

    @Override
    public boolean execute(AbstractGameState gs) {
        ToadGameState state = (ToadGameState) gs;
        state.chooseCardForBottomOfDeck(playerId, discardedCard);
        if (discardedCard != null)
            state.getPlayerHand(playerId).add(state.getPlayerDeck(playerId).draw());
        return true;
    }

    @Override
    public AbstractAction copy() {
        return this; // immutable
    }

    @Override
    public boolean equals(Object obj) {
        if (obj instanceof RecycleCard rc) {
            return playerId == rc.playerId && Objects.equals(discardedCard, rc.discardedCard);
        }
        return false;
    }

    @Override
    public int hashCode() {
        return Objects.hash(playerId, discardedCard) + 91;
    }

    @Override
    public String toString() {
        if (discardedCard == null)
            return "Recycle nothing";
        return "Recycle " + discardedCard;
    }

    // the opponent does not see which card was recycled
    @Override
    public String getString(AbstractGameState gameState) {
        return discardedCard == null ? toString() : "Player " + playerId + " puts a card at the bottom of their deck and draws";
    }

    @Override
    public String getString(AbstractGameState gameState, int perspectivePlayer) {
        return perspectivePlayer == playerId ? toString() : getString(gameState);
    }
}
