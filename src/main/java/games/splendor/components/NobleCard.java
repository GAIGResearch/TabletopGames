package games.splendor.components;

import core.components.Card;

import java.util.Arrays;

/**
 * requirement - the number of cards of each colour needed by a player, indexed by Gem
 * minCards - the total number of cards needed by a player
 * minColours - the number of different colours needed among those cards
 */
public class NobleCard extends Card {

    public final int minCards, minColours;
    private final int[] requirement;

    public NobleCard(String name, int[] requirement, int minCards, int minColours) {
        super(name);
        this.requirement = requirement.clone();
        this.minCards = minCards;
        this.minColours = minColours;
    }

    public int getRequirement(Gem gem) {
        return requirement[gem.ordinal()];
    }

    /**
     * @param colourCounts the number of cards of each colour held by a player, indexed by Gem
     */
    public boolean isSatisfiedBy(int[] colourCounts) {
        for (int i = 0; i < requirement.length; i++)
            if (colourCounts[i] < requirement[i]) return false;
        return Arrays.stream(colourCounts).sum() >= minCards
                && Arrays.stream(colourCounts).filter(count -> count > 0).count() >= minColours;
    }

    @Override
    public NobleCard copy() {
        return this;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof NobleCard other && Arrays.equals(requirement, other.requirement)
                && minCards == other.minCards && minColours == other.minColours;
    }

    @Override
    public int hashCode() {
        return (Arrays.hashCode(requirement) * 31 + minCards) * 31 + minColours;
    }
}
