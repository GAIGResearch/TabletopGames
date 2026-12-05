package games.monopoly;

import core.CoreConstants.GameResult;
import games.monopoly.actions.Auction;
import games.monopoly.actions.Mortgage;
import games.monopoly.actions.RaiseMoney;
import org.junit.Before;
import org.junit.Test;

import java.util.Set;

import static core.CoreConstants.GameResult.*;
import static games.monopoly.MonopolyTestUtils.*;
import static org.junit.Assert.*;

/**
 * Several bankruptcies in one action, through "It is your birthday. Collect £10 from each player". Player 0 always
 * collects, rolling 2 + 3 from Water Works onto Community Chest 3. Seed 7.
 */
public class MonopolyBankruptcyCascadeTest {

    MonopolyParameters params;
    MonopolyGameState state;
    MonopolyForwardModel fm;
    final MonopolySquare oldKent = sq("Old Kent Road"), parkLane = sq("Park Lane"), mayfair = sq("Mayfair");

    @Before
    public void setup() {
        params = new MonopolyParameters();
        fm = new MonopolyForwardModel();
    }

    private void newPlayers(int nPlayers) {
        state = newState(nPlayers, 7, params);
        startTurn(state, 0, sq("Water Works"));
        onTop(state, chest("It is your birthday"));
    }

    /** The player has no cash, and owns the properties mortgaged. */
    private void brokeWithMortgaged(int player, MonopolySquare... squares) {
        state.setCash(player, 0);
        give(state, player, squares);
        for (MonopolySquare s : squares)
            state.setMortgaged(s, true);
    }

    private void collectBirthday() {
        roll(state, fm, 2, 3);
    }

    @Test(timeout = 5000)
    public void nobodyPaysACollectorWhoHasGoneBankrupt() {
        // player 1 goes bankrupt to player 0, who cannot pay the interest (18) on Park Lane and goes bankrupt to the
        // Bank; player 2, with nothing to pay with, must not then go bankrupt to player 0 as well
        newPlayers(3);
        state.setCash(0, 0);
        brokeWithMortgaged(1, parkLane);
        state.setCash(2, 0);
        collectBirthday();
        assertEquals(GAME_END, state.getGameStatus());
        assertFalse(state.isBankrupt(2));
        assertEquals(3, state.getFinalPlace(1));
        assertEquals(2, state.getFinalPlace(0));
        assertArrayEquals(new GameResult[]{LOSE_GAME, LOSE_GAME, WIN_GAME}, state.getPlayerResults());
    }

    @Test(timeout = 5000)
    public void aPlayerWhoCouldPayKeepsTheirCashWhenTheCollectorHasGoneBankrupt() {
        newPlayers(3);
        state.setCash(0, 0);
        brokeWithMortgaged(1, parkLane);
        state.setCash(2, 500);
        collectBirthday();
        assertEquals(GAME_END, state.getGameStatus());
        assertEquals(500, state.getCash(2));
        assertEquals(0, state.getCash(0));
        assertArrayEquals(new GameResult[]{LOSE_GAME, LOSE_GAME, WIN_GAME}, state.getPlayerResults());
    }

    @Test(timeout = 5000)
    public void aDebtStillBeingRaisedForACollectorWhoGoesBankruptIsCancelled() {
        // player 1 (cash 5, Old Kent Road) starts raising the 10 owed; then player 2 goes bankrupt to player 0, who
        // goes bankrupt to the Bank over the interest on Park Lane; player 3 pays nothing to player 0
        newPlayers(4);
        state.setCash(0, 0);
        state.setCash(1, 5);
        give(state, 1, oldKent);
        brokeWithMortgaged(2, parkLane);
        collectBirthday();
        assertTrue(state.isBankrupt(0));
        assertEquals(1500, state.getCash(3));
        // the Bank auctions Park Lane; nobody bids
        assertEquals(parkLane, passAll(state, fm));
        assertFalse(state.isActionInProgress());
        assertEquals(5, state.getCash(1));
        assertFalse(state.isMortgaged(oldKent));
        assertEquals(GAME_ONGOING, state.getGameStatus());
        assertEquals(1, state.getCurrentPlayer());
        assertEquals(MonopolyGamePhase.ROLL, state.getGamePhase());
    }

    @Test(timeout = 5000)
    public void interestOwedTwiceInOneActionIsRaisedAsOneDebt() {
        // players 1 and 3 both go bankrupt to player 0, who owes 18 interest on Park Lane and 20 on Mayfair. With the
        // 10 from player 2 and Old Kent Road's mortgage value of 30 that is just covered
        newPlayers(4);
        state.setCash(0, 0);
        give(state, 0, oldKent);
        brokeWithMortgaged(1, parkLane);
        brokeWithMortgaged(3, mayfair);
        collectBirthday();
        assertEquals(new RaiseMoney(0, -1, 18 + 20), state.currentActionInProgress());
        assertEquals(Set.of(new Mortgage(oldKent)), actionSet(fm, state));
        play(state, fm, new Mortgage(oldKent));
        assertEquals(10 + 30 - 38, state.getCash(0));
        assertFalse(state.isBankrupt(0));
        assertFalse(state.isActionInProgress());
        assertTrue(state.isMortgaged(parkLane));
        assertTrue(state.isMortgaged(mayfair));
        assertEquals(0, state.getOwner(mayfair));
    }

    @Test(timeout = 5000)
    public void interestOwedTwiceBeyondWhatCanBeRaisedIsBankruptcyToTheBank() {
        // player 0 can raise 60 (Old Kent Road and Whitechapel Road), enough for the 18 on Park Lane; with player 2's
        // 10 that is 70, short of 18 + 66 once player 3's four mortgaged streets arrive
        newPlayers(4);
        state.setCash(0, 0);
        give(state, 0, oldKent, sq("Whitechapel Road"));
        brokeWithMortgaged(1, parkLane);
        brokeWithMortgaged(3, mayfair, sq("Bond Street"), sq("Oxford Street"), sq("Regent Street"));
        collectBirthday();
        // player 2 is the last left, and no sequence is left raising money for player 0
        assertEquals(GAME_END, state.getGameStatus());
        assertFalse(state.isActionInProgress());
        assertArrayEquals(new GameResult[]{LOSE_GAME, LOSE_GAME, WIN_GAME, LOSE_GAME}, state.getPlayerResults());
        assertEquals(2, state.getFinalPlace(0));
        assertEquals(1500 - 10, state.getCash(2));
    }

    @Test
    public void aPlayerRaisingMoneyTakesNoPartInAnAuction() {
        newPlayers(3);
        state.setActionInProgress(new RaiseMoney(1, -1, 50));
        Auction auction = new Auction(state, mayfair, 1);
        assertTrue(auction.isOut(1));
        assertFalse(auction.isOut(0));
        assertFalse(auction.isOut(2));
        // the bidding opens with the next player in
        assertEquals(2, auction.getCurrentPlayer(state));
    }
}
