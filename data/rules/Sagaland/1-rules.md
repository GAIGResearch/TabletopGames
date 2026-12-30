## Sagaland

Treasures are hidden under the trees of the forest. The king asks for one of them at a time. The aim is to find out where the treasures are, and to win cards by going to the castle and telling the king.

### A turn

The dice are rolled for you. Use the two numbers one after the other, in either order. For each number, move your piece exactly that many spaces.

- You cannot turn back in the middle of a number, but the second number may take you back the way you came.
- You may take any branch of the path. Your piece may pass over other pieces.
- A piece in the village moves first to the space with the star.

What happens next depends on the space where your piece stops, with either number.

- **Another piece is there.** It goes back to the village.
- **A tree is beside it (a blue space).** You see the treasure under the tree. The other players do not.
- **The key.** You may name a tree.

### Naming a tree

On the key, you may say which tree hides the treasure on the card in the castle. You can only name a tree that may be right, as far as you know.

- **If you are right,** you win the card. Everyone sees the treasure, and the king asks for the next one. Your piece stays on the key.
- **If you are wrong,** your piece goes back to the village. Only you see what is under the tree, but everyone learns that the treasure the king asked for is not there.

Your turn then ends, even if you have a number left. You may also stay on the key without naming a tree, or move on with a number that is left.

If you start your turn on the key, you may name a tree before the dice are rolled. If you roll instead, you must move away.

### Magic

If you roll a double, you may use it for magic instead of moving. Magic does one of these things:

- it moves your piece to any blue space that has a tree and no piece on it, and you look under the tree;
- it moves your piece to the first space past the stone bridge;
- if your piece is already on the castle road or in the castle gate, it moves it to the key, where you may name a tree;
- it shuffles the cards and turns up a new one, which may be the same.

If you arrive at the bridge or the key by magic, a piece already on that space goes back to the village.

### Winning

<!-- if fewTreasures -->
This is the short game for two or three players. Five treasures are hidden, under five of the trees. The other blue spaces have no tree. The game ends when all five cards have been won, and the player with the most cards wins.
<!-- elif marathon -->
This is the marathon game. It ends when every card has been won, and the player with the most cards wins.
<!-- else -->
The first player with {cardsToWin} cards wins.
<!-- end -->

If this has not happened after {maxRounds} rounds, the player with the most cards wins. Players who share the most cards draw.

### Interface

The card in the castle shows the treasure the king asks for. The dice you have still to use are on the left of the board. The cards each player has won are on the left, and the player to act has a blue border.

The picture beside a tree is a treasure that you have seen there. The coloured dots below a tree show who knows what is under it. A red cross means that the treasure the king asks for is known not to be there.

The How to Play tab explains what to click.
