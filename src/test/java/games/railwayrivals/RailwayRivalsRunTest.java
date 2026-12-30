package games.railwayrivals;

import games.railwayrivals.components.Run;
import org.junit.Before;
import org.junit.Test;

import java.util.List;

import static games.railwayrivals.RailwayRivalsTestUtils.*;
import static org.junit.Assert.*;

/**
 * The numbers of towns and special destinations used for runs, and whether and how closely the two ends of a run are joined.
 */
public class RailwayRivalsRunTest {

    private RailwayRivalsGameState state;

    @Before
    public void setup() {
        state = newState(3, params());
    }

    private void use(int... numbers) {
        for (int number : numbers)
            state.numbersUsed.set(number);
    }

    @Test
    public void numberRolledIsUsedIfItIsFree() {
        assertEquals(44, state.getFreeTownNumber(44, List.of()));
        use(43, 45);
        assertEquals(44, state.getFreeTownNumber(44, List.of()));
    }

    @Test
    public void usedNumberGoesOnToTheNextInItsTen() {
        use(44, 46);
        assertEquals(45, state.getFreeTownNumber(44, List.of()));
        assertEquals(41, state.getFreeTownNumber(46, List.of()));
        use(45, 41);
        assertEquals(42, state.getFreeTownNumber(44, List.of()));       // past 45, 46 and 41
    }

    @Test
    public void whenATenIsUsedUpTheLowestInTheNextIsTaken() {
        use(41, 42, 43, 44, 45, 46);
        assertEquals(51, state.getFreeTownNumber(44, List.of()));
        use(51);
        assertEquals(52, state.getFreeTownNumber(44, List.of()));
        use(52, 53, 54, 55, 56);
        assertEquals(61, state.getFreeTownNumber(44, List.of()));
    }

    @Test
    public void tensFollowTheSixtiesFromTheStart() {
        use(61, 62, 63, 64, 65, 66, 11);
        assertEquals(12, state.getFreeTownNumber(65, List.of()));
    }

    @Test
    public void rejectedNumbersArePassedOverButStayFree() {
        use(45);
        assertEquals(46, state.getFreeTownNumber(44, List.of(44)));
        assertEquals(51, state.getFreeTownNumber(44, List.of(44, 46, 41, 42, 43)));
        assertEquals(44, state.getFreeTownNumber(44, List.of()));
    }

    @Test
    public void thereIsNoNumberWhenAllAreUsedOrRejected() {
        leaveNumbers(state, 13, 66);
        assertEquals(13, state.getFreeTownNumber(21, List.of(66)));
        assertEquals(0, state.getFreeTownNumber(21, List.of(66, 13)));
        leaveNumbers(state);
        assertEquals(0, state.getFreeTownNumber(13, List.of()));
    }

    @Test
    public void specialNumbersGoOnToTheNextFreeAndRoundFromSixToOne() {
        assertEquals(4, state.getFreeSpecialNumber(4, List.of()));
        use(3, 5);
        assertEquals(4, state.getFreeSpecialNumber(4, List.of()));
        use(4);
        assertEquals(6, state.getFreeSpecialNumber(4, List.of()));      // past 4 and 5
        use(6);
        assertEquals(1, state.getFreeSpecialNumber(4, List.of()));
        assertEquals(1, state.getFreeSpecialNumber(6, List.of()));
        use(1);
        assertEquals(2, state.getFreeSpecialNumber(5, List.of()));
    }

    @Test
    public void rejectedSpecialNumbersArePassedOverButStayFree() {
        use(5);
        assertEquals(6, state.getFreeSpecialNumber(4, List.of(4)));
        assertEquals(2, state.getFreeSpecialNumber(4, List.of(4, 6, 1)));
        assertEquals(4, state.getFreeSpecialNumber(4, List.of()));
    }

    @Test
    public void thereIsNoSpecialNumberWhenAllAreUsedOrRejected() {
        // though every town is free
        leaveSpecials(state, 1, 6);
        assertEquals(1, state.getFreeSpecialNumber(2, List.of(6)));
        assertEquals(0, state.getFreeSpecialNumber(2, List.of(6, 1)));
        leaveSpecials(state);
        assertEquals(0, state.getFreeSpecialNumber(2, List.of()));
    }

