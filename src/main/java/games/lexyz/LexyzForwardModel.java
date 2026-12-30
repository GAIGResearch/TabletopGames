package games.lexyz;

import core.AbstractGameState;
import core.CoreConstants.VisibilityMode;
import core.StandardForwardModel;
import core.actions.AbstractAction;
import core.components.Deck;
import core.components.grid.SparseGrid;
import core.components.grid.SquareCoord;
import games.lexyz.actions.PlaceLetter;
import games.lexyz.components.LetterCard;

import java.util.ArrayList;
import java.util.List;

public class LexyzForwardModel extends StandardForwardModel {

    @Override
    protected void _setup(AbstractGameState firstState) {
        LexyzGameState state = (LexyzGameState) firstState;
        LexyzParameters params = state.getParams();
        state.boards = new ArrayList<>();
        for (int p = 0; p < state.getNPlayers(); p++)
            state.boards.add(SparseGrid.instantiateFullyObservable("Board of player " + p,
                    params.getCells().getFirst(), params.getCells().getLast()));
        state.scores = new int[state.getNPlayers()];
        state.drawDeck = new Deck<>("Draw deck", VisibilityMode.HIDDEN_TO_ALL);
        state.drawDeck.add(LexyzUtils.createDeck(params));
        state.revealed = new Deck<>("Revealed letters", VisibilityMode.VISIBLE_TO_ALL);
        LexyzUtils.shuffleToAcceptableDeal(state.revealed, state.drawDeck, params, state.getRnd());
        state.revealed.add(state.drawDeck.draw());
    }

    @Override
    protected List<AbstractAction> _computeAvailableActions(AbstractGameState gs) {
        LexyzGameState state = (LexyzGameState) gs;
        if (!state.isNotTerminal()) return new ArrayList<>();
        SparseGrid<SquareCoord, LetterCard> board = state.getBoard(state.getCurrentPlayer());
        List<AbstractAction> actions = new ArrayList<>(state.getParams().getNCells() - board.size());
        LetterCard card = state.getCurrentLetter();
        for (SquareCoord cell : state.getParams().getCells()) {
            if (!board.contains(cell))
                actions.add(new PlaceLetter(cell, card));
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
        if (state.revealed.getSize() == state.getParams().getNCells())
            endGame(state);
        else
            state.revealed.add(state.drawDeck.draw());
    }
}
