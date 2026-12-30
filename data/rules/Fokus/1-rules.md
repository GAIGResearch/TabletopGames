## Fokus

The aim is to be the last player who can act. You control every stack that has a piece of your colour on top, even a stack of one piece.

### A turn

On your turn, do one of the following.

- **Move a stack.** Take any number of pieces from the top of a stack you control. Move them in a straight line, not diagonally, by exactly as many squares as the number of pieces you took. They may pass over other stacks. Put them on an empty square or on top of another stack. The pieces you left behind stay where they are, and may now be controlled by another player.
- **Place a reserve piece.** Put a piece from your reserve on any square, either empty or on top of a stack.

If you cannot do either, your turn is skipped. You stay in the game, and may be able to act later.

### Tall stacks

A stack cannot have more than {maxStackSize} pieces. When you make a taller one, take pieces from the bottom until {maxStackSize} are left. Pieces of your own colour go to your reserve. An opponent's pieces are captured, and are out of the game.

### Starting

| Players | Pieces each on the board | Pieces each in reserve |
|---|---|---|
| 2 | 18 | 0 |
| 3 | 12 | 1 |
| 4 | 13 | 0 |

With three players, everyone must place their reserve piece on an empty square in their first turn.

<!-- if partners -->
### Partners

Four players form two teams. Green and Yellow play against Blue and Red. You can only move stacks with your own colour on top, not your partner's. When you take a piece of your partner's colour from the bottom of a stack, it goes to your partner's reserve.
<!-- end -->

### Winning

You win when none of your opponents can act.<!-- if partners --> Partners win together, even if one of them cannot act.<!-- end -->

<!-- if fastGame -->
This is the fast game, which you can also win by taking pieces from the bottom of stacks.

| Players | Pieces to take from each opponent |
|---|---|
| 2 | {fastCaptures2} |
| 3 | {fastCaptures3} |
<!-- if not partners -->
| 4 | {fastCaptures4} |
<!-- end -->

<!-- if partners -->
With three players, you also win by taking {fastTotalCaptures} pieces in all. Pieces of your own colour count towards this. A game with partners has no fast win.
<!-- else -->
With three or four players, you also win by taking {fastTotalCaptures} pieces in all. Pieces of your own colour count towards this.
<!-- end -->
<!-- end -->

The game is a draw if nobody has won after {maxRounds} rounds.

### Interface

Each stack is drawn with its bottom piece lowest. The number on top is the number of pieces in it. The squares of the last action are darker.

The players are on the left, and the player to act has a blue border. "Taken" counts the pieces of each colour that the player has taken from the bottom of stacks.

The How to Play tab explains what to click.
