package games.terraformingmars.rules.effects;

import games.terraformingmars.TMGameState;
import games.terraformingmars.TMTypes;
import games.terraformingmars.actions.PayForAction;
import games.terraformingmars.actions.PlaceTile;
import games.terraformingmars.actions.TMAction;
import games.terraformingmars.components.TMMapTile;

import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Objects;

public class PlaceTileEffect extends Effect {
    public TMTypes.Tile tile;
    public TMTypes.Resource[] resourceTypeGained;
    public boolean onMars; // tile must've been placed on mars

    @SuppressWarnings("unused") // for JSON
    private PlaceTileEffect() {
        this(false, null, false, null, null);
    }

    public PlaceTileEffect(boolean mustBeCurrentPlayer, TMAction effectAction, boolean onMars, TMTypes.Tile tile, TMTypes.Resource[] resourceGained) {
        super(mustBeCurrentPlayer, effectAction);
        this.onMars = onMars;
        this.tile = tile;
        this.resourceTypeGained = resourceGained;
    }

    @Override
    public boolean canExecute(TMGameState gameState, TMAction actionTaken, int player) {
        if (!(actionTaken instanceof PlaceTile) &&
                !(actionTaken instanceof PayForAction && (((PayForAction) actionTaken).action instanceof PlaceTile))
                || !super.canExecute(gameState, actionTaken, player)) return false;

        PlaceTile action;
        if (actionTaken instanceof PayForAction) action = (PlaceTile) ((PayForAction) actionTaken).action;
        else action = (PlaceTile) actionTaken;

        // Only triggered by the actual placement, not by the action requesting that a tile be placed (whose location
        // is then chosen in a separate decision)
        if (action.mapTileID == -1) return false;

        boolean marsCondition = !onMars || action.onMars;
        boolean tileCondition = tile == null || action.tile == tile;

        HashSet<TMTypes.Resource> gained = new LinkedHashSet<>();
        if (action.mapTileID != -1 && action.onMars) {
            TMMapTile mt = gameState.getMapTile(action.mapTileID);
            gained.addAll(Arrays.asList(mt.getResources()));
        }
        boolean resourceTypeCondition = resourceTypeGained == null;
        if (resourceTypeGained != null) {
            for (TMTypes.Resource r: resourceTypeGained) {
                if (gained.contains(r))  {
                    resourceTypeCondition = true;
                    break;
                }
            }
        }
        return marsCondition && tileCondition && resourceTypeCondition;
    }

    @Override
    public boolean equals(Object o) {
        if (!super.equals(o)) return false;
        PlaceTileEffect that = (PlaceTileEffect) o;
        return onMars == that.onMars && tile == that.tile && Arrays.equals(resourceTypeGained, that.resourceTypeGained);
    }

    @Override
    public int hashCode() {
        return 31 * Objects.hash(super.hashCode(), onMars, tile) + Arrays.hashCode(resourceTypeGained);
    }

    @Override
    public Effect copy() {
        PlaceTileEffect ef = new PlaceTileEffect(mustBeCurrentPlayer, effectAction.copy(), onMars, tile, resourceTypeGained);
        if (resourceTypeGained != null) {
            ef.resourceTypeGained = resourceTypeGained.clone();
        }
        return ef;
    }

    @Override
    public Effect copySerializable() {
        PlaceTileEffect ef = new PlaceTileEffect(mustBeCurrentPlayer, effectAction.copySerializable(), onMars, tile, resourceTypeGained);
        if (resourceTypeGained != null && resourceTypeGained.length > 0) {
            ef.resourceTypeGained = resourceTypeGained.clone();
        }
        return ef;
    }
}
