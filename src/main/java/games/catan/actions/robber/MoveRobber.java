package games.catan.actions.robber;

import core.AbstractGameState;
import core.actions.AbstractAction;
import core.actions.ActionSpace;
import core.components.grid.HexCoord;
import core.interfaces.IExtendedSequence;
import games.catan.CatanGameState;
import games.catan.components.Building;
import games.catan.components.CatanTile;

import java.util.*;

import static core.CoreConstants.DefaultGamePhase.Main;

public class MoveRobber extends AbstractAction implements IExtendedSequence {
    public final HexCoord hex;
    public final int player;

    boolean executed;

    public MoveRobber(HexCoord hex, int player){
        this.hex = hex;
        this.player = player;
    }
    @Override
    public boolean execute(AbstractGameState gs) {
        CatanGameState cgs = (CatanGameState) gs;
        CatanTile robberTile = cgs.getRobber();
        if(gs.getCoreGameParameters().verbose){
            System.out.println("moving robber from " + robberTile.toString() + " to " + cgs.getTile(hex).toString());
        }

        cgs.setRobber(hex);

        if (_computeAvailableActions(gs).size() > 0) {
            // it may be that we have nobody to steal from, don't even try
            gs.setActionInProgress(this);
        } else {
            executed = true;
        }
        return true;
    }

    @Override
    public List<AbstractAction> _computeAvailableActions(AbstractGameState state) {
        return _computeAvailableActions(state, state.getCoreGameParameters().actionSpace);
    }

    @Override
    public List<AbstractAction> _computeAvailableActions(AbstractGameState state, ActionSpace actionSpace) {
        List<AbstractAction> actions = new ArrayList<>();
        CatanGameState gs = (CatanGameState) state;
        CatanTile tile = gs.getTile(hex);
        Set<Integer> targets = new LinkedHashSet<>();
        Building[] settlements = gs.getBuildings(tile);
        for (Building settlement : settlements) {
            if (settlement.getOwnerId() != -1 && settlement.getOwnerId() != gs.getCurrentPlayer()) {
                targets.add(settlement.getOwnerId());
            }
        }
        for (int target : targets) {
            actions.add(new StealResource(player, target));
        }
        return actions;
    }

    @Override
    public int getCurrentPlayer(AbstractGameState state) {
        return player;
    }

    @Override
    public void _afterAction(AbstractGameState state, AbstractAction action) {
        executed = true;
        state.setGamePhase(Main);  // If there were no targets to steal from, then this is not set in StealResource action, need it to stop looping
    }

    @Override
    public boolean executionComplete(AbstractGameState state) {
        return executed;
    }

    @Override
    public MoveRobber copy() {
        MoveRobber mr = new MoveRobber(hex, player);
        mr.executed = executed;
        return mr;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        // exact class: subclasses also steal or use up a knight card
        if (o == null || o.getClass() != getClass()) return false;
        MoveRobber that = (MoveRobber) o;
        return hex.equals(that.hex) && player == that.player && executed == that.executed;
    }

    @Override
    public int hashCode() {
        return Objects.hash(hex, player, executed);
    }

    @Override
    public String toString() {
        return "p" + player + " moves robber to " + hex;
    }
    @Override
    public String getString(AbstractGameState gameState) {
        return toString();
    }
}
