package games.splendor.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.splendor.SplendorGameState;
import games.splendor.SplendorParameters;
import games.splendor.components.Gem;

public class ExchangeGems extends AbstractAction {

    public final Gem give, receive;

    public ExchangeGems(Gem give, Gem receive) {
        this.give = give;
        this.receive = receive;
    }

    @Override
    public boolean execute(AbstractGameState gs) {
        SplendorGameState state = (SplendorGameState) gs;
        int player = state.getCurrentPlayer();
        if (!state.canExchange(player, give, receive))
            throw new IllegalStateException("Player " + player + " cannot exchange " + give + " for " + receive);
        state.gainGems(player, give, -state.getParams().exchangeCost);
        state.gainGems(player, receive, state.getParams().exchangeGain);
        return true;
    }

    @Override
    public ExchangeGems copy() {
        return this;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ExchangeGems other && give == other.give && receive == other.receive;
    }

    @Override
    public int hashCode() {
        return give.ordinal() * 31 + receive.ordinal() + 618323;
    }

    @Override
    public String getString(AbstractGameState gs) {
        SplendorParameters params = ((SplendorGameState) gs).getParams();
        return "Exchange " + params.exchangeCost + " " + params.theme.gem(give)
                + " for " + params.exchangeGain + " " + params.theme.gem(receive);
    }

    @Override
    public String toString() {
        return "Exchange " + give + " for " + receive;
    }
}
