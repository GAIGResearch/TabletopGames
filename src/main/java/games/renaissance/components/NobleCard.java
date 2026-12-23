package games.renaissance.components;

import core.components.Card;

import java.util.Objects;

public class NobleCard extends Card {
    private final Material focus;

    public NobleCard(Material focus) {
        super("Patron of " + focus);
        this.focus = focus;
    }

    private NobleCard(NobleCard source) {
        super(source.componentName, source.componentID);
        focus = source.focus;
        source.copyComponentTo(this);
    }

    public Material getFocus() { return focus; }
    @Override public NobleCard copy() { return new NobleCard(this); }
    @Override public boolean equals(Object o) { return o instanceof NobleCard other && super.equals(other) && focus == other.focus; }
    @Override public int hashCode() { return Objects.hash(super.hashCode(), focus); }
}
