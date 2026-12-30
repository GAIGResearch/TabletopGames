package games.sagaland;

import core.actions.AbstractAction;
import games.sagaland.actions.ChangeCard;
import games.sagaland.actions.MagicMove;
import games.sagaland.actions.RollDice;
import games.sagaland.actions.StayAtKey;
import games.sagaland.components.Treasure;
import org.junit.Test;

import java.util.*;

import static games.sagaland.SagalandTestUtils.*;
import static games.sagaland.components.Treasure.*;
import static org.junit.Assert.*;

/**
 * Magic on a double: moving to a tree or towards the castle, and changing the card.
 */
public class SagalandMagicTest {

    private static final List<StayAtKey> STAY = List.of(new StayAtKey());

    private static void assertMagicMoves(String from, String... to) {
        SagalandGameState state = position(2, from);
        roll(state, 2, 2);
        List<AbstractAction> offered = FM.computeAvailableActions(state).stream()
                .filter(a -> a instanceof MagicMove).toList();
        assertSameActions(magics(to), offered);
    }

    // all the trees except the one given, then the other space
    private static String[] treesAnd(String other, String... exceptTrees) {
        List<String> all = new ArrayList<>(List.of(treesBut(exceptTrees)));
        all.add(other);
        return all.toArray(String[]::new);
    }

    @Test
    public void doubleOffersMagicAsWellAsTheMoves() {
        SagalandGameState state = position(2);
        roll(state, 2, 2);
        assertActions(state, moves(2, "Road 2"), magics(ALL_TREES), magics("Castle 1"), CHANGE);
    }

    @Test
    public void magicGoesOnlyToTreesWithNoPiece() {
        SagalandGameState state = position(4, "Tree A", "Tree C", "Road 4", "Tree M");
        roll(state, 1, 1);
        assertActions(state, moves(1, "Forest 5", "Forest 6"), magics(treesBut("Tree A", "Tree C", "Tree M")),
                magics("Castle 1"), CHANGE);
    }

    @Test
    public void magicGoesToTheKeyFromEverySpaceOfTheCastleRoad() {
        for (int i = 1; i <= 20; i++)
            assertMagicMoves("Castle " + i, treesAnd("Key"));
        assertMagicMoves("Castle Gate", treesAnd("Key"));
    }

    @Test
    public void magicGoesToTheFirstSpacePastTheBridgeFromElsewhere() {
        // Forest 25 to 31 and Forest 62 to 69 are paths on the castle's side of the river
        for (String from : List.of(VILLAGE, "Road 1", "Road 14", "Forest 1", "Forest 25", "Forest 27", "Forest 67", "Forest 69"))
            assertMagicMoves(from, treesAnd("Castle 1"));
        assertMagicMoves("Tree F", treesAnd("Castle 1", "Tree F"));
        assertMagicMoves("Tree M", treesAnd("Castle 1", "Tree M"));
    }

    @Test
    public void doubleRolledOnTheKeyOffersTreesAndChangingTheCard() {
        SagalandGameState state = position(2, "Key");
        FM.next(state, new RollDice());
        roll(state, 3, 3);
        // 3: Castle Gate, Castle 11, then Castle 10 or 12
        assertActions(state, moves(3, "Castle 10", "Castle 12"), magics(ALL_TREES), CHANGE);
    }

    @Test
    public void noMagicOnceADieHasBeenUsed() {
        SagalandGameState state = position(2, "Castle 10");
        roll(state, 3, 3);
        // Castle 11, Castle Gate, Key
        FM.next(state, move(3, "Key"));
        assertActions(state, namings(SPINDLE, ALL_TREES), STAY, moves(3, "Castle 10", "Castle 12"));
    }

    @Test
    public void magicToATreeLooksUnderItAndEndsTheTurn() {
        SagalandGameState state = position(3, "Road 3", "Tree C", "Castle 1");
        roll(state, 4, 4);
        FM.next(state, magic("Tree H"));
        assertPositions(state, "Tree H", "Tree C", "Castle 1");
        assertKnows(state, 0, "Tree H");
        assertKnows(state, 1);
        assertKnows(state, 2);
        assertEquals(List.of(Treasure.values()), deck(state));
        assertStartOfTurn(state, 1);
    }

    @Test
    public void magicFromTheKeyToATreeEndsTheTurn() {
        SagalandGameState state = position(2, "Key");
        roll(state, 4, 4);
        FM.next(state, magic("Tree B"));
        assertPositions(state, "Tree B", VILLAGE);
        assertKnows(state, 0, "Tree B");
        assertStartOfTurn(state, 1);
    }

    @Test
    public void magicPastTheBridgeSendsAPieceThereHomeAndEndsTheTurn() {
        SagalandGameState state = position(3, "Forest 27", "Castle 1", "Castle 2");
        roll(state, 6, 6);
        FM.next(state, magic("Castle 1"));
        assertPositions(state, "Castle 1", VILLAGE, "Castle 2");
        assertKnows(state, 0);
        assertStartOfTurn(state, 1);
    }

