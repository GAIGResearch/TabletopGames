package games.fokus;

import core.AbstractGameState;
import core.CoreConstants;
import core.StandardForwardModel;
import core.actions.AbstractAction;
import core.components.grid.SparseGrid;
import core.components.grid.SquareCoord;
import games.fokus.actions.MoveStack;
import games.fokus.actions.PlaceReserve;
import games.fokus.components.FokusStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class FokusForwardModel extends StandardForwardModel {

    @Override
    protected void _setup(AbstractGameState firstState) {
        FokusGameState state = (FokusGameState) firstState;
        FokusSetup setup = state.getSetup();
        state.board = SparseGrid.instantiateFullyObservable("Board",
                new SquareCoord(0, 0), new SquareCoord(setup.width() - 1, setup.height() - 1));
        setup.pieces().forEach((square, owner) -> state.board.set(square, FokusStack.of(owner)));
        state.reserves = new int[state.getNPlayers()];
        Arrays.fill(state.reserves, setup.startingReserves());
        state.captures = new int[state.getNPlayers()][state.getNPlayers()];
    }

    @Override
    protected List<AbstractAction> _computeAvailableActions(AbstractGameState gameState) {
        FokusGameState state = (FokusGameState) gameState;
        int player = state.getCurrentPlayer();
        Set<SquareCoord> squares = state.getSetup().squares();
        List<AbstractAction> actions = new ArrayList<>();
        if (state.isPlacingStartingReserves()) {
            for (SquareCoord square : squares)
                if (!state.board.contains(square))
                    actions.add(new PlaceReserve(square));
            return actions;
        }
        for (Map.Entry<SquareCoord, FokusStack> entry : state.board.asMap().entrySet()) {
            FokusStack stack = entry.getValue();
            if (stack.controller() != player) continue;
            SquareCoord from = entry.getKey();
            for (SquareCoord.Direction direction : SquareCoord.Direction.values()) {
                SquareCoord to = from;
                for (int n = 1; n <= stack.size(); n++) {
                    to = to.neighbour(direction);
                    if (squares.contains(to))
                        actions.add(new MoveStack(from, to));
                }
            }
        }
        if (state.getReserves(player) > 0)
            for (SquareCoord square : squares)
                actions.add(new PlaceReserve(square));
        return actions;
    }

    @Override
    protected void _afterAction(AbstractGameState currentState, AbstractAction actionTaken) {
        FokusGameState state = (FokusGameState) currentState;
        if (state.getWinningTeam() != -1) {
            endGame(state);
            return;
        }
        // players who cannot act are skipped, but they may be able to act later
        int next = state.getCurrentPlayer();
        do {
            next = (next + 1) % state.getNPlayers();
        } while (!state.canAct(next));
        if (next <= state.getCurrentPlayer())
            endRound(state, next);
        else
            endPlayerTurn(state, next);
    }

    /**
     * The winning team's players all win. If the rounds run out first, everyone draws.
     */
    @Override
    protected void endGame(AbstractGameState gs) {
        FokusGameState state = (FokusGameState) gs;
        state.setGameStatus(CoreConstants.GameResult.GAME_END);
        int winner = state.getWinningTeam();
        for (int p = 0; p < state.getNPlayers(); p++)
            state.setPlayerResult(winner == -1 ? CoreConstants.GameResult.DRAW_GAME : winner == state.getTeam(p) ?
                    CoreConstants.GameResult.WIN_GAME : CoreConstants.GameResult.LOSE_GAME, p);
    }
}
