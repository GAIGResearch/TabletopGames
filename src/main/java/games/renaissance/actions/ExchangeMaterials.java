package games.renaissance.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.renaissance.RenaissanceGameState;
import games.renaissance.components.Material;

import java.util.Objects;

public class ExchangeMaterials extends AbstractAction {
    public final Material give, receive;

    public ExchangeMaterials(Material give, Material receive) {
        this.give = Objects.requireNonNull(give);
        this.receive = Objects.requireNonNull(receive);
    }

    @Override public boolean execute(AbstractGameState gs) {
        RenaissanceGameState state = (RenaissanceGameState) gs;
        int player = state.getCurrentPlayer();
        if (!state.canExchange(player, give, receive)) throw new IllegalArgumentException("Illegal exchange");
        state.transferMaterial(player, give, -state.getParams().exchangeCost);
        state.transferMaterial(player, receive, state.getParams().exchangeGain);
        return true;
    }

    @Override public ExchangeMaterials copy() { return new ExchangeMaterials(give, receive); }
    @Override public boolean equals(Object o) { return o instanceof ExchangeMaterials other && give == other.give && receive == other.receive; }
    @Override public int hashCode() { return Objects.hash(give, receive); }
    @Override public String getString(AbstractGameState gs) {
        RenaissanceGameState state = (RenaissanceGameState) gs;
        return "Exchange " + state.getParams().exchangeCost + " " + state.getParams().theme.material(give) + " for " + state.getParams().exchangeGain + " " + state.getParams().theme.material(receive);
    }
    @Override public String toString() { return "Exchange " + give + " for " + receive; }
}
