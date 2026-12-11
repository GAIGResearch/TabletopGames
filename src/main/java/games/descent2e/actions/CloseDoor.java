package games.descent2e.actions;

import core.AbstractGameState;
import core.components.BoardNode;
import core.properties.PropertyInt;
import games.descent2e.DescentGameState;
import games.descent2e.components.Figure;
import games.descent2e.components.Monster;
import games.descent2e.components.tokens.Door;
import utilities.Pair;
import utilities.Vector2D;

import java.util.List;
import java.util.Objects;

import static core.CoreConstants.playersHash;

public class CloseDoor extends DescentAction {

    int doorID;

    public CloseDoor(int doorID) {
        super(Triggers.ACTION_POINT_SPEND);
        this.doorID = doorID;
    }

    @Override
    public String getString(AbstractGameState gameState) {
        return "Close Door";
    }
    @Override
    public String toString() { return "Close Door " + doorID; }

    @Override
    public boolean execute(DescentGameState dgs) {
        Figure f = dgs.getActingFigure();
        f.getNActionsExecuted().increment();
        Door door = (Door) dgs.getComponentById(doorID);
        door.close();
        f.addActionTaken(toString());
        return true;
    }

    @Override
    public DescentAction copy() {
        return new CloseDoor(doorID);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(doorID);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof CloseDoor close && close.doorID == doorID;
    }

    @Override
    public boolean canExecute(DescentGameState dgs) {
        Door door = (Door) dgs.getComponentById(doorID);
        // No point checking if we shouldn't be touching this door at all
        if (!door.isUnlocked())
            return false;
        // And can't close an already closed door
        if (!door.isOpen())
            return false;
        // Doors need an action to close
        Figure f = dgs.getActingFigure();
        if (f.getNActionsExecuted().isMaximum())
            return false;
        // To close, we need to be adjacent to the door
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
