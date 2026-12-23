package games.lexyz;

import core.AbstractGameState;
import core.StandardForwardModel;
import core.actions.AbstractAction;
import games.lexyz.actions.PlaceLetter;

import java.util.ArrayList;
import java.util.List;

public class LexyzForwardModel extends StandardForwardModel {
    @Override
    protected void _setup(AbstractGameState firstState) {
        ((LexyzGameState) firstState).initialise();
    }

    @Override
    protected List<AbstractAction> _computeAvailableActions(AbstractGameState gs) {
        LexyzGameState state = (LexyzGameState) gs;
        if (!state.isNotTerminal()) return List.of();
        int size = state.getBoardSize();
        List<AbstractAction> actions = new ArrayList<>(size * size - state.getRoundCounter());
        for (int cell = 0; cell < size * size; cell++) {
            if (state.getCell(state.getCurrentPlayer(), cell) == 0) {
                actions.add(new PlaceLetter(cell, state.getCurrentLetter()));
            }
        }
        return actions;
    }

    @Override
    protected void _afterAction(AbstractGameState gs, AbstractAction action) {
        LexyzGameState state = (LexyzGameState) gs;
        boolean lastPlayer = state.getCurrentPlayer() == state.getNPlayers() - 1;
        endPlayerTurn(state, lastPlayer ? state.getCurrentPlayer() : state.getCurrentPlayer() + 1);
        if (lastPlayer) {
            endRound(state, 0);
            if (state.isNotTerminal()) {
                if (state.getRoundCounter() == state.getBoardSize() * state.getBoardSize()) endGame(state);
                else state.revealNextLetter();
            }
        }
    }
}
