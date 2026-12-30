package games.rummikub;

import core.AbstractGameState;
import core.CoreConstants;
import core.StandardForwardModel;
import core.actions.AbstractAction;
import core.components.Deck;
import evaluation.metrics.Event;
import games.rummikub.actions.DrawTile;
import games.rummikub.actions.EndTurn;
import games.rummikub.actions.Pass;
import games.rummikub.actions.PlayTile;
import games.rummikub.components.RummikubTile;
import games.rummikub.components.TileColour;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public class RummikubForwardModel extends StandardForwardModel {

    @Override
    protected void _setup(AbstractGameState firstState) {
        RummikubGameState state = (RummikubGameState) firstState;
        state.playerScores = new int[state.getNPlayers()];
        state.gamesWon = new int[state.getNPlayers()];
        state.pool = new Deck<>("Pool", CoreConstants.VisibilityMode.HIDDEN_TO_ALL);
        state.playedTiles = new Deck<>("Played tiles", CoreConstants.VisibilityMode.VISIBLE_TO_ALL);
        state.racks = new ArrayList<>();
        for (int p = 0; p < state.getNPlayers(); p++)
            state.racks.add(new Deck<>("Rack of player " + p, p, CoreConstants.VisibilityMode.VISIBLE_TO_OWNER));
        deal(state);
        state.setFirstPlayer(drawForFirstPlayer(state));
    }

    private int drawForFirstPlayer(RummikubGameState state) {
        // the player who draws the highest tile goes first, so all are equally likely to
        return state.getRnd().nextInt(state.getNPlayers());
    }

    /**
     * Sets up a new game of the match.
     */
    private void deal(RummikubGameState state) {
        RummikubParameters params = state.getParams();
        state.table = new ArrayList<>();
        state.playedTiles.clear();
        state.initialMeldMade = new boolean[state.getNPlayers()];
        state.consecutivePasses = 0;
        state.pool.clear();
        for (int copy = 0; copy < RummikubParameters.COPIES_OF_TILE; copy++)
            for (TileColour colour : TileColour.values())
                for (int number = 1; number <= RummikubParameters.MAX_NUMBER; number++)
                    state.pool.add(new RummikubTile(colour, number));
        for (int i = 0; i < params.nJokers; i++)
            state.pool.add(RummikubTile.joker());
        state.pool.shuffle(state.getRnd());
        for (Deck<RummikubTile> rack : state.racks) {
            rack.clear();
            for (int i = 0; i < params.tilesPerPlayer; i++)
                rack.add(state.pool.draw());
        }
    }

    @Override
    protected List<AbstractAction> _computeAvailableActions(AbstractGameState gameState) {
        RummikubGameState state = (RummikubGameState) gameState;
        List<AbstractAction> actions = new ArrayList<>();
        if (state.getPlayedTiles().getSize() == 0)
            actions.add(state.getPool().getSize() > 0 ? new DrawTile() : new Pass());
        else if (state.canEndTurn())
            actions.add(new EndTurn());
        for (RummikubTile tile : state.playableTiles())
            actions.add(new PlayTile(tile));
        return actions;
    }

    /**
     * Scores the game just finished, then deals the next one or ends the match.
     */
    private void endDeal(RummikubGameState state) {
        scoreDeal(state);
        // each game is a round of the framework
        if (state.getRoundCounter() + 1 == state.getParams().totalGames(state.getNPlayers())) {
            endGame(state);
            return;
        }
        endRound(state, drawForFirstPlayer(state));
        deal(state);
    }

    private void scoreDeal(RummikubGameState state) {
        int nPlayers = state.getNPlayers();
        // a player who has gone out has no points on the rack, so is always the winner
        int fewest = IntStream.range(0, nPlayers).map(state::rackPoints).min().orElseThrow();
        List<Integer> winners = new ArrayList<>();
        int total = 0;
        for (int p = 0; p < nPlayers; p++) {
            int difference = state.rackPoints(p) - fewest;
            state.playerScores[p] -= difference;
            total += difference;
            if (difference == 0) winners.add(p);
        }
        // players who tie for the fewest points each win the game, and share the points
        int gained = total / winners.size();
        for (int winner : winners) {
            state.gamesWon[winner]++;
            state.playerScores[winner] += gained;
        }
        state.logEvent(Event.GameEvent.GAME_EVENT, () -> "Game " + (state.getRoundCounter() + 1) + " won by " +
                winners.stream().map(p -> "player " + p).collect(Collectors.joining(" and ")) + ", scoring " + gained);
    }

    @Override
    protected void _afterAction(AbstractGameState currentState, AbstractAction actionTaken) {
        if (actionTaken instanceof PlayTile) return;
        RummikubGameState state = (RummikubGameState) currentState;
        boolean wentOut = state.getRack(state.getCurrentPlayer()).getSize() == 0;
        endPlayerTurn(state);
        if (wentOut || state.getConsecutivePasses() == state.getNPlayers())
            endDeal(state);
    }
}
