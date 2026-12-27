package games.renaissance.components;

import core.components.Card;

import java.util.Arrays;

/**
 * catalogueId - unique to each card in a game
 * guild - the material that the workshop gives a discount on
 * cost - indexed by Material
 */
public class WorkshopCard extends Card {

    public final int catalogueId, tier, discount, prestige;
    public final Material guild;
    private final int[] cost;

    public WorkshopCard(String name, int catalogueId, int tier, Material guild, int[] cost, int discount, int prestige) {
        super(name);
        this.catalogueId = catalogueId;
        this.tier = tier;
        this.guild = guild;
        this.cost = cost.clone();
        this.discount = discount;
        this.prestige = prestige;
    }

    public int getCost(Material material) {
        return cost[material.ordinal()];
    }

    @Override
    public WorkshopCard copy() {
        return this;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || o instanceof WorkshopCard other && catalogueId == other.catalogueId
                && tier == other.tier && guild == other.guild && discount == other.discount
                && prestige == other.prestige && Arrays.equals(cost, other.cost);
    }

    @Override
    public int hashCode() {
        return catalogueId;
    }
}
