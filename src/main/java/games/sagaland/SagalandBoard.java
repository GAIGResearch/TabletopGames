package games.sagaland;

import core.components.BoardNode;
import core.components.GraphBoard;
import core.properties.PropertyString;
import core.properties.PropertyStringArray;
import core.properties.PropertyVector2D;
import games.sagaland.components.SpaceType;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import utilities.JSONUtils;
import utilities.Vector2D;

import java.util.*;

import static core.CoreConstants.nameHash;

/**
 * The spaces of the board and the links between them, loaded from a JSON file (SagalandParameters.boardFile). The file
 * is a GraphBoard in the usual format, with each node's position and type. It also names the space past the stone
 * bridge, and the trees used with SagalandParameters.fewTreasures. See data/sagaland/standard.json. Immutable, and shared by all states.
 */
public class SagalandBoard {

    public final String fileName;
    private final List<SagalandSpace> spaces = new ArrayList<>();
    private final List<SagalandSpace> trees = new ArrayList<>();
    private final List<SagalandSpace> fewTrees = new ArrayList<>();
    private final Map<String, SagalandSpace> byName = new HashMap<>();
    private final List<List<SagalandSpace>> neighbours = new ArrayList<>();
    private final SagalandSpace start, key, pastBridge;

    public SagalandBoard(String fileName) {
        this.fileName = fileName;
        JSONObject json = JSONUtils.loadJSONFile(fileName);
        GraphBoard graph = new GraphBoard();
        graph.loadBoard(json);

        // in the order of the file's nodes
        List<BoardNode> nodes = new ArrayList<>();
        for (Object o : (JSONArray) json.get("nodes")) {
            String name = (String) ((JSONArray) ((JSONObject) o).get("name")).get(1);
            BoardNode node = graph.getNodeByStringProperty(nameHash, name);
            SpaceType type = SpaceType.valueOf(((PropertyString) node.getProperty("type")).value);
            Vector2D position = ((PropertyVector2D) node.getProperty("position")).values;
            SagalandSpace space = new SagalandSpace(spaces.size(), name, type,
                    type == SpaceType.TREE ? trees.size() : -1, position.getX(), position.getY());
            spaces.add(space);
            if (type == SpaceType.TREE) trees.add(space);
            if (byName.put(name, space) != null)
                throw new IllegalArgumentException(fileName + " has two spaces called " + name);
            nodes.add(node);
        }
        for (BoardNode node : nodes) {
            // GraphBoard.loadBoard skips a neighbour it cannot find, so space() checks the names here
            List<SagalandSpace> list = new ArrayList<>();
            for (String n : ((PropertyStringArray) node.getProperty("neighbours")).getValues())
                list.add(space(n));
            neighbours.add(Collections.unmodifiableList(list));
        }
        for (Object name : (JSONArray) json.get("fewTrees"))
            fewTrees.add(space((String) name));
        start = only(SpaceType.START);
        key = only(SpaceType.KEY);
        pastBridge = space((String) json.get("pastBridge"));
    }

    private SagalandSpace only(SpaceType type) {
        List<SagalandSpace> found = spaces.stream().filter(s -> s.type() == type).toList();
        if (found.size() != 1)
            throw new IllegalArgumentException(fileName + " needs one space of type " + type + ", not " + found.size());
        return found.get(0);
    }

    public List<SagalandSpace> spaces() {
        return Collections.unmodifiableList(spaces);
    }

    public List<SagalandSpace> trees() {
        return Collections.unmodifiableList(trees);
    }

    /**
     * The trees used with SagalandParameters.fewTreasures.
     */
    public List<SagalandSpace> fewTrees() {
        return Collections.unmodifiableList(fewTrees);
    }

    public SagalandSpace space(String name) {
        SagalandSpace space = byName.get(name);
        if (space == null)
            throw new IllegalArgumentException("No space " + name + " in " + fileName);
        return space;
    }

    public List<SagalandSpace> neighbours(SagalandSpace space) {
        return neighbours.get(space.index());
    }

    /**
     * The space in front of the village gate.
     */
    public SagalandSpace start() {
        return start;
    }

    public SagalandSpace key() {
        return key;
    }

    /**
     * The first space past the stone bridge.
     */
    public SagalandSpace pastBridge() {
        return pastBridge;
    }

    /**
     * The spaces exactly n steps from this one (or from the village, if it is null) without turning back.
     */
    public Set<SagalandSpace> destinations(SagalandSpace from, int n) {
        Set<SagalandSpace> found = new LinkedHashSet<>();
        if (from == null)
            addDestinations(null, start, n - 1, found);
        else
            addDestinations(null, from, n, found);
        return found;
    }

    private void addDestinations(SagalandSpace previous, SagalandSpace space, int n, Set<SagalandSpace> found) {
        if (n == 0) {
            found.add(space);
            return;
        }
        for (SagalandSpace next : neighbours(space))
            if (!next.equals(previous))
                addDestinations(space, next, n - 1, found);
    }
}
