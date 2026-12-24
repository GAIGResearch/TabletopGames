# Renaissance

Renaissance is a two- to four-player economic engine-building game designed for TAG. Players gather materials, purchase workshops that supply permanent discounts, compete over a public market, and petition noble patrons for prestige. Workshops are generated from an original parameterised catalogue. The rules are in [data/rules/Renaissance](../../../../../data/rules/Renaissance/1-rules.md) and are also displayed in the GUI.

## Running the game

Build with Java 21 and Maven from the repository root, then launch the standard TAG frontend.

```sh
mvn package
java -jar target/TAG.jar FrontEnd
```

Select Renaissance and two to four players, and choose a human GUI player and the desired opponents. For a quick two-player game against OSLA, use:

```sh
java -jar target/TAG.jar FrontEndSimple game=Renaissance nPlayers=2 agentDir=json/players/osla.json turnPause=0
```

The GUI shows the bank, market, nobles and public player holdings. The standard action panel offers all legal moves. Market cards also support left-click purchase and right-click reservation, and eligible nobles can be clicked to petition.

## Implementation decisions

- Java 21 follows the existing TAG game interfaces and requires no additional runtime or language dependencies.
- `RenaissanceForwardModel` extends `StandardForwardModel`. Each turn is one atomic action. The forward model enumerates unique legal material allocations directly, checks purchases and exchanges using compact material counts, and applies TAG's standard turn and round handling. The prestige target is checked at the end of a complete round, so every player has equal opportunity to act.
- `RenaissanceGameState` contains all mutable game data. Material counts use primitive arrays. Workshop and noble cards use TAG components and decks, with stable catalogue identifiers for actions. A workshop's recipe and discount are fixed by its catalogue identifier and current parameters. Only the deck shuffles and choice of nobles depend on the game seed.
- The three face-down workshop decks and optional private reservations hold hidden information. A full state copy preserves their order and ownership. Player-perspective copies use TAG's redeterminisation mechanism to redistribute unknown cards within each tier, preserving the observer's own reservations, all public information and the number of private reservations of each tier held by each opponent. The initial setup seed is concealed in player-perspective copies. This allows flat Monte Carlo search, information-set MCTS and other determinisation-based approaches to sample different future draws without game-specific sampling logic.
- Purchases use one deterministic payment after discounts, spending matching materials first and optional purchasing credits on any shortage. Gathering enumerates combinations of quantities without ordering duplicates. These choices keep the branching factor manageable and simplify action equality for search. No extended action sequence is necessary.
- Prestige provides the default state heuristic, normalised against the target. Terminal values follow the usual TAG win, draw and loss scores. The optional guild-diversity tiebreak uses TAG's ranking mechanism.

## Tunable parameters

All 43 game-specific parameters are declared in `RenaissanceParameters`, with defaults and candidate values for TAG parameter search. The catalogue is rebuilt at setup, so recipe and deck size changes take effect for each new game. The following table groups the defaults.

| Feature | Parameters and defaults |
| --- | --- |
| Material supply | `baseSupply=2`, `supplyPerPlayer=2`, `startingMaterials=0`, `materialCapacity=8` |
| Gathering and exchange | `gatherLimit=2`, `maxSameMaterial=2`, `exchangeCost=2`, `exchangeGain=1` |
| Market and catalogue | `marketSize=3`, `apprenticeCards=6`, `artisanCards=4`, `masterCards=3` (counts per guild) |
| Recipe costs | `baseCost=3`, `tierCostStep=3`, `costVariation=1` |
| Workshop prestige | `basePrestige=1`, `tierPrestigeStep=2`, `prestigeVariation=1` |
| Discounts | `apprenticeDiscount=1`, `artisanDiscount=1`, `masterDiscount=2` |
| Reservations | `reservationLimit=2`, `reservationFee=1` |
| Noble supply and rewards | `nobleCount=4`, `noblePrestige=5`, `nobleLimit=2` |
| Noble eligibility | `nobleRequiredCards=5`, `nobleRequiredGuilds=3`, `nobleFocusCards=2` |
| Ending and ranking | `targetPrestige=20`, `roundLimit=35`, `tieBreakByGuilds=true` |
| Gathering policy | `gathering=MAXIMUM`, `repeatStockMinimum=0`, `exchangeEnabled=true` |
| Reservation variants | `reservationSource=MARKET`, `creditSupply=0`, `startingCredits=0`, `reservationCredit=0` |
| Patron timing | `patronAcquisition=PETITION` |
| Catalogue and presentation | `recipeStyle=CLASSIC`, `catalogueSeed=0`, `theme=RENAISSANCE` |

