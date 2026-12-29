package games.splendor.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.splendor.SplendorGameState;
import games.splendor.SplendorPhase;
import games.splendor.SplendorUtils;
import games.splendor.components.Gem;

import java.util.Arrays;

public class ReturnTokens extends AbstractAction {

    // indexed by Gem
    private final int[] gems;
    private final int gold;

    public ReturnTokens(int[] gems, int gold) {
        this.gems = gems.clone();
        this.gold = gold;
    }

    @Override
    public boolean execute(AbstractGameState gs) {
        SplendorGameState state = (SplendorGameState) gs;
        int player = state.getCurrentPlayer();
        if (!isAllowed(state, player))
            throw new IllegalStateException("Player " + player + " cannot " + this);
        state.returnToSupply(player, gems, gold);
        return true;
    }

    private boolean isAllowed(SplendorGameState state, int player) {
        if (state.getGamePhase() != SplendorPhase.RETURN_TOKENS || gold < 0 || gold > state.getGold(player)) return false;
        for (Gem gem : Gem.values())
            if (gems[gem.ordinal()] < 0 || gems[gem.ordinal()] > state.getGems(player, gem)) return false;
        return Arrays.stream(gems).sum() + gold == state.getExcessTokens(player);
    }

    @Override
    public ReturnTokens copy() {
        return this;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ReturnTokens other && gold == other.gold && Arrays.equals(gems, other.gems);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(gems) * 31 + gold + 618337;
    }

    @Override
    public String getString(AbstractGameState gs) {
        return "Return " + SplendorUtils.describe(gems, gold, ((SplendorGameState) gs).getParams().theme::gem);
    }

    @Override
    public String toString() {
        return "Return " + SplendorUtils.describe(gems, gold, Gem::toString);
    }
}
