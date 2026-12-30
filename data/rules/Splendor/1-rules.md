## {theme.title}

You collect {theme.gem}s to buy {theme.card}s, which make later {theme.card}s cheaper and earn prestige. The player with the most prestige at the end wins.

### Setup

The table shows the number of tokens of each {theme.gem} in the supply, and the number of {theme.noble}s available.<!-- if goldSupply --> The supply also has {goldSupply} gold tokens, whatever the number of players.<!-- end -->

| Players | Tokens of each {theme.gem} | Number of {theme.noble}s |
| --- | --- | --- |
| 2 | {gemSupply2P} | {nobles2P} |
| 3 | {gemSupply3P} | {nobles3P} |
| 4 | {gemSupply4P} | {nobles4P} |

<!-- if startingGems -->
Each player takes {startingGems} of each {theme.gem} from the supply.
<!-- end -->
<!-- if goldSupply and startingGold -->
Each player takes {startingGold} gold from the supply, if there is enough for everybody.
<!-- end -->

There are 3 levels of {theme.card}s: {theme.level(1)}, {theme.level(2)} and {theme.level(3)}. Each has a face-down draw deck and a market of {marketSize} face-up cards. When a card is taken from a market, it is replaced from the draw deck of the same level, if that has any cards left.

### Your turn

Take 1 of these actions:

<!-- if gemTaking == DIFFERENT_OR_SAME -->
- **Take** {takeLimit} tokens, each of a different {theme.gem}. If the supply does not have that many different {theme.gem}s, take 1 of each that it has.
<!-- if sameColourLimit > 1 -->
- **Take** {sameColourLimit} tokens of the same {theme.gem}.<!-- if sameColourMinimumSupply --> The supply must have at least {sameColourMinimumSupply} of it before you take them.<!-- end -->
<!-- end -->
<!-- else -->
<!-- if gemTaking == MAXIMUM -->
- **Take** {takeLimit} tokens from the supply, or as many as you can if that is fewer.
<!-- elif gemTaking == UP_TO_LIMIT -->
- **Take** from 1 to {takeLimit} tokens from the supply.
<!-- else -->
- **Take** exactly {takeLimit} tokens from the supply.
<!-- end -->
<!-- if sameColourLimit == 1 -->
They must all be different.
<!-- else -->
At most {sameColourLimit} may be of the same {theme.gem}.<!-- if sameColourMinimumSupply --> You may take only 1 of any {theme.gem} that the supply has fewer than {sameColourMinimumSupply} of.<!-- end -->
<!-- end -->
<!-- end -->
<!-- if exchangeEnabled -->
- **Exchange** {exchangeCost} tokens of one {theme.gem} for {exchangeGain} of another, with the supply.
<!-- end -->
<!-- if reservationLimit -->
- **Reserve** a {theme.card}, so that only you can buy it.
<!-- if reservationSource == BOTH -->
Take it from a market, or take the top card of a draw deck without showing it to the other players.
<!-- elif reservationSource == MARKET -->
Take it from a market.
<!-- else -->
Take the top card of a draw deck, without showing it to the other players.
<!-- end -->
<!-- if reservationFee -->
Pay a fee of {reservationFee} of any one {theme.gem} to the supply.<!-- if reservationSource != DRAW_DECK --> For a card from a market, this must be the {theme.gem} of the card's bonus.<!-- end -->
<!-- end -->
<!-- if goldSupply and reservationGold -->
You also take {reservationGold} gold, if the supply has it<!-- if not returnExcess --> and you have room<!-- end -->.
<!-- end -->
You may have at most {reservationLimit} reserved {theme.card}s, and can only remove one by buying it.
<!-- end -->
- **Buy** a {theme.card} from a market<!-- if reservationLimit --> or one that you have reserved<!-- end -->. Pay its cost, less your bonuses, to the supply.
<!-- if goldSupply -->
<!-- if freeGoldPayment -->
You may pay 1 gold in place of 1 token of any {theme.gem}, even if you have that {theme.gem}.
<!-- else -->
Pay 1 gold for each {theme.gem} token that you are short of.
<!-- end -->
<!-- end -->
<!-- if nobleAcquisition == AS_ACTION -->
- **Attract** a {theme.noble} whose requirements you meet.
<!-- end -->
- **Rest** if you can do nothing else.

**Bonuses.** Each {theme.card} that you own gives a bonus in one {theme.gem}. This reduces the amount of that {theme.gem} in the cost of every later {theme.card}.

<!-- if returnExcess -->
**Token limit.** If you have more than {tokenLimit} tokens at the end of your turn<!-- if goldSupply -->, including gold<!-- end -->, you must return tokens of your choice until you have {tokenLimit}.
<!-- else -->
**Token limit.** You may not take tokens that would give you more than {tokenLimit}<!-- if goldSupply -->, including gold<!-- end -->.
<!-- end -->

### Attracting a {theme.noble}

<!-- if nobleSet == FROM_FILE -->
Each {theme.noble} shows the number of {theme.card}s that you need of each {theme.colour}. A {theme.card} has the {theme.colour} of its bonus.
<!-- else -->
Each {theme.noble} has a focus on one {theme.colour}. A {theme.card} has the {theme.colour} of its bonus. To attract them you need:

- at least {nobleRequiredCards} {theme.card}s in total,
- {theme.card}s of at least {nobleRequiredColours} different {theme.colour}s,
- at least {nobleFocusCards} {theme.card}s of the {theme.colour} of their focus.
<!-- end -->

<!-- if nobleAcquisition == CHOOSE_ONE -->
If you meet the requirements of a {theme.noble} at the end of your turn, you attract them without using an action. You attract only 1 each turn, and choose which if there are several.
<!-- elif nobleAcquisition == AUTOMATIC_ONE -->
If you meet the requirements of a {theme.noble} at the end of your turn, you attract them without using an action. You attract only 1 each turn. If there are several, it is the first of them in the order displayed.
<!-- elif nobleAcquisition == AUTOMATIC_ALL -->
At the end of your turn you attract every {theme.noble} whose requirements you meet, without using an action.
<!-- end -->

A {theme.noble} is worth {noblePrestige} prestige to the player who attracts them.<!-- if limitsNobles --> You may attract at most {nobleLimit}.<!-- end -->

### End of the game

When a player has {targetPrestige} prestige at the end of their turn, finish the round so that everybody has had the same number of turns. The game then ends.<!-- if roundLimit > 0 --> If nobody reaches this, the game ends after {roundLimit} rounds.<!-- end -->

<!-- if tieBreak == FEWEST_CARDS -->
If players have the same prestige, the one who has bought the fewest {theme.card}s is placed higher. Players who are still level share the position.
<!-- elif tieBreak == MOST_COLOURS -->
If players have the same prestige, the one with {theme.card}s of the most {theme.colour}s is placed higher. Players who are still level share the position.
<!-- else -->
Players with the same prestige share the position.
<!-- end -->
