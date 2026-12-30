package games.fokus;

import core.Game;
import games.fokus.actions.MoveStack;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static games.fokus.FokusTestUtils.*;
import static org.junit.Assert.*;

/**
 * The fast game, which is also won by taking enough pieces.
 */
public class FokusFastGameTest {

    private final FokusForwardModel fm = new FokusForwardModel();

    /**
     * Green has taken these pieces, by owner, and takes one more from the bottom of a stack of five. Every player still
     * has a stack.
     */
    private FokusGameState afterTaking(String colour, FokusParameters params, int... takenBefore) {
        int nPlayers = takenBefore.length;
        List<String> stacks = new ArrayList<>(List.of("3,3 G", "3,4 " + colour + "GGGG", "0,2 R"));
        if (nPlayers > 2) stacks.add("0,3 B");
        if (nPlayers > 3) stacks.add("0,4 Y");
        FokusGameState state = position(params, nPlayers, stacks.toArray(String[]::new));
        state.captures[0] = takenBefore.clone();
        fm.next(state, move("3,3", "3,4"));
        assertEquals("GGGGG", stackAt(state, "3,4"));
        return state;
    }

    private static FokusParameters fast(Object... namesAndValues) {
        FokusParameters params = params(namesAndValues);
        params.setParameterValue("fastGame", true);
        return params;
    }

    private static FokusParameters fastIndividuals(Object... namesAndValues) {
        FokusParameters params = fast(namesAndValues);
        params.setParameterValue("partners", false);
        return params;
    }

    @Test
    public void twoPlayersNeedSixOfTheOpponentsPieces() {
        assertWon(afterTaking("R", fast(), 0, 5), 0);
        // five from Red; Green's own pieces do not count, and 9 + 5 in all is no use either
        assertToAct(afterTaking("R", fast(), 9, 4), 1);
        assertToAct(afterTaking("G", fast(), 8, 5), 1);
    }

    @Test
    public void threePlayersNeedThreeFromEachOpponent() {
        // 6 in all, which is short of 10
        assertWon(afterTaking("R", fast(), 0, 3, 2), 0);
        assertWon(afterTaking("B", fast(), 0, 2, 3), 0);
        // 6 + 2 = 8 in all, but only two from Red
        assertToAct(afterTaking("R", fast(), 0, 6, 1), 1);
    }

    @Test
    public void fourIndividualsNeedTwoFromEachOpponent() {
        // 6 in all, which is short of 10
        assertWon(afterTaking("R", fastIndividuals(), 0, 2, 2, 1), 0);
        // 4 + 3 + 1 = 8 in all, but only one from Red
        assertToAct(afterTaking("Y", fastIndividuals(), 0, 4, 2, 1), 1);
    }

    @Test
    public void tenPiecesOfAnyColourWinWithThreeOrFourPlayers() {
        // Green's own pieces count, although all but the last of them have been placed again
        assertWon(afterTaking("G", fast(), 8, 1, 0), 0);
        assertToAct(afterTaking("G", fast(), 7, 1, 0), 1);
        assertWon(afterTaking("Y", fastIndividuals(), 4, 5, 0, 0), 0);
        assertToAct(afterTaking("Y", fastIndividuals(), 4, 4, 0, 0), 1);
    }

    @Test
    public void piecesNeededAreParameters() {
        assertWon(afterTaking("R", fast("fastCaptures2", 4), 0, 3), 0);
        assertWon(afterTaking("R", fast("fastCaptures3", 2), 0, 2, 1), 0);
        assertWon(afterTaking("R", fastIndividuals("fastCaptures4", 1), 0, 1, 1, 0), 0);
        assertWon(afterTaking("B", fast("fastTotalCaptures", 6), 5, 0, 0), 0);
    }

    @Test
    public void takingPiecesDoesNotWinWithPartnersOrInTheFullGame() {
        assertToAct(afterTaking("R", fast(), 9, 5, 5, 5), 1);
        assertToAct(afterTaking("R", params(), 9, 9), 1);
        assertToAct(afterTaking("R", params(), 9, 5, 5), 1);
        assertToAct(afterTaking("R", params("partners", false), 9, 5, 5, 5), 1);
    }

    @Test
    public void lastAbleToActAlsoWinsTheFastGame() {
        FokusGameState state = position(fast(), "3,3 G", "3,4 R");
        fm.next(state, move("3,3", "3,4"));
        assertWon(state, 0);
    }

    @Test
    public void fastWinOnTheLastTurnIsNotADraw() {
        FokusGameState state = position(fast("maxRounds", 1), "0,2 G", "3,3 R", "3,4 GRGRG");
        state.captures[1][0] = 5;
        fm.next(state, move("0,2", "0,3"));
        assertToAct(state, 1);
        // the sixth green piece
        fm.next(state, move("3,3", "3,4"));
        assertBoard(state, "0,3 G", "3,4 RGRGR");
        assertWon(state, 1);
    }

    @Test
    public void realGameEndsWithTheFirstCaptureThatIsEnough() {
        Game game = newGame(2, 3, fast("fastCaptures2", 1));
        FokusGameState state = (FokusGameState) game.getGameState();
        // Green and Red in turn build a stack of five on (2,4)
        int player = 0;
        for (MoveStack move : List.of(move("3,1", "3,2"), move("4,2", "4,3"), move("3,2", "3,4"), move("4,3", "4,5"),
                move("3,4", "6,4"), move("4,5", "1,5"), move("6,4", "2,4"))) {
            assertToAct(state, player);
            game.getForwardModel().next(state, move);
            player = 1 - player;
        }
        assertEquals("GGRRG", stackAt(state, "2,4"));
        assertToAct(state, 1);
        // Red's piece is the sixth, and the green one at the bottom comes off
        game.getForwardModel().next(state, move("2,5", "2,4"));
        assertOffBoard(state, new int[2], new int[2], new int[]{1, 0});
        assertWon(state, 1);
    }

    @Test(timeout = 20000)
    public void randomFastGamesEndWithTheRightResult() {
        assertRandomGamesEndWithTheRightResult(2, fast(), "3,3 G", "4,4 R", "2,5 GR");
        assertRandomGamesEndWithTheRightResult(3, fast(), "3,3 G", "3,4 B", "4,3 R");
        assertRandomGamesEndWithTheRightResult(4, fastIndividuals(), "3,3 G", "3,4 B", "4,4 Y", "4,3 R");
    }
}
