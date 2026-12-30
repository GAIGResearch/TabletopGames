package games.sagaland;

import org.junit.Test;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import static games.sagaland.SagalandTestUtils.*;
import static org.junit.Assert.*;

/**
 * Where a die may take a piece, and what happens when it lands. Routes are listed in the comments.
 */
public class SagalandMovementTest {

    private static void assertDestinations(String from, int n, String... to) {
        Set<String> actual = new SagalandParameters().getBoard().destinations(space(from), n).stream()
                .map(SagalandSpace::name).collect(Collectors.toCollection(TreeSet::new));
        assertEquals(n + " from " + from, new TreeSet<>(List.of(to)), actual);
    }

    @Test
    public void firstStepFromTheVillageIsOnToRoad1() {
        assertDestinations(VILLAGE, 1, "Road 1");
        assertDestinations(VILLAGE, 5, "Road 5");
        // Road 1 to 5 are five steps, then the road goes on and a path leaves it
        assertDestinations(VILLAGE, 6, "Road 6", "Forest 33");
    }

    @Test
    public void moveMayTakeAnyBranch() {
        // Road 11, then Road 12 or Forest 16; Road 9, Road 8; Forest 48, Forest 47
        assertDestinations("Road 10", 2, "Road 12", "Forest 16", "Road 8", "Forest 47");
        assertDestinations("Castle 1", 1, "Road 14", "Castle 2", "Castle 20");
        // through the tree: Forest 5, Tree A, Forest 6; and Tree B, Forest 3, Forest 2
        assertDestinations("Forest 4", 3, "Forest 6", "Forest 2");
    }

    @Test
    public void moveDoesNotTurnBackOrReturnToTheVillage() {
        assertDestinations("Road 1", 1, "Road 2");
        // Road 4, 5, 6, 7 or Road 4, 5, Forest 33, 34; the other way ends at Road 1 after two steps
        assertDestinations("Road 3", 4, "Road 7", "Forest 34");
        assertDestinations("Road 3", 2, "Road 5", "Road 1");
    }

    @Test
    public void keyIsReachedOnlyByTheExactNumber() {
        // up: Castle 9, 10, 11, then Castle 12, 13 or Castle Gate, Key
        // down: Castle 7, then Castle 6, 5, 4, 3 or Forest 25, 26, 27, 28
        assertDestinations("Castle 8", 5, "Castle 13", "Key", "Castle 3", "Forest 28");
        // one step more on each, except past the key
        assertDestinations("Castle 8", 6, "Castle 14", "Castle 2", "Forest 29");
        assertDestinations("Castle Gate", 1, "Key", "Castle 11");
        assertDestinations("Castle Gate", 2, "Castle 10", "Castle 12");
    }

    @Test
    public void onlyWayFromTheKeyIsThroughTheGate() {
        assertDestinations("Key", 1, "Castle Gate");
        // Castle Gate, Castle 11, then Castle 10, 9 or Castle 12, 13
        assertDestinations("Key", 4, "Castle 9", "Castle 13");
    }

    @Test
    public void eitherDieMayBeUsedFirst() {
        SagalandGameState state = position(2);
        roll(state, 5, 3);
        assertActions(state, moves(5, "Road 5"), moves(3, "Road 3"));
    }

    @Test
    public void secondDieGoesOnOrBack() {
        SagalandGameState state = position(2, "Castle 12");
        roll(state, 5, 3);
        // 5: Castle 13, 14, 15, then Castle 16, 17 or Forest 69, 68; or Castle 11, 10, 9, 8, 7 (Castle Gate, Key is 3)
        // 3: Castle 13, 14, 15; or Castle 11, then Castle 10, 9 or Castle Gate, Key
        assertActions(state, moves(5, "Castle 17", "Forest 68", "Castle 7"), moves(3, "Castle 15", "Castle 9", "Key"));

        FM.next(state, move(5, "Castle 17"));
        assertStillTurnOf(state, 0, 3);
        assertPositions(state, "Castle 17", VILLAGE);
        // 5 + 3 = 8 one way is Castle 20; 5 one way and 3 the other is Castle 14, or Castle 16, 15, Forest 69
        assertActions(state, moves(3, "Castle 20", "Castle 14", "Forest 69"));

        FM.next(state, move(3, "Castle 14"));
        assertPositions(state, "Castle 14", VILLAGE);
        assertStartOfTurn(state, 1);
    }