For example, a configuration with more demanding noble requirements and a longer game could be saved as `renaissance-variant.json` and supplied via `gameParams=renaissance-variant.json` to TAG's experiment runner:

```json
{
  "nobleRequiredCards": 7,
  "nobleRequiredGuilds": 4,
  "nobleFocusCards": 3,
  "noblePrestige": 7,
  "roundLimit": 45,
  "targetPrestige": 24
}
```

A noble requires all three eligibility thresholds simultaneously. Under the default patron policy, a petition consumes one turn. Setting `nobleCount` to zero removes nobles and setting `reservationLimit` to zero removes reservations. Parameter combinations can make some cards or nobles difficult or impossible to obtain, which may be of interest in research. The round limit ensures termination.

## Framework considerations

TAG's component and deck model makes visibility, state copying, ownership, action identity and state inspection consistent with other games. It also means that state copies allocate card and deck objects. Material counts avoid per-token component overhead. Player-perspective copies additionally copy the tunable parameters to avoid mutating or revealing the original setup seed.

The standard action GUI has a bounded action space. Gathering is limited to four materials, market rows to five cards, and reservations to three per player. These bounds are validated at setup and also keep legal-action enumeration practical. There are five material guilds and three catalogue tiers, with up to one noble per guild. Further variants can change their numerical balance through parameters.

## Variant mechanics

All initial rules remain available through the default settings. New options can be combined independently.

