package games.sagaland;

import games.sagaland.actions.RollDice;
import games.sagaland.components.Treasure;
import org.junit.Test;

import java.util.*;

import static core.CoreConstants.GameResult.*;
import static games.sagaland.SagalandTestUtils.*;
import static games.sagaland.components.Treasure.*;
import static org.junit.Assert.*;

/**
 * The marathon, and the game with few treasures: the SPINDLE is under Tree A, the GOLDEN_BALL under Tree F, the
 * FEATHER_BED under Tree G, the GOOSE under Tree J and the LAMP under Tree M.
 */
public class SagalandVariantsTest {

    private static SagalandParameters marathon() {
        return params("marathon", true);
    }

    private static SagalandParameters few() {
        return params("fewTreasures", true);
    }

    @Test
    public void marathonGoesOnAfterThreeCards() {
        SagalandGameState state = position(marathon(), 2, "Key");
        giveCards(state, 0, LAMP, GOOSE);
        FM.next(state, name(SPINDLE, "Tree A"));
        assertCards(state, 0, LAMP, GOOSE, SPINDLE);
        assertStartOfTurn(state, 1);
    }

    @Test
    public void marathonEndsWithTheLastCardAndMostCardsWins() {
        SagalandGameState state = position(marathon(), 2, "Key");
        giveCards(state, 0, LAMP, GOLDEN_KEY, TABLE, GOOSE, BELT);
        giveCards(state, 1, BOOTS, FEATHER_BED, GOLDEN_BALL, CROWN, DOVES, SLIPPERS);
        // the mirror is still to come
        SagalandGameState oneLeft = (SagalandGameState) state.copy();
        FM.next(state, name(SPINDLE, "Tree A"));
        assertStartOfTurn(state, 1);

        // 5 + 1 against 7
        giveCards(oneLeft, 1, MIRROR);
        FM.next(oneLeft, name(SPINDLE, "Tree A"));
        assertWon(oneLeft, 1);
    }

    @Test
    public void equalMostCardsInAMarathonIsADraw() {
        SagalandGameState state = position(marathon(), 3, "Key");
        giveCards(state, 0, LAMP, GOLDEN_KEY, TABLE, GOOSE);
        giveCards(state, 1, BELT, BOOTS, FEATHER_BED, GOLDEN_BALL, CROWN);
        giveCards(state, 2, DOVES, SLIPPERS, MIRROR);
        // 4 + 1, 5 and 3
        FM.next(state, name(SPINDLE, "Tree A"));
        assertFalse(state.isNotTerminal());
        assertArrayEquals(new Object[]{DRAW_GAME, DRAW_GAME, LOSE_GAME}, state.getPlayerResults());
    }

    @Test
    public void heuristicIsTheShareOfAllTheCardsInTheVariants() {
        SagalandGameState state = position(marathon(), 2);
        giveCards(state, 0, LAMP, GOOSE, TABLE, BELT);
        giveCards(state, 1, BOOTS);
        assertEquals(4 / 13.0, state.getHeuristicScore(0), 1e-9);
        assertEquals(1 / 13.0, state.getHeuristicScore(1), 1e-9);

        state = position(few(), 3);
        giveCards(state, 0, LAMP, GOOSE);
        giveCards(state, 1, GOLDEN_BALL);
        assertEquals(2 / 5.0, state.getHeuristicScore(0), 1e-9);
        assertEquals(1 / 5.0, state.getHeuristicScore(1), 1e-9);
        assertEquals(0, state.getHeuristicScore(2), 1e-9);
    }

    @Test
    public void fewTreasuresAreFiveAtRandomUnderTheirTrees() {
        Set<Treasure> used = new HashSet<>();
        Set<Integer> treesOfTopCard = new HashSet<>();
        Set<Treasure> underTreeA = new HashSet<>();
        for (int seed = 1; seed <= 200; seed++) {
            SagalandGameState state = (SagalandGameState) newGame(2 + seed % 2, seed, few()).getGameState();
            List<Treasure> treasures = Arrays.asList(state.treasures);
            assertEquals(13, treasures.size());
            for (String tree : ALL_TREES)
                assertEquals(tree, List.of(FEW_TREES).contains(tree), treasures.get(space(tree).tree()) != null);
            Set<Treasure> hidden = new HashSet<>(treasures);
            hidden.remove(null);
            assertEquals("different treasures", 5, hidden.size());
            assertEquals(5, deck(state).size());
            assertEquals(hidden, new HashSet<>(deck(state)));
            assertStartOfTurn(state, 0);
            used.addAll(hidden);
            underTreeA.add(treasures.get(0));
            treesOfTopCard.add(treasures.indexOf(state.getWantedTreasure()));
        }
        // a treasure is under Tree A in 1/13 of the games, so missing one has a chance of 13 (12/13)^200 = 1e-6
        assertEquals(EnumSet.allOf(Treasure.class), used);
        assertEquals(EnumSet.allOf(Treasure.class), underTreeA);
        // the first card may be for any of the five: Trees A, F, G, J, M
        assertEquals(Set.of(0, 5, 6, 9, 12), treesOfTopCard);
    }

