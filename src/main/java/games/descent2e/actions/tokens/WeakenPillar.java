package games.descent2e.actions.tokens;

import core.AbstractGameState;
import games.descent2e.DescentGameState;
import games.descent2e.DescentHelper;
import games.descent2e.components.Figure;
import games.descent2e.components.Monster;
import games.descent2e.components.tokens.DToken;
import utilities.Vector2D;

import java.util.ArrayList;
import java.util.List;

import static games.descent2e.actions.Triggers.ACTION_POINT_SPEND;
import static games.descent2e.actions.Triggers.END_TURN;

/**
 * Allows the Overlord to damage one Pillar on the map at the end of their turn
 */
public class WeakenPillar extends TokenAction<WeakenPillar> {

    public WeakenPillar() {
        super(-1, END_TURN);
    }

    public WeakenPillar(int escapeID) {
        super(escapeID, END_TURN);
    }

    @Override
    public WeakenPillar _copy() {
        return new WeakenPillar(tokenID);
    }

    @Override
    public boolean canExecute(DescentGameState dgs) {
        Figure f = dgs.getActingFigure();
        // Cannot be the last action we took
        if (f.getActionsTaken().isEmpty())
            return false;
        if (f.getActionsTaken().get(f.getActionsTaken().size()-1).contains("Weaken Pillar"))
            return false;
        // And must be the last Overlord monster
        List<Monster> monsters = dgs.getAllMonsters();
        if (!monsters.get(monsters.size()-1).equals(f))
            return false;

        DToken token = (DToken) dgs.getComponentById(tokenID);
        if (token.getPosition() == null)
            return false;
        for (Figure pillar : dgs.getOtherFigures()) {
            if (token.getPosition().equals(pillar.getPosition()))
                return !pillar.getAttribute(Figure.Attribute.Health).isMinimum();
        }
        return false;
    }

    @Override
    public String getString(AbstractGameState gameState) {
        return "Weaken Pillar at " + ((DToken) gameState.getComponentById(tokenID)).getPosition();
    }

    @Override
    public String toString() {
        return "Weaken Pillar " + tokenID;
    }

    @Override
    public boolean execute(DescentGameState dgs) {
        Figure f = dgs.getActingFigure();
        f.addActionTaken(getString(dgs));
        DToken token = (DToken) dgs.getComponentById(tokenID);
        for (Figure pillar : dgs.getOtherFigures()) {
            if (token.getPosition().equals(pillar.getPosition())) {
                DescentHelper.forcedFatigue(dgs, pillar, "Overlord End Turn");
                return true;
            }
        }
        return false;
    }
}
