package games.scotlandyard;

import org.junit.Test;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static games.scotlandyard.ScotlandYardSetupTest.START_CARDS;
import static games.scotlandyard.ScotlandYardTestUtils.*;
import static games.scotlandyard.components.Ticket.*;
import static org.junit.Assert.*;

/**
 * The stations where Mr X could be, from what the detectives have seen. Most tests start from 74, the rulebook's example:
 * by taxi to 58, 73, 75 and 92, by bus to 58 and 94, and by underground to 46. Station 2 has only taxis, to 10 and 20.
 */
public class ScotlandYardPossibleStationsTest {

    @Test
    public void mrXStartsAtACardTheDetectivesDidNotDraw() {
        for (int nDetectives : new int[]{5, 3})
            for (long seed = 1; seed <= 5; seed++) {
                ScotlandYardGameState state = (ScotlandYardGameState)
                        newGame(3, seed, params("nDetectives", nDetectives)).getGameState();
                Set<Integer> cards = new TreeSet<>(START_CARDS);
                for (int station : state.detectiveStations)
                    cards.remove(station);
                assertEquals("18 cards less the detectives'", 18 - nDetectives, cards.size());
                assertEquals(List.copyOf(cards), state.getPossibleStations());
            }
    }

    @Test
    public void mrXStartsAtAnyOfHisOwnCardsIn2013() {
        ScotlandYardGameState state = (ScotlandYardGameState)
                newGame(3, 1, params("startCards", "Ravensburger2013")).getGameState();
        assertPossible(state, 35, 45, 51, 71, 78, 104, 106, 127, 132, 146, 166, 170, 172);
    }

    @Test
    public void hiddenMoveSpreadsFromEveryPossibleStation() {
        ScotlandYardGameState state = mrXAt74Or2(155, 198);
        play(state, mrX(58, TAXI));
        assertPossible(state, 10, 20, 58, 73, 75, 92);

        // there is no bus or underground at 2
        state = mrXAt74Or2(155, 198);
        play(state, mrX(58, BUS));
        assertPossible(state, 58, 94);
        state = mrXAt74Or2(155, 198);
        play(state, mrX(46, UNDERGROUND));
        assertPossible(state, 46);
    }

    private static ScotlandYardGameState mrXAt74Or2(int... detectives) {
        ScotlandYardGameState state = position(2, 74, detectives);
        setPossibleStations(state, 2, 74);
        return state;
    }

    @Test
    public void mrXHasNotMovedToADetective() {
        ScotlandYardGameState state = mrXAt74Or2(58, 10);
        play(state, mrX(73, TAXI));
        assertPossible(state, 20, 73, 75, 92);
    }

    @Test
    public void blackTicketSpreadsByAnyTransport() {
        ScotlandYardGameState state = position(params(), 2, 157, 26, 53);
        setPossibleStations(state, 74, 157);
        play(state, mrX(156, BLACK));
        // from 157: taxi 156, 158, 170; bus 133, 142, 156, 185; ferry 115, 194
        assertPossible(state, 46, 58, 73, 75, 92, 94, 115, 133, 142, 156, 158, 170, 185, 194);
    }

    @Test
    public void whereMrXReallyIsMakesNoDifference() {
        // from 46 a taxi goes to 33, 45, 47 and 61, and from 58 to 44, 45, 57, 59, 74 and 75
        ScotlandYardGameState at46 = position(2, 46, 155, 198);
        setPossibleStations(at46, 46, 58);
        ScotlandYardGameState at58 = position(2, 58, 155, 198);
        setPossibleStations(at58, 46, 58);

        play(at46, mrX(33, TAXI));
        assertPossible(at46, 33, 44, 45, 47, 57, 59, 61, 74, 75);
        play(at58, mrX(74, TAXI));
        assertPossible(at58, 33, 44, 45, 47, 57, 59, 61, 74, 75);
    }

    @Test
    public void surfacingShowsWhereMrXIs() {
        // this is his third move
        ScotlandYardGameState state = mrXAt74Or2(155, 198);
        state.travelLog = hiddenLog(2);
        play(state, mrX(58, TAXI));
        assertPossible(state, 58);

        // and the next one starts from there
        play(state, detective(0, 154, TAXI), detective(1, 199, TAXI), mrX(1, BUS));
        assertPossible(state, 1, 46, 74, 77);
    }

