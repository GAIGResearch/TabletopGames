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
    List<Vector2D> north = new ArrayList<>();
    List<Vector2D> south = new ArrayList<>();
    List<Vector2D> east = new ArrayList<>();
    List<Vector2D> west = new ArrayList<>();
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
        int mini = 0;
        int minj = 0;
        int maxi = 2;
        int maxj = 2;

        switch (orientation) {
            case horizontal -> { mini = -1; maxi = 3; }
            case vertical -> { minj = -1; maxj = 3; }
        }

        for (int i = mini; i < maxi; i++)
            for (int j = minj; j < maxj; j++) {
                Vector2D newPos = new Vector2D(position.getX() + i, position.getY() + j);
                location.add(newPos);
                switch (orientation) {
                    case horizontal -> {
                        if (j == minj)
                            north.add(newPos);
                        else
                            south.add(newPos);
                    }
                    case vertical -> {
                        if (i == mini)
                            west.add(newPos);
                        else
                            east.add(newPos);
                    }
                }
            }
    }

    public List<Vector2D> getLocation(){
        return location;
    }

    public List<Vector2D> getNorth() {
        return north;
    }

    public List<Vector2D> getEast() {
        return east;
    }

    public List<Vector2D> getSouth() {
        return south;
    }

    public List<Vector2D> getWest() {
        return west;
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
                return start.getY() == finish.getY();
            }
            case vertical -> {
                return start.getX() == finish.getX();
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
        return new Door(position.copy(), componentID, open, unlocked, orientation);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), open, unlocked, orientation, location, north, south, east, west);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Door door && super.equals(o) &&
                open == door.open && unlocked == door.unlocked &&
                orientation == door.orientation && Objects.equals(location, door.location) &&
                Objects.equals(north, door.north) && Objects.equals(south, door.south) &&
                Objects.equals(east, door.east) && Objects.equals(west, door.west);
    }
}