    @Test
    public void fewTreasuresIsForUpToThreePlayers() {
        FM.setup(new SagalandGameState(few(), 3));
        SagalandGameState four = new SagalandGameState(few(), 4);
        assertThrows(IllegalArgumentException.class, () -> FM.setup(four));
    }

    @Test
    public void otherBlueSpacesShowNothingWithFewTreasures() {
        SagalandGameState state = position(few(), 2, "Forest 4");
        roll(state, 1, 3);
        FM.next(state, move(1, "Tree B"));
        assertPositions(state, "Tree B", VILLAGE);
        assertKnows(state, 0);
        // Forest 4, 5, Tree A
        FM.next(state, move(3, "Tree A"));
        assertKnows(state, 0, "Tree A");
        assertStartOfTurn(state, 1);
    }

    @Test
    public void onlyTheFewTreesAreNamed() {
        SagalandGameState state = position(few(), 2, "Key");
        assertActions(state, namings(SPINDLE, FEW_TREES), List.of(new RollDice()));
        look(state, 0, "Tree F");
        ruleOut(state, "Tree G", SPINDLE);
        assertActions(state, namings(SPINDLE, "Tree A", "Tree J", "Tree M"), List.of(new RollDice()));
        assertFalse(state.mayHide(0, space("Tree B"), SPINDLE));
        assertTrue(state.mayHide(0, space("Tree J"), SPINDLE));
    }

    @Test
    public void magicGoesOnlyToTheFewTrees() {
        SagalandGameState state = position(few(), 2, "Road 4", "Tree J");
        roll(state, 1, 1);
        assertActions(state, moves(1, "Road 3", "Road 5"), magics("Tree A", "Tree F", "Tree G", "Tree M"),
                magics("Castle 1"), CHANGE);
        assertRefused(state, magic("Tree B"));
        FM.next(state, magic("Tree G"));
        assertKnows(state, 0, "Tree G");
        assertStartOfTurn(state, 1);
    }

    @Test
    public void fewTreasuresGameEndsWithTheFifthCard() {
        // the third card does not win
        SagalandGameState state = position(few(), 2, "Key");
        giveCards(state, 0, LAMP, GOOSE);
        FM.next(state, name(SPINDLE, "Tree A"));
        assertCards(state, 0, LAMP, GOOSE, SPINDLE);
        assertStartOfTurn(state, 1);

        // 1 + 1 against 3
        state = position(few(), 2, "Key");
        giveCards(state, 0, LAMP);
        giveCards(state, 1, GOOSE, FEATHER_BED, GOLDEN_BALL);
        FM.next(state, name(SPINDLE, "Tree A"));
        assertWon(state, 1);

        // 1 + 1, 2 and 1
        state = position(few(), 3, "Key");
        giveCards(state, 0, LAMP);
        giveCards(state, 1, GOOSE, FEATHER_BED);
        giveCards(state, 2, GOLDEN_BALL);
        FM.next(state, name(SPINDLE, "Tree A"));
        assertFalse(state.isNotTerminal());
        assertArrayEquals(new Object[]{DRAW_GAME, DRAW_GAME, LOSE_GAME}, state.getPlayerResults());
    }

    @Test
    public void copyForAPlayerHidesTheFewTreasuresAmongTheirTrees() {
        SagalandGameState state = position(few(), 2, "Road 4", "Tree F");
        look(state, 0, "Tree F");
        ruleOut(state, "Tree G", LAMP);
        roll(state, 2, 5);
        SagalandGameState before = (SagalandGameState) state.copy();
        assertEquals(before.hashCode(), state.hashCode());
        Map<String, Set<Treasure>> under = new HashMap<>();
        for (int i = 0; i < 500; i++) {
            SagalandGameState copy = (SagalandGameState) state.copy(0);
            for (String tree : ALL_TREES)
                under.computeIfAbsent(tree, t -> new HashSet<>()).add(copy.treasures[space(tree).tree()]);
            assertEquals("different treasures, and null", 6, new HashSet<>(Arrays.asList(copy.treasures)).size());
            assertEquals(SPINDLE, copy.getWantedTreasure());
            assertEquals(new HashSet<>(deck(state)), new HashSet<>(deck(copy)));
            assertEquals(5, deck(copy).size());
        }
        // Tree F has been seen. A treasure is under a given one of the other four in at least 1/6 of the copies, so
        // missing one has a chance of (5/6)^500 = 3e-40.
        Set<Treasure> unseen = EnumSet.of(SPINDLE, FEATHER_BED, GOOSE, LAMP);
        for (String tree : ALL_TREES)
            assertEquals(tree, switch (tree) {
                case "Tree A", "Tree J", "Tree M" -> unseen;
                case "Tree F" -> Set.of(GOLDEN_BALL);
                case "Tree G" -> EnumSet.of(SPINDLE, FEATHER_BED, GOOSE);
                default -> Collections.singleton(null);
            }, under.get(tree));
        assertEquals("copying changed the original", before, state);
    }
}
