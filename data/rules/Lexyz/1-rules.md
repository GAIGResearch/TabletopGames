## Lexyz

You place letters on your own board to make words across and down. The player with the highest score at the end wins. A player on their own plays for the highest score they can.

### Playing

Each player has an empty board of {boardSize} by {boardSize} cells. In each round:

1. One letter is revealed.
1. Each player places that letter in an empty cell of their own board. A letter cannot be moved once it is placed.

All players place the same letters in the same order. Player 0 is first to place each letter. The game ends when the boards are full, after {getNCells} letters. If both players have the same score, the game is a draw.

### Scoring

Every word on your board scores, reading left to right or top to bottom.

| Letters in the word | Points |
|---|---|
| 2 | {pointsFor2Letters} |
<!-- if boardSize >= 3 -->
| 3 | {pointsFor3Letters} |
<!-- end -->
<!-- if boardSize >= 4 -->
| 4 | {pointsFor4Letters} |
<!-- end -->
<!-- if boardSize >= 5 -->
| 5 | {pointsFor5Letters} |
<!-- end -->
<!-- if boardSize >= 6 -->
| 6 | {pointsFor6Letters} |
<!-- end -->

- Words inside longer words score too. STARE also scores for STAR, TARE, TAR, ARE, TA, AR and RE.
- A word that appears twice scores twice.
- An empty cell ends a word.

### The letters

The deck has 73 cards.

| Letters | Cards of each |
|---|---|
| S E A O I | 5 |
| R L T N | 4 |
| D U P M | 3 |
| C Y H G B K F | 2 |
| W V Z X J Q | 1 |

The {getNCells} letters used in a game are dealt from the shuffled deck. They include from {getMinVowels} to {getMaxVowels} vowels (A, E, I, O and U). The number of times that a letter is followed by the same letter is at most {maxAdjacentRepeats}.

### Interface

- The letter to place is shown above the boards.
- A green bar marks a word across, and a blue bar marks a word down.
- The unseen letters below the boards are the cards that have not been revealed. Some of them will not be dealt.
- There is an action button for each empty cell of your board. Rows are numbered from the top and columns from the left.
- You can also click on the board. See the How to Play tab.
