package core;

import core.actions.AbstractAction;
import core.actions.DoNothing;
import core.actions.SimultaneousAction;
import core.interfaces.IExtendedSequence;
import core.interfaces.IPrintable;
import core.interfaces.IToJSON;
import core.turnorders.ReactiveTurnOrder;
import evaluation.MultiGameRunner;
import evaluation.listeners.IGameListener;
import evaluation.metrics.Event;
import games.GameType;
import games.pandemic.PandemicForwardModel;
import gui.AbstractGUIManager;
import gui.GUI;
import gui.GamePanel;
import players.human.ActionController;
import players.human.HumanGUIPlayer;
import players.jsonBagPlayers.JSONBagOSLAPlayer;
import players.jsonBagPlayers.Tokenizer;
import players.simple.OSLAPlayer;
import players.mcts.MCTSPlayer;
import players.simple.RandomPlayer;
import utilities.ElapsedCpuChessTimer;
import utilities.JSONUtils;
import utilities.Pair;
import utilities.Utils;

import javax.swing.Timer;
import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.util.List;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;


public class Game {

    private static final AtomicInteger idFountain = new AtomicInteger(0);
    // Type of game
    private final GameType gameType;
    // List of agents/players that play this game.
    protected List<AbstractPlayer> players;
    // Real game state and forward model
    protected AbstractGameState gameState;
    protected AbstractForwardModel forwardModel;
    private List<IGameListener> listeners = new ArrayList<>();
    // The game clock of each player. Turn and round increments are added when the forward model announces them.
    private ElapsedCpuChessTimer[] playerClocks;
    private final IGameListener clockListener = new ClockListener();

    /* Game Statistics */
    private int lastPlayer; // used to track actions per 'turn'
    // Timers for various function calls
    private double nextTime, copyTime, agentTime, actionComputeTime;
    private int nextCount, copyCount, actionComputeCount;
    // Keeps track of action spaces for each game tick, pairs of (player ID, #actions)
    private ArrayList<Pair<Integer, Integer>> actionSpaceSize;
    // Number of times an agent is asked for decisions
    private int nDecisions;
    // Time (ns) of the most recent getAction() call per player; -1 if that action was forced
    private final Map<Integer, Long> lastDecisionTime = new HashMap<>();
    // Number of actions taken in a turn by a player
    private int nActionsPerTurn, nActionsPerTurnSum, nActionsPerTurnCount;
    private boolean pause, stop;
    private boolean debug = false;
    private int turnPause;
    protected AbstractAction overrideAction;
    // the player being asked for an action; with simultaneous moves this need not be the current player (-1 if none)
    private volatile int playerToMove = -1;
    protected String savedStateDirectory = "SavedStates";

    /**
     * Game constructor. Receives a list of players, a forward model and a game state. Sets unique and final
     * IDs to all players in the game, and performs initialisation of the game state and forward model objects.
     *
     * @param players   - players taking part in this game.
     * @param realModel - forward model used to apply game rules.
     * @param gameState - object used to track the state of the game in a moment in time.
     */
    public Game(GameType type, List<AbstractPlayer> players, AbstractForwardModel realModel, AbstractGameState gameState) {
        this.gameType = type;
        this.gameState = gameState;
        this.forwardModel = realModel;
        reset(players);
    }

    /**
     * Game constructor. Receives a forward model and a game state.
     * Performs initialisation of the game state and forward model objects.
     *
     * @param model     - forward model used to apply game rules.
     * @param gameState - object used to track the state of the game in a moment in time.
     */
    public Game(GameType type, AbstractForwardModel model, AbstractGameState gameState) {
        this.gameType = type;
        this.forwardModel = model;
        this.gameState = gameState;
        reset(Collections.emptyList(), gameState.gameParameters.randomSeed);
    }

