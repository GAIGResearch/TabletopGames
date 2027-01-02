package games.terraformingmars.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import core.components.Counter;
import games.terraformingmars.TMGameState;
import games.terraformingmars.TMTypes;
import games.terraformingmars.components.TMCard;
import games.terraformingmars.rules.requirements.PlayableActionRequirement;
import games.terraformingmars.rules.requirements.Requirement;

import java.util.*;

// Wrapper class for actions that need to be paid with resources before execution
public class PayForAction extends TMAction implements TMExtendedSequence {
    public TMAction action;

    int costPaid;
    int stage;
    TMTypes.Resource[] resourcesToPayWith;

    public PayForAction() { super(); } // This is needed for JSON Deserializer

    public PayForAction(int player, TMAction action) {
        super(action.actionType, player, true);
        this.action = action;
        this.setActionCost(action.getCostResource(), Math.abs(action.getCost()), action.getPlayCardID());
        this.requirements.add(new PlayableActionRequirement(action));
    }

    @Override
    public boolean canBePlayed(TMGameState gs) {
        // The cost and the action's own requirements can each be met and yet compete for the same resources (e.g. Helion
        // paying with heat that the card itself then needs), so there must also be a way to pay that leaves enough
        return super.canBePlayed(gs) && canCompletePayment(gs, payableResources(gs), 0, discountedCost(gs));
    }

    private int discountedCost(TMGameState gs) {
        int cost = getCost();
        if (getPlayCardID() > -1) {
            cost -= gs.discountCardCost((TMCard) gs.getComponentById(getPlayCardID()), player);
        }
        return cost - gs.discountActionTypeCost(action, player);
    }

    private TMTypes.Resource[] payableResources(TMGameState gs) {
        TMCard card = (TMCard) gs.getComponentById(getPlayCardID());
        HashSet<TMTypes.Resource> resources = gs.canPlayerTransform(player, card, null, getCostResource());
        resources.add(getCostResource());  // Can always pay with itself
        return resources.toArray(new TMTypes.Resource[0]);
    }

    @Override
    public boolean _execute(TMGameState gs) {
        // if only one option to pay left, just do it, don't ask again

        // Do extended sequence
        // Pay for card with resources until all paid
        // Second: execute action

        int cost = discountedCost(gs);
        setCost(cost);

        resourcesToPayWith = payableResources(gs);
        stage = 0;
        costPaid = 0;

        if (cost <= 0) {
            // Discounts cover the whole cost, so there is nothing to pay: just execute the action
            setCost(0);
            this.action.player = player;
            this.action.requirements.remove(this.action.costRequirement);
            boolean s = this.action.execute(gs);
            stage = resourcesToPayWith.length;
            return s;
        }

        if (stage == resourcesToPayWith.length-1) {
            List<AbstractAction> actions = _computeAvailableActions(gs);
            if (actions.size() == 1) {
                // If only 1 option, just do it
                TMAction a = (TMAction) actions.get(0);
                boolean s1 = a.execute(gs);
                this.action.player = player;
                this.action.requirements.remove(this.action.costRequirement);  // No need to check this for playing it
                boolean s2 = this.action.execute(gs);
                stage = resourcesToPayWith.length;
                return s1 && s2;
            } else {
                gs.setActionInProgress(this);
                return true;
            }
        } else {
            gs.setActionInProgress(this);
            return true;
        }
    }

    @Override
    public List<AbstractAction> _computeAvailableActions(AbstractGameState state) {
        TMGameState gs = (TMGameState) state;
        ArrayList<AbstractAction> actions = new ArrayList<>();

        if (stage >= resourcesToPayWith.length) {
            // Shouldn't happen
            actions.add(action);
            return actions;
        }

        TMTypes.Resource res = resourcesToPayWith[stage];
        int owed = getCost() - costPaid;
        int max = maxPayment(gs, res, owed);
        for (int i = minPayment(gs, resourcesToPayWith, stage, owed); i <= max; i++) {
            if (canCompletePaymentAfter(gs, resourcesToPayWith, stage, owed, i))
                actions.add(new ModifyPlayerResource(player, -i, res, false));
        }
        if (actions.isEmpty())
            throw new AssertionError("No way to " + this + " that leaves it playable");
        return actions;
    }

