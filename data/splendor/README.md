# Splendor data

The default parameters are the rules of the published game (2024 edition). `cards.json` lists the 90 development cards and 10 nobles of the published game:

- A card has a level, the gem of its bonus (always 1 of that gem), its prestige and its cost.
- A noble has a requirement, which is the number of cards needed with a bonus of each gem. The prestige of nobles is the parameter `noblePrestige`.

To use other cards and nobles, set the parameter `cardFile` to a file in the same format.

`ruleSummary.txt` is the rules summary that is given to an LLM.

## Variants

`variants` has parameter files with different rules for research. All except `exchange.json` also have their own theme. Use one with `gameParams`, for example:

```sh
java -jar target/TAG.jar FrontEndSimple game=Splendor nPlayers=2 agentDir=json/players/osla.json \
  gameParams=data/splendor/variants/bakery.json
```

| File | Description |
| --- | --- |
| `exchange.json` | Players take any 2 gems, and may exchange 2 of one gem for 1 of another. There is no gold, reserving a card costs a gem, and attracting a noble takes an action. |
| `bakery.json` | As `exchange.json`, but with gold, which players take when they reserve a card. They take from 1 to 3 gems, and may also reserve from the draw decks. Nobles are attracted automatically, at most 1 each turn. |
| `horticulture.json` | A shorter game, as `exchange.json` but without exchanges and with no fee to reserve a card. Players take exactly 2 different gems. All eligible nobles are attracted automatically. |
| `textiles.json` | As `exchange.json`, but about two thirds of the cost of each card is in its own colour. Players take 3 gems, and reserve only from the draw decks. They start with 1 gold, and take 1 more when they reserve a card. |

All 4 use generated cards (`cardSet`), and nobles that each focus on one colour (`nobleSet`). The costs of generated cards depend on the parameters, including `catalogueSeed`, and not on the random seed of the game.

A theme (`SplendorTheme`) changes only the names and colours, and has no effect on play.

## Card images

`SplendorCardGraphics` writes an image of every card to a directory (`cards` in this example). The second argument is an optional parameter file.

```sh
java -cp target/TAG.jar games.splendor.gui.SplendorCardGraphics cards data/splendor/variants/bakery.json
```

Development cards are named by their catalogue id (`50000.png`), and nobles by the colours that they require (`noble-DIAMOND-SAPPHIRE.png`). An optional third argument is a directory of illustrations. An illustration with the same file name as a card replaces the standard emblem on that card. The Card gallery tab of the GUI looks for illustrations in `data/splendor/artworks/<theme in lower case>`. The repository does not include any illustrations.
