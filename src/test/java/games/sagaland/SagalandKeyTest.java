package games.sagaland;

import games.sagaland.actions.RollDice;
import games.sagaland.actions.StayAtKey;
import games.sagaland.components.Treasure;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static games.sagaland.SagalandTestUtils.*;
import static games.sagaland.components.Treasure.*;
import static org.junit.Assert.*;

/**
 * The key space: starting a turn there, landing there, and naming a tree. The king asks for the SPINDLE, under Tree A.
 */
public class SagalandKeyTest {

    private static final List<StayAtKey> STAY = List.of(new StayAtKey());
    private static final List<RollDice> ROLL = List.of(new RollDice());

    // Castle 10 to the key is Castle 11, Castle Gate, Key: 3 steps
    private static SagalandGameState landedOnKey(int nPlayers, Integer... diceLeft) {
        SagalandGameState state = position(nPlayers, "Castle 10");
        Integer[] dice = Arrays.copyOf(diceLeft, diceLeft.length + 1);
        dice[diceLeft.length] = 3;
        roll(state, dice);
        FM.next(state, move(3, "Key"));
        return state;
    }

    private static int nRuledOut(SagalandGameState state) {
        int n = 0;
        for (boolean[] tree : state.ruledOut)
            for (boolean out : tree)
                if (out) n++;
        return n;
    }

    @Test
    public void landingWithTheFirstDieOffersNamingStayingOrTheOtherDie() {
        SagalandGameState state = landedOnKey(2, 2);
        assertStillTurnOf(state, 0, 2);
        // Castle Gate, Castle 11
        assertActions(state, namings(SPINDLE, ALL_TREES), STAY, moves(2, "Castle 11"));
    }

    @Test
    public void landingWithTheLastDieOffersNamingOrStaying() {
        SagalandGameState state = landedOnKey(2);
        assertStillTurnOf(state, 0);
        assertActions(state, namings(SPINDLE, ALL_TREES), STAY);
    }

    @Test
    public void otherDieMayTakeThePieceOffTheKey() {
        SagalandGameState state = landedOnKey(2, 2);
        FM.next(state, move(2, "Castle 11"));
        assertPositions(state, "Castle 11", VILLAGE);
        assertStartOfTurn(state, 1);
    }

    @Test
    public void stayingEndsTheTurnAndLosesTheOtherDie() {
        SagalandGameState state = landedOnKey(2, 2);
        FM.next(state, new StayAtKey());
        assertPositions(state, "Key", VILLAGE);
        assertStartOfTurn(state, 1);
        assertEquals(List.of(Treasure.values()), deck(state));
        assertCards(state, 0);
        assertKnows(state, 0);
        assertEquals(0, nRuledOut(state));
    }

    @Test
    public void turnStartingOnTheKeyOffersNamingOrRolling() {
        SagalandGameState state = position(2, "Road 1", "Key");
        roll(state, 1);
        FM.next(state, move(1, "Road 2"));
        assertStillTurnOf(state, 1);
        assertEquals(SagalandPhase.AT_KEY, state.getGamePhase());
        assertActions(state, namings(SPINDLE, ALL_TREES), ROLL);

        FM.next(state, new RollDice());
        assertEquals(1, state.getCurrentPlayer());
        assertRolled(state);
        assertPositions(state, "Road 2", "Key");
    }

    @Test
    public void playerWhoRollsOnTheKeyMustMoveAway() {
        SagalandGameState state = position(2, "Key");
        FM.next(state, new RollDice());
        assertRolled(state);
        roll(state, 1, 3);
        // 3: Castle Gate, Castle 11, then Castle 10 or 12
        assertActions(state, moves(1, "Castle Gate"), moves(3, "Castle 10", "Castle 12"));

        FM.next(state, move(1, "Castle Gate"));
        // Castle 11, then Castle 10, 9 or Castle 12, 13; the key is only 1 away
        assertActions(state, moves(3, "Castle 9", "Castle 13"));
    }

    @Test
    public void secondDieMayReturnToTheKeyToNameATree() {
        SagalandGameState state = position(2, "Key");
        roll(state, 3, 3);
        FM.next(state, move(3, "Castle 10"));
        // Castle 11, then Castle 12, 13 or Castle Gate, Key; or Castle 9, 8, 7
        assertActions(state, moves(3, "Castle 13", "Key", "Castle 7"));
        FM.next(state, move(3, "Key"));
        assertActions(state, namings(SPINDLE, ALL_TREES), STAY);
    }

    @Test
    public void bothDiceAreRolledFairly() {
        SagalandGameState state = position(2, "Key");
        int n = 3600;
        Map<List<Integer>, Integer> counts = new TreeMap<>((a, b) -> a.toString().compareTo(b.toString()));
        for (int i = 0; i < n; i++) {
            state.dice = new ArrayList<>();
            state.setGamePhase(SagalandPhase.AT_KEY);
            new RollDice().execute(state);
            assertRolled(state);
            counts.merge(state.dice.stream().sorted().toList(), 1, Integer::sum);
        }
        for (int low = 1; low <= 6; low++)
            for (int high = low; high <= 6; high++) {
                // 3600 / 36 = 100 of each double and 200 of each other pair, with standard deviations of 9.9 and 13.7, so 70 is
                // over 5 of either
                int expected = low == high ? 100 : 200;
                assertEquals(low + " and " + high, expected, counts.getOrDefault(List.of(low, high), 0), 70);
            }
    }

    @Test
    public void diceHaveTheNumberOfSidesInTheParameters() {
        SagalandGameState state = position(params("diceSides", 4), 2, "Key");
        boolean four = false;
        // no 4 in 200 dice has a chance of 0.75^200
        for (int i = 0; i < 100; i++) {
            state.dice = new ArrayList<>();
            state.setGamePhase(SagalandPhase.AT_KEY);
            new RollDice().execute(state);
            for (int die : state.dice)
                assertTrue("die " + die, die >= 1 && die <= 4);
            four |= state.dice.contains(4);
        }
        assertTrue(four);
    }

