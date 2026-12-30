package games.scotlandyard;

import core.actions.AbstractAction;
import org.junit.Test;

import java.util.List;

import static games.scotlandyard.ScotlandYardTestUtils.*;
import static games.scotlandyard.components.Ticket.*;
import static org.junit.Assert.*;

/**
 * The rule of ScotlandYardParameters.cutOff. Many of the tests use station 1. From there taxis go to 8 and 9, a bus to 58
 * (past 8, 18, 31 and 44), and a bus and the underground to 46 (both past 9, 20 and 33). Mr X has no black tickets or
 * double moves unless a test says so.
 */
public class ScotlandYardCutOffTest {

    private static ScotlandYardGameState cutOffPosition(int nPlayers, int mrX, int... detectives) {
        return position(ordinaryParams("cutOff", true), nPlayers, mrX, detectives);
    }

    @Test
    public void mrXCannotPassADetective() {
        // The underground to 140 passes 154. The bus to 184 and the underground to 185 pass 167.
        assertActions(cutOffPosition(2, 153, 154, 167), mrXMoves(TAXI, 139, 152, 166), mrXMoves(BUS, 124, 180),
                mrXMoves(UNDERGROUND, 111, 163));
        // without the rule, only 154 and 167 themselves are closed to him
        assertActions(position(2, 153, 154, 167), mrXMoves(TAXI, 139, 152, 166), mrXMoves(BUS, 124, 180, 184),
                mrXMoves(UNDERGROUND, 111, 140, 163, 185));
    }

    @Test
    public void detectiveAnywhereOnTheWayCutsTheLine() {
        List<AbstractAction> taxis = mrXMoves(TAXI, 8, 9), busTo58 = mrXMoves(BUS, 58), busTo46 = mrXMoves(BUS, 46),
                undergroundTo46 = mrXMoves(UNDERGROUND, 46);
        assertActions(cutOffPosition(2, 1, 9), mrXMoves(TAXI, 8), busTo58);
        assertActions(cutOffPosition(2, 1, 20), taxis, busTo58);
        assertActions(cutOffPosition(2, 1, 33), taxis, busTo58);
        assertActions(cutOffPosition(2, 1, 18), taxis, busTo46, undergroundTo46);
        assertActions(cutOffPosition(2, 1, 44), taxis, busTo46, undergroundTo46);
        // 47 is beyond 46, and on neither line
        assertActions(cutOffPosition(2, 1, 47), taxis, busTo46, busTo58, undergroundTo46);
        // the lines are cut in the other direction too, from 46 to 1
        assertActions(cutOffPosition(2, 46, 20), mrXMoves(TAXI, 33, 45, 47, 61), mrXMoves(BUS, 34, 58, 78),
                mrXMoves(UNDERGROUND, 13, 74, 79));
    }

    @Test
    public void blackTicketDoesNotPassADetectiveEither() {
        ScotlandYardGameState state = cutOffPosition(2, 1, 9);
        setMrXTickets(state, 0, 0, 0, 1);
        assertActions(state, mrXMoves(BLACK, 8, 58));
        // without the rule, both the bus and the underground go to 46
        state = position(2, 1, 9);
        setMrXTickets(state, 0, 0, 0, 1);
        assertActions(state, mrXMoves(BLACK, 8, 46, 58));
    }

    @Test
    public void detectivesPassEachOtherAndMrX() {
        // The bus from 34 to 46 passes detective 0 at 47, so Mr X cannot take it. The underground from 13 to 46 passes both
        // Mr X at 34 and detective 0 at 47, and detective 1 can take it.
        ScotlandYardGameState state = cutOffPosition(3, 34, 47, 13);
        assertActions(state, mrXMoves(TAXI, 10, 22, 48), mrXMoves(BUS, 22, 63));
        detectiveToAct(state, 1);
        assertActions(state, detectiveMoves(1, TAXI, 4, 14, 23, 24), detectiveMoves(1, BUS, 14, 23, 52),
                detectiveMoves(1, UNDERGROUND, 46, 67, 89));
    }

