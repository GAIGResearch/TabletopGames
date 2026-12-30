package games.scotlandyard;

import org.junit.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static games.scotlandyard.ScotlandYardTestUtils.*;
import static org.junit.Assert.*;

/**
 * The parameter file for the 2013 edition, and the start of a game with it.
 */
public class ScotlandYardRavensburger2013Test {

    private static final Set<Integer> MR_X_CARDS = Set.of(35, 45, 51, 71, 78, 104, 106, 127, 132, 146, 166, 170, 172);
    private static final Set<Integer> DETECTIVE_CARDS = Set.of(13, 26, 29, 34, 50, 53, 91, 94, 103, 112, 117, 123, 138,
            141, 155, 174);

    @Test
    public void fileChangesOnlyTheRulesOfThatEdition() {
        ScotlandYardParameters params = ravensburger2013();
        assertEquals(params("startCards", "Ravensburger2013", "taxiTickets", 11, "mrXTaxiTickets", 2, "mrXBusTickets", 5,
                "freeDetectiveOrder", true), params);
        // these are the same in both editions
        assertEquals(5, params.nDetectives);
        assertEquals(22, params.getMaxRounds());
        assertEquals(List.of(3, 8, 13, 18, 24), params.surfacingMoves);

        assertTrue(params.freeDetectiveOrder);
        assertFalse(new ScotlandYardParameters().freeDetectiveOrder);
    }

    @Test
    public void everyoneStartsWithTheTicketsAndCardsOfTheirSide() {
        Set<Integer> mrXStations = new HashSet<>(), detectiveStations = new HashSet<>();
        ScotlandYardParameters params = ravensburger2013();
        for (long seed = 1; seed <= 200; seed++) {
            ScotlandYardGameState state = (ScotlandYardGameState) newGame(2, seed, params).getGameState();
            assertTickets(state.mrXTickets, 2, 5, 3, 5);
            assertEquals(2, state.getDoubleMoves());
            Set<Integer> occupied = new HashSet<>();
            for (int d = 0; d < 5; d++) {
                assertTickets(state.detectiveTickets[d], 11, 8, 4, 0);
                occupied.add(state.detectiveStations[d]);
            }
            assertEquals("detectives at different stations", 5, occupied.size());
            mrXStations.add(state.mrXStation);
            detectiveStations.addAll(occupied);
        }
        // the chance that a given card of Mr X's is never drawn is (12/13)^200, or 1 in 9 million
        assertEquals(MR_X_CARDS, mrXStations);
        assertEquals(DETECTIVE_CARDS, detectiveStations);
    }
}