    @Test
    public void runIsJoinedByAnyMixtureOfOwners() {
        Run derbyToNottingham = new Run(41, 42);
        // no track, whoever started at the two ends
        startAt(state, "A55", "D54");
        assertFalse(state.isJoined(derbyToNottingham));
        layTrack(state, 0, "A55", "B54");
        layTrack(state, 2, "C54", "D54");
        assertFalse(state.isJoined(derbyToNottingham));
        layTrack(state, 1, "B54", "C54");
        assertTrue(state.isJoined(derbyToNottingham));
        assertTrue(state.isJoined(new Run(42, 41)));
        assertFalse(state.isJoined(new Run(41, 44)));
    }

    @Test
    public void lengthOfARunIsByTheShortestRouteBuilt() {
        // 5 steps, though 3 would do on the map
        layTrack(state, 0, "A55", "A56", "B56");
        layTrack(state, 1, "B56", "C56", "D55", "D54");
        assertEquals(5, state.getRunLength(new Run(41, 42)));
        // B55 joins A55 to C56: 4 steps
        layTrack(state, 2, "A55", "B55", "C56");
        assertEquals(4, state.getRunLength(new Run(41, 42)));
        assertEquals(4, state.getRunLength(new Run(42, 41)));
    }

    @Test
    public void lengthOfARunNotJoinedIsByTheShortestThatCouldBeBuilt() {
        assertEquals(3, state.getRunLength(new Run(41, 42)));           // A55, B54, C54, D54
        // a piece that does not join them makes no difference
        layTrack(state, 0, "A55", "A56", "B56");
        assertEquals(3, state.getRunLength(new Run(41, 42)));
        assertEquals(1, state.getRunLength(new Run(34, 36)));           // Liverpool and Birkenhead
        assertEquals(5, state.getRunLength(new Run(36, 24)));           // by the tunnel, then 4 from Liverpool to Bolton
        assertEquals(0, state.getRunLength(new Run(25, 26)));           // both Manchester
    }

    // Special destinations: 1 is Southern England, with London (L72); 3 the North, with York (E42), Preston (D3) and the
    // half hexes C1 to M41 at the top; 5 Wales, A12 to A31

    @Test
    public void runToASpecialDestinationIsJoinedByTrackToAnyOfItsHexes() {
        Run burnleyToTheNorth = new Run(23, 3);
        startAt(state, "D3");
        layTrack(state, 0, "H3", "G4", "F3", "E4");
        assertFalse(state.isJoined(burnleyToTheNorth));
        layTrack(state, 1, "E4", "D3");
        assertTrue(state.isJoined(burnleyToTheNorth));

        state = newState(3, params());
        layTrack(state, 0, "H3", "I3", "I2");
        assertFalse(state.isJoined(burnleyToTheNorth));
        layTrack(state, 1, "I2", "I1");
        assertTrue(state.isJoined(burnleyToTheNorth));
    }

    @Test
    public void lengthOfASpecialRunIsToTheNearestHexThatIsJoined() {
        Run burnleyToTheNorth = new Run(23, 3);
        layTrack(state, 0, "H3", "G4", "F3", "E4", "D3");
        // 4 steps, though the nearest on the map are 3 away
        assertEquals(4, state.getRunLength(burnleyToTheNorth));
        layTrack(state, 1, "H3", "I3", "I2", "I1");
        assertEquals(3, state.getRunLength(burnleyToTheNorth));
    }

    @Test
    public void lengthOfASpecialRunNotJoinedIsToTheNearestHexOnTheMap() {
        assertEquals(3, state.getRunLength(new Run(33, 5)));            // Shrewsbury D16 is three columns from A
        assertEquals(3, state.getRunLength(new Run(23, 3)));            // H3, G3, G2, G1
        assertEquals(2, state.getRunLength(new Run(13, 3)));            // Leeds A43, A42, A41
    }

    @Test
    public void runToADestinationThatHasTheTownItselfHasNoLength() {
        assertEquals(0, state.getRunLength(new Run(61, 1)));
        // whatever track goes on to its other hexes
        layTrack(state, 0, "D3", "C3", "C2", "C1");
        assertEquals(0, state.getRunLength(new Run(31, 3)));
    }

    @Test
    public void hillsDoNotLengthenARun() {
        layTrack(state, 0, "D3", "D4", "E5", "E6", "F6");               // E5 and E6 are hills
        assertEquals(4, state.getRunLength(new Run(31, 24)));
    }
}
