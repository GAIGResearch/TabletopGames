package games.sagaland.components;

/**
 * The treasures of the 1981 edition.
 */
public enum Treasure {
    SPINDLE("Sleeping Beauty's Spindle"),
    MIRROR("Wicked Stepmother's Mirror"),
    SLIPPERS("Cinderella's Glass Slippers"),
    DOVES("Cinderella's Doves"),
    CROWN("Frog King's Crown"),
    GOLDEN_BALL("Frog King's Golden Ball"),
    FEATHER_BED("Mother Holle's Feather Bed"),
    BOOTS("Puss-in-Boots' Seven League Boots"),
    BELT("Little Tailor's Belt"),
    GOOSE("Golden Goose"),
    TABLE("Table That Laid Itself"),
    GOLDEN_KEY("Golden Key"),
    LAMP("Aladdin's Magic Lamp");

    private final String title;

    Treasure(String title) {
        this.title = title;
    }

    @Override
    public String toString() {
        return title;
    }
}
