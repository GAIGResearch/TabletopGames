package games.fokus;

import org.junit.Test;

import static games.fokus.FokusTestUtils.*;
import static org.junit.Assert.*;

/**
 * Four players as partners, and what differs when they play individually.
 */
public class FokusTeamsTest {

    private final FokusForwardModel fm = new FokusForwardModel();

    private static void assertTeams(FokusGameState state, int nTeams, int... teams) {
        assertEquals(nTeams, state.getNTeams());
        for (int p = 0; p < teams.length; p++)
            assertEquals("player " + p, teams[p], state.getTeam(p));
    }

    @Test
    public void onlyFourPlayersArePartnersAndTheySitOpposite() {
        assertTeams(position(4), 2, 0, 1, 0, 1);
        assertTeams(position(params("partners", false), 4), 4, 0, 1, 2, 3);
        assertTeams(position(3), 3, 0, 1, 2);
        assertTeams(position(2), 2, 0, 1);
    }

    @Test
    public void onlyTheirOwnStacksMayBeMovedAndNotTheirPartners() {
        FokusGameState state = position(4, "3,3 G", "5,5 GY", "0,2 B", "0,5 R");
        assertActions(state, moves("3,3", "4,3", "2,3", "3,4", "3,2"));
        assertThrows(IllegalStateException.class, () -> move("5,5", "5,4").execute(state));
    }

    // Green moves four pieces onto a stack of five
    private FokusGameState fourOntoFive(FokusParameters params) {
        FokusGameState state = position(params, 4, "2,3 BGYRB", "6,3 RYBG", "7,3 B", "7,4 Y", "7,5 R");
        fm.next(state, move("6,3", "2,3"));
        // BGYRB + RYBG is 9, so the bottom four, one of each colour, come off
        assertBoard(state, "2,3 BRYBG", "7,3 B", "7,4 Y", "7,5 R");
        return state;
    }

    @Test
    public void partnersExcessGoesToThePartnersReserve() {
        FokusGameState state = fourOntoFive(params());
        assertOffBoard(state, new int[]{1, 0, 1, 0}, new int[]{1, 1, 1, 1}, new int[4], new int[4], new int[4]);
    }

    @Test
    public void withoutPartnersOnlyTheirOwnExcessIsKept() {
        FokusGameState state = fourOntoFive(params("partners", false));
        assertOffBoard(state, new int[]{1, 0, 0, 0}, new int[]{1, 1, 1, 1}, new int[4], new int[4], new int[4]);
    }

    @Test
    public void playerWithNoStackReturnsWithAPieceFromTheirPartner() {
        FokusGameState state = position(4, "3,3 G", "3,4 YBRBR", "6,3 B", "6,5 R");
        // the yellow piece at the bottom is the sixth
        fm.next(state, move("3,3", "3,4"));
        assertBoard(state, "3,4 BRBRG", "6,3 B", "6,5 R");
        fm.next(state, move("6,3", "7,3"));
        assertToAct(state, 2);
        assertActions(state, placementsEverywhere());
    }
}
