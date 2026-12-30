package games.railwayrivals;

import core.components.grid.HexCoord;
import games.railwayrivals.components.Ferry;
import games.railwayrivals.components.Side;
import games.railwayrivals.components.Town;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import utilities.JSONUtils;

import java.util.*;

/**
 * The hexes, towns, rivers and destinations of a map, loaded from RailwayRivalsParameters.mapFile. Immutable, and shared
 * by all states.
 * <p>
 * The hexes with any land are numbered from 0. They are also known by the labels printed on the map, such as D3.
 */
public class RailwayRivalsMap {

    private static final char SEA = '~', HILL = '^', OPEN = '.';

    public final String fileName;
    private final String name;
    private final boolean linesRunDown;

    // by hex number
    private final List<String> labels = new ArrayList<>();
    private final List<HexCoord> positions = new ArrayList<>();
    private final BitSet hills = new BitSet();
    private final List<String> countries = new ArrayList<>();
    private final List<List<Side>> sidesOf = new ArrayList<>();
    private final Map<Integer, Town> townAt = new HashMap<>();

    private final Map<String, Integer> hexByLabel = new HashMap<>();
    private final List<Side> sides = new ArrayList<>();
    private final List<Town> towns = new ArrayList<>();
    private final List<Ferry> ferries = new ArrayList<>();
    private final List<List<Integer>> startHexes = new ArrayList<>();
    // by the number of the destination
    private final Map<Integer, String> destinationNames = new HashMap<>();
    private final Map<Integer, List<Integer>> destinationHexes = new HashMap<>();

    public RailwayRivalsMap(String fileName) {
        this.fileName = fileName;
        JSONObject json = JSONUtils.loadJSONFile(fileName);
        name = (String) json.get("name");
        linesRunDown = json.get("linesRun").equals("down");
        loadHexes(json);
        loadSides(json);

        for (JSONObject town : objects(json, "towns")) {
            List<Integer> numbers = new ArrayList<>();
            for (Object number : (JSONArray) town.get("numbers"))
                numbers.add(((Long) number).intValue());
            Town t = new Town((String) town.get("name"), hex((String) town.get("hex")), List.copyOf(numbers));
            towns.add(t);
            townAt.put(t.hex(), t);
            numbers.forEach(number -> addDestination(number, t.name(), List.of(t.hex())));
        }
        for (JSONObject ferry : objects(json, "ferries")) {
            int home = hex((String) ferry.get("homeHex")), foreign = hex((String) ferry.get("foreignHex"));
            ferries.add(new Ferry(ferries.size(), (String) ferry.get("homePort"), home, (String) ferry.get("foreignPort"),
                    foreign, positions.get(home).distance(positions.get(foreign))));
        }
        for (JSONObject run : objects(json, "specialRuns"))
            addDestination(((Long) run.get("number")).intValue(), (String) run.get("name"), hexes(run, "hexes"));
        for (JSONObject start : objects(json, "starts"))
            startHexes.add(hexes(start, "hexes"));
    }

    // Each line of the file is a row of hexes, or a column if they run down the map. Odd ones are half a hex further on.
    private void loadHexes(JSONObject json) {
        Map<Character, String> countryNames = new HashMap<>();
        for (JSONObject country : objects(json, "countries"))
            countryNames.put(((String) country.get("code")).charAt(0), (String) country.get("name"));
        int line = 0;
        for (JSONObject o : objects(json, "lines")) {
            String terrain = (String) o.get("terrain");
            int first = ((Long) o.get("first")).intValue();
            for (int i = 0; i < terrain.length(); i++) {
                char c = terrain.charAt(i);
                if (c == SEA) continue;
                if (c != HILL && c != OPEN && !countryNames.containsKey(c))
                    throw new IllegalArgumentException(fileName + ": unknown terrain " + c);
                int hex = labels.size();
                if (c == HILL) hills.set(hex);
                labels.add(o.get("name").toString() + (first + i));
                hexByLabel.put(labels.get(hex), hex);
                positions.add(HexCoord.fromOffset(i, line, HexCoord.Offset.ODD_R));
                countries.add(countryNames.get(c));
                sidesOf.add(new ArrayList<>());
            }
            line++;
        }
    }

