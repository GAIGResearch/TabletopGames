package games.terraformingmars.rules.effects;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import games.terraformingmars.TMGameState;
import games.terraformingmars.actions.TMAction;

import java.util.Objects;

/** Written to JSON with its class name under {@code "class"}, as configurable classes in {@code data/} are. */
@JsonTypeInfo(use = JsonTypeInfo.Id.CLASS, property = "class")
public abstract class Effect {
    public boolean mustBeCurrentPlayer;  // if true, only applies when player is current player
//    public boolean appliesToPlayer;  // if true, applies to the player, otherwise can apply to any TODO
//    public boolean mustApply;  // "up to X" type effects don't have to apply TODO
    public TMAction effectAction;

    @SuppressWarnings("unused") // for JSON
    protected Effect() {
        this(false, null);
    }

    public Effect(boolean mustBeCurrentPlayer, TMAction effectAction) {
        this.mustBeCurrentPlayer = mustBeCurrentPlayer;
        this.effectAction = effectAction;
    }

    public boolean canExecute(TMGameState gameState, TMAction actionTaken, int player) {
        return !mustBeCurrentPlayer || gameState.getCurrentPlayer() == player;
    }

    public void execute(TMGameState gs, TMAction actionTaken, int player) {
        if (canExecute(gs, actionTaken, player)) {
            TMAction action = actionFor(player);
            if (action.canBePlayed(gs))
                action.execute(gs);
        }
    }

    protected TMAction actionFor(int player) {
        // The effect is held in a HashSet, so changing effectAction would change its hash code while it is in the set
        TMAction action = effectAction.copy();
        action.player = player;
        return action;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Effect effect = (Effect) o;
        return mustBeCurrentPlayer == effect.mustBeCurrentPlayer && Objects.equals(effectAction, effect.effectAction);
    }

    @Override
    public int hashCode() {
        return Objects.hash(mustBeCurrentPlayer, effectAction);
    }

    public abstract Effect copy();
    public abstract Effect copySerializable();
}
