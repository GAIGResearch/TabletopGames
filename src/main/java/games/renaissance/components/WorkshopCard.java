package games.renaissance.components;

import core.components.Card;

import java.util.Arrays;
import java.util.Objects;

public class WorkshopCard extends Card {
    private final int catalogueId, tier, discount, prestige;
    private final Material guild;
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

    private WorkshopCard(WorkshopCard source) {
        super(source.componentName, source.componentID);
        catalogueId = source.catalogueId;
        tier = source.tier;
        guild = source.guild;
        // Recipes are fixed for the life of the card and are never exposed as mutable arrays.
        cost = source.cost;
        discount = source.discount;
        prestige = source.prestige;
        source.copyComponentTo(this);
    }

    public int getCatalogueId() { return catalogueId; }
    public int getTier() { return tier; }
    public Material getGuild() { return guild; }
    public int getCost(Material material) { return cost[material.ordinal()]; }
    public int getDiscount() { return discount; }
    public int getPrestige() { return prestige; }
    @Override public WorkshopCard copy() { return new WorkshopCard(this); }

    @Override
    public boolean equals(Object o) {
        return o instanceof WorkshopCard other && super.equals(other) && catalogueId == other.catalogueId
                && tier == other.tier && guild == other.guild && discount == other.discount
                && prestige == other.prestige && Arrays.equals(cost, other.cost);
    }

    @Override
    public int hashCode() {
        return 31 * Objects.hash(super.hashCode(), catalogueId, tier, guild, discount, prestige) + Arrays.hashCode(cost);
    }
}
