package players.mcts;

import core.AbstractPlayer;
import core.interfaces.*;
import evaluation.optimisation.TunableParameters;
import org.jetbrains.annotations.NotNull;
import players.PlayerParameters;
import players.heuristics.GameDefaultHeuristic;
import players.heuristics.NullActionHeuristic;
import players.simple.RandomPlayer;
import utilities.JSONUtils;

import java.util.Arrays;
import java.util.Random;

import static players.mcts.MCTSEnums.Information.*;
import static players.mcts.MCTSEnums.MASTType.*;
import static players.mcts.MCTSEnums.OpponentTreePolicy.OneTree;
import static players.mcts.MCTSEnums.RolloutIncrement.*;
import static players.mcts.MCTSEnums.RolloutTermination.EXACT;
import static players.mcts.MCTSEnums.SelectionPolicy.SIMPLE;
import static players.mcts.MCTSEnums.Strategies.*;
import static players.mcts.MCTSEnums.TreePolicy.*;
import static  players.mcts.MCTSEnums.PerfectInformationPolicy.*;

public class MCTSParams extends PlayerParameters {

    public double K = 1.0;
    public int rolloutLength = 1000; // effectively to end of game
    public boolean rolloutLengthPerPlayer = false;  // if true, then rolloutLength is multiplied by the number of players
    // if true, then iterations are run in batches that try each root action once, with the same random seeds for each.
    // This reduces the variance of the difference in value between actions
    public boolean commonRandomNumbers = false;
    // if positive, then the search stops after this number of iterations per root action (or earlier if the budget is used)
    public int samplesPerAction = 0;
    public int maxTreeDepth = 1000; // effectively no limit
    public MCTSEnums.Information information = Information_Set;  // this should be the default in TAG, given that most games have hidden information
    public MCTSEnums.MASTType MAST = None;
    public boolean useMAST = false;
    public double MASTGamma = 0.0;
    public double MASTDefaultValue = 0.0;
    public double MASTBoltzmann = 0.1;
    public double exp3Boltzmann = 0.1;
    public MCTSEnums.SelectionPolicy selectionPolicy = SIMPLE;  // In general better than ROBUST
    public MCTSEnums.TreePolicy treePolicy = UCB;
    public MCTSEnums.OpponentTreePolicy opponentTreePolicy = OneTree;
    // Decoupled UCT on simultaneous-move turns: every player who moves at once decides at the same node
    public boolean decoupled = false;
    public boolean paranoid = false;
    public MCTSEnums.RolloutIncrement rolloutIncrementType = TICK;
    public MCTSEnums.Strategies rolloutType = RANDOM;
    public MCTSEnums.Strategies oppModelType = MCTSEnums.Strategies.DEFAULT;  // Default is to use the same as rolloutType
    public String rolloutClass, oppModelClass = "";
    public AbstractPlayer rolloutPolicy;
    public ITunableParameters<? extends AbstractPlayer> rolloutPolicyParams;
    public AbstractPlayer opponentModel;
    public ITunableParameters<? extends AbstractPlayer> opponentModelParams;
    public double exploreEpsilon = 0.1;
    public int omaVisits = 30;
    public boolean normaliseRewards = true;  // This will automatically normalise rewards to be in the range [0,1]
    // so that K does not need to be tuned to the precise scale of reward in a game
    // It also means that at the end of the game (when rewards are possibly closer to each other, they are still scaled to [0, 1]
    public boolean maintainMasterState = false;
    public boolean discardStateAfterEachIteration = true;  // default will remove reference to OpenLoopState in backup(). Saves memory!
    public MCTSEnums.RolloutTermination rolloutTermination = EXACT;
    public IStateHeuristic heuristic = new GameDefaultHeuristic();
    public IActionKey MASTActionKey;
    public IStateKey MCGSStateKey;
    public boolean MCGSExpandAfterClash = true;
    public double firstPlayUrgency = 1e6;
    @NotNull public IActionHeuristic actionHeuristic = new NullActionHeuristic();
    public boolean useActionHeuristicForMoveOrdering = true;
    public boolean useMASTAsActionHeuristic = false;
    public int actionHeuristicRecalculationThreshold = 20;
    public double pUCTTemperature = 10001.0;  // If greater than zero we construct a Boltzmann distribution over actions based on the action heuristic
    // if zero (or less) then we use the action heuristic values directly, setting any negative values to zero)
    public int initialiseVisits = 0;  // This is the number of visits to initialise the MCTS tree with (using the actionHeuristic)
    public double progressiveWideningConstant = 0.0; //  Zero indicates switched off (well, less than 1.0)
    public double progressiveWideningExponent = 0.0;
    public double progressiveBias = 0.0;
    public boolean reuseTree = false;
    public MCTSEnums.BackupPolicy backupPolicy = MCTSEnums.BackupPolicy.MonteCarlo;
    public double backupLambda = 1.0;
    public int maxBackupThreshold = 1000000;
    public Class<?> instantiationClass;
    public int numDeterminizations = 1;
    // the agent to use if the main search does not have time to try every action.
    // This requires instantiationClass to be players.mcts.FallbackMCTSPlayer
    public ITunableParameters<? extends AbstractPlayer> fallbackAgent;
    public MCTSEnums.PerfectInformationPolicy perfectInformationPolicy = AverageValue;
    double DDAGameThreshold = 1_000_000.0; // If our projected result is higher than this, then we play badly
    double DDAMoveThreshold = 0.0; // When playing badly, we will take actions up to this amount less than the best action