    /**
     * Runs one game.
     *
     * @param gameToPlay          - game to play
     * @param players             - list of players for the game
     * @param seed                - random seed for the game
     * @param randomizeParameters - if true, parameters are randomized for each run of each game (if possible).
     * @return - game instance created for the run
     */
    public static Game runOne(GameType gameToPlay, String parameterConfigFile, List<AbstractPlayer> players, long seed,
                              boolean randomizeParameters, List<IGameListener> listeners, ActionController ac, int turnPause) {
        // Creating game instance (null if not implemented)
        Game game;
        if (parameterConfigFile != null) {
            AbstractParameters params = AbstractParameters.createFromFile(gameToPlay, parameterConfigFile);
            game = gameToPlay.createGameInstance(players.size(), seed, params);
        } else game = gameToPlay.createGameInstance(players.size(), seed);

        if (listeners != null) {
            Set<String> agentNames = players.stream()
                    //           .peek(a -> System.out.println(a.toString()))
                    .map(AbstractPlayer::toString).collect(Collectors.toSet());

            for (IGameListener gameTracker : listeners) {
                gameTracker.init(game, players.size(), agentNames);
                game.addListener(gameTracker);
            }
        }

        // Randomize parameters
        if (randomizeParameters) {
            AbstractParameters gameParameters = game.getGameState().getGameParameters();
            gameParameters.randomize();
            System.out.println("Parameters: " + gameParameters);
        }

        // Reset game instance, passing the players for this game
        game.reset(players);
        game.setTurnPause(turnPause);

        if (ac != null) {
            // We spawn the GUI off in another thread

            GUI frame = new GUI();
            GamePanel gamePanel = new GamePanel();
            frame.setContentPane(gamePanel);

            AbstractGUIManager gui = gameToPlay.createGUIManager(gamePanel, game, ac);

            frame.setFrameProperties();
            frame.validate();
            frame.pack();

            Timer guiUpdater = new Timer((int) game.getCoreParameters().frameSleepMS, event -> game.updateGUI(gui, frame));
            guiUpdater.start();

            game.run();
            guiUpdater.stop();
            // and update GUI to final game state
            game.updateGUI(gui, frame);

        } else {
            // Run!
            game.run();
        }

        return game;
    }

    public void setTurnPause(int turnPause) {
        this.turnPause = turnPause;
    }

    /**
     * Performs GUI update.
     *
     * @param gui - gui to update.
     */
    public void updateGUI(AbstractGUIManager gui, JFrame frame) {
        AbstractGameState gameState = getGameState();
        AbstractPlayer player = getPlayers().get(getPlayerToMove());
        if (gui != null) {
            gui.update(player, gameState, isHumanToMove());
            frame.repaint();
        }
    }

    public final void reset(List<AbstractPlayer> players) {
        reset(players, gameState.gameParameters.randomSeed);
    }

    /**
     * Resets the game. Sets up the game state to the initial state as described by game rules, assigns players
     * and their IDs, and initialises all players.
     *
     * @param players       - new players for the game
     * @param newRandomSeed - random seed is updated in the game parameters object and used throughout the game.
     */
    public final void reset(List<AbstractPlayer> players, long newRandomSeed) {
        if (debug) System.out.println("Game Seed: " + newRandomSeed);
        gameState.reset(newRandomSeed);
        forwardModel.abstractSetup(gameState);
        setUpClocks();

        // set forward models for all players
        for (AbstractPlayer player : players) {
            if (forwardModel instanceof PandemicForwardModel pfm)
                player.setForwardModel(pfm.copy());
            else
                player.setForwardModel(this.forwardModel);
        }

        if (players.size() == gameState.getNPlayers()) {
            this.players = players;
        } else if (players.isEmpty()) {
            // keep existing players
        } else if (players.size() == gameState.nTeams) {
            this.players = new ArrayList<>();
            // In this case we use (copies of) each agent for all players on the team
            // loop over each player; find out what team they are in; and add an agent copy
            for (int i = 0; i < gameState.getNPlayers(); i++) {
                int team = gameState.getTeam(i);
                AbstractPlayer player = players.get(team);
                this.players.add(player.copy());
            }
        } else
            throw new IllegalArgumentException("PlayerList provided to Game.reset() must be empty, or have the same number of entries as there are players");

        int id = 0;
        if (this.players != null)
            for (AbstractPlayer player : this.players) {
                // Give player their ID
                player.playerID = id++;
                player.resetGameTimer();
                // Create initial state observation
                AbstractGameState observation = gameState.copy(player.playerID);
                // Allow player to initialize
                player.initializePlayer(observation);
            }
        resetStats();
    }

