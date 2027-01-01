package games.splendor.components;

import games.splendor.SplendorParameters;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import utilities.JsonUtilsSimple;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The development cards and nobles in a JSON file (SplendorParameters.cardFile).
 * nobleRequirements - the number of cards of each colour needed for each noble, indexed by Gem
 */
public class CardCatalogue {

    /**
     * colour - the gem of the card's bonus
     * cost - indexed by Gem
     */
    public record Entry(int level, Gem colour, int prestige, int[] cost) {
    }

    // the bonus of every card
    public static final int BONUS = 1;

    public final String fileName;
    private final List<Entry> cards = new ArrayList<>();
    private final List<int[]> nobleRequirements = new ArrayList<>();

    public CardCatalogue(String fileName) {
        this.fileName = fileName;
        JSONObject json = JsonUtilsSimple.loadJSONFile(fileName);
        for (Object o : (JSONArray) json.get("developmentCards")) {
            JSONObject card = (JSONObject) o;
            int level = ((Long) card.get("level")).intValue();
            if (level < 1 || level > SplendorParameters.N_LEVELS)
                throw new IllegalArgumentException(fileName + ": there is no level " + level);
            cards.add(new Entry(level, gem(card.get("bonus")), ((Long) card.get("prestige")).intValue(),
                    quantities(card.get("cost"))));
        }
        for (Object o : (JSONArray) json.get("nobles"))
            nobleRequirements.add(quantities(((JSONObject) o).get("requirement")));
    }

    private Gem gem(Object name) {
        for (Gem gem : Gem.values())
            if (gem.toString().equals(name)) return gem;
        throw new IllegalArgumentException(fileName + ": there is no gem called " + name);
    }

    private int[] quantities(Object json) {
        int[] quantities = new int[Gem.values().length];
        for (Map.Entry<?, ?> entry : ((Map<?, ?>) json).entrySet())
            quantities[gem(entry.getKey()).ordinal()] = ((Long) entry.getValue()).intValue();
        return quantities;
    }

    public List<Entry> getCards(int level, Gem colour) {
        return cards.stream().filter(card -> card.level == level && card.colour == colour).toList();
    }

    public List<int[]> getNobleRequirements() {
        return nobleRequirements;
    }
}
