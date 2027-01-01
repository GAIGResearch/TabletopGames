package games.terraformingmars.actions;

import core.AbstractGameState;
import games.terraformingmars.TMGameState;

import java.util.Objects;

/**
 * Records a player's choice of corporation, or whether to buy a project card in the research phase.
 * The choice is not executed, as it is hidden until all players have chosen.
 */
public class ChooseCard extends TMAction {

    public TMAction choice;

    public ChooseCard() { super(); } // This is needed for JSON Deserializer

    public ChooseCard(int player, TMAction choice) {
        super(player, true);
        this.choice = choice;
    }

    @Override
    public boolean _execute(TMGameState gs) {
        // copied, as executing the choice may change it
        gs.setPlayerChoice(player, choice.copy());
        return true;
    }

    @Override
    public ChooseCard _copy() {
        return new ChooseCard(player, choice.copy());
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ChooseCard that && super.equals(o) && Objects.equals(choice, that.choice);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), choice);
    }

    @Override
    public String getString(AbstractGameState gameState) {
        return choice.getString(gameState);
    }

    @Override
    public String toString() {
        return "Choose: " + choice;
    }
}