    @Test
    public void equalDiceAreTwoSeparateMoves() {
        SagalandGameState state = position(2, "Road 7");
        roll(state, 2, 2);
        // Road 8, then Road 9 or Forest 11; or Road 6, 5. Offered once for the two dice, as well as magic.
        assertActions(state, moves(2, "Road 9", "Forest 11", "Road 5"), magics(ALL_TREES), magics("Castle 1"), CHANGE);

        FM.next(state, move(2, "Road 9"));
        assertStillTurnOf(state, 0, 2);
        // Road 10, then Road 11 or Forest 48; or Road 8, then Road 7 or Forest 11
        assertActions(state, moves(2, "Road 11", "Forest 48", "Road 7", "Forest 11"));
        FM.next(state, move(2, "Road 7"));
        assertStartOfTurn(state, 1);
    }

    @Test
    public void landingOnAPieceSendsItToTheVillageButPassingDoesNot() {
        SagalandGameState state = position(4, "Road 1", "Road 3", "Road 4", "Road 9");
        roll(state, 3, 5);
        // passes Road 3 and lands on Road 4
        FM.next(state, move(3, "Road 4"));
        assertPositions(state, "Road 4", "Road 3", VILLAGE, "Road 9");
        assertStillTurnOf(state, 0, 5);
        // the second die too: Road 5, 6, 7, 8, 9
        FM.next(state, move(5, "Road 9"));
        assertPositions(state, "Road 9", "Road 3", VILLAGE, VILLAGE);
        assertStartOfTurn(state, 1);
    }

    @Test
    public void pieceOnTheKeyCanBeSentToTheVillage() {
        SagalandGameState state = position(2, "Castle 10", "Key");
        roll(state, 3, 1);
        // Castle 11, Castle Gate, Key
        FM.next(state, move(3, "Key"));
        assertPositions(state, "Key", VILLAGE);
        assertStillTurnOf(state, 0, 1);
    }

    @Test
    public void onlyThePlayerWhoLandsByATreeLooksUnderIt() {
        SagalandGameState state = position(3, "Forest 4", "Tree M");
        roll(state, 2, 3);
        // Forest 5, Tree A
        FM.next(state, move(2, "Tree A"));
        assertKnows(state, 0, "Tree A");
        // the second die too: Forest 6, 7, Tree C
        FM.next(state, move(3, "Tree C"));
        assertKnows(state, 0, "Tree A", "Tree C");
        assertKnows(state, 1);
        assertKnows(state, 2);
        assertStartOfTurn(state, 1);
    }

    @Test
    public void passingATreeShowsNothing() {
        SagalandGameState state = position(2, "Forest 4");
        roll(state, 4, 6);
        // Forest 5, Tree A, Forest 6, 7
        FM.next(state, move(4, "Forest 7"));
        assertPositions(state, "Forest 7", VILLAGE);
        assertKnows(state, 0);
        // Tree C, Forest 8, 9, 24, then Forest 1, 2 (or Forest 23, 18)
        FM.next(state, move(6, "Forest 2"));
        assertPositions(state, "Forest 2", VILLAGE);
        assertKnows(state, 0);
    }

    @Test
    public void illegalMovesAreRefused() {
        SagalandGameState state = position(2, "Road 7");
        roll(state, 2, 4);
        // no 3 was rolled, although Road 10 is 3 away
        assertRefused(state, move(3, "Road 10"));
        // Road 11 is 4 away, not 2
        assertRefused(state, move(2, "Road 11"));
        // 2 one way and 2 back
        assertRefused(state, move(4, "Road 7"));
        FM.next(state, move(2, "Road 9"));
        // the 2 has been used
        assertRefused(state, move(2, "Road 11"));
    }
}
