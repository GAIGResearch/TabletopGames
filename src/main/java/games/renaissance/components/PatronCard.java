package games.renaissance.components;

import core.components.Card;

public class PatronCard extends Card {

    public final Material focus;

    public PatronCard(Material focus, RenaissanceTheme theme) {
        super(theme.patronName(focus));
        this.focus = focus;
    }

    @Override
    public PatronCard copy() {
        return this;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof PatronCard other && focus == other.focus;
    }

    @Override
    public int hashCode() {
        return focus.ordinal() + 618301;
    }
}
