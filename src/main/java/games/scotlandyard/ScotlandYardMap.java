package games.scotlandyard;

import core.components.BoardNode;
import core.components.GraphBoard;
import core.properties.Property;
import core.properties.PropertyStringArray;
import core.properties.PropertyVector2D;
import games.scotlandyard.components.Transport;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import utilities.JSONUtils;
import utilities.Vector2D;

import java.util.*;

/**
 * The stations, the connections between them, and the start cards, loaded from ScotlandYardParameters.mapFile. The file
 * is a GraphBoard in the usual format, with each node's neighbours listed by transport, "routes" for the connections
 * that pass other stations (listed one way only), and "startCards" for each edition. Immutable, and shared by all states.
 */
public class ScotlandYardMap {

    public final String fileName;
    private final List<Integer> stations = new ArrayList<>();
    private final Map<Integer, Vector2D> positions = new HashMap<>();
    // for each transport, the stations next along its lines, in ascending order
    private final Map<Transport, Map<Integer, List<Integer>>> connections = new EnumMap<>(Transport.class);
    // for each transport, the stations passed by the first station and then the second, if there are any
    private final Map<Transport, Map<Integer, Map<Integer, List<Integer>>>> passed = new EnumMap<>(Transport.class);
    private final Map<String, ScotlandYardStartCards> startCards = new LinkedHashMap<>();

    public ScotlandYardMap(String fileName) {
        this.fileName = fileName;
        JSONObject json = JSONUtils.loadJSONFile(fileName);
        GraphBoard board = new GraphBoard();
        board.loadBoard(json);

        Map<Integer, BoardNode> nodes = new TreeMap<>();
        for (BoardNode node : board.getBoardNodes())
            nodes.put(Integer.parseInt(node.getComponentName()), node);
        stations.addAll(nodes.keySet());
        nodes.forEach((station, node) ->
                positions.put(station, ((PropertyVector2D) node.getProperty("position")).values));

        for (Transport transport : Transport.values()) {
            Map<Integer, List<Integer>> next = new HashMap<>();
            nodes.forEach((station, node) -> next.put(station, neighbours(node, transport)));
            connections.put(transport, next);
            next.forEach((from, list) -> {
                for (int to : list) {
                    if (!nodes.containsKey(to) || !next.get(to).contains(from))
                        throw new IllegalArgumentException(fileName + ": the " + transport.key() + " connection from "
                                + from + " to " + to + " is not listed at both stations");
                }
            });
        }

        for (Transport transport : Transport.values())
            passed.put(transport, new HashMap<>());
        for (Object o : (JSONArray) json.get("routes")) {
            JSONObject route = (JSONObject) o;
            Transport transport = Transport.valueOf(((String) route.get("by")).toUpperCase());
            List<Integer> along = new ArrayList<>();
            for (Object station : (JSONArray) route.get("stations"))
                along.add(Integer.valueOf((String) station));
            addRoute(along, transport);
            Collections.reverse(along);
            addRoute(along, transport);
        }

        for (Object o : (JSONArray) json.get("startCards")) {
            JSONObject cards = (JSONObject) o;
            String name = (String) cards.get("name");
            boolean shared = cards.containsKey("shared");
            startCards.put(name, new ScotlandYardStartCards(name,
                    stationList((JSONArray) cards.get(shared ? "shared" : "mrX")),
                    stationList((JSONArray) cards.get(shared ? "shared" : "detectives"))));
        }
    }

    private void addRoute(List<Integer> along, Transport transport) {
        int from = along.get(0), to = along.get(along.size() - 1);
        if (!positions.keySet().containsAll(along) || !connections(from, transport).contains(to))
            throw new IllegalArgumentException(fileName + ": the " + transport.key() + " route " + along
                    + " is not between connected stations");
        passed.get(transport).computeIfAbsent(from, f -> new HashMap<>())
                .put(to, List.copyOf(along.subList(1, along.size() - 1)));
    }

    private List<Integer> neighbours(BoardNode node, Transport transport) {
        Property property = node.getProperty(transport.key());
        if (property == null) return List.of();
        return Arrays.stream(((PropertyStringArray) property).getValues()).map(Integer::valueOf).sorted().toList();
    }

    private List<Integer> stationList(JSONArray numbers) {
        List<Integer> list = new ArrayList<>();
        for (Object number : numbers) {
            int station = ((Long) number).intValue();
            if (!positions.containsKey(station))
                throw new IllegalArgumentException(fileName + ": a start card names unknown station " + station);
            list.add(station);
        }
        return List.copyOf(list);
    }

    /**
     * All the station numbers, in ascending order.
     */
    public List<Integer> stations() {
        return Collections.unmodifiableList(stations);
    }

    /**
     * The stations one move away by the transport, in ascending order.
     */
    public List<Integer> connections(int station, Transport transport) {
        return connections.get(transport).get(station);
    }

    /**
     * The stations that the transport passes without stopping on its way between these two, which must be connected by it.
     * They are in order from the first station to the second.
     */
    public List<Integer> stationsPassed(int from, int to, Transport transport) {
        return passed.get(transport).getOrDefault(from, Map.of()).getOrDefault(to, List.of());
    }

    /**
     * Where to draw the station.
     */
    public Vector2D position(int station) {
        return positions.get(station);
    }

    public ScotlandYardStartCards startCards(String name) {
        ScotlandYardStartCards cards = startCards.get(name);
        if (cards == null)
            throw new IllegalArgumentException(fileName + " has no start cards " + name + ", only " + startCards.keySet());
        return cards;
    }
}
