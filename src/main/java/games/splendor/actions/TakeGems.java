package games.splendor.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.splendor.SplendorGameState;
import games.splendor.SplendorParameters.GemTaking;
import games.splendor.SplendorUtils;
import games.splendor.components.Gem;

import java.util.Arrays;

public class TakeGems extends AbstractAction {

    // indexed by Gem
    private final int[] amounts;

    public TakeGems(int[] amounts) {
        this.amounts = amounts.clone();
    }

    public int getAmount(Gem gem) {
        return amounts[gem.ordinal()];
    }

    @Override
    public boolean execute(AbstractGameState gs) {
        SplendorGameState state = (SplendorGameState) gs;
        int player = state.getCurrentPlayer();
        if (!isAllowed(state, player))
            throw new IllegalStateException("Player " + player + " cannot " + this);
        for (Gem gem : Gem.values()) state.gainGems(player, gem, getAmount(gem));
        return true;
    }

    private boolean isAllowed(SplendorGameState state, int player) {
        int total = Arrays.stream(amounts).sum();
        for (Gem gem : Gem.values())
            if (getAmount(gem) == state.getParams().sameColourLimit && total == getAmount(gem)
                    && Arrays.stream(amounts).allMatch(amount -> amount >= 0) && state.canTakeSame(player, gem)) return true;
        for (Gem gem : Gem.values())
            if (getAmount(gem) < 0 || getAmount(gem) > state.getTakeMaximum(gem)) return false;
        int most = state.getTakeCount(player);
        return total > 0 && (total == most || state.getParams().gemTaking == GemTaking.UP_TO_LIMIT && total < most);
    }

    @Override
    public TakeGems copy() {
        return this;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof TakeGems other && Arrays.equals(amounts, other.amounts);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(amounts) + 618329;
    }

    @Override
    public String getString(AbstractGameState gs) {
        return "Take " + SplendorUtils.describe(amounts, 0, ((SplendorGameState) gs).getParams().theme::gem);
    }

    @Override
    public String toString() {
        return "Take " + SplendorUtils.describe(amounts, 0, Gem::toString);
    }
}
