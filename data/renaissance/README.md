# Renaissance data

`ruleSummary.txt` is the summary of the rules used by the LLM tools.

## Variants

`variants` holds parameter files that combine a theme with different rules. Use one with `gameParams`, for example:

```sh
java -jar target/TAG.jar FrontEndSimple game=Renaissance nPlayers=2 agentDir=json/players/osla.json \
  gameParams=data/renaissance/variants/bakery.json
```

| File | Main differences from the default rules |
| --- | --- |
| `bakery.json` | Players may gather fewer materials than the limit, reserve from the draw decks, and earn credits by reserving. One patron is attracted automatically each turn. |
| `horticulture.json` | A shorter game with no exchanges. Players gather exactly two different materials. All eligible patrons are attracted automatically. |
| `textiles.json` | Specialised costs, and reservations only from the draw decks. Players start with a credit. |

A theme (`RenaissanceTheme`) changes only the names and colours, so games with the same seed and other parameters are the same in every theme.

The costs of the cards depend on the parameters, including `catalogueSeed`, and not on the random seed of the game.

## Card images

`RenaissanceCardGraphics` writes an image of every card to a directory. The parameter file is optional.

```sh
java -cp target/TAG.jar games.renaissance.gui.RenaissanceCardGraphics cards data/renaissance/variants/bakery.json
```

Workshops are named by their catalogue id (`50000.png`), and patrons by their focus (`patron-MARBLE.png`). A third argument gives a directory of illustrations with the same names, which are used in place of the standard emblem. The Card gallery tab of the GUI looks for illustrations in `data/renaissance/artworks/<theme in lower case>`. None are supplied.
