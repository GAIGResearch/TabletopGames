## Rummikub

The aim is to empty your rack by playing its tiles in sets on the table.

There are two copies of each number from 1 to 13 in black, red, blue and orange<!-- if nJokers == 1 -->, and a joker<!-- elif nJokers > 1 -->, and {nJokers} jokers<!-- end -->. Each player starts with {tilesPerPlayer} tiles, and the rest form the pool. A random player starts.

### Sets

- **Group.** Three or four tiles of the same number in different colours.
- **Run.** Three or more consecutive numbers in one colour. A run cannot go from 13 to 1.

### A turn

Either play at least one tile from your rack, or draw a tile from the pool. Drawing ends your turn. If the pool is empty and you do not play a tile, you pass.

You may rearrange the sets on the table in any way to fit in the tiles you play. At the end of your turn every tile must be in a valid set, and none may return to a rack.

<!-- if initialMeldPoints > 0 -->
### Initial meld

The first tiles you play in each game must form sets worth at least {initialMeldPoints} points, all in one turn. Each tile is worth its number<!-- if nJokers > 0 -->, and a joker is worth the number it stands for<!-- end -->. You cannot use the tiles on the table in that turn.
<!-- else -->
### First turn

The first time you play tiles in each game, they must form sets of their own. You cannot use the tiles on the table in that turn.
<!-- end -->

<!-- if nJokers > 0 -->
### Jokers

A joker stands for any tile in a set. While it is on the table it goes on standing for that tile, even if its set is rearranged.

You can retrieve a joker by replacing it with the tile it stands for, which may come from your rack or from the table. In a group of three, a joker can be replaced by a tile of either missing colour. You must use a retrieved joker in the same turn, in a new set.
<!-- end -->

### End of a game

A game ends when a player ends their turn with an empty rack. It also ends when the pool is empty and every player passes in succession.

The player with the fewest points left on their rack wins the game. Each tile counts its number<!-- if nJokers > 0 -->, and a joker counts {jokerPenalty}<!-- end -->. Every other player loses the difference between their points and the winner's, and the winner scores the total of these. Players who tie for the fewest points all win the game and share the total equally, rounded down.

### Winning

<!-- if gamesPerRound == 0 -->
The number of games is the number of players<!-- if nRounds > 1 -->, multiplied by {nRounds}<!-- end -->.
<!-- else -->
The number of games is {nRounds * gamesPerRound}.
<!-- end -->
The player who has won the most games wins. The higher score decides between players who have won the same number.

### Interface

The racks are on the left, and the player to act has a blue border. The line above each rack gives the number of tiles, the games won and the score.

The pool and the tiles played this turn are at the top right, with the sets on the table below them. When a turn ends, the played tiles are fitted into the sets on the table automatically.
<!-- if nJokers > 0 -->

A joker is shown as J. In a set, the number below the J is the one it stands for, in the colour it stands for. The number is grey if the joker can stand for either of two colours.
<!-- end -->

The How to Play tab explains what to click.
