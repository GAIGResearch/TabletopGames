package games.renaissance.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.renaissance.RenaissanceGameState;
import games.renaissance.components.Material;
import games.renaissance.components.NobleCard;

import java.util.Objects;

public class PetitionNoble extends AbstractAction {
    public final Material guild;
    public PetitionNoble(Material guild) { this.guild = Objects.requireNonNull(guild); }

    @Override public boolean execute(AbstractGameState gs) {
        RenaissanceGameState state = (RenaissanceGameState) gs;
        int player = state.getCurrentPlayer();
        NobleCard noble = state.findNoble(guild);
        if (!state.getParams().explicitPatrons() || noble == null || !state.canPetition(player, noble)) throw new IllegalArgumentException("Illegal petition");
        state.getNobles().remove(noble);
        state.getPatrons(player).add(noble);
        return true;
    }

    @Override public PetitionNoble copy() { return new PetitionNoble(guild); }
    @Override public boolean equals(Object o) { return o instanceof PetitionNoble other && guild == other.guild; }
    @Override public int hashCode() { return guild.ordinal(); }
    @Override public String getString(AbstractGameState gs) { return "Petition " + ((RenaissanceGameState) gs).getParams().theme.patronName(guild); }
    @Override public String toString() { return "Petition Patron of " + guild; }
}
