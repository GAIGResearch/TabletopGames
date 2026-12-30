package games.scotlandyard;

import org.junit.Test;

import java.util.*;
import java.util.stream.IntStream;

import static games.scotlandyard.ScotlandYardTestUtils.*;
import static org.junit.Assert.*;

/**
 * The start of the game, and who has which detectives.
 */
public class ScotlandYardSetupTest {

    static final Set<Integer> START_CARDS = Set.of(13, 26, 29, 34, 50, 53, 91, 94, 103, 112, 117, 132, 138, 141,
            155, 174, 197, 198);

    private static ScotlandYardGameState setup(int nPlayers, long seed) {
        return (ScotlandYardGameState) newGame(nPlayers, seed).getGameState();
    }

    @Test
    public void everyoneStartsWithTheTicketsOfTheirSide() {
        for (int nPlayers = 2; nPlayers <= 6; nPlayers++) {
            ScotlandYardGameState state = setup(nPlayers, nPlayers);
            assertEquals(5, state.getNDetectives());
            for (int d = 0; d < 5; d++)
                assertTickets(state.detectiveTickets[d], 10, 8, 4, 0);
            assertTickets(state.mrXTickets, 4, 3, 3, 5);
            assertEquals(2, state.getDoubleMoves());
            assertEquals(0, state.getDoubleMoveLegs());
            assertEquals(List.of(), state.getTravelLog());
            assertArrayEquals(new boolean[]{true, true, true, true, true}, state.toMove);
            assertToAct(state, 0);
            assertEquals(0, state.getRoundCounter());
            assertFalse(state.isMrXCaught());
        }
    }

    @Test
    public void everyoneStartsAtADifferentStationOfTheStartCards() {
        Set<Integer> mrXStations = new HashSet<>(), detectiveStations = new HashSet<>();
        for (long seed = 1; seed <= 200; seed++) {
            ScotlandYardGameState state = setup(2, seed);
            Set<Integer> occupied = new HashSet<>();
            occupied.add(state.mrXStation);
            for (int station : state.detectiveStations)
                occupied.add(station);
            assertEquals("Mr X and five detectives", 6, occupied.size());
            assertTrue(occupied.toString(), START_CARDS.containsAll(occupied));
            mrXStations.add(state.mrXStation);
            detectiveStations.add(state.detectiveStations[0]);
        }
        // the chance that a given card is never drawn in 200 games is (17/18)^200, or 1 in 90,000
        assertEquals(START_CARDS, mrXStations);
        assertEquals(START_CARDS, detectiveStations);
    }

    @Test
    public void detectivesAreSharedOutInOrder() {
        assertOwners(2, 1, 1, 1, 1, 1);
        assertOwners(3, 1, 1, 1, 2, 2);
        assertOwners(4, 1, 1, 2, 2, 3);
        assertOwners(5, 1, 1, 2, 3, 4);
        assertOwners(6, 1, 2, 3, 4, 5);
    }

    private static void assertOwners(int nPlayers, Integer... owners) {
        ScotlandYardGameState state = setup(nPlayers, 1);
        assertEquals(List.of(owners), IntStream.range(0, 5).mapToObj(state::getPlayerOf).toList());
    }

    @Test
    public void mrXIsOneTeamAndTheDetectivesTheOther() {
        ScotlandYardGameState state = setup(4, 1);
        assertEquals(2, state.getNTeams());
        assertEquals(List.of(0, 1, 1, 1), IntStream.range(0, 4).mapToObj(state::getTeam).toList());
        assertEquals(2, state.copy().getNTeams());
    }

    @Test
    public void everyDetectivePlayerNeedsADetective() {
        ScotlandYardForwardModel fm = new ScotlandYardForwardModel();
        // three detectives are enough for Mr X and three other players, but not for four others
        ScotlandYardGameState enough = new ScotlandYardGameState(params("nDetectives", 3), 4);
        fm.setup(enough);
        assertEquals(List.of(1, 2, 3), IntStream.range(0, 3).mapToObj(enough::getPlayerOf).toList());

        ScotlandYardGameState tooFew = new ScotlandYardGameState(params("nDetectives", 3), 5);
        String message = assertThrows(IllegalArgumentException.class, () -> fm.setup(tooFew)).getMessage();
        assertTrue(message, message.contains("too few"));
    }
}