    @Test
    public void passingADetectiveIsRefused() {
        assertIllegal(cutOffPosition(2, 153, 154), mrX(140, UNDERGROUND));
        ScotlandYardGameState state = cutOffPosition(2, 1, 9);
        setMrXTickets(state, 3, 3, 3, 3);
        assertIllegal(state, mrX(46, BUS));
        assertIllegal(state, mrX(46, BLACK));
    }

    @Test
    public void mrXLosesWhenAllHisWaysAreHeldOrCutOff() {
        // with detectives at 8 and 9, he has plenty of tickets but no way out of 1
        ScotlandYardGameState state = shutInAt1(true);
        assertFalse(state.canMrXMove());
        assertDetectivesWon(state);
        assertFalse(state.isMrXCaught());

        // without the rule, he goes by bus or underground
        state = shutInAt1(false);
        assertTrue(state.canMrXMove());
        assertToAct(state, 0);
        assertActions(state, mrXMoves(BUS, 46, 58), mrXMoves(UNDERGROUND, 46));
    }

    private static ScotlandYardGameState shutInAt1(boolean cutOff) {
        ScotlandYardGameState state = position(ordinaryParams("cutOff", cutOff), 3, 9, 18, 20);
        play(state, mrX(1, TAXI), detective(0, 8, TAXI), detective(1, 9, TAXI));
        return state;
    }

    @Test
    public void possibleStationsDoNotSpreadPastADetective() {
        // The underground goes from 46 to 1, 13, 74 (past 45) and 79, and from 153 to 111, 140 (past 154), 163 and 185.
        ScotlandYardGameState state = cutOffPosition(2, 46, 45, 154);
        setPossibleStations(state, 46, 153);
        play(state, mrX(13, UNDERGROUND));
        assertPossible(state, 1, 13, 79, 111, 163, 185);

        // with a black ticket he could go from 1 to 8 or 58, but not to 46, and from 2 to 10 or 20
        state = cutOffPosition(2, 1, 9);
        setMrXTickets(state, 0, 0, 0, 1);
        setPossibleStations(state, 1, 2);
        play(state, mrX(8, BLACK));
        assertPossible(state, 8, 10, 20, 58);
    }

    @Test
    public void newRoundShowsThatMrXIsNotShutIn() {
        // He goes from 9 to 1 or 19. The detectives go to 8 and 9, so he could not move at 1; from 19 a taxi goes to 32.
        ScotlandYardGameState state = from9To19(true);
        assertToAct(state, 0);
        assertPossible(state, 19);
        // without the rule, he could leave 1 by bus or underground
        state = from9To19(false);
        assertToAct(state, 0);
        assertPossible(state, 1, 19);
    }

    private static ScotlandYardGameState from9To19(boolean cutOff) {
        ScotlandYardGameState state = position(ordinaryParams("cutOff", cutOff), 3, 9, 18, 20);
        play(state, mrX(19, TAXI));
        assertPossible(state, 1, 19);
        play(state, detective(0, 8, TAXI), detective(1, 9, TAXI));
        return state;
    }

    @Test
    public void doubleMoveEndsWhenTheSecondMoveIsCutOff() {
        // He uses his last taxi ticket to go from 8 to 1 or 19, and has a bus ticket left. There are no buses at 19, and the
        // detectives at 9 and 18 cut off both bus lines from 1.
        ScotlandYardGameState state = doubleMoveFrom8To1(true);
        assertDetectiveToAct(state, 1, 0);
        assertEquals(0, state.getDoubleMoveLegs());
        assertPossible(state, 1, 19);

        // without the rule he goes on, which shows that he is at 1
        state = doubleMoveFrom8To1(false);
        assertToAct(state, 0);
        assertPossible(state, 1);
        assertActions(state, mrXMoves(BUS, 46, 58));
    }

    private static ScotlandYardGameState doubleMoveFrom8To1(boolean cutOff) {
        ScotlandYardGameState state = position(params("cutOff", cutOff), 3, 8, 9, 18);
        setMrXTickets(state, 1, 1, 0);
        play(state, DOUBLE_MOVE, mrX(1, TAXI));
        return state;
    }
}