    private void loadSides(JSONObject json) {
        Set<String> rivers = new HashSet<>(), water = new HashSet<>();
        for (JSONObject river : objects(json, "rivers"))
            for (Object side : (JSONArray) river.get("sides")) rivers.add((String) side);
        for (JSONObject inlet : objects(json, "water"))
            for (Object side : (JSONArray) inlet.get("sides")) water.add((String) side);
        Map<String, Integer> special = new HashMap<>();
        for (JSONObject build : objects(json, "specialBuilds"))
            special.put((String) build.get("side"), ((Long) build.get("cost")).intValue());

        Map<HexCoord, Integer> hexAt = new HashMap<>();
        for (int hex = 0; hex < positions.size(); hex++)
            hexAt.put(positions.get(hex), hex);
        Set<String> named = new HashSet<>();
        for (int a = 0; a < positions.size(); a++)
            for (HexCoord next : positions.get(a).neighbours()) {
                Integer b = hexAt.get(next);
                if (b == null || b < a) continue;
                String key = labels.get(a) + "-" + labels.get(b);
                named.add(key);
                // track cannot cross water, or go on through a foreign country
                if (water.contains(key) || isForeign(a) && isForeign(b)) continue;
                Side side = new Side(sides.size(), a, b, rivers.contains(key), special.getOrDefault(key, 0));
                sides.add(side);
                sidesOf.get(a).add(side);
                sidesOf.get(b).add(side);
            }
        for (Set<String> used : List.of(rivers, water, special.keySet()))
            if (!named.containsAll(used))
                throw new IllegalArgumentException(fileName + " names a side between hexes that are not adjacent");
    }

    private void addDestination(int number, String destination, List<Integer> hexes) {
        if (destinationNames.put(number, destination) != null)
            throw new IllegalArgumentException(fileName + ": two destinations have number " + number);
        destinationHexes.put(number, hexes);
    }

    private List<Integer> hexes(JSONObject json, String key) {
        List<Integer> list = new ArrayList<>();
        for (Object label : (JSONArray) json.get(key))
            list.add(hex((String) label));
        return List.copyOf(list);
    }

    private static List<JSONObject> objects(JSONObject json, String key) {
        List<JSONObject> list = new ArrayList<>();
        for (Object o : (JSONArray) json.get(key))
            list.add((JSONObject) o);
        return list;
    }

    public String getName() {
        return name;
    }

    /**
     * Whether the hexes are printed in columns, with a flat side at the top, rather than in rows with a corner at the top.
     */
    public boolean isFlatTopped() {
        return linesRunDown;
    }

    public int nHexes() {
        return labels.size();
    }

    public String label(int hex) {
        return labels.get(hex);
    }

    /**
     * The label of the hex, with the name of its town if it has one.
     */
    public String hexName(int hex) {
        return isTown(hex) ? townAt(hex).name() + " (" + label(hex) + ")" : label(hex);
    }

    /**
     * The number of the hex with this label.
     */
    public int hex(String label) {
        Integer hex = hexByLabel.get(label);
        if (hex == null)
            throw new IllegalArgumentException(fileName + " has no hex " + label);
        return hex;
    }

    /**
     * The position of the hex in rows. On a flat-topped map these are the columns as printed.
     */
    public HexCoord position(int hex) {
        return positions.get(hex);
    }

    public boolean isHill(int hex) {
        return hills.get(hex);
    }

    public boolean isForeign(int hex) {
        return countries.get(hex) != null;
    }

    /**
     * The foreign country the hex is in, or null if it is not in one.
     */
    public String country(int hex) {
        return countries.get(hex);
    }

    /**
     * The town in the hex, or null if there is none.
     */
    public Town townAt(int hex) {
        return townAt.get(hex);
    }

    public boolean isTown(int hex) {
        return townAt.containsKey(hex);
    }

    public List<Town> towns() {
        return Collections.unmodifiableList(towns);
    }

    /**
     * All the sides across which track can be built, in order of their index.
     */
    public List<Side> sides() {
        return Collections.unmodifiableList(sides);
    }

    public List<Side> sidesOf(int hex) {
        return Collections.unmodifiableList(sidesOf.get(hex));
    }

    /**
     * The side between the two hexes, or null if track cannot be built between them.
     */
    public Side side(int from, int to) {
        for (Side side : sidesOf.get(from))
            if (side.other(from) == to) return side;
        return null;
    }

    /**
     * All the ferries, in order of their index.
     */
    public List<Ferry> ferries() {
        return Collections.unmodifiableList(ferries);
    }

    /**
     * The ferry from the first hex to the second, or null if there is none.
     */
    public Ferry ferry(int homeHex, int foreignHex) {
        for (Ferry ferry : ferries)
            if (ferry.homeHex() == homeHex && ferry.foreignHex() == foreignHex) return ferry;
        return null;
    }

    /**
     * The hexes where players may start.
     *
     * @param option which of the map's sets of starting points to use, from 0
     */
    public List<Integer> startHexes(int option) {
        return startHexes.get(option);
    }

    /**
     * The name of the town or special destination with this number.
     */
    public String destinationName(int number) {
        return destinationNames.get(number);
    }

    /**
     * The hexes where a run to this number can end. A town has only one.
     */
    public List<Integer> destinationHexes(int number) {
        return destinationHexes.get(number);
    }
}
