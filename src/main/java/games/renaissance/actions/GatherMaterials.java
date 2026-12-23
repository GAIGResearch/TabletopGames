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
        int gatherCount = state.gatherCount(player);
        if (amounts.length != Material.values().length || Arrays.stream(amounts).sum() != gatherCount
                || gatherCount <= 0) throw new IllegalArgumentException("Illegal material gathering");
        for (Material material : Material.values()) {
            int amount = getAmount(material);
            if (amount < 0 || amount > state.getBank(material) || amount > state.getParams().maxSameMaterial)
                throw new IllegalArgumentException("Illegal material quantity");
        }
        for (Material material : Material.values()) state.transferMaterial(player, material, getAmount(material));
        return true;
    }

    @Override public GatherMaterials copy() { return new GatherMaterials(amounts); }
    @Override public boolean equals(Object o) { return o instanceof GatherMaterials other && Arrays.equals(amounts, other.amounts); }
    @Override public int hashCode() { return Arrays.hashCode(amounts); }
    @Override public String getString(AbstractGameState gs) { return toString(); }
    @Override public String toString() {
        StringJoiner materials = new StringJoiner(", ", "Gather ", "");
        for (Material material : Material.values()) {
            if (getAmount(material) > 0) materials.add(getAmount(material) + " " + material);
        }
        return materials.toString();
    }
}
