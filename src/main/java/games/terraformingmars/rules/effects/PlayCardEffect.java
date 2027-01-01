package games.terraformingmars.rules.effects;

import games.terraformingmars.TMGameState;
import games.terraformingmars.TMTypes;
import games.terraformingmars.actions.PayForAction;
import games.terraformingmars.actions.PlayCard;
import games.terraformingmars.actions.TMAction;
import games.terraformingmars.components.TMCard;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Objects;

public class PlayCardEffect extends Effect {
    public HashSet<TMTypes.Tag> tagsOnCard;

    @SuppressWarnings("unused") // for JSON
    private PlayCardEffect() {
        this(false, null, null);
    }

    public PlayCardEffect(boolean mustBeCurrentPlayer, TMAction effectAction, HashSet<TMTypes.Tag> tags) {
        super(mustBeCurrentPlayer, effectAction);
        this.tagsOnCard = tags;
    }

    public void execute(TMGameState gs, TMAction actionTaken, int player) {
        if (canExecute(gs, actionTaken, player)) {
            PlayCard action = (PlayCard) ((PayForAction)actionTaken).action;
            TMAction toExecute = actionFor(player);
            if (toExecute.getCardID() == -1) {
                /* Effect based on card played, e.g. add resource to that card */
                toExecute.setCardID(action.getPlayCardID());
            }
            // Effects are optional, and simply do not apply if they cannot be played (e.g. discard a card with an empty hand)
            if (toExecute.canBePlayed(gs))
                toExecute.execute(gs);  // TODO execute multiple times
        }
    }

    @Override
    public boolean equals(Object o) {
        return super.equals(o) && Objects.equals(tagsOnCard, ((PlayCardEffect) o).tagsOnCard);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), tagsOnCard);
    }

    @Override
    public Effect copy() {
        return new PlayCardEffect(mustBeCurrentPlayer, (effectAction != null? effectAction.copy() : null), new LinkedHashSet<>(tagsOnCard));
    }

    @Override
    public Effect copySerializable() {
        return new PlayCardEffect(mustBeCurrentPlayer, (effectAction != null? effectAction.copySerializable() : null), (tagsOnCard != null && tagsOnCard.size() > 0 ? new LinkedHashSet<>(tagsOnCard) : null));
    }

    @Override
    public boolean canExecute(TMGameState gameState, TMAction actionTaken, int player) {
        // PlayCard is always wrapped in PayForAction
        if (!(actionTaken instanceof PayForAction) || !super.canExecute(gameState, actionTaken, player)) return false;
        PayForAction aa = (PayForAction) actionTaken;
        if (!(aa.action instanceof PlayCard)) return false;
        PlayCard action = (PlayCard) aa.action;
        TMCard card = (TMCard) gameState.getComponentById(action.getPlayCardID());
        for (TMTypes.Tag t: card.tags) {
            if (tagsOnCard.contains(t)) {
                return true;
            }
        }
        return false;
    }
}
