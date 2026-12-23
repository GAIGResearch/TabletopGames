package games.renaissance;

import games.renaissance.components.Material;
import games.renaissance.components.WorkshopCard;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Generates fixed workshop recipes from the balance parameters, independently of the deal seed. */
public final class RenaissanceCatalogue {
    private RenaissanceCatalogue() {}

    public static List<WorkshopCard> workshops(RenaissanceParameters params, int tier) {
        List<WorkshopCard> cards = new ArrayList<>();
        Material[] materials = Material.values();
        String title = switch (tier) { case 1 -> "Studio"; case 2 -> "Atelier"; case 3 -> "Academy"; default -> throw new IllegalArgumentException(); };
        for (Material guild : materials) {
            for (int variant = 0; variant < params.cardsPerGuild(tier); variant++) {
                int id = (tier * materials.length + guild.ordinal()) * 10000 + variant;
                Random recipe = new Random(id * 104729L);
                int total = params.baseCost + (tier - 1) * params.tierCostStep + variant % (params.costVariation + 1);
                int[] cost = new int[materials.length];
                // Discourage concentration of the recipe in one material.
                for (int unit = 0; unit < total; unit++) {
                    int material = recipe.nextInt(materials.length);
                    if (unit > 0 && cost[material] > (total + 1) / 2) material = (material + 1) % materials.length;
                    cost[material]++;
                }
                int prestige = params.basePrestige + (tier - 1) * params.tierPrestigeStep + variant % (params.prestigeVariation + 1);
                cards.add(new WorkshopCard(guild + " " + title + " " + (variant + 1), id, tier, guild, cost,
                        params.discount(tier), prestige));
            }
        }
        return cards;
    }
}
