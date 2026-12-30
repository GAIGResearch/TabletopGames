package games.terraformingmars;

import core.Game;
import games.GameType;
import games.terraformingmars.actions.ModifyPlayerResource;
import games.terraformingmars.actions.PayForAction;
import games.terraformingmars.actions.TMAction;
import games.terraformingmars.rules.effects.Effect;
import games.terraformingmars.rules.effects.PayForActionEffect;
import games.terraformingmars.rules.effects.PlaceTileEffect;
import org.junit.Before;
import org.junit.Test;
import players.simple.RandomPlayer;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static games.terraformingmars.TMTypes.Resource.MegaCredit;
import static org.junit.Assert.*;

public class EffectTest {

    TMGameState state;

    @Before
    public void setup() {
        Game game = GameType.TerraformingMars.createGameInstance(4, 42);
        game.reset(List.of(new RandomPlayer(), new RandomPlayer(), new RandomPlayer(), new RandomPlayer()));
        state = (TMGameState) game.getGameState();
    }

    // Actions loaded from card data have no player (-1) until the effect is triggered
    private static ModifyPlayerResource gainOneMegaCredit() {
        return new ModifyPlayerResource(-1, 1, MegaCredit, false);
    }

    @Test
    public void effectsOfDifferentTypesWithTheSameActionAreNotEqual() {
        Effect placeTile = new PlaceTileEffect(false, gainOneMegaCredit(), false, null, null);
        Effect payForAction = new PayForActionEffect(false, gainOneMegaCredit(), 0);
        assertNotEquals(placeTile, payForAction);

        Set<Effect> effects = new HashSet<>();
        effects.add(placeTile);
        effects.add(payForAction);
        assertEquals(2, effects.size());
    }

    @Test
    public void effectsWithDifferentConditionsAreNotEqual() {
        assertNotEquals(new PayForActionEffect(false, gainOneMegaCredit(), 0),
                new PayForActionEffect(false, gainOneMegaCredit(), 20));
        assertEquals(new PayForActionEffect(false, gainOneMegaCredit(), 20),
                new PayForActionEffect(false, gainOneMegaCredit(), 20));
    }

    @Test
    public void triggeringAnEffectDoesNotChangeItsHashCode() {
        // A persisting effect is held in a HashSet, so its hash code must not change when it is triggered
        Effect effect = new PayForActionEffect(false, gainOneMegaCredit(), 0);
        int hashBefore = effect.hashCode();
        int mcBefore = state.getPlayerResources()[2].get(MegaCredit).getValue();

        effect.execute(state, new PayForAction(2, new TMAction(2)), 2);

        assertEquals(mcBefore + 1, state.getPlayerResources()[2].get(MegaCredit).getValue());
        assertEquals(hashBefore, effect.hashCode());
    }

    @Test
    public void triggeredEffectsSurviveACopyOfTheState() {
        // The two actions differ only in their player. If triggering the second effect set its action's player to 2,
        // the two effects would be equal and the copy would keep only one of them
        Effect placeTile = new PlaceTileEffect(false, new ModifyPlayerResource(2, 1, MegaCredit, false), false, null, null);
        Effect payForAction = new PayForActionEffect(false, gainOneMegaCredit(), 0);
        state.getPlayerPersistingEffects()[2].add(placeTile);
        state.getPlayerPersistingEffects()[2].add(payForAction);
        payForAction.execute(state, new PayForAction(2, new TMAction(2)), 2);

        TMGameState copy = (TMGameState) state.copy();

        assertEquals(2, copy.getPlayerPersistingEffects()[2].size());
        assertEquals(state.getPlayerPersistingEffects()[2], copy.getPlayerPersistingEffects()[2]);
        assertEquals(state.hashCode(), copy.hashCode());
    }
}