    // Time management (see MCTSTimeManager)
    public double expectedDecisions = 30.0;
    public String decisionTable = "default";
    public boolean roundAllocation = false;
    public double expectedRounds = 5.0;
    public String roundTable = "default";
    public double roundTimeFactor = 1.0;
    public double timeFactor = 1.0;
    public double midHeight = 0.0, midCentre = 15.0, midWidth = 10.0;
    public double behindThreshold = 0.5, behindFactor = 1.0;
    public int behindLoops = 0;
    public double unstableFactor = 1.0;
    public int unstableLoops = 0;
    public double closeThreshold = 0.5, closeFactor = 1.0;
    public int closeLoops = 0;
    public double earlyStopP = 0.0;
    public double stopConfidence = 0.95, closeConfidence = 0.9;  // SIMPLE only: 1 - alpha for STOP and CLOSE
    public int earlyStopInterval = 10;
    public int clockReserveMS = 50;
    public int minMoveTimeMS = 10;

    public MCTSParams() {
        addTunableParameter("K", 1.0, Arrays.asList(0.03, 0.1, 0.3, 1.0, 3.0, 10.0, 30.0, 100.0));
        addTunableParameter("MASTBoltzmann", 0.1);
        addTunableParameter("exp3Boltzmann", 0.1);
        addTunableParameter("rolloutLength", 1000, Arrays.asList(0, 3, 10, 30, 100, 1000));
        addTunableParameter("rolloutLengthPerPlayer", false);
        addTunableParameter("commonRandomNumbers", false, Arrays.asList(false, true));
        addTunableParameter("samplesPerAction", 0, Arrays.asList(0, 1, 10, 100));
        addTunableParameter("maxTreeDepth", 1000, Arrays.asList(1, 3, 10, 30, 100, 1000));
        addTunableParameter("rolloutIncrementType", TICK, Arrays.asList(MCTSEnums.RolloutIncrement.values()));
        addTunableParameter("rolloutType", RANDOM, Arrays.asList(MCTSEnums.Strategies.values()));
        addTunableParameter("oppModelType", DEFAULT, Arrays.asList(MCTSEnums.Strategies.values()));
        addTunableParameter("rolloutClass", "");
        addTunableParameter("oppModelClass", "");
        addTunableParameter("rolloutPolicyParams", ITunableParameters.class);
        addTunableParameter("rolloutTermination", EXACT, Arrays.asList(MCTSEnums.RolloutTermination.values()));
        addTunableParameter("opponentModelParams", ITunableParameters.class);
        addTunableParameter("opponentModel", new RandomPlayer());
        addTunableParameter("information", Information_Set, Arrays.asList(MCTSEnums.Information.values()));
        addTunableParameter("selectionPolicy", SIMPLE, Arrays.asList(MCTSEnums.SelectionPolicy.values()));
        addTunableParameter("treePolicy", UCB, Arrays.asList(MCTSEnums.TreePolicy.values()));
        addTunableParameter("opponentTreePolicy", OneTree, Arrays.asList(MCTSEnums.OpponentTreePolicy.values()));
        addTunableParameter("decoupled", false, Arrays.asList(false, true));
        addTunableParameter("exploreEpsilon", 0.1);
        addTunableParameter("heuristic", IStateHeuristic.class, new GameDefaultHeuristic());
        addTunableParameter("MAST", None, Arrays.asList(MCTSEnums.MASTType.values()));
        addTunableParameter("MASTGamma", 0.0, Arrays.asList(0.0, 0.5, 0.9, 1.0));
        addTunableParameter("useMASTAsActionHeuristic", false);
        addTunableParameter("progressiveWideningConstant", 0.0, Arrays.asList(0.0, 1.0, 2.0, 4.0, 8.0, 16.0, 32.0));
        addTunableParameter("progressiveWideningExponent", 0.0, Arrays.asList(0.0, 0.1, 0.2, 0.3, 0.5));
        addTunableParameter("normaliseRewards", true);
        addTunableParameter("maintainMasterState", false);
        addTunableParameter("discardStateAfterEachIteration", true);
        addTunableParameter("omaVisits", 30);
        addTunableParameter("paranoid", false);
        addTunableParameter("MASTActionKey", IActionKey.class);
        addTunableParameter("MASTDefaultValue", 0.0);
        addTunableParameter("MCGSStateKey", IStateKey.class);
        addTunableParameter("MCGSExpandAfterClash", true);
        addTunableParameter("FPU", 1_000_000.0);
        addTunableParameter("actionHeuristic", IActionHeuristic.class,  new NullActionHeuristic());
        addTunableParameter("progressiveBias", 0.0);
        addTunableParameter("pUCTTemperature", 10001.0);
        addTunableParameter("initialiseVisits", 0);
        addTunableParameter("actionHeuristicRecalculation", 20);
        addTunableParameter("useActionHeuristicForMoveOrdering", true);
        addTunableParameter("reuseTree", false);
        addTunableParameter("backupPolicy", MCTSEnums.BackupPolicy.MonteCarlo, Arrays.asList(MCTSEnums.BackupPolicy.values()));
        addTunableParameter("backupLambda", 1.0);
        addTunableParameter("maxBackupThreshold", 1_000_000);
        addTunableParameter("instantiationClass", "players.mcts.MCTSPlayer");
        addTunableParameter("fallbackAgent", ITunableParameters.class);
        addTunableParameter("perfectInformationPolicy", AverageValue, Arrays.asList(MCTSEnums.PerfectInformationPolicy.values()));
        addTunableParameter("numDeterminizations", 1, Arrays.asList(1, 10, 30, 100, 300, 1000));
        addTunableParameter("DDAGameThreshold", 1_000_000.0);
        addTunableParameter("DDAMoveThreshold", 0.0);
        addTunableParameter("expectedDecisions", 30.0);
        addTunableParameter("decisionTable", "default");
        addTunableParameter("roundAllocation", false);
        addTunableParameter("expectedRounds", 5.0);
        addTunableParameter("roundTable", "default");
        addTunableParameter("roundTimeFactor", 1.0, Arrays.asList(0.5, 0.75, 1.0, 1.25, 1.5, 2.0));
        addTunableParameter("timeFactor", 1.0, Arrays.asList(1.0, 1.25, 1.5, 2.0, 2.5, 3.0, 4.0, 5.0));
        addTunableParameter("midHeight", 0.0, Arrays.asList(0.0, 0.5, 1.0, 1.5, 2.0, 2.5));
        addTunableParameter("midCentre", 15.0);
        addTunableParameter("midWidth", 10.0);
        addTunableParameter("behindThreshold", 0.5);
        addTunableParameter("behindFactor", 1.0);
        addTunableParameter("behindLoops", 0);
        addTunableParameter("unstableFactor", 1.0);
        addTunableParameter("unstableLoops", 0);
        addTunableParameter("closeThreshold", 0.5);
        addTunableParameter("closeFactor", 1.0);
        addTunableParameter("closeLoops", 0);
        addTunableParameter("earlyStopP", 0.0);
        addTunableParameter("stopConfidence", 0.95);
        addTunableParameter("closeConfidence", 0.9);
        addTunableParameter("earlyStopInterval", 10);
        addTunableParameter("clockReserveMS", 50);
        addTunableParameter("minMoveTimeMS", 10);
    }

