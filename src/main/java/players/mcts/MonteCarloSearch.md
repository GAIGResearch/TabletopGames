# Flat, paired and nested Monte Carlo search in MCTS

TAG's existing MCTS agent can implement flat information-set Monte Carlo search by setting `information=Information_Set`, `maxTreeDepth=1`, `treePolicy=UniformFlat` and `selectionPolicy=SIMPLE`. UniformFlat selects the least-visited legal action, so a fixed action set receives equal visits over each complete cycle. The SIMPLE final selection chooses by mean value. A standard MCTS iteration includes one selected tree trajectory, whereas a flat sample batch includes one trajectory per candidate.

This extension adds common random numbers, a per-root-action sample cap and resource accounting across nested MCTS policies. It uses the existing tree selection, expansion, rollout, backup, heuristic and player interfaces.

## Configuration

Two JSON examples are supplied in `json/players`:

- `mcs.json` configures 100 paired samples per root action with a random continuation.
- `mcs-nested.json` configures up to 100 paired root samples per action, each continued by a depth-one information-set MCTS agent using one paired sample per action at each subsequent own decision. Opponents use random play. A total combined forward-model and copy-call budget limits the search to 1,000,000 operations per real decision.

The following are the additional MCTS parameters.

| Parameter | Default | Meaning |
| --- | --- | --- |
| `commonRandomNumbers` | false | Evaluate candidate root actions in paired batches using shared determinisation, game-event and policy random streams. |
| `samplesPerAction` | 0 | Optional cap on iterations, equal to this number times the initial root action count. Zero disables the cap. The ordinary iteration, time or operation budget still applies. |
| `flatFallbackBatches` | 0 | Optional number of inexpensive paired flat batches before a resource-limited nested search. They consume the same total budget. The nested preset uses one. |

Without pairing, UniformFlat gives balanced visits to fixed action sets; with other root policies, samplesPerAction is an overall iteration cap. To request a fixed number of samples per action independent of action count, use UniformFlat or paired sampling, set samplesPerAction, and provide an iteration budget large enough to allow the requested samples.

A nested rollout is an ordinary MCTS policy specified using the existing `rolloutType=PARAMS` and `rolloutPolicyParams` JSON fields. The opponent model can independently be another MCTS policy through `oppModelType=PARAMS` and `opponentModelParams`. Setting the opponent model to RANDOM limits nested searches to the acting player's later decisions; DEFAULT uses the same policy as the rollout strategy. Multiple levels can be configured recursively. The child has its own iteration cap and configured rollout horizon. As in standard MCTS, rolloutLength counts the continuation following tree selection and expansion. With a sufficiently long rollout horizon, all levels play to the end of the game.

## Common random numbers

At a paired root, each batch visits every candidate action once in shuffled order. The action set comes from the supplied legal root options. Every iteration in a batch recreates a copy of the same information-set sample using the same explicit seed. The game-event stream and the rollout and opponent policy streams are also seeded consistently. Tree-policy random choices use a separate stream. A new batch draws fresh seeds. This preserves marginal sampling of futures and can reduce the variance of differences between estimated action values when outcomes are positively correlated. Different game trajectories can consume randomness differently, so correlation and variance reduction are empirical properties.

The root allocation is paired rather than adaptive when the option is enabled. Below the root, the configured tree policy continues to operate, so a paired root can use UCB, for example, to search deeper trees. All completed trajectories use the normal MCTS backup. If a budget interrupts a batch, root selection uses value estimates from the most recent complete batch of comparisons (the mean across all complete batches). The actual tree statistics still account for completed trajectories in the partial batch. If no full batch completed, the search can use the visited action values or the optional separately evaluated flat fallback. The decision statistics include `pairedValue` where a complete comparison estimate exists.

The seeded state-copy overload scopes the explicit seed to the copy operation and restores the source's original redeterminisation stream afterwards. Both legacy `_copy(playerId)` and the newer `redeterminise(playerId)` implementations can use the seeded stream. Correct pairing depends on games following TAG's copy and random-stream conventions.

## Nested policies and work accounting

