package games.descent2e.pcg;

import core.components.BoardNode;

import java.util.*;

public class PCGNode {

    public static Connection[] connections = {Connection.NORTH, Connection.EAST, Connection.SOUTH, Connection.WEST};

    public String name;
    public List<Connection> connects = new ArrayList<>();
    public HashMap<Connection, String> neighbours = new HashMap<>(); // <Connection, Tile>
    int orientation = 0; // Rotate clockwise, 0 = 0°, 1 = 90°, 2 = 180°, 3 = 270°
    int maxConnections = 0;
    int size = 0;
    int width = 0;
    int height = 0;
    int[][] grid = new int[0][0];
    int nodeID = 0;

    public PCGNode(String name) {
        this.name = name;
    }

    public PCGNode(String name, int width, int height) {
        this.name = name;
        this.width = width;
        this.height = height;
        this.grid = new int[height][width];
    }

    public PCGNode(String name, List<Connection> connects, int orientation) {
        this.name = name;
        this.connects.addAll(connects);
        this.orientation = orientation;
    }

    public PCGNode(String name, List<Connection> connects, HashMap<Connection, String> neighbours, int orientation, int maxConnections, int width, int height, int size, int nodeID) {
        this.name = name;
        this.connects.addAll(connects);
        this.orientation = orientation;
        for (Connection c : neighbours.keySet()) {
            this.neighbours.put(c, neighbours.get(c));
        }
        this.maxConnections = maxConnections;
        this.width = width;
        this.height = height;
        this.grid = new int[height][width];
        this.size = size;
        this.nodeID = nodeID;
    }

    public PCGNode(String name, List<Connection> connects, HashMap<Connection, String> neighbours, int orientation, int maxConnections, int width, int height, int size, int[][] grid, int nodeID) {
        this.name = name;
        this.connects.addAll(connects);
        this.orientation = orientation;
        for (Connection c : neighbours.keySet()) {
            this.neighbours.put(c, neighbours.get(c));
        }
        this.maxConnections = maxConnections;
        this.width = width;
        this.height = height;
        this.size = size;
        this.nodeID = nodeID;
        this.grid = new int[height][width];
        for (int i = 0; i < grid.length; i++) {
            System.arraycopy(grid[i], 0, this.grid[i], 0, grid[i].length);
        }
    }

    public void assignGrid(BoardNode[][] original) {
        for (int i = 0; i < original.length; i++) {
            for (int j = 0; j < original[i].length; j++) {
                // -1 for void, 1 for connecting space, 0 for empty space
                switch(original[i][j].getComponentName()) {
                    case "null" -> grid[i][j] = -1;
                    case "open" -> grid[i][j] = 1;
                    default -> grid[i][j] = 0;
                }
            }
        }
    }

    public void assignGrid() {
        if (name.contains("entrance") || name.contains("exit")) {
            grid = new int[][]{
                    {-1, 1, 1, -1},
                    {-1, 0, 0, -1},
                    {-1, 0, 0, -1},
                    {-1, -1, -1, -1}
            };
        } else if (name.contains("endcap")) {
            grid = new int[][]{
                    {-1, 1, 1, -1},
                    {-1, 0, 0, -1},
                    {-1, -1, -1, -1}
            };
        }
    }

    public PCGNode copy() {
        return new PCGNode(name, connects, neighbours, orientation, maxConnections, width, height, size, grid, nodeID);
    }

    public void rotate(int r) {
        int[][] newGrid = null;
        int i;
        int j;

        switch(r % 4) {
            case 1 -> {
                newGrid = new int[width][height];
                for (i = 0; i < height; i++) {
                    for (j = 0; j < width; j++) {
                        newGrid[j][height - 1 - i] = grid[i][j];
                    }
                }
            }
            case 2 -> {
                newGrid = new int[height][width];
                for (i = 0; i < height; i++) {
                    for (j = 0; j < width; j++) {
                        newGrid[height - 1 - i][width - 1 - j] = grid[i][j];
                    }
                }
            }

            case 3 -> {
                newGrid = new int[width][height];
                for (i = 0; i < height; i++) {
                    for (j = 0; j < width; j++) {
                        newGrid[width - 1 - j][i] = grid[i][j];
                    }
                }
            }
        }
        if (newGrid != null)
            grid = newGrid;

        orientation = (orientation + r) % 4;
        if (r % 2 == 1) {
            int temp = height;
            height = width;
            width = temp;
        }
        for (i = 0; i < connects.size(); i++) {
            int id = Arrays.asList(connections).indexOf(connects.get(i));
            if (id > -1)
                connects.set(i, connections[(id + r) % 4]);
        }
    }

    public void addNeighbour(Connection c, String tile) {
        neighbours.put(c, tile);
    }

    public void clearNeighbours() {
        neighbours.clear();
    }

    public boolean equals(Object o) {
        if (o instanceof PCGNode node2) {
            return Objects.equals(node2.name, name) && node2.orientation == orientation && node2.maxConnections == maxConnections &&
                    node2.size == size && node2.nodeID == nodeID &&
                    node2.height == height && node2.width == width && Arrays.deepEquals(node2.grid, grid) &&
                    Objects.equals(node2.connects, connects) && Objects.equals(node2.neighbours, neighbours);
        }
        return false;

    }
}
