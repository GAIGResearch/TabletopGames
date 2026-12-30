package games.scotlandyard;

import core.AbstractGameState;
import core.CoreConstants;
import core.StandardForwardModel;
import core.actions.AbstractAction;
import games.scotlandyard.actions.MoveDetective;
import games.scotlandyard.actions.MoveMrX;
import games.scotlandyard.actions.PlayDoubleMove;
import games.scotlandyard.components.Ticket;

import java.util.*;

public class ScotlandYardForwardModel extends StandardForwardModel {

    @Override
    protected void _setup(AbstractGameState firstState) {
        ScotlandYardGameState state = (ScotlandYardGameState) firstState;
        ScotlandYardParameters params = state.getParams();
        if (params.nDetectives < state.getNPlayers() - 1)
            throw new IllegalArgumentException(params.nDetectives + " detectives are too few for "
                    + state.getNPlayers() + " players");

        ScotlandYardStartCards cards = params.getStartCards();
        List<Integer> mrXCards = new ArrayList<>(cards.mrX());
        Collections.shuffle(mrXCards, state.getRnd());
        state.mrXStation = mrXCards.get(0);
        List<Integer> detectiveCards = new ArrayList<>(cards.detectives());
        // with one deck of cards, Mr X has drawn his from it
        detectiveCards.remove((Integer) state.mrXStation);
        Collections.shuffle(detectiveCards, state.getRnd());

        Ticket[] tickets = Ticket.values();
        state.detectiveStations = new int[params.nDetectives];
        state.detectiveTickets = new int[params.nDetectives][tickets.length];
        state.mrXTickets = new int[tickets.length];
        for (Ticket ticket : tickets)
            state.mrXTickets[ticket.ordinal()] = params.mrXTickets(ticket);
        for (int d = 0; d < params.nDetectives; d++) {
            state.detectiveStations[d] = detectiveCards.get(d);
            for (Ticket ticket : tickets)
                state.detectiveTickets[d][ticket.ordinal()] = params.detectiveTickets(ticket);
        }
        state.doubleMoves = params.doubleMoves;
        state.doubleMoveLegs = 0;
        state.toMove = new boolean[params.nDetectives];
        Arrays.fill(state.toMove, true);
        state.travelLog = new ArrayList<>();
        state.possibleStations = new BitSet();
        mrXCards.forEach(state.possibleStations::set);
        for (int station : state.detectiveStations)
            state.possibleStations.clear(station);
        state.setFirstPlayer(ScotlandYardGameState.MR_X);
    }

    @Override
    protected List<AbstractAction> _computeAvailableActions(AbstractGameState gameState) {
        ScotlandYardGameState state = (ScotlandYardGameState) gameState;
        List<AbstractAction> actions = new ArrayList<>();
        if (state.getCurrentPlayer() == ScotlandYardGameState.MR_X) {
            for (Ticket ticket : Ticket.values())
                for (int to : state.getMrXDestinations(ticket))
                    actions.add(new MoveMrX(to, ticket));
            if (state.getDoubleMoves() > 0 && state.getDoubleMoveLegs() == 0)
                actions.add(new PlayDoubleMove());
        } else {
            int next = state.getNextDetective();
            boolean anyOrder = state.getParams().freeDetectiveOrder;
            for (int d = next; d < state.getNDetectives() && (d == next || anyOrder); d++) {
                if (!state.isToMove(d) || state.getPlayerOf(d) != state.getCurrentPlayer()) continue;
                for (Ticket ticket : Ticket.values())
                    for (int to : state.getDestinations(d, ticket))
                        actions.add(new MoveDetective(d, to, ticket));
            }
        }
        return actions;
    }

    @Override
    protected void _afterAction(AbstractGameState currentState, AbstractAction actionTaken) {
        ScotlandYardGameState state = (ScotlandYardGameState) currentState;
        if (state.isMrXCaught()) {
            endGame(state);
            return;
        }
        if (state.doubleMoveLegs > 0) {
            boolean canMove = state.canMrXMove();
            // whether he moves again shows the detectives something of where he is
            state.ruleOutByMobility(canMove);
            if (canMove) return;
            state.doubleMoveLegs = 0;
        }
        int next = state.getNextDetective();
        if (next != -1) {
            // Those before the next one cannot move, and miss their turn even if a station becomes free this round. If
            // their player can choose the order, that is only once play passes to another player.
            int nextPlayer = state.getPlayerOf(next);
            for (int d = 0; d < next; d++)
                if (!state.getParams().freeDetectiveOrder || state.getPlayerOf(d) != nextPlayer) state.setMoved(d);
            endPlayerTurn(state, nextPlayer);
            return;
        }
        Arrays.fill(state.toMove, true);
        endRound(state, ScotlandYardGameState.MR_X);
        if (!state.isNotTerminal()) return;
        if (canAnyDetectiveMove(state) && state.canMrXMove())
            // the detectives know that he can move, as the game goes on
            state.ruleOutByMobility(true);
        else
            endGame(state);
    }

    private boolean canAnyDetectiveMove(ScotlandYardGameState state) {
        for (int d = 0; d < state.getNDetectives(); d++)
            if (state.canMove(d)) return true;
        return false;
    }

    @Override
    protected void endGame(AbstractGameState gs) {
        ScotlandYardGameState state = (ScotlandYardGameState) gs;
        boolean huntIsOver = state.getRoundCounter() == state.getParams().getMaxRounds() || !canAnyDetectiveMove(state);
        // Mr X loses if he is stuck, but only while the detectives could still go on
        boolean detectivesWin = state.isMrXCaught() || !huntIsOver && !state.canMrXMove();
        state.setGameStatus(CoreConstants.GameResult.GAME_END);
        for (int p = 0; p < state.getNPlayers(); p++)
            state.setPlayerResult(detectivesWin == (p != ScotlandYardGameState.MR_X) ?
                    CoreConstants.GameResult.WIN_GAME : CoreConstants.GameResult.LOSE_GAME, p);
    }
}
