package games.descent2e.actions;

import core.AbstractGameState;
import core.components.BoardNode;
import core.components.GridBoard;
import core.properties.PropertyInt;
import games.descent2e.DescentGameState;
import games.descent2e.DescentTypes;
import games.descent2e.actions.monsterfeats.MonsterAbilities;
import games.descent2e.components.Figure;
import games.descent2e.components.Hero;
import games.descent2e.components.Monster;
import games.descent2e.components.tokens.Door;
import utilities.Pair;
import utilities.Utils;
import utilities.Vector2D;

import java.util.List;
import java.util.Objects;

import static core.CoreConstants.playersHash;
import static utilities.Utils.getNeighbourhood;

public class OpenDoor extends DescentAction {

    int doorID;

    public OpenDoor(int doorID) {
        super(Triggers.ACTION_POINT_SPEND);
        this.doorID = doorID;
    }

    @Override
    public String getString(AbstractGameState gameState) {
        return "Open Door";
    }
    @Override
    public String toString() { return "Open Door " + doorID; }

    @Override
    public boolean execute(DescentGameState dgs) {
        Figure f = dgs.getActingFigure();
        f.getNActionsExecuted().increment();
        Door door = (Door) dgs.getComponentById(doorID);
        door.open();
        f.addActionTaken(toString());
        return true;
    }

    @Override
    public DescentAction copy() {
        return new OpenDoor(doorID);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(doorID);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof OpenDoor open && open.doorID == doorID;
    }

    @Override
    public boolean canExecute(DescentGameState dgs) {
        Door door = (Door) dgs.getComponentById(doorID);
        // No point checking if we shouldn't be touching this door at all
        if (!door.isUnlocked())
            return false;
        // And can't open an already open door
        if (door.isOpen())
            return false;
        // Doors need an action to open
        Figure f = dgs.getActingFigure();
        if (f.getNActionsExecuted().isMaximum())
            return false;
        // To open, we need to be adjacent to the door
        List<Vector2D> location = door.getLocation();
        Vector2D position = f.getPosition();
        if (f instanceof Monster m) {
            Pair<Integer, Integer> size = m.getSize();
            if (size.a > 1 || size.b > 1) {
                for (int i = 0; i < size.a; i++) {
                    for (int j = 0; j < size.b; j++) {
                        Vector2D space = new Vector2D(position.getX() + i, position.getY() + j);
                        BoardNode node = dgs.getMasterBoard().getElement(space);
                        if (((PropertyInt) node.getProperty(playersHash)).value == f.getComponentID())
                            if (location.contains(space))
                                return true;
                    }
                }
            }
        }
        return location.contains(position);
    }
}
