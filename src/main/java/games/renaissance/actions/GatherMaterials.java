package games.renaissance.actions;

import core.AbstractGameState;
import core.actions.AbstractAction;
import games.renaissance.RenaissanceGameState;
import games.renaissance.components.Material;

import java.util.Arrays;
import java.util.StringJoiner;

public class GatherMaterials extends AbstractAction {
    private final int[] amounts;

    public GatherMaterials(int[] amounts) { this.amounts = amounts.clone(); }
    public int getAmount(Material material) { return amounts[material.ordinal()]; }

    @Override
    public boolean execute(AbstractGameState gs) {
        RenaissanceGameState state = (RenaissanceGameState) gs;
        int player = state.getCurrentPlayer();
        if (!state.canGather(player, amounts)) throw new IllegalArgumentException("Illegal material gathering");
        for (Material material : Material.values()) state.transferMaterial(player, material, getAmount(material));
        return true;
    }

    @Override public GatherMaterials copy() { return new GatherMaterials(amounts); }
    @Override public boolean equals(Object o) { return o instanceof GatherMaterials other && Arrays.equals(amounts, other.amounts); }
    @Override public int hashCode() { return Arrays.hashCode(amounts); }
    @Override public String getString(AbstractGameState gs) { return describe(((RenaissanceGameState) gs).getParams().theme); }
    @Override public String toString() { return describe(games.renaissance.RenaissanceTheme.RENAISSANCE); }

    private String describe(games.renaissance.RenaissanceTheme theme) {
        StringJoiner materials = new StringJoiner(", ", "Gather ", "");
        for (Material material : Material.values()) {
            if (getAmount(material) > 0) materials.add(getAmount(material) + " " + theme.material(material));
        }
        return materials.toString();
    }
}