    public void reset(AbstractGameState gameState) {
        this.gameState = gameState;
        setUpClocks();
        resetStats();
    }

    /**
     * Gives every player a full game clock.
     */
    private void setUpClocks() {
        AbstractParameters params = gameState.getGameParameters();
        playerClocks = new ElapsedCpuChessTimer[gameState.getNPlayers()];
        for (int i = 0; i < playerClocks.length; i++) {
            playerClocks[i] = new ElapsedCpuChessTimer(params.thinkingTimeMillis, params.incrementActionS,
                    params.incrementTurnS, params.incrementRoundS, params.incrementMilestoneS);
        }
        gameState.addListener(clockListener);
    }

    /**
     * Adds the turn increment to the clock of the player whose turn has ended, and the round increment to all clocks.
     * Copies of the game state have no listeners, so a search on a copy does not reach the clocks.
     */
    private class ClockListener implements IGameListener {
        @Override
        public void onEvent(Event event) {
            if (event.type == Event.GameEvent.TURN_OVER) {
                playerClocks[event.playerID].incrementTurn();
            } else if (event.type == Event.GameEvent.ROUND_OVER) {
                for (ElapsedCpuChessTimer clock : playerClocks)
                    clock.incrementRound();
            }
        }

        @Override
        public void report() {
        }

        @Override
        public void setGame(Game game) {
        }

        @Override
        public Game getGame() {
            return Game.this;
        }
    }

    /**
     * All timers and game tick set to 0.
     */
    public void resetStats() {
        nextTime = 0;
        copyTime = 0;
        agentTime = 0;
        actionComputeTime = 0;
        nDecisions = 0;
        lastDecisionTime.clear();
        actionComputeCount = 0;
        copyCount = 0;
        nextCount = 0;
        actionSpaceSize = new ArrayList<>();
        nActionsPerTurnSum = 0;
        nActionsPerTurn = 0;
        nActionsPerTurnCount = 0;
        lastPlayer = -1;
        int gameID = idFountain.incrementAndGet();
        gameState.setGameID(gameID);
    }

    /**
     * Runs the game,
     */
    public final void run() {

        listeners.forEach(l -> l.onEvent(Event.createEvent(Event.GameEvent.ABOUT_TO_START, gameState)));

        while (gameState.isNotTerminal() && !stop) {

            synchronized (this) {

                // Now synchronized with possible intervention from the GUI
                // This is only relevant if the game has been paused...so should not affect
                // performance in non-GUI situations
                try {
                    while (pause && !isHumanToMove()) {
                        wait();
                    }
                } catch (InterruptedException e) {
                    // Meh.
                }
                int activePlayer = gameState.getCurrentPlayer();
                if (debug) System.out.printf("Entered synchronized block in Game for player %s%n", activePlayer);

                /*
                 * The Game is responsible for tracking the players and the current game state
                 * It is important that the Game never passes the main AbstractGameState to the individual players,
                 * but instead always uses copy(playerId) to both:
                 * i) shuffle any hidden data they cannot see
                 * ii) ensure that any changes the player makes to the game state do not affect the genuine game state
                 *
                 * Players should never have access to the Game, or the main AbstractGameState, or to each other!
                 */

                // Get player to ask for actions next (This horrendous line is for backwards compatibility).
                boolean reacting = (gameState instanceof AbstractGameStateWithTurnOrder && ((AbstractGameStateWithTurnOrder) gameState).getTurnOrder() instanceof ReactiveTurnOrder
                        && ((ReactiveTurnOrder) ((AbstractGameStateWithTurnOrder) gameState).getTurnOrder()).getReactivePlayers().size() > 0);

                // The state can have become terminal while we waited (the GUI can take actions while the game is paused)
                if (gameState.isNotTerminal()) {
                    // Check if this is the same player as last, count number of actions per turn
                    if (!reacting) {
                        if (activePlayer == lastPlayer) {
                            nActionsPerTurn++;
                        } else {
                            recordTurnLength();
                            nActionsPerTurn = 1;
                            lastPlayer = activePlayer;
                        }
                    }

                    if (debug) System.out.printf("Invoking oneAction from Game for player %d%n", activePlayer);
                    oneAction();
                }

                if (debug) System.out.println("Exiting synchronized block in Game");
            }
        }
        if (gameState.coreGameParameters.verbose) {
            System.out.println("Ended");
        }
        terminate();
    }

