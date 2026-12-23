# Lexyz in TAG

Lexyz is ported from the sibling `griddle` repository's TypeScript engine. The current source of truth is `griddle/docs/RULES.md` and the corresponding engine and tests under `src/engine` and `tests`. The TAG implementation supports the solo game and the same-deal two-player game. Both use a 5 × 5 board by default, with board sizes 2–6 available for experiments.

## Running the game

Lexyz is registered as `GameType.Lexyz` and is available through TAG's normal Swing frontend and evaluation entry points. Click an empty cell on the active board to place the current letter. Horizontal green bars and vertical blue bars identify scoring word occurrences, and the display includes the running score and counts of unseen letters.

After building TAG with `mvn package`, run either mode with the commands below.

```sh
java -jar target/TAG.jar RunGames game=Lexyz nPlayers=1 matchups=100
java -jar target/TAG.jar RunGames game=Lexyz nPlayers=2 matchups=100
```

The board size and deal can also be configured directly in Java.

```java
LexyzParameters parameters = new LexyzParameters();
parameters.setParameterValue("boardSize", 5);
Game game = GameType.Lexyz.createGameInstance(1, 42L, parameters);
game.reset(List.of(new RandomPlayer()));
game.run();
double score = game.getGameState().getGameScore(0);
```

A TAG game seed identifies the web deal. Seed 42 on a 5 × 5 board yields `LTBORNOEILACFUMITLDDSGDUP`, so experiments can reproduce numbered Wild deals from the website. Daily date-to-seed conversion and web services such as leaderboards, replay limits, bot distributions, hints and accounts are outside the tabletop engine. For head-to-head comparisons across agents in solo mode, run each agent on the same explicit set of seeds and use the final raw score.

## Implementation decisions

### Language and architecture

Java 21 keeps the implementation within the existing TAG Maven build and the direct Java game-state, action, and forward-model interfaces. The checked-out `master` branch has no Rust or Kotlin game implementation or build configuration. Java avoids adding a native interface, a new compiler toolchain or cross-language state serialisation to a small game whose search bottlenecks can be addressed with primitive arrays.

| Class | Responsibility |
| --- | --- |
| `LexyzParameters` | Tunable board size and standard TAG parameters. |
| `LexyzDeal` | Original 73-card deck, web-compatible seeded deal generation and conditional sampling of unrevealed letters. |
| `LexyzDictionary` | Immutable shared prefix tree, fast line scoring and scoring-word positions. |
| `LexyzGameState` | Player boards, current deal, revealed prefix length, cached scores, copies and state equality. |
| `PlaceLetter` | A placement of the revealed letter into a row-major cell index. |
| `LexyzForwardModel` | Legal moves, turn and round progression, and end-of-game results. |
| `LexyzGUIManager` | Clickable Swing boards, word highlights, current letter, scores and unseen-letter counts. |

Every player places the same letter before the next one is revealed. Player 0 plays first each round, consistent with the reference two-player match. Both boards are public in TAG's two-player mode. The original web AI uses only its own board when evaluating placements. TAG agents can additionally use the opponent's board when optimising their probability of winning.

### Dictionary and scoring

The dictionary is packaged as a classpath resource at `src/main/resources/games/lexyz/words.txt`. It is an exact copy of the generated word list from `griddle/src/data/words.txt` on 2026-12-23, containing 28,797 words (SHA-256 `7feea273059c4891247c32958ae121798192350fd87a3850e1ba8801a98733bc`). It is based on the public-domain ENABLE lexicon, with the Griddle project's reviewed supplement and blocklist. The source and regeneration instructions are in `griddle/data/README.md`. To update the list, regenerate it in Griddle with `npm run build:words` and copy the resulting file here. The resource travels inside the TAG jar and does not depend on the sibling checkout at runtime.

A word scores for every contiguous occurrence across or down, including repetitions, embedded words and overlaps. Word lengths 2–6 award 1, 3, 7, 10 and 15 points. The trie has integer transition indices and boolean terminal flags, shared across all states and safe to read concurrently. Scoring walks the packed trie using letter codes directly. Each placement affects only one row and one column, so the forward model recomputes those two lines before and after the move and updates the cached score. A score lookup is constant time. Finding words for the GUI is independent of the hot scoring path and happens when a board display is updated.

The board is a flat `byte[]` per player, with 0 denoting empty and 1–26 denoting A–Z. The deal uses the same letter codes. A 5 × 5 solo state needs just 50 bytes for these two arrays' payloads, plus its scores, counters and the standard TAG state overhead. No global mutable scoring cache is needed. The trie traversal is bounded by six letters and avoids string construction and hash-table lookups during scoring. The game-specific forward model holds no mutable game data.

### Determinism and hidden information

The original Griddle shuffle uses sfc32, initialised by splitmix32, followed by Fisher–Yates. Java's defined 32-bit integer overflow and unsigned shifts reproduce the TypeScript generator. TAG uses long seeds and the web engine uses 32-bit seeds, so the low 32 bits identify a deal. Seeds differing only in their upper 32 bits produce the same deal.

The real deal is accepted when its vowel count is in the reference range (8–12 for a 25-letter deal, scaled and rounded for other sizes) and it has at most one adjacent repetition. The original algorithm accepts its last shuffle if all 1,000 attempts fail. Real gameplay derives its entire deal at setup, so search, state copying and placement order cannot alter it.

