package games.scotlandyard;

import games.scotlandyard.components.LogEntry;
import org.junit.Test;

import java.util.List;
import java.util.Random;
import java.util.function.Supplier;

import static games.scotlandyard.ScotlandYardTestUtils.*;
import static games.scotlandyard.components.LogEntry.HIDDEN;
import static games.scotlandyard.components.Ticket.*;
import static org.junit.Assert.*;

/**
 * Whole games, some with chosen moves and some with random ones.
 */
public class ScotlandYardGameFlowTest {

    @Test
    public void mrXIsHuntedDownInTheFourthRound() {
        // player 1 has detectives 0 to 2, and player 2 has 3 and 4
        ScotlandYardGameState state = (ScotlandYardGameState) newGame(3, 1).getGameState();
        placePawns(state, 74, 13, 26, 91, 138, 155);
        // Mr X has 4 + 3 + 3 + 5 = 15 tickets, and the detectives 5 x 22
        assertEquals(125, ticketsHeld(state));

        // the detectives know that he was at 74, from which the underground goes only to 46
        play(state, mrX(46, UNDERGROUND));
        assertPossible(state, 46);
        assertDetectiveToAct(state, 1, 0);
        play(state, detective(0, 52, BUS), detective(1, 15, TAXI), detective(2, 107, TAXI));
        assertDetectiveToAct(state, 2, 3);
        play(state, detective(3, 152, TAXI), detective(4, 156, TAXI));
        assertToAct(state, 0);
        assertEquals(1, state.getRoundCounter());
        // Mr X has used an underground ticket, and been given one for a bus and four for taxis
        assertTickets(state.mrXTickets, 8, 4, 2, 5);
        assertEquals(124, ticketsHeld(state));

        play(state, mrX(58, BUS));
        assertPossible(state, 1, 34, 58, 78);
        play(state, detective(0, 13, BUS), detective(1, 26, TAXI), detective(2, 91, TAXI),
                detective(3, 138, TAXI), detective(4, 155, TAXI));
        // no detective has been to any of these stations
        assertPossible(state, 1, 34, 58, 78);
        assertEquals(2, state.getRoundCounter());
        assertTickets(state.mrXTickets, 12, 4, 2, 5);
        assertEquals(List.of(new LogEntry(UNDERGROUND, HIDDEN), new LogEntry(BUS, HIDDEN)), state.getTravelLog());

        // he surfaces at 45, and detective 0 takes the underground to 46, next to him
        play(state, mrX(45, TAXI));
        assertPossible(state, 45);
        play(state, detective(0, 46, UNDERGROUND), detective(1, 39, TAXI), detective(2, 107, TAXI),
                detective(3, 152, TAXI), detective(4, 156, TAXI));
        assertEquals(3, state.getRoundCounter());
        assertTickets(state.mrXTickets, 15, 4, 3, 5);
        assertArrayEquals(new int[]{46, 39, 107, 152, 156}, state.detectiveStations);

        // from 45 a taxi also goes to 46, but detective 0 is there
        play(state, mrX(58, TAXI));
        assertPossible(state, 32, 58, 59, 60);
        assertDetectiveToAct(state, 1, 0);
        play(state, detective(0, 58, BUS));
        assertDetectivesWon(state);
        assertEquals(List.of(new LogEntry(UNDERGROUND, HIDDEN), new LogEntry(BUS, HIDDEN), new LogEntry(TAXI, 45),
                new LogEntry(TAXI, HIDDEN)), state.getTravelLog());
        // detective 0 used three bus tickets and one underground; the others three taxi tickets each
        assertTickets(state.detectiveTickets[0], 10, 5, 3, 0);
        for (int d = 1; d < 5; d++)
            assertTickets(state.detectiveTickets[d], 7, 8, 4, 0);
        assertTickets(state.mrXTickets, 14, 5, 3, 5);
        // Mr X has made four moves
        assertEquals(121, ticketsHeld(state));
    }

