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
        if (tier < 1 || tier > 3) throw new IllegalArgumentException("Invalid tier");
        for (Material guild : materials) {
            for (int variant = 0; variant < params.cardsPerGuild(tier); variant++) {
                int id = (tier * materials.length + guild.ordinal()) * 10000 + variant;
                Random recipe = new Random(id * 104729L + params.catalogueSeed * 1000003L);
                int total = params.baseCost + (tier - 1) * params.tierCostStep + variant % (params.costVariation + 1);
                int[] cost = new int[materials.length];
                // Discourage concentration of the recipe in one material.
                for (int unit = 0; unit < total; unit++) {
                    int material = switch (params.recipeStyle) {
                        case CLASSIC -> {
                            int selected = recipe.nextInt(materials.length);
                            yield unit > 0 && cost[selected] > (total + 1) / 2 ? (selected + 1) % materials.length : selected;
                        }
                        case BALANCED -> (guild.ordinal() + variant + unit) % materials.length;
                        case SPECIALISED -> unit % 3 != 2 ? guild.ordinal() : (guild.ordinal() + 1 + recipe.nextInt(materials.length - 1)) % materials.length;
                    };
                    cost[material]++;
                }
                int prestige = params.basePrestige + (tier - 1) * params.tierPrestigeStep + variant % (params.prestigeVariation + 1);
                cards.add(new WorkshopCard(params.theme.workshopName(guild, tier, variant), id, tier, guild, cost,
                        params.discount(tier), prestige));
            }
        }
        return cards;
    }
}