    @Test
    public void possibleStationsMoveOnWithEachMoveOfADoubleMove() {
        ScotlandYardGameState state = position(params(), 2, 74, 155, 198);
        play(state, DOUBLE_MOVE);
        assertPossible(state, 74);
        play(state, mrX(58, TAXI));
        assertPossible(state, 58, 73, 75, 92);
        // of those, only 58 has buses
        play(state, mrX(77, BUS));
        assertPossible(state, 1, 46, 74, 77);
    }

    @Test
    public void surfacingInADoubleMoveCountsOnlyForThatMove() {
        // the first of the two is his third move
        ScotlandYardGameState state = position(params(), 2, 74, 155, 198);
        state.travelLog = hiddenLog(2);
        play(state, DOUBLE_MOVE, mrX(58, TAXI));
        assertPossible(state, 58);
        play(state, mrX(45, TAXI));
        assertPossible(state, 44, 45, 57, 59, 74, 75);

        // here the second of the two is his third move
        state = position(params(), 2, 74, 155, 198);
        state.travelLog = hiddenLog(1);
        play(state, DOUBLE_MOVE, mrX(58, TAXI), mrX(45, TAXI));
        assertPossible(state, 45);
    }

    @Test
    public void mrXIsNotWhereADetectiveHasBeen() {
        ScotlandYardGameState state = position(2, 74, 57, 155);
        play(state, mrX(58, TAXI));
        assertPossible(state, 58, 73, 75, 92);
        play(state, detective(0, 73, TAXI));
        assertPossible(state, 58, 75, 92);
        // he could not have been at 154 in any case
        play(state, detective(1, 154, TAXI));
        assertPossible(state, 58, 75, 92);

        // From 58: 44, 45, 57, 59, 74, 75. From 75: 58, 59, 74, 94. From 92: 73, 74, 93. Detective 0 is now at 73, and no
        // longer at 57.
        play(state, mrX(45, TAXI));
        assertPossible(state, 44, 45, 57, 58, 59, 74, 75, 93, 94);
        // 73 does not come back when the detective leaves it
        play(state, detective(0, 57, TAXI));
        assertPossible(state, 44, 45, 58, 59, 74, 75, 93, 94);
    }

    @Test
    public void endingADoubleMoveEarlyShowsThatMrXHasNoSecondMove() {
        // He goes by taxi from 92 to 73, 74 or 93, and has one bus ticket left. There are no buses at 73, and at 93 only one
        // to 94, where detective 0 is. From 74 he could go on to 58, so he is not there.
        ScotlandYardGameState state = lastTaxiFrom92();
        play(state, DOUBLE_MOVE, mrX(73, TAXI));
        assertDetectiveToAct(state, 1, 0);
        assertPossible(state, 73, 93);

        // after an ordinary move, nobody expects a second one
        state = lastTaxiFrom92();
        play(state, mrX(73, TAXI));
        assertDetectiveToAct(state, 1, 0);
        assertPossible(state, 73, 74, 93);
    }

    @Test
    public void goingOnWithADoubleMoveShowsThatMrXHasASecondMove() {
        // as above, but at 74, the only one of the three stations with a second move
        ScotlandYardGameState state = lastTaxiFrom92();
        play(state, DOUBLE_MOVE, mrX(74, TAXI));
        assertToAct(state, 0);
        assertPossible(state, 74);
    }

    @Test
    public void newRoundShowsThatMrXCanMove() {
        // Mr X goes by his last taxi from 92 to 73, 74 or 93, and has a bus ticket left. Detective 0 gives him one for the
        // underground. Station 73 has only taxis, so if he were there the game would be over.
        ScotlandYardGameState state = position(2, 92, 140, 155);
        setMrXTickets(state, 1, 1, 0);
        setDetectiveTickets(state, 0, 0, 0, 2);
        setDetectiveTickets(state, 1, 0, 0, 0);
        play(state, mrX(74, TAXI));
        assertPossible(state, 73, 74, 93);
        play(state, detective(0, 153, UNDERGROUND));
        assertToAct(state, 0);
        assertPossible(state, 74, 93);
    }

    private static ScotlandYardGameState lastTaxiFrom92() {
        ScotlandYardGameState state = position(params(), 2, 92, 94, 155);
        setMrXTickets(state, 1, 1, 0);
        return state;
    }
}