    @Override
    public void _reset() {
        super._reset();
        K = (double) getParameterValue("K");
        rolloutLength = (int) getParameterValue("rolloutLength");
        rolloutLengthPerPlayer = (boolean) getParameterValue("rolloutLengthPerPlayer");
        maxTreeDepth = (int) getParameterValue("maxTreeDepth");
        commonRandomNumbers = (boolean) getParameterValue("commonRandomNumbers");
        samplesPerAction = (int) getParameterValue("samplesPerAction");
        rolloutIncrementType = (MCTSEnums.RolloutIncrement) getParameterValue("rolloutIncrementType");
        rolloutType = (MCTSEnums.Strategies) getParameterValue("rolloutType");
        rolloutTermination = (MCTSEnums.RolloutTermination) getParameterValue("rolloutTermination");
        oppModelType = (MCTSEnums.Strategies) getParameterValue("oppModelType");
        information = (MCTSEnums.Information) getParameterValue("information");
        treePolicy = (MCTSEnums.TreePolicy) getParameterValue("treePolicy");
        selectionPolicy = (MCTSEnums.SelectionPolicy) getParameterValue("selectionPolicy");
        if (commonRandomNumbers && selectionPolicy == MCTSEnums.SelectionPolicy.ROBUST) {
            // all root actions have the same number of visits
            selectionPolicy = SIMPLE;
        }
        opponentTreePolicy = (MCTSEnums.OpponentTreePolicy) getParameterValue("opponentTreePolicy");
        if(opponentTreePolicy == MCTSEnums.OpponentTreePolicy.MultiTree && numDeterminizations > 1)
        {
            System.out.println("Setting Opponent Tree Policy to OneTree as Perfect Information does not currently support MultiTree");
            opponentTreePolicy = MCTSEnums.OpponentTreePolicy.OneTree;
        }
        exploreEpsilon = (double) getParameterValue("exploreEpsilon");
        MASTBoltzmann = (double) getParameterValue("MASTBoltzmann");
        MAST = (MCTSEnums.MASTType) getParameterValue("MAST");
        MASTGamma = (double) getParameterValue("MASTGamma");
        exp3Boltzmann = (double) getParameterValue("exp3Boltzmann");
        rolloutClass = (String) getParameterValue("rolloutClass");
        oppModelClass = (String) getParameterValue("oppModelClass");

        progressiveBias = (double) getParameterValue("progressiveBias");
        omaVisits = (int) getParameterValue("omaVisits");
        progressiveWideningConstant = (double) getParameterValue("progressiveWideningConstant");
        progressiveWideningExponent = (double) getParameterValue("progressiveWideningExponent");
        normaliseRewards = (boolean) getParameterValue("normaliseRewards");
        maintainMasterState = (boolean) getParameterValue("maintainMasterState");
        paranoid = (boolean) getParameterValue("paranoid");
        discardStateAfterEachIteration = (boolean) getParameterValue("discardStateAfterEachIteration");
        pUCTTemperature = (double) getParameterValue("pUCTTemperature");
        if (information == Closed_Loop)
            discardStateAfterEachIteration = false;

        MASTActionKey = (IActionKey) getParameterValue("MASTActionKey");
        MASTDefaultValue = (double) getParameterValue("MASTDefaultValue");

        actionHeuristic = (IActionHeuristic) getParameterValue("actionHeuristic");
        useActionHeuristicForMoveOrdering = (boolean) getParameterValue("useActionHeuristicForMoveOrdering");
        heuristic = (IStateHeuristic) getParameterValue("heuristic");
        MCGSStateKey = (IStateKey) getParameterValue("MCGSStateKey");
        MCGSExpandAfterClash = (boolean) getParameterValue("MCGSExpandAfterClash");
        rolloutPolicyParams = (TunableParameters<AbstractPlayer>) getParameterValue("rolloutPolicyParams");
        opponentModelParams = (TunableParameters) getParameterValue("opponentModelParams");
        fallbackAgent = (TunableParameters) getParameterValue("fallbackAgent");
        // we then null those elements of params which are constructed (lazily) from the above
        firstPlayUrgency = (double) getParameterValue("FPU");
        initialiseVisits = (int) getParameterValue("initialiseVisits");
        actionHeuristicRecalculationThreshold = (int) getParameterValue("actionHeuristicRecalculation");
        reuseTree = (boolean) getParameterValue("reuseTree");
        backupPolicy = (MCTSEnums.BackupPolicy) getParameterValue("backupPolicy");
        backupLambda = (double) getParameterValue("backupLambda");
        maxBackupThreshold = (int) getParameterValue("maxBackupThreshold");
        try {
            instantiationClass = Class.forName((String) getParameterValue("instantiationClass"));
        } catch (ClassNotFoundException e) {
            throw new RuntimeException(e);
        }
        opponentModel = null;
        rolloutPolicy = null;
        useMASTAsActionHeuristic = (boolean) getParameterValue("useMASTAsActionHeuristic");
        useMAST = MAST != None;
        // If we are using MAST for rollout or action heuristic, then we need to collect the data
        if (!useMAST && (rolloutType == MCTSEnums.Strategies.MAST ||
                oppModelType == MCTSEnums.Strategies.MAST ||
                useMASTAsActionHeuristic)) {
            System.out.println("Setting MAST to Both instead of None given use of MAST in rollout or action heuristic");
            useMAST = true;
            MAST = Both;
            }
        // MCTSPlayer points this at the statistics of each new root
        if (useMASTAsActionHeuristic)
            actionHeuristic = new MASTActionHeuristic(MASTActionKey, MASTDefaultValue);
        useActionHeuristicForMoveOrdering = (boolean) getParameterValue("useActionHeuristicForMoveOrdering");
        // We use the action heuristic anyway if FPU or pUCT or pruning is switched on
        useActionHeuristicForMoveOrdering = useActionHeuristicForMoveOrdering || useMASTAsActionHeuristic ||
                ((firstPlayUrgency < 1_000_000 || pUCTTemperature < 10000.0 || progressiveWideningConstant > 1.0) && hasActionHeuristic());
        numDeterminizations = (int) getParameterValue("numDeterminizations");
        perfectInformationPolicy = (MCTSEnums.PerfectInformationPolicy) getParameterValue("perfectInformationPolicy");
        if (numDeterminizations > 1) {
            budget = budget / numDeterminizations;
        }
        DDAGameThreshold = (double) getParameterValue("DDAGameThreshold");
        DDAMoveThreshold = (double) getParameterValue("DDAMoveThreshold");
        expectedDecisions = (double) getParameterValue("expectedDecisions");
        decisionTable = (String) getParameterValue("decisionTable");
        roundAllocation = (boolean) getParameterValue("roundAllocation");
        expectedRounds = (double) getParameterValue("expectedRounds");
        roundTable = (String) getParameterValue("roundTable");
        roundTimeFactor = (double) getParameterValue("roundTimeFactor");
        timeFactor = (double) getParameterValue("timeFactor");
        midHeight = (double) getParameterValue("midHeight");
        midCentre = (double) getParameterValue("midCentre");
        midWidth = (double) getParameterValue("midWidth");
        behindThreshold = (double) getParameterValue("behindThreshold");
        behindFactor = (double) getParameterValue("behindFactor");
        behindLoops = (int) getParameterValue("behindLoops");
        unstableFactor = (double) getParameterValue("unstableFactor");
        unstableLoops = (int) getParameterValue("unstableLoops");
        closeThreshold = (double) getParameterValue("closeThreshold");
        closeFactor = (double) getParameterValue("closeFactor");
        closeLoops = (int) getParameterValue("closeLoops");
        earlyStopP = (double) getParameterValue("earlyStopP");
        stopConfidence = (double) getParameterValue("stopConfidence");
        closeConfidence = (double) getParameterValue("closeConfidence");
        earlyStopInterval = (int) getParameterValue("earlyStopInterval");
        clockReserveMS = (int) getParameterValue("clockReserveMS");
        minMoveTimeMS = (int) getParameterValue("minMoveTimeMS");
        decoupled = (boolean) getParameterValue("decoupled");
        if (decoupled && (opponentTreePolicy != OneTree || numDeterminizations > 1)) {
            // Decoupling only ever engages on a simultaneous turn, and every opponent tree policy
            // other than OneTree assumes one actor per node.
            decoupled = false;
        }
    }

