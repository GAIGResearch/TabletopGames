package players.mcts;

import core.AbstractGameState;
import core.AbstractPlayer;
import core.actions.AbstractAction;

import java.util.*;
import java.util.stream.Collectors;

/**
 * The root node when using common random numbers (MCTSParams.commonRandomNumbers).
 * <p>
 * Iterations are run in batches. Each batch tries every root action once, with the same random seeds for each.
 * This reduces the variance of the difference in value between actions. The action values used to make the decision are
 * those after the last complete batch, when all actions had been tried with the same seeds.
 * <p>
 * Only the root node will be a CRNRootNode. The rest of the tree is unchanged, and uses MCTSParams.treePolicy as normal.
 */
public class CRNRootNode extends SingleTreeNode {

    // Separate seeds mean that, for example, an extra decision in a rollout does not change later game events
    private record Seeds(long determinisation, long chance, long tree, long rollout, long opponent) {
        Seeds(Random random) {
            this(random.nextLong(), random.nextLong(), random.nextLong(), random.nextLong(), random.nextLong());
        }
    }

    // the only actions to be considered at the root
    private final Set<AbstractAction> permittedActions;
    // the root actions in the order they are tried in the current batch
    private final List<AbstractAction> batchActions;
    private final Random batchRandom;
    private Seeds seeds;
    private int iterationsInBatch;
    private int completedBatches;
    // empty until the first batch is complete
    private Map<AbstractAction, Double> crnValues = Map.of();

    /**
     * @param actions the actions to choose between
     */
    CRNRootNode(MCTSPlayer player, AbstractGameState state, Random rnd, List<AbstractAction> actions) {
        this.permittedActions = new HashSet<>(actions);  // needed by initialiseRoot()
        initialiseRoot(player, state, rnd, player.getFactory(), player.getSearchBudget());
        batchActions = new ArrayList<>(getActionsFromOpenLoopState(decisionPlayer));
        if (batchActions.isEmpty())
            throw new IllegalArgumentException("Common random numbers require root actions");
        batchRandom = new Random(rnd.nextLong());
    }

    @Override
    protected List<AbstractAction> availableActions(AbstractGameState actionState, int actingPlayer) {
        return super.availableActions(actionState, actingPlayer).stream()
                .filter(permittedActions::contains)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    @Override
    protected void startIteration() {
        if (iterationsInBatch == 0) {
            Collections.shuffle(batchActions, batchRandom);
            seeds = new Seeds(batchRandom);
        }
        rnd.setSeed(seeds.tree);
        AbstractPlayer rollout = params.getRolloutStrategy();
        AbstractPlayer opponent = params.getOpponentModel();
        rollout.getRnd().setSeed(seeds.rollout);
        if (opponent != rollout) opponent.getRnd().setSeed(seeds.opponent);

        int perspective = -1;
        if (params.information == MCTSEnums.Information.Information_Set && state.getCoreGameParameters().partialObservable)
            perspective = redeterminisationPlayer == -1 ? decisionPlayer : redeterminisationPlayer;
        AbstractGameState trajectory = state.copy(perspective, seeds.determinisation);
        budget.recordCopy();
        trajectory.getRnd().setSeed(seeds.chance);
        setActionsFromOpenLoopState(trajectory);
        if (!getActionsFromOpenLoopState(decisionPlayer).contains(currentRootAction()))
            throw new IllegalArgumentException("Common random numbers require root actions to remain legal in each determinisation");
    }

    private AbstractAction currentRootAction() {
        return batchActions.get(iterationsInBatch);
    }

    /** The root does not use UCT, or any other selection. Each action is tried in turn */
    @Override
    protected AbstractAction jointTreePolicyAction(boolean explore) {
        return currentRootAction();
    }

    @Override
    protected void oneSearchIteration() {
        super.oneSearchIteration();
        iterationsInBatch++;
        if (iterationsInBatch == batchActions.size()) {
            iterationsInBatch = 0;
            completedBatches++;
            crnValues = new LinkedHashMap<>();
            for (AbstractAction action : batchActions) crnValues.put(action, getValue(action));
        }
    }

    @Override
    protected OptionalDouble selectionValue(AbstractAction action) {
        if (!crnValues.isEmpty())
            return OptionalDouble.of(crnValues.getOrDefault(action, getValue(action)));
        // the search may stop before every action has been tried
        return nVisits > 0 && actionVisits(action) == 0 ? OptionalDouble.empty() : OptionalDouble.of(getValue(action));
    }

    public int getCompletedCRNBatches() {
        return completedBatches;
    }

    public OptionalDouble getCRNValue(AbstractAction action) {
        Double value = crnValues.get(action);
        return value == null ? OptionalDouble.empty() : OptionalDouble.of(value);
    }
}
