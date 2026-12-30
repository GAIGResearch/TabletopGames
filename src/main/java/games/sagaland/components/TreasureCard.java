package games.sagaland.components;

import core.components.Card;

public class TreasureCard extends Card {

    public final Treasure treasure;

    public TreasureCard(Treasure treasure) {
        super(treasure.toString());
        this.treasure = treasure;
    }

    @Override
    public TreasureCard copy() {
        return this;
    }

    @Override
    public boolean equals(Object o) {
        // by treasure only, as there is one card for each
        return o instanceof TreasureCard other && other.treasure == treasure;
    }

    @Override
    public int hashCode() {
        // the ordinal, so the hash is the same from one run to the next
        return treasure.ordinal() + 730421;
    }
}