    public boolean hasActionHeuristic() {
        return actionHeuristic != null && !(actionHeuristic instanceof NullActionHeuristic);
    }

    /**
     * pUCT, progressive widening, progressive bias and initialiseVisits all work from the action heuristic.
     */
    public boolean needsActionHeuristic() {
        return pUCTTemperature <= 10000.0 || progressiveWideningConstant > 1.0 || progressiveBias > 0 || initialiseVisits > 0;
    }

    public void checkActionHeuristic() {
        if (needsActionHeuristic() && !hasActionHeuristic())
            throw new AssertionError("pUCT, progressive widening, progressive bias and initialiseVisits need an actionHeuristic");
    }

    @Override
    protected MCTSParams _copy() {
        // All the copying is done in TunableParameters.copy()
        // Note that any *local* changes of parameters will not be copied
        // unless they have been 'registered' with setParameterValue("name", value)
        return new MCTSParams();
    }

    public AbstractPlayer getOpponentModel() {
        if (opponentModel == null) {
            if (oppModelType == PARAMS)
                opponentModel = opponentModelParams.instantiate();
            else if (oppModelType == MCTSEnums.Strategies.DEFAULT)
                opponentModel = getRolloutStrategy();
            else
                opponentModel = constructStrategy(oppModelType, oppModelClass);
            opponentModel.getParameters().actionSpace = actionSpace;
        }
        return opponentModel;
    }

