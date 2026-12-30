package games.splendor.components;

import core.components.Card;

import java.util.Arrays;

/**
 * catalogueId - unique to each card in a game
 * colour - the gem of the card's bonus
 * bonus - the number of gems by which the card reduces the cost of later cards
 * cost - indexed by Gem
 */
public class DevelopmentCard extends Card {

    public final int catalogueId, level, bonus, prestige;
    public final Gem colour;
    private final int[] cost;

    public DevelopmentCard(String name, int catalogueId, int level, Gem colour, int[] cost, int bonus, int prestige) {
        super(name);
        this.catalogueId = catalogueId;
        this.level = level;
        this.colour = colour;
        this.cost = cost.clone();
        this.bonus = bonus;
        this.prestige = prestige;
    }

    public int getCost(Gem gem) {
        return cost[gem.ordinal()];
    }

    @Override
    public DevelopmentCard copy() {
        return this;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || o instanceof DevelopmentCard other && catalogueId == other.catalogueId
                && level == other.level && colour == other.colour && bonus == other.bonus
                && prestige == other.prestige && Arrays.equals(cost, other.cost);
    }

    @Override
    public int hashCode() {
        return catalogueId;
    }
}