    /**
     * @return the least that must be spent of the resource at this stage, for the later ones to cover the rest
     */
    private int minPayment(TMGameState gs, TMTypes.Resource[] resources, int stage, int owed) {
        HashSet<TMTypes.Resource> resourcesRemaining = new LinkedHashSet<>(Arrays.asList(resources).subList(stage + 1, resources.length));
        TMCard card = (TMCard) gs.getComponentById(getPlayCardID());
        int sum = gs.playerResourceSum(player, card, resourcesRemaining, getCostResource(), false);
        return Math.max(0, (int) Math.ceil((owed - sum) / gs.getResourceMapRate(resources[stage], getCostResource())));
    }

    private int maxPayment(TMGameState gs, TMTypes.Resource res, int owed) {
        return Math.min(gs.getPlayerResources()[player].get(res).getValue(),
                (int) Math.ceil(owed / gs.getResourceMapRate(res, getCostResource())));
    }

    /**
     * @return true if the amount owed can be paid with the resources from this stage on, leaving the action playable
     */
    private boolean canCompletePayment(TMGameState gs, TMTypes.Resource[] resources, int stage, int owed) {
        if (owed <= 0) return actionPlayableOncePaid(gs);
        if (stage == resources.length) return false;
        int max = maxPayment(gs, resources[stage], owed);
        for (int i = minPayment(gs, resources, stage, owed); i <= max; i++) {
            if (canCompletePaymentAfter(gs, resources, stage, owed, i)) return true;
        }
        return false;
    }

    private boolean canCompletePaymentAfter(TMGameState gs, TMTypes.Resource[] resources, int stage, int owed, int amount) {
        int paid = (int) (amount * gs.getResourceMapRate(resources[stage], getCostResource()));
        Counter counter = gs.getPlayerResources()[player].get(resources[stage]);
        int before = counter.getValue();
        counter.setValue(before - amount);
        boolean canComplete = canCompletePayment(gs, resources, stage + 1, owed - paid);
        counter.setValue(before);
        return canComplete;
    }

    private boolean actionPlayableOncePaid(TMGameState gs) {
        if (action.requirements == null) return true;
        for (Requirement<TMGameState> r : action.requirements) {
            if (!r.equals(action.costRequirement) && !r.testCondition(gs)) return false;
        }
        return true;
    }

    @Override
    public int getCurrentPlayer(AbstractGameState state) {
        return player;
    }

    @Override
    public void _afterAction(AbstractGameState state, AbstractAction action) {
        if (executionComplete(state)) throw unexpectedAction(action);
        if (!(action instanceof ModifyPlayerResource)) throw unexpectedAction(action);
        TMGameState gs = (TMGameState) state;
        TMTypes.Resource res = resourcesToPayWith[stage];
        costPaid += Math.abs(((ModifyPlayerResource)action).change) * gs.getResourceMapRate(res, getCostResource());
        stage++;
        if (costPaid >= getCost()) {
            // Action paid for, execute
            this.action.player = player;
            this.action.requirements.remove(this.action.costRequirement);
            this.action.execute(state);
            stage = resourcesToPayWith.length;
        }
    }

    @Override
    public boolean executionComplete(AbstractGameState state) {
        return stage == resourcesToPayWith.length || costPaid == getCost();
    }

    @Override
    public PayForAction _copy() {
        PayForAction copy = new PayForAction(player, action.copy());
        copy.costPaid = costPaid;
        copy.stage = stage;
        if (resourcesToPayWith != null) {
            copy.resourcesToPayWith = resourcesToPayWith.clone();
        }
        return copy;
    }

    @Override
    public PayForAction copy() {
        PayForAction copy = (PayForAction) super.copy();
        // the requirement must check the copy's own action (which _execute changes), not a separate copy of it
        copy.requirements.removeIf(r -> r instanceof PlayableActionRequirement);
        copy.requirements.add(new PlayableActionRequirement(copy.action));
        return copy;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PayForAction)) return false;
        if (!super.equals(o)) return false;
        PayForAction that = (PayForAction) o;
        return costPaid == that.costPaid && stage == that.stage && Objects.equals(action, that.action) && Arrays.equals(resourcesToPayWith, that.resourcesToPayWith);
    }

    @Override
    public int hashCode() {
        int result = Objects.hash(super.hashCode(), action, costPaid, stage);
        result = 31 * result + Arrays.hashCode(resourcesToPayWith);
        return result;
    }

    @Override
    public String toString() {
        return "Pay " + getCost() + " " + getCostResource() + " for " + action.toString();
    }

    @Override
    public String getString(AbstractGameState gameState) {
        return "Pay " + getCost() + " " + getCostResource() + " for " + action.getString(gameState);
    }
}
