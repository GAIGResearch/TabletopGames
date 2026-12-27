package games.renaissance.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.renaissance.RenaissanceGameState;
import games.renaissance.RenaissanceParameters.Gathering;
import games.renaissance.components.Material;

import java.util.Arrays;
import java.util.StringJoiner;
import java.util.function.Function;

public class GatherMaterials extends AbstractAction {

    // indexed by Material
    private final int[] amounts;

    public GatherMaterials(int[] amounts) {
        this.amounts = amounts.clone();
    }

    public int getAmount(Material material) {
        return amounts[material.ordinal()];
    }

    @Override
    public boolean execute(AbstractGameState gs) {
        RenaissanceGameState state = (RenaissanceGameState) gs;
        int player = state.getCurrentPlayer();
        if (!isAllowed(state, player))
            throw new IllegalStateException("Player " + player + " cannot " + this);
        for (Material material : Material.values()) state.gainMaterial(player, material, getAmount(material));
        return true;
    }

    private boolean isAllowed(RenaissanceGameState state, int player) {
        for (Material material : Material.values())
            if (getAmount(material) < 0 || getAmount(material) > state.getGatherMaximum(material)) return false;
        int total = Arrays.stream(amounts).sum();
        int most = state.getGatherCount(player);
        return total > 0 && (total == most || state.getParams().gathering == Gathering.UP_TO_LIMIT && total < most);
    }

    @Override
    public GatherMaterials copy() {
        return this;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof GatherMaterials other && Arrays.equals(amounts, other.amounts);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(amounts) + 618329;
    }

    @Override
    public String getString(AbstractGameState gs) {
        return describe(((RenaissanceGameState) gs).getParams().theme::material);
    }

    @Override
    public String toString() {
        return describe(Material::toString);
    }

    private String describe(Function<Material, String> name) {
        StringJoiner text = new StringJoiner(", ", "Gather ", "");
        for (Material material : Material.values())
            if (getAmount(material) > 0) text.add(getAmount(material) + " " + name.apply(material));
        return text.toString();
    }
}
