package games.railwayrivals;

import core.AbstractForwardModel;
import core.CoreConstants.GameResult;
import core.Game;
import games.railwayrivals.actions.AcceptJointRun;
import games.railwayrivals.actions.EnterRace;
import games.railwayrivals.actions.OfferExchange;
import games.railwayrivals.actions.OfferJointRun;
import games.railwayrivals.actions.RefuseOffer;
import games.railwayrivals.actions.StayOut;
import games.railwayrivals.actions.StopBuilding;
import games.railwayrivals.components.Route;
import games.railwayrivals.components.Run;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static games.railwayrivals.RailwayRivalsTestUtils.*;
import static org.junit.Assert.*;

/**
 * The Operating Stage of a real game, with an exchange of running powers, a joint run and an extra building.
 */
public class RailwayRivalsOffersFlowTest {

    @Test
    public void racesWithAnExchangeAndAJointRun() {
        Game game = newGame(4, 41, params("averageDie", "5", "townsLeftOut", 30, "nRaces", 0, "specialRaces", ""));
        RailwayRivalsGameState state = stateOf(game);
        AbstractForwardModel fm = game.getForwardModel();
        Arrays.fill(state.startHex, hex(state, "M47"));
        // Derby to Oxford by Nottingham, 22 steps and a hill: 9 of player 0 and 13 of player 1
        layTrack(state, 0, "A55", "A54", "A53", "B52", "C53", "D53", "D54");
        layToOxford(state, 0, 0, 3);
        layToOxford(state, 1, 3, 16);
        // Preston to Bolton, 5 steps
        layTrack(state, 1, "D3", "D4");
        layTrack(state, 2, "D4", "D5");
        layTrack(state, 3, "D5", "D6", "E7", "F6");
        state.money = new int[]{30, 25, 20, 15};
        state.heldOver.addAll(List.of(new Run(41, 66), new Run(31, 24), new Run(66, 41)));
        endBuilding(fm, state);

        // Derby to Oxford. Player 0 would pay 13, and be paid 9
        assertEquals(new Run(41, 66), state.getCurrentRun());
        assertDeclarers(state, 0, 1);
        String line = "A55 A54 A53 B52 C53 D53 " + String.join(" ", TO_OXFORD);
        Route toOxford = route(state, line, owners(0, 9, 1, 13));
        assertActions(Set.of(new OfferExchange(toOxford, 1), new OfferJointRun(toOxford, 1), new StayOut()), state);
        play(fm, state, new OfferExchange(toOxford, 1));
        assertEquals(1, state.getCurrentPlayer());
        assertActions(Set.of(new EnterRace(toOxford), new RefuseOffer(0)), state);
        play(fm, state, new EnterRace(toOxford));
        // they draw: 30 - 13 + 9 + 15, 25 - 9 + 13 + 15
        assertArrayEquals(new int[]{41, 44, 20, 15}, state.money);

        // Preston to Bolton. Player 0 has no track there
        assertEquals(new Run(31, 24), state.getCurrentRun());
        assertDeclarers(state, 1, 2, 3);
        Route toBolton = route(state, "D3 D4 D5 D6 E7 F6", 1, 2, 3, 3, 3);
        assertActions(Set.of(new EnterRace(toBolton), new OfferJointRun(toBolton, 2), new OfferJointRun(toBolton, 3),
                new StayOut()), state);
        play(fm, state, new OfferJointRun(toBolton, 2));
        assertEquals(2, state.getCurrentPlayer());
        play(fm, state, new RefuseOffer(1));
        assertDeclarers(state, 1, 2, 3);
        assertActions(Set.of(new EnterRace(toBolton), new OfferJointRun(toBolton, 3), new StayOut()), state);
        play(fm, state, new OfferJointRun(toBolton, 3));
        assertEquals(3, state.getCurrentPlayer());
        play(fm, state, new AcceptJointRun(toBolton, 1));
        assertDeclarers(state, 2);
        assertArrayEquals(new int[]{-1, 3, -1, 1}, state.partners);
        assertActions(Set.of(new EnterRace(toBolton), new StayOut()), state);
        play(fm, state, new EnterRace(toBolton));
        // The joint train pays 1 to player 2, all of it from player 1, who is richer. Player 2 pays 1 to player 1 and 3 to
        // player 3. That makes 44, 17 and 18. The two trains draw, and player 3 has 8 of the 15 for theirs.
        assertArrayEquals(new int[]{41, 51, 32, 26}, state.money);

        // Extra building, the poorest first
        assertEquals(RailwayRivalsPhase.EXTRA_BUILDING, state.getGamePhase());
        assertArrayEquals(new int[]{-1, -1, -1, -1}, state.partners);
        for (int player : new int[]{3, 2, 0, 1}) {
            assertEquals(player, state.getCurrentPlayer());
            play(fm, state, new StopBuilding());
        }

        // Back from Oxford to Derby. Player 1 is now the first to declare, and pays 9, so player 0 needs no agreement to pay 13
        assertEquals(new Run(66, 41), state.getCurrentRun());
        assertDeclarers(state, 1, 0);
        Route toDerby = route(state, "B69 C69 D68 D67 D66 D65 D64 D63 D62 D61 D60 D59 D58 D57 D56 D55 D54 D53 C53 B52 A53 A54 A55",
                owners(1, 13, 0, 9));
        assertActions(Set.of(new EnterRace(toDerby), new OfferJointRun(toDerby, 0), new StayOut()), state);
        play(fm, state, new EnterRace(toDerby));
        assertDeclarers(state, 0);
        assertActions(Set.of(new EnterRace(toDerby), new StayOut()), state);
        play(fm, state, new EnterRace(toDerby));

        assertGameOver(state);
        assertArrayEquals(new int[]{52, 70, 32, 26}, state.money);     // 41 - 13 + 9 + 15, 51 - 9 + 13 + 15
        assertArrayEquals(new GameResult[]{GameResult.LOSE_GAME, GameResult.WIN_GAME, GameResult.LOSE_GAME, GameResult.LOSE_GAME},
                state.getPlayerResults());
    }
}
