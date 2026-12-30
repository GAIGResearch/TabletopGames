package core;

import core.actions.AbstractAction;
import core.interfaces.IPlayerDecorator;
import evaluation.metrics.Event;
import players.PlayerConstants;
import players.PlayerParameters;
import utilities.ElapsedCpuChessTimer;

import java.util.*;

public abstract class AbstractPlayer {

    // ID of this player, assigned by the game - this is intentionally package-private. Do not change it!
    int playerID;
    String name;
    protected Random rnd = new Random(System.currentTimeMillis());
    // Forward model for the game
    private AbstractForwardModel forwardModel;
    public PlayerParameters parameters;
    protected List<IPlayerDecorator> decorators;
    protected boolean considerSingletonActions = false;
    // Thinking time remaining for the game (BUDGET_GAME_SECONDS) or the round (BUDGET_ROUND_SECONDS); otherwise null
    private ElapsedCpuChessTimer gameTimer;
    // the round the timer is for, with BUDGET_ROUND_SECONDS
    private int timerRound = -1;

    public AbstractPlayer(PlayerParameters parameters, String name) {
        this.parameters = parameters != null ? parameters : new PlayerParameters();
        this.name = name;
        initializeDecorators();
    }

    private void initializeDecorators() {
        this.decorators = new ArrayList<>();
        if (parameters.decorator != null) {
            this.decorators.add(parameters.decorator);
        }
    }

    /* Final methods */

    /**
     * Retrieves this player's ID, as set by the game.
     *
     * @return - int, player ID
     */
    public final int getPlayerID() {
        return playerID;
    }

    public void setPlayerID(int p) {
        this.playerID = p;
    }

    public final void setName(String name) {
        this.name = name;
    }

    /**
     * Restores the full budget at the start of a game. Called by Game.reset().
     * If budgetType is not BUDGET_GAME_SECONDS or BUDGET_ROUND_SECONDS then there is no game timer.
     */
    public final void resetGameTimer() {
        long budgetMillis = parameters.getClockBudgetMillis();
        gameTimer = budgetMillis >= 0 ? new ElapsedCpuChessTimer(budgetMillis, 0, 0, 0, 0) : null;
        timerRound = -1;
    }

    /**
     * The player's own record of thinking time remaining in the game, or in the round with BUDGET_ROUND_SECONDS
     * (see remainingTimeMillis()).
     * This is paused outside _getAction(), so within _getAction() the time spent so far on the current
     * decision is gameTimer.elapsedMillis().
     *
     * @return - the timer, or null if budgetType is not BUDGET_GAME_SECONDS or BUDGET_ROUND_SECONDS
     */
    public final ElapsedCpuChessTimer getGameTimer() {
        return gameTimer;
    }

    /**
     * First of all this applies any decorators to the list of possible actions.
     * Then we choose one (delegating to the _getAction() implemented by the AbstractPlayer subclass)
     * Then we apply any decorators to the chosen action.
     * The random number generator of the gameState is left unchanged by this call.
     */
    public final AbstractAction getAction(AbstractGameState gameState, List<AbstractAction> observedActions) {
        for (IPlayerDecorator decorator : decorators) {
            observedActions = decorator.actionFilter(gameState, observedActions);
        }
        AbstractAction action = switch (observedActions.size()) {
            case 0 -> throw new AssertionError("No actions available for player " + this);
            case 1 -> observedActions.getFirst();
            default -> {
                // we use our Random for any random choices, and then restore the state's own Random so that
                // subsequent game events (on a rollout, or on the live game state) are not driven by this player
                Random gameRnd = gameState.rnd;
                gameState.rnd = this.rnd;
                if (gameTimer == null && parameters.budgetType.isClock())
                    resetGameTimer();
                if (parameters.budgetType == PlayerConstants.BUDGET_ROUND_SECONDS
                        && gameState.getRoundCounter() != timerRound) {
                    resetGameTimer();
                    timerRound = gameState.getRoundCounter();
                }
                if (gameTimer != null) gameTimer.resume();
                try {
                    yield _getAction(gameState, observedActions);
                } finally {
                    if (gameTimer != null) gameTimer.pause();
                    gameState.rnd = gameRnd;
                }
            }
        };
        for (IPlayerDecorator decorator : decorators) {
            decorator.recordDecision(gameState, action);
        }
        return action;


    }

