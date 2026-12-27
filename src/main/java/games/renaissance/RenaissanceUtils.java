package games.renaissance;

import games.renaissance.components.Material;
import games.renaissance.components.WorkshopCard;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class RenaissanceUtils {

    private RenaissanceUtils() {
    }

    /**
     * The cards are the same in every game with the same parameters.
     */
    public static List<WorkshopCard> createWorkshops(RenaissanceParameters params, int tier) {
        List<WorkshopCard> cards = new ArrayList<>();
        for (Material guild : Material.values()) {
            for (int variant = 0; variant < params.cardsPerGuild(tier); variant++) {
                int catalogueId = (tier * Material.values().length + guild.ordinal()) * RenaissanceParameters.MAX_CARDS_PER_GUILD + variant;
                int totalCost = params.baseCost + (tier - 1) * params.tierCostStep + variant % (params.costVariation + 1);
                int prestige = params.basePrestige + (tier - 1) * params.tierPrestigeStep + variant % (params.prestigeVariation + 1);
                cards.add(new WorkshopCard(params.theme.workshopName(guild, tier, variant + 1), catalogueId, tier, guild,
                        createCost(params, guild, variant, totalCost, catalogueId), params.discount(tier), prestige));
            }
        }
        return cards;
    }

    private static int[] createCost(RenaissanceParameters params, Material guild, int variant, int total, int catalogueId) {
        int nMaterials = Material.values().length;
        Random rnd = new Random(catalogueId * 104729L + params.catalogueSeed * 1000003L);
        int[] cost = new int[nMaterials];
        for (int unit = 0; unit < total; unit++) {
            int material = switch (params.recipeStyle) {
                case CLASSIC -> {
                    int selected = rnd.nextInt(nMaterials);
                    // limits how much of the cost is a single material
                    yield cost[selected] > (total + 1) / 2 ? (selected + 1) % nMaterials : selected;
                }
                case BALANCED -> (guild.ordinal() + variant + unit) % nMaterials;
                case SPECIALISED -> unit % 3 != 2 ? guild.ordinal()
                        : (guild.ordinal() + 1 + rnd.nextInt(nMaterials - 1)) % nMaterials;
            };
            cost[material]++;
        }
        return cost;
    }
}