- Gathering uses `MAXIMUM` (collect as many as currently possible up to the limit), `UP_TO_LIMIT` (any positive quantity within the limit), or `EXACT_LIMIT` (collect the full configured quantity or use another action). With `repeatStockMinimum` greater than zero, collecting multiple units of the same material requires at least that much initial bank stock. Exchange may be disabled.
- Reservations can be from the face-up market (`MARKET`), undisclosed stock within a chosen tier (`PRIVATE_STOCK`), or either (`BOTH`). A face-up card remains public. With a nonzero fee for private stock, choose which material to pay before drawing. Private card identities are known only to their owner until purchased. Counts and tiers are public. Both sources share the reservation limit.
- A finite bank of purchasing credits can be supplied using `creditSupply`. `startingCredits` requests an equal initial allocation, capped by the bank and available storage space and `reservationCredit` awards up to the configured amount after paying a reservation fee, subject to available bank credits and storage space. Credits consume holding capacity and cover any missing material on a purchase after permanent discounts and matching materials. Spent credits return to the bank.
- Patron acquisition can be a dedicated `PETITION` action, `AUTOMATIC_ONE` (the first eligible patron in the public display is awarded at the end of the active player's turn), or `AUTOMATIC_ALL` (all eligible patrons are awarded, subject to the player's patron limit). The default individual eligibility requirements still apply.
- `recipeStyle` selects `CLASSIC` (original seeded recipes), `BALANCED` (cost distributed as evenly as possible), or `SPECIALISED` (roughly two-thirds of the cost uses the card's own speciality). `catalogueSeed` varies the seeded recipes independently of setup and shuffling. Catalogue identifiers remain stable.

## Commercial themes and artwork

The visual and vocabulary layer is independent of the rules. Choose `theme` in the game parameters dialog, or set it in a JSON configuration. The four supplied themes are:

| Theme | Sector | Five resources |
| --- | --- | --- |
| `RENAISSANCE` | Workshops | Marble, Timber, Pigment, Silk, Bronze |
| `BAKERY` | Artisan bakery | Flour, Butter, Fruit, Spice, Sugar |
| `TEXTILES` | Textile house | Cotton, Wool, Dye, Linen, Thread |
| `HORTICULTURE` | Garden nursery | Soil, Water, Seed, Compost, Pots |

Themes change card names, resource labels, patron terminology, market tier names, colours and procedural artwork. They leave catalogue IDs, costs, discounts and action identities unchanged for controlled comparisons. Add another theme in `RenaissanceTheme` with its vocabulary and palette.

Three example configurations in [data/renaissance/variants](../../../../../data/renaissance/variants) combine sectors with different economic rules. The bakery example is suitable for playing as an artisan producer, developing a portfolio of recipes and attracting customers. Use `gameParams=data/renaissance/variants/bakery.json` in RunGames or the simple frontend:

```sh
java -jar target/TAG.jar FrontEndSimple game=Renaissance nPlayers=2 \
  agentDir=json/players/osla.json gameParams=data/renaissance/variants/bakery.json
```

In the standard GUI, choose Renaissance and edit the theme and rule parameters before starting. The parameter editor scrolls when the parameter list is long.

The Game tab retains the compact text market. The Card gallery tab displays generated graphical market and patron cards, with the same purchase, reservation and petition clicks. The Java2D renderer is isolated from the forward model and is also usable headlessly to export an entire catalogue as 360 × 500 PNG images:

```sh
java -Djava.awt.headless=true -cp target/TAG.jar \
  games.renaissance.graphics.RenaissanceCardGraphics \
  /tmp/bakery-cards data/renaissance/variants/bakery.json
```

Each workshop image is named by its stable catalogue ID. The five potential patron images are named `patron-MARBLE.png` etc. Supply an optional third argument pointing to a directory of source illustrations with those same filenames. The renderer crops the artwork into the illustration area and adds the current rules-derived name, cost, prestige and discount text. Missing illustrations use the built-in procedural theme artwork. For the interactive gallery, place source illustrations in `data/renaissance/artworks/<theme-in-lowercase>` using the same filenames (for example `data/renaissance/artworks/bakery/50000.png`). The PNGs are derived from the current parameter configuration and need not be committed to the repository.

The prestige heuristic is intentionally simple and gives immediate value to scoring purchases. Stronger heuristics could account for future purchasing power, noble eligibility and the shared market. The defaults are a starting point for experiments.

## Verification and preliminary performance

The 22 targeted JUnit 4 tests cover setup, material and credit conservation, actions, price discounts, public and private reservation ownership, patron eligibility and automatic acquisition, hidden-deck copies and private resampling, end-of-round termination, ranking, theme invariance, GUI action handling and graphical card rendering. Renaissance is also included in the framework's random and MCTS forward-model tests, with default and alternative rules. All three commercial preset JSON files were exercised in four-game OSLA versus information-set MCTS tournaments at 100 search iterations per decision. The packaged jar also completed the bakery tournament and exported 70 card images from the bakery catalogue.

A local single-process Java 21 pilot of the original default rules yielded approximately 507,000 random forward-model action steps per second over 2,000 two-player games after 300 warm-up games. A midgame state at tick 30 yielded approximately 160,000 full copies per second and 86,000 player-perspective copies per second over 50,000 copies each after warm-up. These are machine-specific measurements, inclusive of the respective state operations and subject to JVM warm-up and garbage collection.

| Matchup | Games | Mean scores | Tested agent win/draw credit | Target reached |
| --- | ---: | --- | ---: | ---: |
| Random, 2 players | 40 | 4.21 per player | — | 0/40 |
| Random, 4 players | 40 | 4.14 per player | — | 0/40 |
| OSLA vs Random | 20 | 19.65 to 2.85 | 95% | 16/20 |
| Information-set MCTS vs Random (100 iterations) | 8 | 9.75 to 4.50 | 100% | 0/8 |

Seats alternated in the two-agent matches. MCTS used a rollout length of 200. Win/draw credit assigns one point for a win and half for a draw. The experiments are small smoke checks, and the random agents frequently spend turns collecting or exchanging materials without buying workshops. More extensively controlled trials and stronger opponents are needed to assess balance and skill differences.
