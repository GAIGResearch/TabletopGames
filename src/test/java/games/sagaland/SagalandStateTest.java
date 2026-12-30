package games.sagaland;

import core.Game;
import games.sagaland.components.Treasure;
import org.junit.Test;

import java.util.*;
import java.util.function.Consumer;

import static games.sagaland.SagalandTestUtils.*;
import static games.sagaland.components.Treasure.*;
import static org.junit.Assert.*;

/**
 * The start of a game, copies (exact, and as one player sees the game), equality and reset.
 */
public class SagalandStateTest {

    // the 13 treasures are all there, in some order
    private static void assertAllTreasures(Collection<Treasure> treasures) {
        assertEquals(13, treasures.size());
        assertEquals(EnumSet.allOf(Treasure.class), new HashSet<>(treasures));
    }

    @Test
    public void gameStartsInTheVillageWithTheFirstDiceRolled() {
        for (int nPlayers = 2; nPlayers <= 6; nPlayers++) {
            SagalandGameState state = (SagalandGameState) newGame(nPlayers, nPlayers).getGameState();
            assertPositions(state, Collections.nCopies(nPlayers, VILLAGE).toArray(String[]::new));
            assertAllTreasures(List.of(state.treasures));
            assertAllTreasures(deck(state));
            for (int p = 0; p < nPlayers; p++) {
                assertKnows(state, p);
                assertCards(state, p);
            }
            assertEquals(0, state.getRoundCounter());
            assertStartOfTurn(state, 0);
        }
    }

    @Test
    public void treasuresCardsAndDiceDifferFromGameToGame() {
        Set<List<Treasure>> treasures = new HashSet<>(), decks = new HashSet<>();
        Set<List<Integer>> dice = new HashSet<>(), treesOfCards = new HashSet<>();
        for (int seed = 1; seed <= 20; seed++) {
            SagalandGameState state = (SagalandGameState) newGame(2, seed).getGameState();
            treasures.add(List.of(state.treasures));
            decks.add(deck(state));
            dice.add(new ArrayList<>(state.dice));
            // where the treasure of each card is, from the top of the deck
            treesOfCards.add(deck(state).stream().map(List.of(state.treasures)::indexOf).toList());
        }
        // 13! orders, so a repeat is not to be expected
        assertEquals(20, treasures.size());
        assertEquals(20, decks.size());
        // so the order of the cards does not depend on where the treasures are
        assertEquals(20, treesOfCards.size());
        // all 20 rolls the same has a chance of 36^-19
        assertTrue(dice.size() > 1);
    }

    // player 0 has seen Trees A, C and F, player 1 has seen Tree D, and Tree D is ruled out for two treasures
    private static SagalandGameState partlyExplored() {
        SagalandGameState state = position(3, "Castle 4", "Tree D");
        roll(state, 2, 5);
        look(state, 0, "Tree A", "Tree C", "Tree F");
        look(state, 1, "Tree D");
        ruleOut(state, "Tree D", GOOSE);
        ruleOut(state, "Tree D", LAMP);
        return state;
    }

    @Test
    public void copyForAPlayerHidesTheTreasuresTheyHaveNotSeen() {
        SagalandGameState state = partlyExplored();
        SagalandGameState before = (SagalandGameState) state.copy();
        Map<Integer, Set<Treasure>> under = new TreeMap<>();
        for (int i = 0; i < 500; i++) {
            SagalandGameState copy = (SagalandGameState) state.copy(0);
            assertAllTreasures(List.of(copy.treasures));
            for (int tree = 0; tree < 13; tree++)
                under.computeIfAbsent(tree, t -> EnumSet.noneOf(Treasure.class)).add(copy.treasures[tree]);
            // everything else is known
            assertArrayEquals(state.positions, copy.positions);
            assertTrue(Arrays.deepEquals(state.seen, copy.seen));
            assertTrue(Arrays.deepEquals(state.ruledOut, copy.ruledOut));
            assertEquals(state.dice, copy.dice);
            assertEquals(state.getCurrentPlayer(), copy.getCurrentPlayer());
        }
        // Each of the 10 treasures not seen turns up under each of the 10 trees not seen, unless ruled out. A tree has a
        // given treasure in about 1/10 of the copies (at least 1/13), so missing one has a chance of (12/13)^500 = 4e-18.
        Set<Treasure> unseen = EnumSet.complementOf(EnumSet.of(SPINDLE, SLIPPERS, GOLDEN_BALL));
        for (int tree = 0; tree < 13; tree++) {
            Set<Treasure> expected = EnumSet.copyOf(unseen);
            if (tree == 0 || tree == 2 || tree == 5)
                expected = EnumSet.of(Treasure.values()[tree]);
            else if (tree == 3)
                expected.removeAll(Set.of(GOOSE, LAMP));
            assertEquals(ALL_TREES[tree], expected, under.get(tree));
        }
        assertEquals("copying changed the original", before, state);
    }

