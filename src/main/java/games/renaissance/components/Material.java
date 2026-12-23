package games.renaissance.components;

public enum Material {
    MARBLE, TIMBER, PIGMENT, SILK, BRONZE;

    @Override
    public String toString() {
        String lower = name().toLowerCase(java.util.Locale.ROOT);
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }
}
