package games.renaissance;

import games.renaissance.components.Material;

/** Presentation vocabulary and palette. Resource slots and catalogue identifiers are theme-independent. */
public enum RenaissanceTheme {
    RENAISSANCE("Renaissance", "workshop", "patron", "guild",
            new String[]{"Marble", "Timber", "Pigment", "Silk", "Bronze"},
            new String[]{"Studio", "Atelier", "Academy"},
            new String[]{"Apprentice", "Artisan", "Master"},
            new int[]{0xABA79B, 0x875C40, 0x4267A6, 0x8C447D, 0xAD6E37}, 0xFAF2DE),
    BAKERY("Artisan Bakery", "recipe", "customer", "specialism",
            new String[]{"Flour", "Butter", "Fruit", "Spice", "Sugar"},
            new String[]{"Bun", "Pastry", "Showpiece"},
            new String[]{"Daily bake", "Speciality", "Signature"},
            new int[]{0xAD925E, 0xD5A642, 0xB34251, 0xA06740, 0x7692AB}, 0xFFF1DA),
    TEXTILES("Textile House", "design", "client", "specialism",
            new String[]{"Cotton", "Wool", "Dye", "Linen", "Thread"},
            new String[]{"Swatch", "Garment", "Collection"},
            new String[]{"Sample", "Boutique", "Couture"},
            new int[]{0xA7A69E, 0x94664F, 0x5265A2, 0x648B79, 0xAC647E}, 0xF3EDF6),
    HORTICULTURE("Garden Nursery", "planting", "buyer", "specialism",
            new String[]{"Soil", "Water", "Seed", "Compost", "Pots"},
            new String[]{"Seedling", "Planter", "Display"},
            new String[]{"Propagation", "Cultivation", "Exhibition"},
            new int[]{0x916749, 0x4387AA, 0xA8A341, 0x568257, 0xB45F49}, 0xECF3DA);

    public final String title, workshop, patron, guild;
    private final String[] materials, workshopTitles, tiers;
    private final int[] colours;
    public final int paper;

    RenaissanceTheme(String title, String workshop, String patron, String guild, String[] materials,
                     String[] workshopTitles, String[] tiers, int[] colours, int paper) {
        this.title = title;
        this.workshop = workshop;
        this.patron = patron;
        this.guild = guild;
        this.materials = materials;
        this.workshopTitles = workshopTitles;
        this.tiers = tiers;
        this.colours = colours;
        this.paper = paper;
    }

    public String material(Material material) { return materials[material.ordinal()]; }
    public String abbreviation(Material material) { return material(material).substring(0, 2); }
    public int colour(Material material) { return colours[material.ordinal()]; }
    public String tier(int tier) { return tiers[tier - 1]; }
    public String workshopName(Material material, int tier, int variant) {
        return material(material) + " " + workshopTitles[tier - 1] + " " + (variant + 1);
    }
    public String patronName(Material material) {
        return Character.toUpperCase(patron.charAt(0)) + patron.substring(1) + " of " + material(material);
    }
}