    /**
     * Sets the forward model for the current environment.
     * This is used by Game, and also when an AbstractPlayer is a component of another agent
     * (for example in MCTSPlayer, where the heuristic rollout policy could itself be an AbstractPlayer
     * that needs a copy of the forward model)
     * <p>
     * Anything that has a reference to an AbstractPlayer can therefore pass a ForwardModel.
     * In competition mode this it is not currently possible for opponents to get a link to your
     * object...and this should be avoided.
     *
     * @param model
     */
    public void setForwardModel(AbstractForwardModel model) {
        // For consistency we only include Decorators specified with this player
        // This complements the logic in getForwardModel
        if (model instanceof DecoratedForwardModel decoratedModel) {
            this.forwardModel = decoratedModel.wrappedFM;
        } else {
            this.forwardModel = model;
        }
    }
    /**
     * Retrieves the forward model for current game being played.
     * This will add decorators (if any exist) to the underlying forward model
     * @return - ForwardModel
     */
    public final AbstractForwardModel getForwardModel() {
        // TODO: We currently have no way of specifying a Decorator to only apply
        // TODO: to the 'top-level' of getAction(), without also being used in the search algorithm.
        // This could be useful if we want to take random actions at the top level (but not in search)
        if (!decorators.isEmpty()) {
            DecoratedForwardModel decoratedModel = new DecoratedForwardModel(forwardModel);
            for (IPlayerDecorator decorator : decorators) {
                boolean allPlayers = !decorator.decisionPlayerOnly();
                decoratedModel.addDecorator(allPlayers ? -1 : playerID, decorator.copy());
            }
            return decoratedModel;
        }
        return forwardModel;
    }

    public final void addDecorator(IPlayerDecorator decorator) {
        decorators.add(decorator);
    }

    public final void clearDecorators() {
        decorators.clear();
    }

    public final void removeDecorator(IPlayerDecorator decorator) {
        decorators.remove(decorator);
    }

    public final List<IPlayerDecorator> getDecorators() {
        return new ArrayList<>(decorators);
    }

    @Override
    public String toString() {
        if (name != null) return name;
        return this.getClass().getSimpleName();
    }

    /* Methods that should be implemented in subclass */

    /**
     * Generate a valid action to play in the game. Valid actions can be found by accessing
     * AbstractGameState.getActions()
     *
     * @param gameState observation of the current game state
     */
    public abstract AbstractAction _getAction(AbstractGameState gameState, List<AbstractAction> possibleActions);

    /**
     * overrideAction is called in the main Game loop if the action chosen by the agent (via _getAction)
     * is overridden for any reason (usually because an adviser intervenes)
     * This enables the agent to update its internal state (if any)
     */
    public void overrideAction(AbstractAction originalAction, AbstractAction override) {
        // do nothing...purely for overriding in sub-classes
    }
    /* Methods that can be implemented in subclass */

    /**
     * Initialize agent given an observation of the initial game state.
     * e.g. load weights, initialize neural network
     *
     * @param gameState observation of the initial game state
     */
    public void initializePlayer(AbstractGameState gameState) {
        for (IPlayerDecorator decorator : decorators) {
            decorator.initialiseBeforeGame();
        }
    }

    /**
     * Finalize agent given an observation of the final game state.
     * e.g. store variables after training, modify weights, etc.
     *
     * @param gameState observation of the final game state
     */
    public void finalizePlayer(AbstractGameState gameState) {
        for (IPlayerDecorator decorator : decorators) {
            decorator.finaliseAfterGame();
        }
    }

    /**
     * Receive an updated game state for which it is not required to respond with an action.
     *
     * @param gameState observation of the current game state
     */
    public void registerUpdatedObservation(AbstractGameState gameState) {
    }


    public void onEvent(Event event) {
    }

    public abstract AbstractPlayer copy();

    // override this to provide information on the last decision taken
    public Map<AbstractAction, Map<String, Object>> getDecisionStats() {
        return Collections.emptyMap();
    }

    public PlayerParameters getParameters() {
        return parameters;
    }

    public Random getRnd() {
        return rnd;
    }
}