`copy()` keeps the same deal and independent board arrays. The default partial-observability behaviour for `copy(playerId)` keeps all revealed information and samples the future deal from the remaining 73-card deck. Rejection sampling applies the same vowel and repetition filter to the combined known prefix and sampled suffix. The sampled suffix is drawn without replacement. Like the original generator, this has a 1,000-attempt fallback to an unfiltered draw, ensuring bounded computation even for a rare prefix with very low acceptance probability or one originating from the reference fallback. This is a practical approximation to conditional sampling for those exceptional prefixes. The true future sequence is never consulted when generating a sampled suffix. With `partialObservable` disabled, player copies keep the full deal.

TAG's default `Information_Set` MCTS mode calls the player-specific copy for each iteration. This is appropriate for the hidden future letters. Closed-loop and ordinary open-loop search can operate on one sampled deal, and their results will depend on that determinisation. Placement actions include both the letter and the cell because an identical cell choice under a different revealed letter is a different decision.

### Evaluation and speed

The default solo heuristic returns the current score divided by a theoretical board-score upper bound, including at terminal states. For a 5 × 5 board that bound is 370 points. Search can therefore distinguish a final board of 50 points from one of 100 points. The game score itself is the unscaled integer total. For two players the ongoing heuristic uses the same scaled score and terminal evaluation uses TAG's win/draw/loss utilities. Equal final scores are draws.

In a local Java 21 run on the developer's ARM64 Mac, after warming up with 4,000 randomly played solo games, a further 10,000 games ran at approximately 1.8 million placements per second. This measurement includes setup, legal-action enumeration, random action selection, normal `next` calls, history recording and end-game processing. A separate warmed midpoint benchmark made 100,000 full copies at approximately 467,000 copies per second and 100,000 player-perspective copies at approximately 442,000 copies per second, including a hash computation per copy. These are illustrative single-process timings, which vary with JVM warm-up, GC and hardware. They suggest the Java implementation is sufficiently fast to start using existing search agents. The benchmark measures complete forward-model calls and copies on this platform.

A separate smoke comparison on the same 20 solo deal seeds (1–20) produced the following mean scores using TAG agents. Agent randomness and information-set samples vary between runs, and 100 MCTS iterations per move is a different budget from the web agent’s 100 rollouts per candidate cell.

| Agent | Mean raw score | Total time for 20 games |
| --- | ---: | ---: |
| RandomPlayer | 28.45 | 0.10 s |
| OSLAPlayer (greedy current score) | 67.55 | 0.06 s |
| MCTSPlayer (100 iterations/move, Information Set) | 74.50 | 0.74 s |

## TAG integration considerations

- TAG represents game outcomes as win/draw/loss and gives the sole player first place when a solo game completes. Lexyz has no win threshold, so ranking solo agents by wins or ordinal position is uninformative. The `RunGames` solo smoke tournament completed and wrote valid raw scores to `GAME_OVER.csv`, but its AlphaRank calculation reported an eigen-decomposition error because there are no competitive matchups. Use raw final scores for solo experiments. The two-player smoke tournament also completed with comparative outcomes, though its four-game matchup matrix was sparse and AlphaRank reported an error there too.
- The game represents letters and cells with compact arrays, bypassing TAG `Component` allocation. As a consequence, component-ID-based hidden-information metrics report zero hidden components for Lexyz, even though the future letters are hidden. The state copy protocol implements the actual information boundary. Agents can access board cells and unseen-letter counts through the game-specific getters.
- TAG supplies a separate `redeterminisationRnd` and uses it to seed the RNG for each state copy, independently of the real game generator. The RNG is independently seeded by default. Current upstream TAG supports reproducible state-copy sampling via a positive `AbstractParameters.setRedeterminisationSeed(...)` value, supplied before game setup. The game seed still identifies the real deal.
- TAG's generic state saving requires `IToJSON`. This implementation supports replay from the seed and ordered placement actions via the ordinary game history, and does not implement the optional saved-state JSON format.
- The default framework timeout/illegal-action policy substitutes a legal random move. The optional disqualification policy uses a final generic method that advances the player without invoking the game-specific round transition. In solo games it can also loop over an entirely disqualified player set. Lexyz assumes normal round progression with legal placements or the default random-substitution policy. Supporting disqualification robustly in solo and other same-deal games would require a framework-level hook.
- A compact `data/lexyz/ruleSummary.txt` is provided for TAG's rulebook-summary API and LLM tooling.

## Verification

The permanent `games.lexyz.LexyzTest` class checks numbered-deal parity against the TypeScript engine, deck limits, filter rules, overlapping words and direction, an independent substring-scoring oracle, incremental scores on every supported board size, turn progression, ties, early termination, full and redetermined copies, legal placement, registration, solo and Information Set MCTS game-loop integration, and headless Swing rendering and click handling.

Run the targeted test class with Maven.

```sh
mvn test -Dmaven.test.skip=false -Dtest=LexyzTest
```

The local Java 21 build compiled the project and tests with Maven. All nine tests passed both through Maven Surefire and through `org.junit.runner.JUnitCore` directly. The Maven `package` build on the original checkout succeeded and produced `target/TAG.jar` and `target/TAG-pytag.jar`, both containing the dictionary. Both solo and two-player `RunGames` smoke tournaments produced final-score CSVs, and an additional two-player smoke run succeeded directly from `TAG.jar`. The Swing view was rendered off-screen and visually inspected in addition to the click test. The nine targeted tests also passed after rebasing onto current upstream master.
