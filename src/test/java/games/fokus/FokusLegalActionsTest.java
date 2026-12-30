package games.fokus;

import core.actions.AbstractAction;
import games.fokus.actions.MoveStack;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static games.fokus.FokusTestUtils.*;
import static org.junit.Assert.*;

/**
 * The actions offered to a player, and who can act at all.
 */
public class FokusLegalActionsTest {

    private final FokusForwardModel fm = new FokusForwardModel();

    @Test
    public void everySinglePieceMovesOneSquareAtTheStart() {
        FokusGameState state = (FokusGameState) newGame(2, 1).getGameState();
        String[] greenWithFourNeighbours = {"3,1", "4,1", "1,2", "2,2", "5,2", "6,2", "3,3", "4,3",
                "1,4", "2,4", "5,4", "6,4", "3,5", "4,5", "2,6", "5,6"};
        List<AbstractAction> expected = new ArrayList<>();
        for (String from : greenWithFourNeighbours)
            sq(from).neighbours().forEach(to -> expected.add(new MoveStack(sq(from), to)));
        // the other two are in the bottom corners of the 6x6 centre, with two sides off the board
        expected.addAll(moves("1,6", "1,5", "2,6"));
        expected.addAll(moves("6,6", "6,5", "5,6"));
        // 16 x 4 + 2 x 2
        assertEquals(68, expected.size());
        assertActions(state, expected);
    }

    @Test
    public void eachNumberOfPiecesFromTheTopMovesThatManySquares() {
        // Red's stack holds more green pieces than red, but only its top counts
        FokusGameState state = position("3,3 RRG", "2,2 GGGR");
        assertActions(state, moves("3,3",
                "4,3", "2,3", "3,4", "3,2",
                "5,3", "1,3", "3,5", "3,1",
                "6,3", "0,3", "3,6", "3,0"));
    }

    @Test
    public void movesDoNotLeaveTheBoardAtTheCutCorners() {
        FokusGameState state = position("1,1 RG", "0,2 G", "5,7 RRRRG", "6,2 R");
        assertActions(state,
                // (0,1) and (1,0) are cut off
                moves("1,1", "2,1", "1,2", "3,1", "1,3"),
                moves("0,2", "1,2", "0,3"),
                // up to 5 north; west only as far as (2,7), as (1,7) and (0,7) are cut off; (6,7) is too
                moves("5,7", "5,6", "5,5", "5,4", "5,3", "5,2", "4,7", "3,7", "2,7"));
    }

    @Test
    public void otherStacksNeitherBlockNorLimitAMove() {
        // squares to land on hold full stacks and stacks of both colours; those one away are jumped to go two
        FokusGameState state = position("3,3 RG", "4,3 R", "5,3 GGGGR", "3,4 RRRRR", "3,2 GR", "2,3 GR");
        assertActions(state, moves("3,3", "4,3", "5,3", "3,4", "3,5", "3,2", "3,1", "2,3", "1,3"));
    }

    @Test
    public void redMovesOnlyRedStacks() {
        FokusGameState state = position("3,3 RRG", "2,0 GR");
        fm.next(state, move("3,3", "3,2"));
        // Green's move uncovered a red stack of two on (3,3)
        assertActions(state,
                moves("2,0", "3,0", "2,1", "4,0", "2,2"),
                moves("3,3", "4,3", "2,3", "3,4", "3,2", "5,3", "1,3", "3,5", "3,1"));
    }

    @Test
    public void reservePieceMayGoOnAnySquareOrAStackMayMove() {
        FokusGameState state = position("3,3 G", "6,4 RRRRR");
        state.reserves[0] = 2;
        assertActions(state, moves("3,3", "4,3", "2,3", "3,4", "3,2"), placementsEverywhere());
    }

    @Test
    public void opponentsReserveIsNotOffered() {
        FokusGameState state = position("3,3 G", "6,4 R");
        state.reserves[1] = 1;
        assertActions(state, moves("3,3", "4,3", "2,3", "3,4", "3,2"));
    }

    @Test
    public void playerCanActWithAStackOrAReservePiece() {
        // Green has pieces, but every one is under a red piece
        FokusGameState state = position("3,3 GGR");
        assertFalse(state.canAct(0));
        assertTrue(state.canAct(1));
        state.reserves[0] = 1;
        assertTrue(state.canAct(0));

        arrange(state, "3,3 RG");
        state.reserves[0] = 0;
        assertTrue(state.canAct(0));
        assertFalse(state.canAct(1));
    }
}