    @Test
    public void magicToTheKeySendsAPieceThereHomeAndLetsThePlayerNameATree() {
        SagalandGameState state = position(3, "Castle 1", "Castle 8", "Key");
        roll(state, 6, 6);
        FM.next(state, magic("Key"));
        assertPositions(state, "Key", "Castle 8", VILLAGE);
        // both dice are spent
        assertStillTurnOf(state, 0);
        assertActions(state, namings(SPINDLE, ALL_TREES), STAY);

        SagalandGameState right = (SagalandGameState) state.copy(), wrong = (SagalandGameState) state.copy();
        FM.next(right, name(SPINDLE, "Tree A"));
        assertCards(right, 0, SPINDLE);
        assertPositions(right, "Key", "Castle 8", VILLAGE);
        assertStartOfTurn(right, 1);

        FM.next(wrong, name(SPINDLE, "Tree B"));
        assertCards(wrong, 0);
        assertPositions(wrong, VILLAGE, "Castle 8", VILLAGE);
        assertStartOfTurn(wrong, 1);

        FM.next(state, new StayAtKey());
        assertPositions(state, "Key", "Castle 8", VILLAGE);
        assertStartOfTurn(state, 1);
    }

    @Test
    public void changingTheCardShufflesTheWholeDrawDeck() {
        SagalandGameState state = position(2, "Road 4");
        giveCards(state, 1, LAMP);
        roll(state, 2, 2);
        Set<Treasure> top = new HashSet<>(), bottom = new HashSet<>();
        for (int i = 0; i < 500; i++) {
            // each copy has its own random numbers
            SagalandGameState copy = (SagalandGameState) state.copy();
            FM.next(copy, new ChangeCard());
            List<Treasure> deck = deck(copy);
            assertEquals(12, deck.size());
            assertEquals(EnumSet.complementOf(EnumSet.of(LAMP)), new HashSet<>(deck));
            assertEquals(deck.get(0), copy.getWantedTreasure());
            assertCards(copy, 1, LAMP);
            assertPositions(copy, "Road 4", VILLAGE);
            assertStartOfTurn(copy, 1);
            top.add(deck.get(0));
            bottom.add(deck.get(11));
        }
        // any of the 12, the old top card too; missing one has a chance of (11/12)^500 = 1e-19
        assertEquals(EnumSet.complementOf(EnumSet.of(LAMP)), top);
        assertEquals(EnumSet.complementOf(EnumSet.of(LAMP)), bottom);
    }

    @Test
    public void changingTheCardOnTheKeyEndsTheTurnWithoutNaming() {
        SagalandGameState state = position(2, "Key", "Road 1");
        roll(state, 5, 5);
        FM.next(state, new ChangeCard());
        assertPositions(state, "Key", "Road 1");
        assertStartOfTurn(state, 1);
        // the new card can be named next turn
        playMoves(state, move(1, "Road 2"), move(2, "Road 4"));
        assertStillTurnOf(state, 0);
        assertActions(state, namings(state.getWantedTreasure(), ALL_TREES), List.of(new RollDice()));
    }

    @Test
    public void lastCardCannotBeChanged() {
        // five cards to win, so that nobody has won yet
        SagalandGameState state = position(params("cardsToWin", 5), 3, "Road 4");
        giveCards(state, 0, LAMP, GOLDEN_KEY, TABLE, GOOSE);
        giveCards(state, 1, BELT, BOOTS, FEATHER_BED, GOLDEN_BALL);
        giveCards(state, 2, CROWN, DOVES, SLIPPERS);
        roll(state, 1, 1);
        // the spindle and the mirror are left
        assertActions(state, moves(1, "Road 3", "Road 5"), magics(ALL_TREES), magics("Castle 1"), CHANGE);

        giveCards(state, 2, MIRROR);
        assertActions(state, moves(1, "Road 3", "Road 5"), magics(ALL_TREES), magics("Castle 1"));
        assertRefused(state, new ChangeCard());
    }

    private static void assertNoMagic(SagalandGameState state, String... to) {
        for (String space : to)
            assertRefused(state, magic(space));
        assertRefused(state, new ChangeCard());
    }

    @Test
    public void magicWithoutAFreshDoubleIsRefused() {
        SagalandGameState state = position(2, "Castle 10", "Road 4");
        roll(state, 3, 5);
        assertNoMagic(state, "Tree B", "Key");
        // one of a double has been used
        roll(state, 3, 3);
        FM.next(state, move(3, "Castle 13"));
        assertNoMagic(state, "Tree B", "Key");
        // the dice have not been rolled
        assertNoMagic(position(2, "Key"), "Tree B");
        // magic has been used to reach the key
        state = position(2, "Castle 10");
        roll(state, 3, 3);
        FM.next(state, magic("Key"));
        assertNoMagic(state, "Tree B");
    }

    private static void assertMagicRefused(String from, String... to) {
        SagalandGameState state = position(2, from, "Tree C");
        roll(state, 2, 2);
        for (String space : to)
            assertRefused(state, magic(space));
    }

    @Test
    public void magicToAnyOtherSpaceIsRefused() {
        // Tree C has a piece
        assertMagicRefused("Road 7", "Key", "Tree C", "Road 9", "Castle 2", "Forest 1");
        assertMagicRefused("Forest 67", "Key");
        assertMagicRefused("Tree A", "Tree A", "Key");
        assertMagicRefused("Castle 4", "Castle 1", "Castle Gate");
        assertMagicRefused("Castle 1", "Castle 1");
        assertMagicRefused("Key", "Key", "Castle 1");
    }
}
