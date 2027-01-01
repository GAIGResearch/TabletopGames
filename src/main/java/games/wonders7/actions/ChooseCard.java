package games.wonders7.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.wonders7.Wonders7GameState;

import java.util.Objects;

public class ChooseCard extends AbstractAction {

    // the player choosing may not be the turn owner, as all players choose at once
    public final int player;
    // actionChosen must be immutable for this to work!
    // (All 7-Wonders actions are as of 30-Oct-23)
    public final AbstractAction actionChosen;

    public ChooseCard(int player, AbstractAction actionChosen) {
        this.player = player;
        this.actionChosen = actionChosen;
    }

    @Override
    public boolean execute(AbstractGameState gs) {
        Wonders7GameState wgs = (Wonders7GameState) gs;
        wgs.setTurnAction(player, actionChosen); // PLAYER CHOOSES ACTION
        return true;
    }

    @Override
    public AbstractAction copy() {
        return this;
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof ChooseCard other && other.player == player && other.actionChosen.equals(actionChosen);
    }

    @Override
    public int hashCode() {
        return Objects.hash(player, actionChosen) + 373;
    }


    @Override
    public String toString() {
        return "Chooses action " + actionChosen.toString();
    }
    @Override
    public String getString(AbstractGameState gameState) {
        return toString();
    }
}