    @Test
    public void copyKeepsToWhatFollowsFromTheTreesRuledOut() {
        SagalandGameState state = position(2);
        look(state, 0, treesBut("Tree K", "Tree L", "Tree M"));
        // Under K, L, M are the table, the golden key and the lamp. Without these there would be 6 orders.
        ruleOut(state, "Tree K", GOLDEN_KEY);
        ruleOut(state, "Tree L", LAMP);
        ruleOut(state, "Tree M", TABLE);
        Set<List<Treasure>> orders = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            SagalandGameState copy = (SagalandGameState) state.copy(0);
            assertAllTreasures(List.of(copy.treasures));
            orders.add(List.of(copy.treasures).subList(10, 13));
        }
        // with the table under K, only the golden key can be under L; with the lamp under K, only the golden key under M
        assertEquals(Set.of(List.of(TABLE, GOLDEN_KEY, LAMP), List.of(LAMP, TABLE, GOLDEN_KEY)), orders);

        // with Tree K seen as well there is only one way left
        look(state, 0, "Tree K");
        for (int i = 0; i < 50; i++)
            assertArrayEquals(Treasure.values(), ((SagalandGameState) state.copy(0)).treasures);
    }

    @Test
    public void copyForAPlayerHidesTheOrderOfTheCardsBelowTheTop() {
        SagalandGameState state = position(2);
        giveCards(state, 1, LAMP);
        Set<Treasure> second = new HashSet<>(), last = new HashSet<>();
        for (int i = 0; i < 500; i++) {
            SagalandGameState copy = (SagalandGameState) state.copy(0);
            List<Treasure> deck = deck(copy);
            assertEquals(12, deck.size());
            assertEquals(SPINDLE, copy.getWantedTreasure());
            assertEquals(EnumSet.complementOf(EnumSet.of(LAMP)), new HashSet<>(deck));
            assertCards(copy, 1, LAMP);
            second.add(deck.get(1));
            last.add(deck.get(11));
        }
        // any of the 11 others; missing one has a chance of (10/11)^500 = 2e-21
        assertEquals(EnumSet.range(MIRROR, GOLDEN_KEY), second);
        assertEquals(EnumSet.range(MIRROR, GOLDEN_KEY), last);
        assertEquals(List.of(Treasure.values()).subList(0, 12), deck(state));
    }

    @Test
    public void copiesWithTheSameSeedHideTheSameThings() {
        SagalandGameState state = partlyExplored();
        assertEquals(state.copy(0, 17), state.copy(0, 17));
        assertNotEquals(state.copy(0, 17), state.copy(0, 18));
    }

    @Test
    public void playingOnACopyLeavesTheOriginalAlone() {
        SagalandGameState state = position(3, "Forest 4", "Tree A", "Key");
        roll(state, 2);
        SagalandGameState copy = (SagalandGameState) state.copy(), untouched = (SagalandGameState) state.copy();
        assertEquals(state, copy);
        assertEquals(state.hashCode(), copy.hashCode());

        // player 0 sends player 1 home and looks under Tree A; player 1 moves; player 2 names a wrong and a right tree
        FM.next(copy, move(2, "Tree A"));
        roll(copy, 1);
        FM.next(copy, move(1, "Road 1"));
        SagalandGameState wrong = (SagalandGameState) copy.copy();
        FM.next(wrong, name(SPINDLE, "Tree B"));
        FM.next(copy, name(SPINDLE, "Tree A"));

        assertPositions(copy, "Tree A", "Road 1", "Key");
        assertCards(copy, 2, SPINDLE);
        assertCards(wrong, 2);
        assertEquals(untouched, state);
        assertEquals(untouched.hashCode(), state.hashCode());
    }

    @Test
    public void statesThatDifferInAnyFieldAreNotEqual() {
        assertDifferent(s -> s.positions[1] = null);
        assertDifferent(s -> s.positions[0] = space("Castle 5"));
        assertDifferent(s -> Collections.swap(Arrays.asList(s.treasures), 0, 12));
        assertDifferent(s -> s.seen[2][0] = true);
        assertDifferent(s -> s.ruledOut[0][5] = true);
        assertDifferent(s -> s.drawDeck.remove(s.drawDeck.peek()));
        assertDifferent(s -> s.wonCards.get(1).add(s.drawDeck.peek()));
        assertDifferent(s -> s.dice.remove(0));
        assertDifferent(s -> s.setGamePhase(SagalandPhase.TURN_OVER));
    }

    private static void assertDifferent(Consumer<SagalandGameState> change) {
        SagalandGameState state = partlyExplored();
        SagalandGameState changed = (SagalandGameState) state.copy();
        assertEquals(state, changed);
        change.accept(changed);
        assertNotEquals(state, changed);
        assertNotEquals(state.hashCode(), changed.hashCode());
    }

    @Test(timeout = 10000)
    public void resetGameStartsAsAFreshOne() {
        assertResetIsFresh(params("maxRounds", 30));
        assertResetIsFresh(params("maxRounds", 30, "marathon", true));
        assertResetIsFresh(params("maxRounds", 30, "fewTreasures", true));
    }

    private static void assertResetIsFresh(SagalandParameters params) {
        Game game = newGame(3, 1, params);
        for (int seed = 2; seed <= 4; seed++) {
            game.run();
            SagalandGameState state = (SagalandGameState) game.getGameState();
            assertFalse(state.isNotTerminal());
            // make every field different from its value at the start, whatever that game left behind
            arrange(state, "Key", "Road 4", "Tree C");
            giveCards(state, 0, LAMP);
            giveCards(state, 1, GOOSE);
            giveCards(state, 2, SPINDLE);
            for (int p = 0; p < 3; p++)
                look(state, p, ALL_TREES);
            for (boolean[] tree : state.ruledOut)
                Arrays.fill(tree, true);

            game.reset(randomPlayers(3, seed), seed);
            SagalandGameState again = (SagalandGameState) game.getGameState();
            SagalandGameState fresh = (SagalandGameState) newGame(3, seed, params).getGameState();
            assertSame(fresh, again);
            // and the games go on in the same way, with the same dice
            Random rnd = new Random(seed);
            for (int i = 0; i < 40; i++) {
                int choice = rnd.nextInt(1000);
                for (SagalandGameState s : List.of(fresh, again)) {
                    var actions = FM.computeAvailableActions(s);
                    FM.next(s, actions.get(choice % actions.size()));
                }
                assertSame(fresh, again);
            }
            game.reset(randomPlayers(3, seed), seed);
        }
    }

    // compares every field; the decks of two games have different component ids, so only their cards are compared
    private static void assertSame(SagalandGameState expected, SagalandGameState actual) {
        assertArrayEquals(expected.positions, actual.positions);
        assertArrayEquals(expected.treasures, actual.treasures);
        assertTrue(Arrays.deepEquals(expected.seen, actual.seen));
        assertTrue(Arrays.deepEquals(expected.ruledOut, actual.ruledOut));
        assertEquals(deck(expected), deck(actual));
        assertEquals(expected.wonCards.size(), actual.wonCards.size());
        for (int p = 0; p < expected.wonCards.size(); p++)
            assertEquals(cards(expected, p), cards(actual, p));
        assertEquals(expected.dice, actual.dice);
        assertEquals(expected.getGamePhase(), actual.getGamePhase());
        assertEquals(expected.getCurrentPlayer(), actual.getCurrentPlayer());
        assertEquals(expected.getRoundCounter(), actual.getRoundCounter());
        assertEquals(expected.getTurnCounter(), actual.getTurnCounter());
        assertEquals(expected.getGameStatus(), actual.getGameStatus());
        assertArrayEquals(expected.getPlayerResults(), actual.getPlayerResults());
    }
}
