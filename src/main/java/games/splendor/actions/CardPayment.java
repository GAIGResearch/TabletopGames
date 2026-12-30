package games.splendor.actions;

import core.actions.AbstractAction;
import core.actions.OneShotExtendedAction;
import games.splendor.SplendorGameState;
import games.splendor.SplendorUtils;
import games.splendor.components.Gem;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The player chooses how much gold to pay in place of gems.
 */
public class CardPayment extends OneShotExtendedAction {

    // the payment that uses the least gold, with gems indexed by Gem. These are in equals and hashCode through the name.
    private final int[] gems;
    private final int gold;

    CardPayment(int player, int[] gems, int gold) {
        super("Pay at least " + gold + " gold and at most " + SplendorUtils.describe(gems, 0, Gem::toString), player,
                state -> payments(((SplendorGameState) state).getGold(player) - gold, gems, gold));
        this.gems = gems;
        this.gold = gold;
    }

    private static List<AbstractAction> payments(int spareGold, int[] gems, int gold) {
        List<AbstractAction> actions = new ArrayList<>();
        for (int replaced = 0; replaced <= Math.min(spareGold, Arrays.stream(gems).sum()); replaced++) {
            for (int[] swapped : SplendorUtils.selections(gems, replaced)) {
                int[] payment = gems.clone();
                for (int i = 0; i < payment.length; i++) payment[i] -= swapped[i];
                actions.add(new PayForCard(payment, gold + replaced));
            }
        }
        return actions;
    }

    @Override
    public CardPayment copy() {
        CardPayment copy = new CardPayment(player, gems, gold);
        copy.executed = executed;
        return copy;
    }
}