A nested search acts on a separate state copy; for an information-set policy that copy is from the hypothetical acting player's perspective. Its search tree is fresh for each hypothetical decision, and its MAST history is reset between those decisions. The chosen action is applied only to the enclosing trajectory. In particular, the nested policy does not replace the hidden information or game-event random stream of that trajectory. For all rollout policies, `AbstractPlayer.getAction()` uses the player RNG for the policy decision and restores the trajectory's original game-event RNG before the action is applied.

Every forward-model transition and every state copy performed by the main MCTS search, including the observation copies, root construction and all descendant MCTS search work, is attributed to its enclosing search. The work is held in a `SearchBudget`, created for each decision, with the budget of the enclosing search as its parent. Iteration budgets remain local to each search level; FM, copy, combined and time budgets also bound descendant work. All searches check their budget between iterations and always complete at least one, so a limit can be exceeded by the remainder of the current iteration. Once an enclosing budget is used, nested searches stop after their current iteration and any later nested decisions in the trajectory use a random action. Arbitrary non-MCTS agents used as rollout policies and computations internal to a game action or heuristic are outside this explicit operation accounting.

If an optional flat fallback is configured, the same MCTS engine first evaluates a separate depth-one paired root tree using random policies in place of any nested MCTS policies. Its copies and model calls are charged to the same shared budget. This estimate is used only if no complete nested paired batch can be evaluated. The two trees' value estimates are kept separate. Both the ordinary root stats and the listener expose the work spent on each decision; `pairedValue` reports the comparison estimate used at the root, including the fallback estimate when selected.

## Scope and compatibility

Default configurations keep their previous search policies, iteration-boundary stopping behaviour, and tree statistics. Nested MCTS policy configurations now account for child work. The paired option requires a fresh sequential OneTree or SelfOnly search in Open_Loop or Information_Set mode, a fixed legal root action set, no progressive widening or initial fake visits, and a root policy compatible with mean-value final selection. Closed-loop, simultaneous/decoupled, graph and forest-specific root pairing need separate semantics. The root schedule is deliberately fixed for paired comparisons; adaptive sampling at the root needs a different variance-reduction design.

Nested MCTS accounting supports sequential, MultiTree and multiple-determinisation (forest) searches; the budget is split equally between the trees of a forest, and the work of all of them counts against any enclosing search. The outer search may reuse its tree between decisions (unless it uses common random numbers); nested searches always start with a new tree.

## Running experiments

For example, place the two supplied JSON player files in a tournament's player directory and run TAG with `listener=json/listeners/mcs.json`. This listener uses the general `MCTSMetrics.SearchWork` metric. It logs absolute total FM calls and copies, nested decisions and budget fallbacks, complete paired batches, completed flat fallback batches, and whether the flat estimate was selected. Existing MCTS tree metrics continue to be available from `json/listeners/MCTSMetricsListener.json`.

## Verification

`NestedMCTSTest` covers paired fairness and a deeper UCB tree, the supplied legal action set, two- and three-level accounting, shared budgets, forests, reuse of the outer tree, the separately evaluated flat fallback, zero budget, seeded hidden-information copies (including a game using the legacy copy contract), and preservation of game chance and nested players' information sets. It also loads the JSON profiles and plays ordinary games in Tic Tac Toe and Go Fish. Existing MCTS selection, sequential golden, decoupled, MultiTree/MAST, JSON, rollout termination, tree reuse, Go Fish copy and Sea Salt Paper seed regression tests were also exercised. In total, 103 targeted tests passed.

A small two-game Go Fish tournament using the flat and nested profiles with a combined cap of 3,000 operations per decision produced `ACTION_CHOSEN.csv` with 102 decision records. The maximum combined work was 3,000 calls and the flat fallback was selected in 28 decisions. The score comparison is too small to assess strength.

A development pilot on the separate Lexyz game branch (two solo deals, 150,000 combined operations per decision, full rollouts, no flat warm-up) obtained mean scores of 116.5 from paired flat MCTS, 84.0 from paired nested MCTS, and 115.0 from conventional information-set MCTS. Both paired configurations accounted for exactly 150,000 combined operations per decision; the standard MCTS averaged 150,005 because its budget check occurs after an iteration. These two deals are a smoke test, not evidence of an ordering of agent strength. They reinforce the importance of compute-matched experiments, sample allocation, and the difference between TAG's generic forward-model/copy operations and Griddle's fast board-scoring implementation.
