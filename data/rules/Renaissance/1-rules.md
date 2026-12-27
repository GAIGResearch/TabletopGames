## {theme.title}

You gather materials to buy {theme.workshop}s, which make later {theme.workshop}s cheaper and earn prestige. The player with the most prestige at the end wins.

### Setup

The bank holds {baseSupply} of each material, plus {supplyPerPlayer} for each player.<!-- if startingMaterials --> Each player takes {startingMaterials} of each material from it.<!-- end --><!-- if creditSupply --> It also holds {creditSupply} credits.<!-- if startingCredits --> Each player takes {startingCredits}, if there are enough for everybody.<!-- end --><!-- end -->

There are three tiers of {theme.workshop}s: {theme.tier(1)}, {theme.tier(2)} and {theme.tier(3)}. Each tier has a face-down draw deck and a market of {marketSize} face-up cards. A card taken from a market is replaced from the draw deck.

### Your turn

Take one action. You may hold at most {materialCapacity} materials<!-- if creditSupply --> and credits in total<!-- end -->.

<!-- if gathering == MAXIMUM -->
- **Gather** {gatherLimit} materials from the bank, or as many as you can if that is fewer.
<!-- elif gathering == UP_TO_LIMIT -->
- **Gather** from 1 to {gatherLimit} materials from the bank.
<!-- else -->
- **Gather** exactly {gatherLimit} materials from the bank.
<!-- end -->
<!-- if maxSameMaterial == 1 -->
They must all be different.
<!-- else -->
At most {maxSameMaterial} may be the same.<!-- if repeatBankMinimum --> You may take only 1 of a material if the bank has fewer than {repeatBankMinimum} of it.<!-- end -->
<!-- end -->
<!-- if exchangeEnabled -->
- **Exchange** {exchangeCost} of one material for {exchangeGain} of another from the bank.
<!-- end -->
- **Buy** a {theme.workshop} from a market<!-- if reservationLimit --> or one that you have reserved<!-- end -->. Pay its cost to the bank, less the discounts of the {theme.workshop}s you own.<!-- if creditSupply --> Pay 1 credit for each material that you do not have.<!-- end -->
<!-- if reservationLimit -->
<!-- if reservationSource != DRAW_DECK -->
- **Reserve** a {theme.workshop} from a market, so that only you can buy it.<!-- if reservationFee --> Pay {reservationFee} of the material that it gives a discount on.<!-- end -->
<!-- end -->
<!-- if reservationSource != MARKET -->
- **Reserve privately** the top card of a draw deck. The other players see only its tier.<!-- if reservationFee --> Pay {reservationFee} of any one material.<!-- end -->
<!-- end -->
<!-- end -->
<!-- if patronAcquisition == PETITION and patronCount -->
- **Petition** a {theme.patron} that you are eligible for.
<!-- end -->
- **Rest** if you can do nothing else.

<!-- if reservationLimit -->
You may have at most {reservationLimit} reserved {theme.workshop}s at a time.<!-- if creditSupply and reservationCredit --> Each time you reserve, you also take {reservationCredit}<!-- if reservationCredit == 1 --> credit from the bank, if it has one and you have room.<!-- else --> credits from the bank, or fewer if it does not have enough or you do not have room.<!-- end --><!-- end -->
<!-- end -->

<!-- if patronCount -->
### Attracting a {theme.patron}

There are {patronCount} {theme.patron}s, and each has a focus on one material. You are eligible for a {theme.patron} once you own:

- at least {patronRequiredWorkshops} {theme.workshop}s in total,
- from at least {patronRequiredGuilds} {theme.guild}s (a {theme.guild} is all the cards that give a discount on the same material),
- with at least {patronFocusWorkshops} from the {theme.guild} that is the focus of the {theme.patron}.

A {theme.patron} is worth {patronPrestige} prestige to the first player to attract them. You may attract at most {patronLimit}.
<!-- if patronAcquisition == AUTOMATIC_ONE -->
At the end of your turn you attract the first {theme.patron} that you are eligible for.
<!-- elif patronAcquisition == AUTOMATIC_ALL -->
At the end of your turn you attract every {theme.patron} that you are eligible for.
<!-- end -->
<!-- end -->

### End of the game

The game ends after a round in which a player has reached {targetPrestige} prestige, or after {roundLimit} rounds.

<!-- if tieBreakByGuilds -->
If players have the same prestige, the one with {theme.workshop}s from more {theme.guild}s is ahead. Players who are still level share the place.
<!-- else -->
Players with the same prestige share the place.
<!-- end -->