    // adds the number of actions in the turn just finished to the per-turn statistics
    private void recordTurnLength() {
        if (nActionsPerTurn > 0) {
            nActionsPerTurnSum += nActionsPerTurn;
            nActionsPerTurnCount++;
        }
        nActionsPerTurn = 0;
    }

    public final boolean isHumanToMove() {
        return this.getPlayers().get(getPlayerToMove()) instanceof HumanGUIPlayer;
    }

    /**
     * The player being asked for an action. When several players move simultaneously they are asked one by one, so
     * this need not be the current player.
     */
    public final int getPlayerToMove() {
        int p = playerToMove;
        return p >= 0 ? p : gameState.getCurrentPlayer();
    }

    public final AbstractAction oneAction() {

        // we pause before each action is taken if running with a delay (e.g. for video recording with random players)
        if (turnPause > 0)
            synchronized (this) {
                try {
                    wait(turnPause);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }

        List<Integer> activePlayers = gameState.getCurrentSimultaneousPlayers();

        if (debug) System.out.printf("Starting oneAction for players %s%n", activePlayers);

        // in the order of activePlayers
        Map<Integer, AbstractAction> actionsChosen = new LinkedHashMap<>();
        Map<Integer, List<AbstractAction>> availableActions = new HashMap<>();

        for (int activePlayer : activePlayers) {
            boolean disqualified = gameState.isDisqualified(activePlayer);
            if (!disqualified && !gameState.isNotTerminalForPlayer(activePlayer))
                throw new AssertionError("Player " + activePlayer + " is not allowed to move");

            AbstractPlayer currentPlayer = players.get(activePlayer);
            playerToMove = activePlayer;

            // copy state for this player
            double s = System.nanoTime();
            AbstractGameState observation = gameState.copy(activePlayer);
            copyTime += (System.nanoTime() - s);
            copyCount++;

            // compute available actions
            s = System.nanoTime();
            List<AbstractAction> observedActions = forwardModel.computeAvailableActions(observation, currentPlayer.getParameters().actionSpace, activePlayer);
            actionComputeTime += (System.nanoTime() - s);
            actionComputeCount++;

            if (observedActions.isEmpty()) {
                Stack<IExtendedSequence> actionsInProgress = gameState.getActionsInProgress();
                IExtendedSequence topOfStack = null;
                AbstractAction lastAction = null;
                if (!actionsInProgress.isEmpty()) {
                    topOfStack = actionsInProgress.peek();
                }
                List<Pair<Integer, AbstractAction>> history = gameState.getHistory();
                if (!history.isEmpty()) {
                    lastAction = history.getLast().b;
                }
                if (debug) {
                    System.out.println("---\nActions in progress:");
                    for (IExtendedSequence a : actionsInProgress) System.out.println(a);
                    System.out.println("---\nRecent History:");
                    for (int i = Math.max(0, history.size() - 10); i < history.size(); i++)
                        System.out.println(history.get(i));
                }
                throw new AssertionError("No actions available for player " + activePlayer
                        + (lastAction != null ? ". Last action: " + lastAction.getClass().getSimpleName() + " (" + lastAction + ")" : ". No actions in history")
                        + ". Actions in progress: " + actionsInProgress.size()
                        + (topOfStack != null ? ". Top of stack: " + topOfStack.getClass().getSimpleName() + " (" + (topOfStack instanceof AbstractAction ? ((AbstractAction) topOfStack).getString(gameState) : topOfStack) + ")" : ""));
            }

            actionSpaceSize.add(new Pair<>(activePlayer, observedActions.size()));
            availableActions.put(activePlayer, observedActions);

            if (gameState.coreGameParameters.verbose)
                System.out.println("Round: " + gameState.getRoundCounter());

            if (observation instanceof IPrintable && gameState.coreGameParameters.verbose)
                ((IPrintable) observation).printToConsole();

            if (disqualified) {
                // the game still needs the player to act, but the player makes no more decisions
                actionsChosen.put(activePlayer, forwardModel.takeRandomAction(gameState, activePlayer));
                continue;
            }

            // start timer for this player
            playerClocks[activePlayer].resume();

            AbstractAction action;
            if (observedActions.size() == 1 && !currentPlayer.considerSingletonActions) {
                // Can only do 1 action, so do it.
                action = observedActions.getFirst();
                currentPlayer.registerUpdatedObservation(observation);
                lastDecisionTime.put(activePlayer, -1L);
            } else {
                // Get action from player, and time it
                s = System.nanoTime();
                if (debug)
                    System.out.printf("About to get action for player %d%n", activePlayer);
                action = currentPlayer.getAction(observation, observedActions);
                if (debug)
                    System.out.printf("Game: %2d Tick: %3d\t%s%n", gameState.getGameID(), getTick(), action.getString(gameState));
                long decisionTime = (long) (System.nanoTime() - s);
                agentTime += decisionTime;
                lastDecisionTime.put(activePlayer, decisionTime);
                nDecisions++;
            }

            if (gameState.coreGameParameters.competitionMode && action != null && !observedActions.contains(action)) {
                System.out.printf("Action played that was not in the list of available actions: %s%n", action.getString(gameState));
                action = null;
            }

            if (action == null)
                throw new AssertionError("We have a NULL action in the Game loop");

            // end timer for this player, and check for timeout before any increment is added
            playerClocks[activePlayer].pause();
            if (playerClocks[activePlayer].exceededMaxTime()) {
                if (gameState.coreGameParameters.disqualifyPlayerOnTimeout) {
                    forwardModel.disqualify(gameState, activePlayer);
                    if (!gameState.isNotTerminal()) {
                        // the disqualification has decided the game, so no action is taken
                        playerToMove = -1;
                        return null;
                    }
                }
                action = forwardModel.takeRandomAction(gameState, activePlayer);
            }
            playerClocks[activePlayer].incrementAction();

            if (gameState.coreGameParameters.verbose)
                System.out.println(action);

            actionsChosen.put(activePlayer, action);
        }
        playerToMove = -1;

        if (actionsChosen.isEmpty()) {
            // every player to act has been disqualified, so we just move on to the next player
            forwardModel.endPlayerTurn(gameState);
            return new DoNothing();
        }

        // fire ACTION_CHOSEN per player, only after all simultaneous players have chosen an action
        for (int p : actionsChosen.keySet()) {
            AbstractAction chosen = actionsChosen.get(p);
            listeners.forEach(l -> l.onEvent(Event.createEvent(Event.GameEvent.ACTION_CHOSEN,
                    gameState, chosen, availableActions.get(p), p)));
            // a listener (e.g. an adviser) may have overridden the player's choice
            if (overrideAction != null) {
                players.get(p).overrideAction(chosen, overrideAction);
                actionsChosen.put(p, overrideAction);
                overrideAction = null;
            }
            AbstractAction action = actionsChosen.get(p);
            // save game state if requested
            if (action.saveGame() && gameState instanceof IToJSON serialisableGameState) {
                String directory = String.format("%s%s%s%sG%d", savedStateDirectory, File.separator, gameType.name(), File.separator, gameState.getGameID());
                Utils.createDirectory(directory);
                String filename = String.format("%sP%d_Tick%d.json", directory + File.separator, p, gameState.getGameTick());
                JSONUtils.writeJSON(serialisableGameState.toJSON(), filename);
            }
        }

        AbstractAction finalAction = actionsChosen.size() == 1
                ? actionsChosen.values().iterator().next()
                : new SimultaneousAction(actionsChosen);

        // apply once
        double s = System.nanoTime();
        forwardModel.next(gameState, finalAction.copy());
        nextTime += (System.nanoTime() - s);
        nextCount++;

        // fire ACTION_TAKEN once per player after applying
        for (int p : actionsChosen.keySet()) {
            listeners.forEach(l -> l.onEvent(Event.createEvent(Event.GameEvent.ACTION_TAKEN,
                    gameState, actionsChosen.get(p), availableActions.get(p), p)));
        }

        if (debug) System.out.printf("Finishing oneAction for players %s%n", activePlayers);
        return finalAction;
    }

    /**
     * Called at the end of game loop execution, when the game is over.
     */
    private void terminate() {
        recordTurnLength(); // the final turn
        // Print last state
        if (gameState instanceof IPrintable && gameState.coreGameParameters.verbose) {
            ((IPrintable) gameState).printToConsole();
        }

        // Perform any end of game computations as required by the game (unless a disqualification decided it)
        if (!gameState.isDecidedByDisqualification())
            forwardModel.endGame(gameState);
        listeners.forEach(l -> l.onEvent(Event.createEvent(Event.GameEvent.GAME_OVER, gameState)));
        if (gameState.coreGameParameters.recordEventHistory) {
            gameState.recordHistory(Event.GameEvent.GAME_OVER.name());
            for (int i = 0; i < gameState.getNPlayers(); i++) {
                gameState.recordHistory(String.format("Player %d finishes at position %d with score: %.0f", i, gameState.getOrdinalPosition(i), gameState.getGameScore(i)));
            }
        }
        if (gameState.coreGameParameters.verbose) {
            System.out.println("Game Over");
        }

        // Allow players to terminate
        for (AbstractPlayer player : players) {
            player.finalizePlayer(gameState.copy(player.getPlayerID()));
        }
    }

    /**
     * Retrieves the current game state.
     *
     * @return - current game state.
     */
    public final AbstractGameState getGameState() {
        return gameState;
    }

    /**
     * @return the game clock of the player
     */
    public final ElapsedCpuChessTimer getPlayerClock(int player) {
        return playerClocks[player];
    }

    /**
     * Retrieves the forward model.
     *
     * @return - forward model.
     */
    public AbstractForwardModel getForwardModel() {
        return forwardModel;
    }

    /**
     * Retrieves agent timer value, i.e. how long the AI players took to make decisions in this game.
     *
     * @return - agent time
     */
    public double getAgentTime() {
        return agentTime / nDecisions;
    }

    /**
     * Wall-clock time (nanoseconds) the given player took over its most recent call to getAction().
     * Returns -1 if that player's most recent action was forced (only one action available, so the
     * player was not asked), or if the player has not yet acted in this game.
     * This is set before ACTION_CHOSEN is fired, so is valid for listeners on that event.
     */
    public long getLastDecisionTime(int playerID) {
        return lastDecisionTime.getOrDefault(playerID, -1L);
    }

    /**
     * Retrieves the copy timer value, i.e. how long the game state took to produce player observations in this game.
     *
     * @return - copy time
     */
    public double getCopyTime() {
        return copyTime / copyCount;
    }

    /**
     * Retrieves the next timer value, i.e. how long the forward model took to advance the game state with an action.
     *
     * @return - next time
     */
    public double getNextTime() {
        return nextTime / nextCount;
    }

    /**
     * Retrieves the action compute timer value, i.e. how long the forward model took to compute the available actions
     * in a game state.
     *
     * @return - action compute time
     */
    public double getActionComputeTime() {
        return actionComputeTime / actionComputeCount;
    }

    /**
     * May be called by a third party observer (i.e. a listener) if it interjects an action to override a player
     *
     * @param overrideAction
     */
    public void setOverrideAction(AbstractAction overrideAction) {
        this.overrideAction = overrideAction;
    }

    /**
     * Retrieves the number of game loop repetitions performed in this game.
     *
     * @return - tick number
     */
    public int getTick() {
        return gameState.getGameTick();
    }

    /**
     * Retrieves number of decisions made by the AI players in the game.
     *
     * @return - number of decisions
     */
    public int getNDecisions() {
        return nDecisions;
    }

    /**
     * Number of actions taken in a turn by a player, before turn moves to another.
     *
     * @return - number of actions per turn
     */
    public int getNActionsPerTurn() {
        return nActionsPerTurnSum;
    }

    /**
     * Mean number of consecutive actions taken by a player before play moves to another player.
     *
     * @return - mean number of actions per turn
     */
    public double getMeanActionsPerTurn() {
        return nActionsPerTurnCount == 0 ? 0.0 : nActionsPerTurnSum / (double) nActionsPerTurnCount;
    }

    /**
     * Retrieves a list with one entry per game tick, each a pair (player ID, # actions)
     *
     * @return - list of action space sizes
     */
    public ArrayList<Pair<Integer, Integer>> getActionSpaceSize() {
        return actionSpaceSize;
    }

    /**
     * Which game is this?
     *
     * @return type of game.
     */
    public GameType getGameType() {
        return gameType;
    }

    public void addListener(IGameListener listener) {
        if (!listeners.contains(listener)) {
            listeners.add(listener);
            gameState.addListener(listener);
            listener.setGame(this);
        }
    }

    public List<IGameListener> getListeners() {
        return listeners;
    }

    public void clearListeners() {
        listeners.clear();
        getGameState().clearListeners();
        getGameState().addListener(clockListener);
    }

    public void setSavedStatesDirectory(String dir) {
        savedStateDirectory = dir;
    }

    public String getSavedStatesDirectory() {
        return savedStateDirectory;
    }

    /**
     * Retrieves the list of players in the game.
     *
     * @return - players list
     */
    public List<AbstractPlayer> getPlayers() {
        return players;
    }

    public boolean isPaused() {
        return pause;
    }

    public void setPaused(boolean paused) {
        this.pause = paused;
    }

    public void flipPaused() {
        this.pause = !this.pause;
    }

    public boolean isStopped() {
        return stop;
    }

    public void setStopped(boolean stopped) {
        this.stop = stopped;
    }

    public CoreParameters getCoreParameters() {
        return gameState.coreGameParameters;
    }

    public void setCoreParameters(CoreParameters coreParameters) {
        this.gameState.setCoreGameParameters(coreParameters);
    }

    @Override
    public String toString() {
        return gameType.toString();
    }

    /**
     * The recommended way to run a game is via evaluations.Frontend, however that may not work on
     * some games for some screen sizes due to the vagaries of Java Swing...
     * <p>
     * Test class used to run a specific game. The user must specify:
     * 1. Action controller for GUI interactions / null for no visuals
     * 2. Random seed for the game
     * 3. Players for the game
     * 4. Game parameter configuration
     * 5. Mode of running
     * and then run this class.
     */
    public static void main(String[] args) {
        String gameType = Utils.getArg(args, "game", "SushiGo");
        boolean useGUI = Utils.getArg(args, "gui", true);
        int turnPause = Utils.getArg(args, "turnPause", 0);
        long seed = Utils.getArg(args, "seed", System.currentTimeMillis());
        ActionController ac = new ActionController();

        /* Set up players for the game */
        ArrayList<AbstractPlayer> players = new ArrayList<>();

        /* Load prototypes */
        GameType gameTypeTest = GameType.Dominion;
        int p_keep = 100;
        int n_keep_interval = 0;
        boolean featureSelectionAllSeg = true;
        int seg_num = 4;
        String seg_mode = "cum";
        String seg_name;
        if (featureSelectionAllSeg) {
            seg_name = "_allSegFS_seg" + seg_num + "_" + seg_mode;
        }
        else {
            seg_name = "_singleFS";
        }
        boolean useSeparateTopFeaturesFolder = true;
        int topFeaturesPKeep = 100;
        int topFeaturesNKeepInterval = 0;
        boolean topFeaturesFeatureSelectionAllSeg = false;
        int topFeaturesSegNum = 4;
        String topFeaturesSegMode = "cum";
        String topFeaturesSegName;
        if (topFeaturesFeatureSelectionAllSeg) {
            topFeaturesSegName = "_allSegFS_seg" + topFeaturesSegNum + "_" + topFeaturesSegMode;
        }
        else {
            topFeaturesSegName = "_singleFS";
        }

        String experimentRootPath = "Experiments/valueFuncTest2/" + gameTypeTest.name();
        String prototypeFolderName = "/prototype" + p_keep + "_" + n_keep_interval + seg_name + "/";
        String separateTopFeaturesFolderName = "/prototype" + topFeaturesPKeep + "_" + topFeaturesNKeepInterval + topFeaturesSegName + "/";
        String topFeaturesFolderName = useSeparateTopFeaturesFolder ? separateTopFeaturesFolderName : prototypeFolderName;
    //        String prototypesPath = "Experiments/valueFuncTest/" + gameTypeTest.name() + "/";
        String defaultPrototypesPath = experimentRootPath + prototypeFolderName;
        String prototypesPath = defaultPrototypesPath;
        String separateTopFeaturesFolderPath = experimentRootPath + separateTopFeaturesFolderName;
        String topFeaturesFolderPath = useSeparateTopFeaturesFolder ? separateTopFeaturesFolderPath : prototypesPath;

        if (!prototypesPath.endsWith("/") && !prototypesPath.endsWith("\\")) {
            prototypesPath += "/";
        }
        if (!topFeaturesFolderPath.endsWith("/") && !topFeaturesFolderPath.endsWith("\\")) {
            topFeaturesFolderPath += "/";
        }

        System.out.println("READING PROTOTYPES FROM " + prototypesPath);
        int n_prototypes = 4; // Set number of prototypes to load
        List<Map<String, Integer>> prototypes = Tokenizer.loadPrototypes(prototypesPath, n_prototypes, useSeparateTopFeaturesFolder);
        // Load top_features
        int topKFeatures = 100;
        String filterListPath = topFeaturesFolderPath + "features-top" + topKFeatures + ".json";
        System.out.println("READING TOP FEATURES FROM " + filterListPath);
        List<String> topFeaturesFilterList = Tokenizer.loadStringList(filterListPath);

        Set<String> topFeaturesFilterSet = new HashSet<>(topFeaturesFilterList);
        for (Map<String, Integer> prototype : prototypes) {
            Tokenizer.filter(prototype, topFeaturesFilterSet, true);
        }

        JSONBagOSLAPlayer jsonBagOSLAPlayer = new JSONBagOSLAPlayer(prototypes, topFeaturesFilterList);

//      players.add(new FirstActionPlayer());
        players.add(new OSLAPlayer());
        players.add(new OSLAPlayer());
        players.add(new OSLAPlayer());
//        players.add(new OSLAPlayer());
//        players.add(new SimultaneousOSLAPlayer());
//        players.add(new SimultaneousOSLAPlayer());
//        players.add(new SimultaneousOSLAPlayer());
//        players.add(new RandomPlayer());
//        players.add(new RandomPlayer());
//        players.add(new RandomPlayer());

        int jsonBagOSLAPlayerIndex = 1;
        players.add(jsonBagOSLAPlayerIndex, jsonBagOSLAPlayer);
        for (AbstractPlayer p : players) {
            System.out.println(p);
        }

        /* Game parameter configuration. Set to null to ignore and use default parameters */
        String gameParams = null;

        /* Run! */
//        runOne(GameType.valueOf(gameType), gameParams, players, seed, false, null, useGUI ? ac : null, turnPause);

        /* Run multiple games */
        long t = System.currentTimeMillis();
        int n = 1000;
        ArrayList<GameType> games = new ArrayList<>();
        games.add(gameTypeTest);
//        runMany(games, players, 100L, n, false, true, null, turnPause);
        long[] seeds = new long[n];
        Random rnd = new Random();
        for (int i = 0; i < n; i++) {
            seeds[i] = rnd.nextInt();
        }
        MultiGameRunner.runMany(games, players, n, seeds, null, false, null, 0);
//        runMany(new ArrayList<GameType>() {{add(Uno);}}, players, 100L, 100, false, false, null, turnPause);
        System.out.println("FISNIHED RUNNING IN " + (System.currentTimeMillis() - t)/1000 + " SECONDS");
    }
}