    public void setOpponentModel(AbstractPlayer opponentModel) {
        this.opponentModel = opponentModel;
    }

    public AbstractPlayer getRolloutStrategy() {
        if (rolloutPolicy == null) {
            if (rolloutType == PARAMS) {
                if (rolloutPolicyParams == null) {
                    throw new AssertionError("Rollout policy parameters have not been set");
                }
                rolloutPolicy = rolloutPolicyParams.instantiate();
            } else {
                rolloutPolicy = constructStrategy(rolloutType, rolloutClass);
            }
            rolloutPolicy.getParameters().actionSpace = actionSpace;
        }
        return rolloutPolicy;
    }

    // this is primarily intended for testing
    public void setRolloutPolicy(AbstractPlayer rolloutPolicy) {
        this.rolloutPolicy = rolloutPolicy;
    }

    private AbstractPlayer constructStrategy(MCTSEnums.Strategies type, String details) {
        return switch (type) {
            case RANDOM -> new RandomPlayer(new Random(getRandomSeed()));
            case MAST -> new MASTPlayer(MASTActionKey, MASTBoltzmann, 0.0, getRandomSeed(), MASTDefaultValue);
            case CLASS ->
                // we have a bespoke Class to instantiate (for anything other than an AbstractPlayer we could just rely on the core JSON loading)
                    JSONUtils.loadClass(details);
            case PARAMS -> throw new AssertionError("PolicyParameters have not been set");
            default -> throw new AssertionError("Unknown strategy type : " + type);
        };
    }

    @Override
    public IStateHeuristic getStateHeuristic() {
        return heuristic;
    }

    @Override
    public MCTSPlayer instantiate() {
        if (!useMAST && (useMASTAsActionHeuristic || rolloutType == MCTSEnums.Strategies.MAST)) {
            throw new AssertionError("MAST data not being collected, but MAST is being used as the rollout policy or as the action heuristic. Set MAST parameter.");
        }
        checkActionHeuristic();
        if (fallbackAgent != null && (instantiationClass == null || !FallbackMCTSPlayer.class.isAssignableFrom(instantiationClass)))
            throw new IllegalArgumentException("fallbackAgent is only used if instantiationClass is " + FallbackMCTSPlayer.class.getName());
        if (instantiationClass == null || instantiationClass == MCTSPlayer.class)
            return new MCTSPlayer((MCTSParams) this.copy());
        else {
            // the instantiation Class should implement a constructor that takes a MCTSParams object
            // which we find and then instantiate
            try {
                return (MCTSPlayer) instantiationClass.getConstructor(MCTSParams.class).newInstance((MCTSParams) this.copy());
            } catch (Exception e) {
                throw new AssertionError("Could not instantiate class : " + instantiationClass.getName(), e);
            }
        }
    }

}
