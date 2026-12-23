# Information Set Monte Carlo Search

`MCSPlayer` implements flat and recursively nested Monte Carlo search using TAG's ordinary game-state copy and forward-model interfaces. It retains action estimates during the decision and discards them at the next decision. The algorithm applies to games with revealed and hidden information, including solo score-maximisation games and multiplayer games.

## Using the agent

The agent is available in the Swing frontend as `MCS`, through `PlayerFactory.createPlayer("mcs")`, or through a JSON descriptor. Two examples are supplied in `json/players/mcs.json` and `json/players/mcs-nested.json`.

The following configuration runs precisely ten complete samples per action, up to the specified rollout horizon, in flat Information Set MCS.

```json
{
  "class": "players.mcs.MCSParams",
  "rolloutsPerLevel": "10",
  "budgetType": "BUDGET_ITERATIONS",
  "budget": 10,
  "rolloutLength": 1000,
  "commonRandomNumbers": true,
  "rolloutPolicy": "RANDOM",
  "opponentPolicy": "RANDOM"
}
```

`rolloutsPerLevel` lists sample counts from the outer decision to the innermost playout policy. The comma-separated string is compatible with TAG's parameter loading, where JSON arrays represent possible settings for optimisation.

| Schedule | Search method |
| --- | --- |
| `"100"` | Flat MCS, 100 samples per action |
| `"100,1"` | 100 outer samples per action, completed by flat MCS with one sample per action |
| `"50,10"` | 50 outer samples per action, completed by flat MCS with ten samples per action |
| `"100,5,2"` | Three levels of search |

For a fixed compute budget, set the first count high enough that the budget is the limiting factor, for example `"1000000,1"` with `BUDGET_FMANDCOPY_CALLS`. To run the entire fixed schedule, use `BUDGET_ITERATIONS` with a budget equal to the first count. The nested JSON example instead uses a combined call limit of one million to bound computation.

Use a player directory containing JSON descriptors for the algorithms to compare, and select the optional metrics configuration for search statistics.

```sh
java -jar target/TAG.jar RunGames game=GoFish nPlayers=2 playerDirectory=myAgents listener=metrics/mcs.json matchups=100
```

## Algorithm

Each sample batch consists of one continuation per candidate action. By default, a batch samples a possible world with `state.copy(currentPlayer, seed)` and then makes one full independent copy of that world per candidate. For a partially observable game the sampled world represents a possible completion conditional on the decision player's information. The action is applied, the continuation is completed, and the final state is evaluated for each player. Completed batches therefore contribute exactly the same number of samples to every candidate estimate. The action with the highest mean evaluation for the decision player is chosen. Ties use legal-action order by default, with random tie-breaking available.

`commonRandomNumbers` controls the pairing. With pairing enabled, a batch uses a shared determinisation, a shared seed for each candidate's full state copy, a shared seed for on-demand game randomness and a shared random-policy stream. This reduces variance when continuations have correlated outcomes. Action-dependent random calls and differing legal-action orderings can reduce that correlation. With pairing disabled, a candidate receives an independent sampled world and policy stream.

Nesting replaces the random continuation decisions with a smaller MCS search. At each such decision, inner search samples from the simulated actor's current information set and evaluates alternative continuations on copies. Its chosen action is applied to the original enclosing trajectory. Thus the inner search does not learn the enclosing trajectory's future, and its samples cannot change that future. The configured horizon is in forward-model actions, including the forced candidate action. An inner decision inherits the remaining horizon, which prevents deeper levels from extending the evaluation endpoint.

In multiplayer mode the default is to use nested search for the decision player's future decisions only. `nestOpponents` enables nesting for the other simulated actors as well. At the innermost level, and for non-nested opponents, the configured continuation policy applies:

- `RANDOM` selects uniformly among available actions.
- `ONE_STEP` samples an actor perspective, evaluates each available action with a one-step lookahead and chooses by the state heuristic. Its forward-model calls and copies are included in the search budget.
- `ACTION_HEURISTIC` uses a configurable `IActionHeuristic` (`rolloutActionHeuristic` or `opponentActionHeuristic`) on a sampled actor perspective, choosing the highest action value. These policies expect ordinary state/action evaluations without hidden internal search activity.

`heuristic` defaults to `GameDefaultHeuristic`, using the game's own heuristic. For solo experiments that optimise a score, `players.heuristics.PureScoreHeuristic` can be configured explicitly. The default Lexyz heuristic already optimises its solo score, including at terminal states. State and action heuristic values must be finite.

## Budgets and accounting

Each decision has a single context shared by all recursive levels. The root schedule limits the number of complete batches, and the normal TAG budget provides an additional stopping limit.

| Budget type | Interpretation |
| --- | --- |
| `BUDGET_ITERATIONS` | Maximum completed root batches, each with one rollout per candidate action. Inner sample counts come from the schedule. |
| `BUDGET_FM_CALLS` | Maximum calls to `forwardModel.next` issued at every level, including one-step policies. |
| `BUDGET_COPY_CALLS` | Maximum state-copy calls across every level. |
| `BUDGET_FMANDCOPY_CALLS` | Maximum combined forward-model and state-copy calls. |
| `BUDGET_TIME` | TAG CPU-time budget in milliseconds (wall time on Windows), with `breakMS` available as a safety margin. |

