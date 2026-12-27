package games.renaissance.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.renaissance.RenaissanceGameState;
import games.renaissance.RenaissanceParameters;
import games.renaissance.components.Material;

public class ExchangeMaterials extends AbstractAction {

    public final Material give, receive;

    public ExchangeMaterials(Material give, Material receive) {
        this.give = give;
        this.receive = receive;
    }

    @Override
    public boolean execute(AbstractGameState gs) {
        RenaissanceGameState state = (RenaissanceGameState) gs;
        int player = state.getCurrentPlayer();
        if (!state.canExchange(player, give, receive))
            throw new IllegalStateException("Player " + player + " cannot exchange " + give + " for " + receive);
        state.gainMaterial(player, give, -state.getParams().exchangeCost);
        state.gainMaterial(player, receive, state.getParams().exchangeGain);
        return true;
    }

    @Override
    public ExchangeMaterials copy() {
        return this;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ExchangeMaterials other && give == other.give && receive == other.receive;
    }

    @Override
    public int hashCode() {
        return give.ordinal() * 31 + receive.ordinal() + 618323;
    }

    @Override
    public String getString(AbstractGameState gs) {
        RenaissanceParameters params = ((RenaissanceGameState) gs).getParams();
        return "Exchange " + params.exchangeCost + " " + params.theme.material(give)
                + " for " + params.exchangeGain + " " + params.theme.material(receive);
    }

    @Override
    public String toString() {
        return "Exchange " + give + " for " + receive;
    }
}
