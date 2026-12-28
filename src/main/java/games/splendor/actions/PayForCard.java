package games.splendor.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.splendor.SplendorGameState;
import games.splendor.SplendorUtils;
import games.splendor.components.Gem;

import java.util.Arrays;

public class PayForCard extends AbstractAction {

    // indexed by Gem
    private final int[] gems;
    private final int gold;

    public PayForCard(int[] gems, int gold) {
        this.gems = gems.clone();
        this.gold = gold;
    }

    @Override
    public boolean execute(AbstractGameState gs) {
        SplendorGameState state = (SplendorGameState) gs;
        int player = state.getCurrentPlayer();
        if (!(state.currentActionInProgress() instanceof CardPayment payment)
                || !payment._computeAvailableActions(state).contains(this))
            throw new IllegalStateException("Player " + player + " cannot " + this);
        state.returnToSupply(player, gems, gold);
        return true;
    }

    @Override
    public PayForCard copy() {
        return this;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof PayForCard other && gold == other.gold && Arrays.equals(gems, other.gems);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(gems) * 31 + gold + 618341;
    }

    @Override
    public String getString(AbstractGameState gs) {
        return "Pay " + SplendorUtils.describe(gems, gold, ((SplendorGameState) gs).getParams().theme::gem);
    }

    @Override
    public String toString() {
        return "Pay " + SplendorUtils.describe(gems, gold, Gem::toString);
    }
}
