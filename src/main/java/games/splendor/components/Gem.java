package games.splendor.components;

/**
 * The gems are white, blue, green, red and black, in this order.
 */
public enum Gem {
    DIAMOND, SAPPHIRE, EMERALD, RUBY, ONYX;

    @Override
    public String toString() {
        String lower = name().toLowerCase(java.util.Locale.ROOT);
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }
}