    @Test
    public void rightTreeWinsTheCard() {
        SagalandGameState state = landedOnKey(3, 2);
        FM.next(state, name(SPINDLE, "Tree A"));
        assertCards(state, 0, SPINDLE);
        assertCards(state, 1);
        assertEquals(1, state.getGameScore(0), 0);
        // the tree is shown to everybody
        for (int p = 0; p < 3; p++)
            assertKnows(state, p, "Tree A");
        // the next card is turned over, and the others are as they were
        assertEquals(MIRROR, state.getWantedTreasure());
        assertEquals(List.of(Treasure.values()).subList(1, 13), deck(state));
        assertArrayEquals(Treasure.values(), state.treasures);
        assertEquals(0, nRuledOut(state));
        // the 2 is lost
        assertPositions(state, "Key", VILLAGE, VILLAGE);
        assertStartOfTurn(state, 1);
    }

    @Test
    public void wrongTreeSendsThePlayerToTheVillage() {
        SagalandGameState state = landedOnKey(3, 2);
        FM.next(state, name(SPINDLE, "Tree D"));
        assertPositions(state, VILLAGE, VILLAGE, VILLAGE);
        // only the player who named the tree sees what is there
        assertKnows(state, 0, "Tree D");
        assertKnows(state, 1);
        assertKnows(state, 2);
        // but all know it is not the spindle
        assertTrue(state.ruledOut[3][SPINDLE.ordinal()]);
        assertEquals(1, nRuledOut(state));
        assertCards(state, 0);
        assertEquals(List.of(Treasure.values()), deck(state));
        assertStartOfTurn(state, 1);
    }

    @Test
    public void namingAtTheStartOfATurnEndsItWithoutRolling() {
        SagalandGameState state = position(2, "Key");
        FM.next(state, name(SPINDLE, "Tree A"));
        assertCards(state, 0, SPINDLE);
        assertPositions(state, "Key", VILLAGE);
        assertStartOfTurn(state, 1);

        state = position(2, "Key");
        FM.next(state, name(SPINDLE, "Tree B"));
        assertCards(state, 0);
        assertPositions(state, VILLAGE, VILLAGE);
        assertStartOfTurn(state, 1);
    }

    @Test
    public void playerWhoHasSeenTheTreasureNamesOnlyItsTree() {
        SagalandGameState state = position(2, "Key");
        look(state, 0, "Tree A", "Tree F");
        assertActions(state, namings(SPINDLE, "Tree A"), ROLL);
    }

    @Test
    public void treesSeenOrRuledOutForThatTreasureAreNotOffered() {
        SagalandGameState state = position(2, "Key");
        look(state, 0, "Tree C", "Tree F");
        // what the other player has seen does not matter
        look(state, 1, "Tree A", "Tree G");
        ruleOut(state, "Tree B", SPINDLE);
        ruleOut(state, "Tree H", MIRROR);
        assertActions(state, namings(SPINDLE, treesBut("Tree B", "Tree C", "Tree F")), ROLL);

        // the mirror (Tree B) is next: Tree A is known to all, and Tree H is ruled out for it, but Tree B no longer is
        FM.next(state, name(SPINDLE, "Tree A"));
        state.setTurnOwner(0);
        state.dice = new ArrayList<>();
        state.setGamePhase(SagalandPhase.AT_KEY);
        assertActions(state, namings(MIRROR, treesBut("Tree A", "Tree C", "Tree F", "Tree H")), ROLL);
    }

    @Test
    public void treeMayHideATreasureOnlyIfThePlayerDoesNotKnowBetter() {
        SagalandGameState state = position(2);
        look(state, 0, "Tree C");
        ruleOut(state, "Tree B", SPINDLE);
        // Tree C hides the slippers
        assertTrue(state.mayHide(0, space("Tree C"), SLIPPERS));
        assertFalse(state.mayHide(0, space("Tree D"), SLIPPERS));
        assertFalse(state.mayHide(0, space("Tree C"), SPINDLE));
        assertFalse(state.mayHide(0, space("Tree B"), SPINDLE));
        assertTrue(state.mayHide(0, space("Tree B"), GOOSE));
        assertTrue(state.mayHide(0, space("Tree M"), SPINDLE));
        // player 1 has not seen Tree C
        assertTrue(state.mayHide(1, space("Tree D"), SLIPPERS));
        assertTrue(state.mayHide(1, space("Tree C"), SPINDLE));
        assertFalse(state.mayHide(1, space("Tree B"), SPINDLE));
    }

    @Test
    public void illegalNamingIsRefused() {
        SagalandGameState state = position(2, "Key", "Road 4");
        // the king asks for the spindle
        assertRefused(state, name(MIRROR, "Tree B"));
        // the player knows the mirror is under Tree B, and everyone knows the spindle is not under Tree C
        look(state, 0, "Tree B");
        ruleOut(state, "Tree C", SPINDLE);
        assertRefused(state, name(SPINDLE, "Tree B"));
        assertRefused(state, name(SPINDLE, "Tree C"));
        // not on the key
        state = position(2, "Castle Gate", "Key");
        roll(state, 2, 4);
        assertRefused(state, name(SPINDLE, "Tree A"));
        assertRefused(state, new StayAtKey());
        // the player has rolled on the key, so they must move
        state = position(2, "Key");
        roll(state, 2, 4);
        assertRefused(state, name(SPINDLE, "Tree A"));
        assertRefused(state, new StayAtKey());
        assertRefused(state, new RollDice());
    }
}
