package games.rummikub;

import games.rummikub.components.RummikubTile;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.function.Consumer;

import static games.rummikub.RummikubTestUtils.*;
import static org.junit.Assert.*;

/**
 * Full and per-player copies in the middle of player 0's turn: a set on the table, and one tile played.
 */
public class RummikubCopyTest {

    RummikubGameState state;

    @Before
    public void setup() {
        state = arrangedState(3);
        putOnTable(state, "R1 R2 R3");
        rack(state, 0, "K10 R10 O6");
        rack(state, 1, "K5 K6 K7 K8 O11");
        rack(state, 2, "O1 O2 O3 O4 R12 R13");
        RummikubTile played = tile("B10");
        state.pool.remove(played);
        state.playedTiles.add(played);
        state.initialMeldMade[1] = true;
        state.consecutivePasses = 2;
        state.playerScores[0] = 3;
        state.gamesWon[1] = 2;
        assertAllTilesPresent(state);
    }

    @Test
    public void aFullCopyIsEqual() {
        assertEquals(state, state.copy());
        assertEquals(state.hashCode(), state.copy().hashCode());
    }

    @Test
    public void changingACopyMakesItDifferentAndLeavesTheOriginalAlone() {
        RummikubGameState original = (RummikubGameState) state.copy();
        List<Consumer<RummikubGameState>> changes = List.of(
                s -> s.racks.get(0).draw(),
                s -> s.racks.get(2).draw(),
                s -> s.pool.draw(),
                s -> s.table.add(set("B1 B2 B3")),
                s -> s.playedTiles.clear(),
                s -> s.initialMeldMade[0] = true,
                s -> s.consecutivePasses = 1,
                s -> s.playerScores[1] = 5,
                s -> s.gamesWon[2] = 1);
        for (int i = 0; i < changes.size(); i++) {
            RummikubGameState copy = (RummikubGameState) state.copy();
            changes.get(i).accept(copy);
            assertNotEquals("change " + i, state, copy);
            assertEquals("change " + i, original, state);
        }
    }

    @Test
    public void aPlayersCopyKeepsWhatTheySeeAndReshufflesTheRest() {
        for (int observer = 0; observer < 3; observer++) {
            List<RummikubTile> hidden = hiddenFrom(observer, state);
            int racksChanged = 0, poolChanged = 0;
            for (int i = 0; i < 10; i++) {
                RummikubGameState copy = (RummikubGameState) state.copy(observer);
                assertEquals(state.getRack(observer).getComponents(), copy.getRack(observer).getComponents());
                assertEquals(state.getTable(), copy.getTable());
                assertEquals(state.getPlayedTiles().getComponents(), copy.getPlayedTiles().getComponents());
                assertArrayEquals(state.initialMeldMade, copy.initialMeldMade);
                assertEquals(0, copy.getCurrentPlayer());
                for (int p = 0; p < 3; p++) {
                    assertEquals(state.getRack(p).getSize(), copy.getRack(p).getSize());
                    if (p != observer && !sorted(state.getRack(p).getComponents()).equals(sorted(copy.getRack(p).getComponents())))
                        racksChanged++;
                }
                assertEquals(hidden, hiddenFrom(observer, copy));
                if (!state.getPool().getComponents().equals(copy.getPool().getComponents())) poolChanged++;
            }
            assertTrue("the other racks were never reshuffled", racksChanged > 0);
            assertTrue("the pool was never reshuffled", poolChanged > 0);
        }
    }

    private static List<RummikubTile> hiddenFrom(int observer, RummikubGameState s) {
        List<RummikubTile> hidden = new ArrayList<>(s.getPool().getComponents());
        for (int p = 0; p < s.getNPlayers(); p++)
            if (p != observer) hidden.addAll(s.getRack(p).getComponents());
        return sorted(hidden);
    }

    @Test
    public void theCurrentPlayersOptionsAreTheSameInTheirCopy() {
        RummikubForwardModel fm = new RummikubForwardModel();
        assertActions(state, fm, "K10 R10");
        for (int i = 0; i < 5; i++)
            assertEquals(new HashSet<>(fm.computeAvailableActions(state)),
                    new HashSet<>(fm.computeAvailableActions(state.copy(0))));
    }
}
