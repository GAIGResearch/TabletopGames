package games.descent2e.actions.tokens;

import core.AbstractGameState;
import games.descent2e.DescentGameState;
import games.descent2e.components.Figure;
import games.descent2e.components.tokens.DToken;
import utilities.Vector2D;

import java.util.ArrayList;
import java.util.List;

import static games.descent2e.actions.Triggers.*;

/**
 * If the hero carrying the acolyte ends turn adjacent to 1 or more wounded clergy (villager tokens),
 * choose 1 adjacent wounded clergy to escort
 * TODO: effect does not cost action points and is automatically triggered at the end of the hero's turn
 * TODO: player choice which one to get if multiple options (currently first token found)
 */
public class Escape extends TokenAction<Escape> {

    public Escape() {
        super(-1, ACTION_POINT_SPEND);
    }

    public Escape(int escapeID) {
        super(escapeID, ACTION_POINT_SPEND);
    }

    @Override
    public Escape _copy() {
        return new Escape(tokenID);
    }

    @Override
    public boolean canExecute(DescentGameState dgs) {
        // Can only execute if figure is in the Escape tile
        DToken escape = (DToken) dgs.getComponentById(tokenID);
        int figureIdx = escape.getOwnerId();
        if (figureIdx == dgs.getActingFigure().getComponentID()) {
            Figure f = (Figure) dgs.getComponentById(figureIdx);
            if (f.getAttribute(Figure.Attribute.MovePoints).getValue() < 1)
                return false;
            for (String[] rule : dgs.getCurrentQuest().getRules()) {
                if (rule[1].toUpperCase().contains("ESCAPE")) {
                    if (rule[0].contains("Token")) {
                        String tokenType = rule[0].split(":")[1];
                        if (escape.getTokenType().equals(tokenType)) {
                            String tile = rule[2].split(":")[1];
                            List<Vector2D> tileCoords = new ArrayList<>(dgs.getGridReferences().get(tile).keySet());
                            if (tileCoords.contains(f.getPosition()))
                                return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    @Override
    public String getString(AbstractGameState gameState) {
        return "Escape";
    }

    @Override
    public boolean execute(DescentGameState dgs) {
        Figure f = dgs.getActingFigure();
        f.addActionTaken("Escape");
        f.setOffMap(true);
        for (DToken token : dgs.getTokens()) {
            if (token.getComponentName().equals("Escape")) {
                token.setOwnerId(f.getComponentID());
            }
        }
        return true;
    }
}
