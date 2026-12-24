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
        LexyzGameState state = (LexyzGameState) firstState;
        LexyzParameters params = (LexyzParameters) state.getGameParameters();
        state.boards = new byte[state.getNPlayers()][params.getNCells()];
        state.scores = new int[state.getNPlayers()];
        state.deal = LexyzUtils.dealForSeed(params.getRandomSeed(), params);
        state.nRevealed = 1;
    }

    @Override
    protected List<AbstractAction> _computeAvailableActions(AbstractGameState gs) {
        LexyzGameState state = (LexyzGameState) gs;
        List<AbstractAction> actions = new ArrayList<>();
        if (!state.isNotTerminal()) return actions;
        byte[] board = state.boards[state.getCurrentPlayer()];
        byte letter = state.getCurrentLetter();
        for (int cell = 0; cell < board.length; cell++) {
            if (board[cell] == LexyzUtils.EMPTY)
                actions.add(new PlaceLetter(cell, letter));
        }
        return actions;
    }

    @Override
    protected void _afterAction(AbstractGameState gs, AbstractAction action) {
        LexyzGameState state = (LexyzGameState) gs;
        int player = state.getCurrentPlayer();
        endPlayerTurn(state);
        // the round is over once play returns to an earlier player, or to the only one
        if (state.getCurrentPlayer() > player) return;

        endRound(state);
        if (!state.isNotTerminal()) return; // the maximum number of rounds has been reached
        if (state.nRevealed == state.deal.length)
            endGame(state);
        else
            state.nRevealed++;
    }
}
