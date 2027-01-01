package games.splendor.components;

import java.util.List;

/**
 * The words and colours used to present the game.
 */
public enum SplendorTheme {
    SPLENDOR("Splendor", "development card", "noble", "gem", "colour",
            new String[]{"Diamond", "Sapphire", "Emerald", "Ruby", "Onyx"},
            new String[]{"L1", "L2", "L3"},
            new String[]{"Level 1", "Level 2", "Level 3"},
            new int[]{0xBCC6D0, 0x3F78C0, 0x3F9A62, 0xC94A4F, 0x74747E}, 0xF6F2E4),
    BAKERY("Artisan Bakery", "recipe", "customer", "ingredient", "specialism",
            new String[]{"Flour", "Butter", "Fruit", "Spice", "Sugar"},
            new String[]{"Bun", "Pastry", "Showpiece"},
            new String[]{"Daily bake", "Speciality", "Signature"},
            new int[]{0xAD925E, 0xD5A642, 0xB34251, 0xA06740, 0x7692AB}, 0xFFF1DA),
    TEXTILES("Textile House", "design", "client", "material", "specialism",
            new String[]{"Cotton", "Wool", "Dye", "Linen", "Thread"},
            new String[]{"Swatch", "Garment", "Collection"},
            new String[]{"Sample", "Boutique", "Couture"},
            new int[]{0xA7A69E, 0x94664F, 0x5265A2, 0x648B79, 0xAC647E}, 0xF3EDF6),
    HORTICULTURE("Garden Nursery", "planting", "buyer", "material", "specialism",
            new String[]{"Soil", "Water", "Seed", "Compost", "Pots"},
            new String[]{"Seedling", "Planter", "Display"},
            new String[]{"Propagation", "Cultivation", "Exhibition"},
            new int[]{0x916749, 0x4387AA, 0xA8A341, 0x568257, 0xB45F49}, 0xECF3DA);

    // card, noble, gem and colour are what the theme calls each of these
    public final String title, card, noble, gem, colour;
    // the background colour, as RGB
    public final int paper;
    // indexed by Gem
    private final String[] gems;
    private final int[] rgb;
    // indexed by level - 1
    private final String[] cardTitles, levels;

    SplendorTheme(String title, String card, String noble, String gem, String colour, String[] gems,
                  String[] cardTitles, String[] levels, int[] rgb, int paper) {
        this.title = title;
        this.card = card;
        this.noble = noble;
        this.gem = gem;
        this.colour = colour;
        this.gems = gems;
        this.cardTitles = cardTitles;
        this.levels = levels;
        this.rgb = rgb;
        this.paper = paper;
    }

    public String gem(Gem gem) {
        return gems[gem.ordinal()];
    }

    public String abbreviation(Gem gem) {
        return gem(gem).substring(0, 2);
    }

    public int rgb(Gem gem) {
        return rgb[gem.ordinal()];
    }

    public String level(int level) {
        return levels[level - 1];
    }

    public String cardName(Gem colour, int level, int number) {
        return gem(colour) + " " + cardTitles[level - 1] + " #" + number;
    }

    /**
     * @param colours the colours of card required by the noble
     */
    public String nobleName(List<Gem> colours) {
        List<String> names = colours.stream().map(this::gem).toList();
        String last = names.getLast();
        String all = names.size() == 1 ? last : String.join(", ", names.subList(0, names.size() - 1)) + " and " + last;
        return Character.toUpperCase(noble.charAt(0)) + noble.substring(1) + " of " + all;
    }
}
