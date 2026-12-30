package games.sagaland.gui;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import utilities.JSONUtils;

import java.awt.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Where to draw what is on the board besides its spaces, from the "art" of the board's file. It is in the coordinates
 * of the spaces.
 */
class BoardArt {

    final int width, height;
    final Rectangle castle, courtyard;
    final Point dice;
    final List<Point> river, houses;
    // by the name of the space
    final Map<String, Point> trees = new HashMap<>();

    BoardArt(String fileName) {
        JSONObject art = (JSONObject) JSONUtils.loadJSONFile(fileName).get("art");
        Point size = point(art.get("size"));
        width = size.x;
        height = size.y;
        castle = rectangle(art.get("castle"));
        courtyard = rectangle(art.get("courtyard"));
        dice = point(art.get("dice"));
        river = points(art.get("river"));
        houses = points(art.get("houses"));
        JSONObject treePositions = (JSONObject) art.get("trees");
        for (Object name : treePositions.keySet())
            trees.put((String) name, point(treePositions.get(name)));
    }

    private static int number(Object array, int i) {
        return ((Long) ((JSONArray) array).get(i)).intValue();
    }

    private static Point point(Object array) {
        return new Point(number(array, 0), number(array, 1));
    }

    private static Rectangle rectangle(Object array) {
        return new Rectangle(number(array, 0), number(array, 1), number(array, 2), number(array, 3));
    }

    private static List<Point> points(Object array) {
        List<Point> points = new ArrayList<>();
        for (Object o : (JSONArray) array)
            points.add(point(o));
        return points;
    }
}
