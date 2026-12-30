package games.fokus;

import core.components.grid.SquareCoord;
import games.fokus.components.FokusColour;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import utilities.JSONUtils;

import java.util.*;

/**
 * The board and its starting position for each number of players, loaded from a JSON file (FokusParameters.boardFile).
 * See data/fokus/standard.json for the format. Immutable, and shared by all states.
 */
public class FokusBoard {

    private static final char OFF_BOARD = '#', EMPTY = '.';

    public final String fileName;
    private final Map<Integer, FokusSetup> setups = new HashMap<>();

    public FokusBoard(String fileName) {
        this.fileName = fileName;
        for (Object o : (JSONArray) JSONUtils.loadJSONFile(fileName).get("setups")) {
            FokusSetup setup = loadSetup((JSONObject) o);
            setups.put(setup.colours().size(), setup);
        }
    }

    private FokusSetup loadSetup(JSONObject json) {
        List<FokusColour> colours = new ArrayList<>();
        for (Object colour : (JSONArray) json.get("colours"))
            colours.add(FokusColour.valueOf((String) colour));
        Set<SquareCoord> squares = new LinkedHashSet<>();
        Map<SquareCoord, Integer> pieces = new LinkedHashMap<>();
        JSONArray rows = (JSONArray) json.get("rows");
        int width = ((String) rows.get(0)).length();
        for (int y = 0; y < rows.size(); y++) {
            String row = (String) rows.get(y);
            if (row.length() != width)
                throw new IllegalArgumentException(fileName + ": row " + row + " is not " + width + " squares long");
            for (int x = 0; x < width; x++) {
                char c = row.charAt(x);
                if (c == OFF_BOARD) continue;
                SquareCoord square = new SquareCoord(x, y);
                squares.add(square);
                if (c != EMPTY)
                    pieces.put(square, ownerOf(c, colours));
            }
        }
        return new FokusSetup(List.copyOf(colours), ((Long) json.get("startingReserves")).intValue(), width, rows.size(),
                Collections.unmodifiableSet(squares), Collections.unmodifiableMap(pieces));
    }

    private int ownerOf(char letter, List<FokusColour> colours) {
        for (int p = 0; p < colours.size(); p++)
            if (colours.get(p).name().charAt(0) == letter)
                return p;
        throw new IllegalArgumentException(fileName + ": no player has a colour starting with " + letter);
    }

    public FokusSetup getSetup(int nPlayers) {
        FokusSetup setup = setups.get(nPlayers);
        if (setup == null)
            throw new IllegalArgumentException(fileName + " has no setup for " + nPlayers + " players");
        return setup;
    }
}