    @Test
    public void mrXTakesTheFerryAndIsCaughtWhenHeDoublesBack() {
        // player 1 has detectives 0 to 2, and player 2 has 3 and 4
        ScotlandYardGameState state = (ScotlandYardGameState) newGame(3, 1).getGameState();
        placePawns(state, 170, 13, 26, 91, 138, 53);

        play(state, mrX(157, TAXI));
        assertPossible(state, 157, 159, 185);
        play(state, detective(0, 14, TAXI), detective(1, 15, TAXI), detective(2, 107, TAXI),
                detective(3, 152, TAXI), detective(4, 40, TAXI));
        assertEquals(1, state.getRoundCounter());
        assertTickets(state.mrXTickets, 8, 3, 3, 5);

        // two ferries in one turn; the second is his third move, so he surfaces at 108
        play(state, DOUBLE_MOVE, mrX(115, BLACK));
        // from 157: taxi 156, 158, 170; bus 133, 142, 156, 185; ferry 115, 194. From 159: taxi 158, 170, 172, 186, 198.
        // From 185: taxi 170, 184, 186; bus 157, 184, 187; underground 128, 153.
        assertPossible(state, 115, 128, 133, 142, 153, 156, 157, 158, 170, 172, 184, 185, 186, 187, 194, 198);
        play(state, mrX(108, BLACK));
        assertPossible(state, 108);
        assertEquals(List.of(new LogEntry(TAXI, HIDDEN), new LogEntry(BLACK, HIDDEN), new LogEntry(BLACK, 108)),
                state.getTravelLog());
        assertDetectiveToAct(state, 1, 0);
        assertEquals(1, state.getRoundCounter());
        play(state, detective(0, 13, TAXI), detective(1, 26, TAXI), detective(2, 119, TAXI), detective(3, 138, TAXI),
                detective(4, 53, TAXI));
        assertToAct(state, 0);
        assertEquals(2, state.getRoundCounter());
        assertTickets(state.mrXTickets, 13, 3, 3, 3);
        assertEquals(1, state.getDoubleMoves());

        // He goes away and back, and detective 2 finds him where he was last seen. From 108 a taxi could also go to 105, but
        // not to 119, where detective 2 is.
        play(state, DOUBLE_MOVE, mrX(117, TAXI));
        assertPossible(state, 105, 117);
        play(state, mrX(108, BLACK));
        // from 105: taxi 89, 90, 91, 106, 108; bus 72, 87, 89, 107, 108. From 117: taxi 88, 108, 116, 129.
        assertPossible(state, 72, 87, 88, 89, 90, 91, 106, 107, 108, 116, 129);
        assertEquals(0, state.getDoubleMoves());
        assertDetectiveToAct(state, 1, 0);
        play(state, detective(0, 14, TAXI), detective(1, 15, TAXI), detective(2, 108, TAXI));
        assertDetectivesWon(state);
        assertEquals(2, state.getRoundCounter());
        assertEquals(List.of(new LogEntry(TAXI, HIDDEN), new LogEntry(BLACK, HIDDEN), new LogEntry(BLACK, 108),
                new LogEntry(TAXI, HIDDEN), new LogEntry(BLACK, HIDDEN)), state.getTravelLog());
        // 4 taxi tickets and 13 from the detectives, less two used; 5 black, less three used
        assertTickets(state.mrXTickets, 15, 3, 3, 2);
        // 125 at the start, and Mr X has made five moves
        assertEquals(120, ticketsHeld(state));
    }

    @Test
    public void mrXIsCaughtByADetectiveWhoMovesOutOfOrder() {
        // the 2013 rules; player 1 has detectives 0 to 2, and player 2 has 3 and 4
        ScotlandYardGameState state = (ScotlandYardGameState) newGame(3, 1, ravensburger2013()).getGameState();
        placePawns(state, 127, 26, 117, 103, 138, 141);
        // Mr X has 2 + 5 + 3 + 5 = 15 tickets, and the detectives 5 x 23
        assertEquals(130, ticketsHeld(state));

        play(state, mrX(126, TAXI));
        assertDetectivesToAct(state, 1, 0, 1, 2);
        play(state, detective(2, 86, TAXI));
        assertDetectivesToAct(state, 1, 0, 1);
        play(state, detective(0, 15, TAXI), detective(1, 108, TAXI));
        assertDetectivesToAct(state, 2, 3, 4);
        play(state, detective(4, 133, TAXI));
        assertDetectivesToAct(state, 2, 3);
        play(state, detective(3, 152, TAXI));
        assertToAct(state, 0);
        assertEquals(1, state.getRoundCounter());
        assertTickets(state.mrXTickets, 6, 5, 3, 5);

        play(state, mrX(127, TAXI), detective(1, 116, BUS), detective(2, 104, TAXI), detective(0, 29, BUS));
        assertDetectivesToAct(state, 2, 3, 4);
        // detective 3 has not moved, but the game is over
        play(state, detective(4, 127, BUS));
        assertDetectivesWon(state);
        assertEquals(1, state.getRoundCounter());
        assertArrayEquals(new int[]{29, 116, 104, 152, 127}, state.detectiveStations);
        int[][] left = {{10, 7}, {10, 7}, {9, 8}, {10, 8}, {10, 7}};
        for (int d = 0; d < 5; d++)
            assertTickets(state.detectiveTickets[d], left[d][0], left[d][1], 4, 0);
        // six taxi and three bus tickets from the detectives, and he has used two for taxis
        assertTickets(state.mrXTickets, 6, 8, 3, 5);
        assertEquals(128, ticketsHeld(state));
    }

