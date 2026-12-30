package games.sagaland;

import core.AbstractGameState;
import core.CoreConstants.VisibilityMode;
import core.StandardForwardModel;
import core.actions.AbstractAction;
import core.components.Deck;
import games.sagaland.actions.*;
import games.sagaland.components.Treasure;
import games.sagaland.components.TreasureCard;

import java.util.*;

public class SagalandForwardModel extends StandardForwardModel {

    @Override
    protected void _setup(AbstractGameState firstState) {
        SagalandGameState state = (SagalandGameState) firstState;
        int nPlayers = state.getNPlayers(), nTrees = state.getBoard().trees().size();
        SagalandParameters params = state.getParams();
        if (params.fewTreasures && nPlayers > SagalandParameters.FEW_TREASURES_MAX_PLAYERS)
            throw new IllegalArgumentException("fewTreasures is for up to "
                    + SagalandParameters.FEW_TREASURES_MAX_PLAYERS + " players, not " + nPlayers);
        state.positions = new SagalandSpace[nPlayers];
        List<Treasure> treasures = new ArrayList<>(List.of(Treasure.values()));
        Collections.shuffle(treasures, state.getRnd());
        state.treasures = new Treasure[nTrees];
        state.seen = new boolean[nPlayers][nTrees];
        state.ruledOut = new boolean[nTrees][Treasure.values().length];
        state.drawDeck = new Deck<>("Draw Deck", VisibilityMode.TOP_VISIBLE_TO_ALL);
        List<SagalandSpace> treesInUse = params.getTreesInUse();
        for (int i = 0; i < treesInUse.size(); i++) {
            state.treasures[treesInUse.get(i).tree()] = treasures.get(i);
            state.drawDeck.add(new TreasureCard(treasures.get(i)));
        }
        state.drawDeck.shuffle(state.getRnd());
        state.wonCards = new ArrayList<>();
        for (int p = 0; p < nPlayers; p++)
            state.wonCards.add(new Deck<>("Cards of Player " + p, p, VisibilityMode.VISIBLE_TO_ALL));
        startTurn(state);
    }

    private void startTurn(SagalandGameState state) {
        if (state.isOnKey(state.getCurrentPlayer())) {
            state.dice = new ArrayList<>();
            state.setGamePhase(SagalandPhase.AT_KEY);
        } else {
            state.rollDice();
        }
    }

    @Override
    protected List<AbstractAction> _computeAvailableActions(AbstractGameState gameState) {
        SagalandGameState state = (SagalandGameState) gameState;
        int player = state.getCurrentPlayer();
        List<AbstractAction> actions = new ArrayList<>();
        if (state.mayNameTree()) {
            Treasure wanted = state.getWantedTreasure();
            for (SagalandSpace tree : state.getBoard().trees())
                if (state.mayHide(player, tree, wanted))
                    actions.add(new NameTree(wanted, tree));
            actions.add(state.getGamePhase() == SagalandPhase.AT_KEY ? new RollDice() : new StayAtKey());
        }
        for (int die : new LinkedHashSet<>(state.dice))
            for (SagalandSpace to : state.getBoard().destinations(state.getPosition(player), die))
                actions.add(new MovePiece(die, to));
        if (state.mayUseMagic())
            for (SagalandSpace to : state.getMagicDestinations())
                actions.add(new MagicMove(to));
        if (state.mayChangeCard())
            actions.add(new ChangeCard());
        return actions;
    }

    @Override
    protected void _afterAction(AbstractGameState currentState, AbstractAction actionTaken) {
        SagalandGameState state = (SagalandGameState) currentState;
        int player = state.getCurrentPlayer();
        boolean won = !state.getParams().isPlayedToLastCard()
                && state.getWonCards(player).getSize() >= state.getParams().cardsToWin;
        if (won || state.getWantedTreasure() == null) {
            endGame(state);
            return;
        }
        if (state.getGamePhase() != SagalandPhase.TURN_OVER && (!state.dice.isEmpty() || state.isOnKey(player)))
            return;
        if (player == state.getNPlayers() - 1)
            endRound(state);
        else
            endPlayerTurn(state);
        if (state.isNotTerminal())
            startTurn(state);
    }
}
