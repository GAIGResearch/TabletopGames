package games.descent2e.actions.archetypeskills;

import core.AbstractGameState;
import games.descent2e.DescentGameState;
import games.descent2e.DescentTypes;
import games.descent2e.actions.tokens.Search;
import games.descent2e.components.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import static games.descent2e.components.DiceType.BROWN;

/**
 * Draw random search card and add to player
 */
public class Lurk extends Search {
    public static int cardID = -1;
    public Lurk() {
        super();
        this.freeSearch = true;
    }

    public static HashMap<DiceType, Integer> lurkDice = new HashMap<DiceType, Integer>() {{
        put(BROWN, 1);
    }};

    @Override
    public Lurk _copy() {
        Lurk lurk = new Lurk();
        copyComponentsTo(lurk);
        return lurk;
    }

    @Override
    public boolean canExecute(DescentGameState gs) {
        Figure f = gs.getActingFigure();
        if (f == null) return false;
        if (f.hasBonus(DescentTypes.SkillBonus.Lurk)) return false;
        if (f.getAttribute(Figure.Attribute.Fatigue).isMaximum()) return false;
        DescentCard card = (DescentCard) gs.getComponentById(cardID);
        if (card == null) return false;
        if (f instanceof Hero hero && !hero.getSkills().contains(card)) return false;
        if (f.isExhausted(card)) return false;
        return super.canExecute(gs);
    }

    @Override
    public boolean equals(Object o) {
        return super.equals(o) && o instanceof Lurk;
    }

    @Override
    public String getString(AbstractGameState gameState) {
        return toString();
    }

    @Override
    public String toString() {
        return "Lurk: Free Search Action and +1 Brown Defence Die";
    }

    @Override
    public boolean execute(DescentGameState gs) {
        Figure f = gs.getActingFigure();
        f.getAttribute(Figure.Attribute.Fatigue).increment();
        DescentCard card = (DescentCard) gs.getComponentById(cardID);
        if (card != null)
            f.exhaustCard(card);
        f.addBonus(DescentTypes.SkillBonus.Lurk);
        return super.execute(gs);
    }

    public static void setCardID(int id) {
        cardID = id;
    }

    public static void addLurkDice(DescentGameState state)
    {
        List<DescentDice> dice = new ArrayList<>(state.getDefenceDicePool().copy().getComponents());
        dice.addAll(DicePool.constructDicePool(lurkDice).getComponents());
        DicePool newPool = new DicePool(dice);
        state.setDefenceDicePool(newPool);
    }
}