    @Test(timeout = 20000)
    public void randomGamesEndWithTheRightResult() {
        boolean doubleMovePlayed = false;
        for (int nPlayers = 2; nPlayers <= 6; nPlayers++)
            for (long seed = 1; seed <= 4; seed++)
                doubleMovePlayed |= playRandomGame(nPlayers, seed, params()).getDoubleMoves() < 2;
        assertTrue("no game had a double move", doubleMovePlayed);
    }

    // Mr X is more often short of tickets in these
    @Test(timeout = 20000)
    public void randomGamesWithOrdinaryMovesOnlyEndWithTheRightResult() {
        for (int nPlayers = 2; nPlayers <= 6; nPlayers++)
            for (long seed = 1; seed <= 4; seed++)
                playRandomGame(nPlayers, seed, ordinaryParams());
    }

    // with one taxi and one underground ticket at the start, he may have no second move in a double move
    @Test(timeout = 20000)
    public void randomGamesWithDoubleMovesCutShortEndWithTheRightResult() {
        // one generator for all the games, as those with seeds 1, 2, 3... all begin with much the same number
        Random rnd = new Random(1);
        RareEvents events = new RareEvents();
        for (int nPlayers = 2; nPlayers <= 6; nPlayers++)
            for (long seed = 1; seed <= 6; seed++) {
                ScotlandYardParameters params = params("mrXTaxiTickets", 1, "mrXBusTickets", 0,
                        "mrXUndergroundTickets", 1, "blackTickets", 0);
                ScotlandYardTestUtils.playRandomGame(
                        (ScotlandYardGameState) newGame(nPlayers, seed, params).getGameState(), rnd, events);
            }
        assertTrue("no double move was cut short", events.doubleMovesCutShort > 0);
    }

    @Test(timeout = 20000)
    public void randomGamesWithTheRulesOf2013EndWithTheRightResult() {
        for (int nPlayers = 2; nPlayers <= 6; nPlayers++)
            for (long seed = 1; seed <= 4; seed++)
                playRandomGame(nPlayers, seed, ravensburger2013());
    }

    private static ScotlandYardGameState playRandomGame(int nPlayers, long seed, ScotlandYardParameters params) {
        ScotlandYardGameState state = (ScotlandYardGameState) newGame(nPlayers, seed, params).getGameState();
        ScotlandYardTestUtils.playRandomGame(state, new Random(seed), new RareEvents());
        return state;
    }

    // as mrXIsHuntedDownInTheFourthRound, but he surfaces by choice on his second move
    @Test
    public void mrXSurfacesByChoiceAndIsHuntedDown() {
        // player 1 has detectives 0 to 2, and player 2 has 3 and 4
        ScotlandYardGameState state = (ScotlandYardGameState)
                newGame(3, 1, params("voluntarySurfacing", true)).getGameState();
        placePawns(state, 74, 13, 26, 91, 138, 155);
        play(state, mrX(46, UNDERGROUND), STAY_HIDDEN, detective(0, 52, BUS), detective(1, 15, TAXI),
                detective(2, 107, TAXI), detective(3, 152, TAXI), detective(4, 156, TAXI));
        assertToAct(state, 0);
        assertEquals(1, state.getRoundCounter());
        assertTickets(state.mrXTickets, 8, 4, 2, 5);

        play(state, mrX(58, BUS));
        assertPossible(state, 1, 34, 58, 78);
        play(state, SURFACE);
        assertPossible(state, 58);
        play(state, take(0, UNDERGROUND), take(1, TAXI), take(2, BUS), take(3, TAXI), take(4, UNDERGROUND));
        assertEquals(List.of(new LogEntry(UNDERGROUND, HIDDEN), new LogEntry(BUS, 58)), state.getTravelLog());
        // one bus ticket used, and two taxi, one bus and two underground tickets taken
        assertTickets(state.mrXTickets, 10, 4, 4, 5);
        assertDetectiveToAct(state, 1, 0);
        assertEquals(1, state.getRoundCounter());
        play(state, detective(0, 13, BUS), detective(1, 26, TAXI), detective(2, 91, TAXI), detective(3, 138, TAXI),
                detective(4, 155, TAXI));
        assertEquals(2, state.getRoundCounter());

        // this is his third move, on which he has to surface, and so takes no tickets
        play(state, mrX(45, TAXI));
        assertPossible(state, 45);
        assertDetectiveToAct(state, 1, 0);
        play(state, detective(0, 46, UNDERGROUND), detective(1, 39, TAXI), detective(2, 107, TAXI),
                detective(3, 152, TAXI), detective(4, 156, TAXI));

        play(state, mrX(58, TAXI), STAY_HIDDEN);
        assertPossible(state, 32, 58, 59, 60);
        play(state, detective(0, 58, BUS));
        assertDetectivesWon(state);
        assertEquals(List.of(new LogEntry(UNDERGROUND, HIDDEN), new LogEntry(BUS, 58), new LogEntry(TAXI, 45),
                new LogEntry(TAXI, HIDDEN)), state.getTravelLog());
        // detective 0 used three bus tickets and one underground, the others three taxi tickets, and each lost one more
        int[][] left = {{10, 5, 2}, {6, 8, 4}, {7, 7, 4}, {6, 8, 4}, {7, 8, 3}};
        for (int d = 0; d < 5; d++)
            assertTickets(state.detectiveTickets[d], left[d][0], left[d][1], left[d][2], 0);
        assertTickets(state.mrXTickets, 16, 6, 5, 5);
        // 125 at the start, and Mr X has made four moves
        assertEquals(121, ticketsHeld(state));
    }

