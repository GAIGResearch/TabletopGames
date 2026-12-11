package games.descent2e.components.tokens;

import games.descent2e.DescentTypes;
import utilities.Pair;
import utilities.Vector2D;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Door extends DToken {

    public enum Orientation {
        horizontal,
        vertical;
    }

    List<Vector2D> location = new ArrayList<>();
    boolean open = false;
    boolean unlocked = true;
    Orientation orientation = Orientation.horizontal;

    public Door(Vector2D position, boolean open, boolean unlocked, String orientation) {
        super(DescentTypes.DescentToken.Door, position);
        this.open = open;
        this.unlocked = unlocked;
        this.orientation = Orientation.valueOf(orientation.toLowerCase());
        setLocation(position);
    }

    public Door(Vector2D position, int componentID, boolean open, boolean unlocked, Orientation orientation) {
        super(DescentTypes.DescentToken.Door, position, componentID);
        this.open = open;
        this.unlocked = unlocked;
        this.orientation = orientation;
        setLocation(position);
    }

    public void setLocation(Vector2D position) {
        for (int i = 0; i < 2; i++)
            for (int j = 0; j < 2; j++)
                location.add(new Vector2D(position.getX()+i, position.getY()+j));
    }

    public List<Vector2D> getLocation(){
        return location;
    }

    public Orientation getOrientation(){
        return orientation;
    }

    public boolean isUnlocked() {
        return unlocked;
    }

    public void unlock() {
        unlocked = true;
    }

    public void lock() {
        unlocked = false;
    }

    public boolean isOpen() {
        return open;
    }

    public void open() {
        open = true;
    }

    public void close() {
        open = false;
    }

    public boolean canTraverse (Vector2D start, Vector2D finish) {
        if (open)
            return true;

        switch (orientation) {
            case horizontal -> {
                return start.getX() == finish.getX();
            }
            case vertical -> {
                return start.getY() == finish.getY();
            }
        }

        return false;
    }

    public String getImgPath(){
        String img = unlocked ? "door" : "locked_door";
        switch(orientation) {
            case horizontal -> img += "_h";
            case vertical -> img += "_v";
        }
        img += open ? "_open.png" : ".png";
        return "tokens/" + img;
    }

    @Override
    public Door copy() {
        Door copy = new Door(position.copy(), componentID, open, unlocked, orientation);
        copy.location = List.copyOf(location);
        return copy;
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), location, open, unlocked, orientation);
    }
}