A resource limit can interrupt an inner search or an individual trajectory. Work performed is counted, while an incomplete root batch is discarded from the action estimates to preserve equal sample sizes. Deep nesting requires sufficient budget for at least one complete batch, especially early in a game with many actions. For resource-limited nested search, `fallbackBatches` (default 1) performs inexpensive paired flat batches before the nested search. If no nested batch finishes, the completed flat estimates are used; if neither search completes a batch, a uniformly chosen legal action is returned. Set `fallbackBatches` to zero to disable this behaviour. Fixed-iteration schedules execute the requested nesting directly. The time budget is checked before copies, model calls and heuristic evaluations; individual operations may run beyond the deadline.

`getLastSearchStatistics()` exposes total model calls, copies, state and action evaluations, completed trajectories at all levels, nested decisions, completed root and fallback batches, whether the flat estimates were used, and elapsed time. `getDecisionStats()` exposes each candidate's completed visits and mean value for each player. `MCSMetrics.SearchStats` records the totals per decision in TAG's metric pipeline (`metrics/mcs.json`). Counts are stored as `long` by the agent and represented as numeric columns in the metrics CSV, which supports doubles and integers.

This accounting includes the work spent in interrupted searches. It measures the forward-model and copy calls issued by the agent, consistent with other TAG search agents. Computation performed within a single game-specific action or heuristic is part of its execution cost.

## Framework integration

The generic core exposes an additional seeded `copy(playerId, seed)` overload. It seeds the redeterminisation stream on an agent-owned simulation state, including the stream of its returned copy before the newer `redeterminise(playerId)` hook is invoked. Existing unseeded copies continue to follow TAG's standard behaviour. The agent takes a working full copy initially to keep explicit reseeding confined to search states.

The pairing relies on games implementing their state-copy contract. A game that stores private random streams outside the standard copy/redeterminisation protocol may require game-specific corrections to achieve exact reproducibility. The placement-game and card-game tests exercise both the newer `redeterminise` hook and the older `_copy(playerId)` approach.

The search uses only `AbstractGameState`, `AbstractForwardModel` and `AbstractAction`; no Lexyz dependency is required. Arbitrary recursively searching `AbstractPlayer` rollout policies would require additional shared instrumentation for their internal work, so the built-in nested search and lightweight policy types supply budget-aware composability.

## Verification

Run the targeted regression class with Maven.

```sh
mvn test -Dmaven.test.skip=false -Dtest=MCSPlayerTest
```

Eight tests cover equal action allocation, actual model-call counts at every nesting level, copy and combined budgets, interrupted batches, zero-budget legal fallback, resource-limited nested fallback, seeded hidden information and chance events, independent sampling, lightweight continuation policies, metrics integration, JSON factory registration, and play through ordinary TAG game loops in Tic Tac Toe and Go Fish.

The targeted suite also passed the eight existing Go Fish copy tests, two Sea Salt Paper seed tests and a RunGames random-mode test. A two-game Tic Tac Toe tournament using the JSON player and metric listener successfully wrote `ACTION_CHOSEN.csv` and final-score records.

## Exploratory compute-matched comparison

A small development pilot compared the initial implementation with TAG's existing Information Set MCTS using `BUDGET_FMANDCOPY_CALLS`. The flat schedule was `"1000000"`, the nested schedule was `"1000000,1"`, and the requested per-decision call limit capped both schedules. The pilot used the original no-fallback behaviour (equivalent to setting `fallbackBatches=0` now) to measure the nested algorithm directly. All agents used the game-default state heuristic and random opponent/rollout policies; ISMCTS kept its ordinary full-depth tree. Lexyz was tested using the independent game branch as an integration overlay. Go Fish opponents were seeded RandomPlayers, and the search agent alternated seats across the deals. Solo Lexyz used the same four numbered deals for each agent. Game seeds were 1–4 (Lexyz) and 1–6 (Go Fish), agent seeds were 127 times the game seed, the game's redeterminisation seed was 491 times the game seed, and opponent seeds were 521 times the game seed.

| Game | Call budget per decision | Flat mean score | Nested mean score | ISMCTS mean score |
| --- | ---: | ---: | ---: | ---: |
| Lexyz, 4 solo deals, horizon 1000 | 150,000 | 106.50 | 92.50 | 114.75 |
| Go Fish, 6 games vs Random, horizon 40 | 3,000 | 6.50 | 5.83 | 7.67 |

Both MCS configurations respected their exact combined-call caps. ISMCTS averaged 150,005 and 3,015 accounted calls per decision respectively, because its normal budget checks occur at the end of an iteration. The sample is too small for conclusions about relative strength. It highlights the importance of the compute unit: Griddle's fast engine evaluates a final board in one scoring call, while a generic TAG continuation needs multiple forward-model moves and state copies to reach that board. At the Lexyz starting position, even one two-level batch can consume most of the 150,000-call budget. In Go Fish, the original nested configuration completed zero root batches in 104 of 157 decisions. This motivated the balanced flat fallback for resource-bounded nested search. Larger budgets, shorter horizons and different allocations of samples between levels are natural experimental variables.

With the default one-batch flat fallback enabled, a repeat on the same six Go Fish seeds scored 6.50 books on average. The fallback was used at 96 of 153 decisions and every one of those decisions had a completed flat batch, so none reverted to a random action. All decisions remained within the 3,000 combined-call cap. A repeat on the four Lexyz seeds averaged 87.00 points with the same 150,000-call cap; all 96 searched decisions completed at least one nested batch. These small samples illustrate budget behaviour and motivate a larger study with higher early-game budgets.