    @Test
    public void mrXIsShutInByDetectivesOnHisLines() {
        ScotlandYardGameState state = (ScotlandYardGameState) newGame(3, 1, params("cutOff", true)).getGameState();
        placePawns(state, 20, 32, 33, 91, 138, 155);
        // from 20 a taxi goes to 2 and 9, and to 33, where detective 1 is
        play(state, mrX(9, TAXI));
        assertPossible(state, 2, 9);
        play(state, detective(0, 19, TAXI), detective(1, 20, TAXI), detective(2, 107, TAXI), detective(3, 152, TAXI),
                detective(4, 156, TAXI));
        assertToAct(state, 0);
        // he could go from 2 to 10 or from 9 to 1, as detectives are at 19 and 20
        play(state, mrX(1, TAXI));
        assertPossible(state, 1, 10);
        play(state, detective(0, 8, TAXI), detective(1, 9, TAXI), detective(2, 91, TAXI), detective(3, 138, TAXI));
        assertTrue(state.isNotTerminal());
        play(state, detective(4, 155, TAXI));
        // Taxis from 1 go to 8 and 9, and its other lines pass one of those. His black tickets and double moves are no help.
        assertDetectivesWon(state);
        assertFalse(state.isMrXCaught());
        assertEquals(2, state.getRoundCounter());
        assertTickets(state.mrXTickets, 12, 3, 3, 5);
        assertEquals(2, state.getDoubleMoves());
    }

    @Test(timeout = 20000)
    public void randomGamesWithVoluntarySurfacingEndWithTheRightResult() {
        RareEvents events = randomGames(() -> params("voluntarySurfacing", true));
        assertTrue("Mr X never surfaced by choice", events.surfacedByChoice > 0);

        // with 7 tickets each at the start, detectives run out of them, and some lose their last one to Mr X
        events = randomGames(() -> params("voluntarySurfacing", true, "taxiTickets", 4, "busTickets", 2,
                "undergroundTickets", 1, "mrXTaxiTickets", 1, "mrXBusTickets", 0, "blackTickets", 0));
        assertTrue("nobody lost their last ticket to Mr X", events.lastTicketsTaken > 0);
    }

    @Test(timeout = 20000)
    public void randomGamesWithCutOffEndWithTheRightResult() {
        RareEvents events = randomGames(() -> params("cutOff", true));
        assertTrue("no detective cut Mr X off", events.turnsCutOff > 0);
    }

    // with the rules of 2013, so that the detectives also move in any order
    @Test(timeout = 20000)
    public void randomGamesWithBothOptionalRulesEndWithTheRightResult() {
        RareEvents events = randomGames(() -> {
            ScotlandYardParameters params = ravensburger2013();
            params.setParameterValue("voluntarySurfacing", true);
            params.setParameterValue("cutOff", true);
            return params;
        });
        assertTrue("Mr X never surfaced by choice", events.surfacedByChoice > 0);
        assertTrue("no detective cut Mr X off", events.turnsCutOff > 0);
    }

    private static RareEvents randomGames(Supplier<ScotlandYardParameters> params) {
        Random rnd = new Random(1);
        RareEvents events = new RareEvents();
        for (int nPlayers = 2; nPlayers <= 6; nPlayers++)
            for (long seed = 1; seed <= 3; seed++)
                ScotlandYardTestUtils.playRandomGame(
                        (ScotlandYardGameState) newGame(nPlayers, seed, params.get()).getGameState(), rnd, events);
        return events;
    }
}
