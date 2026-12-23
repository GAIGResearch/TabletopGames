## Renaissance

Build a network of workshops, earn prestige and gain the favour of influential noble patrons. The player with the highest prestige at the end of the game wins.

### Materials and the market

The five materials are marble, timber, pigment, silk and bronze. The bank starts with {baseSupply} plus {supplyPerPlayer} per player of each material, including any materials given to players during setup. Each player holds up to {materialCapacity} material tokens and initially receives {startingMaterials} of each.

The market has three tiers of workshops (Apprentice, Artisan and Master). Each tier displays up to {marketSize} workshops. Future workshops are hidden in shuffled tier decks. The market refills from the matching tier after a purchase or reservation if cards remain.

### Each turn

Choose one action.

- **Gather.** Take up to {gatherLimit} materials, with at most {maxSameMaterial} of one material. Take as many as the bank, collection limit and your holding capacity allow.
- **Exchange.** Return {exchangeCost} of one material and take {exchangeGain} of a different material from the bank, within holding capacity.
- **Buy.** Pay a workshop's printed material cost, reduced by the bonuses on your own workshops in each material. Discounts cannot reduce a cost below zero. Gain its prestige and permanent discount. You may buy a market workshop or your own reserved workshop.
- **Reserve.** Pay {reservationFee} of the workshop's guild material and take a market workshop into your public reservations. You may hold up to {reservationLimit} reserved workshops.
- **Petition.** Claim a public noble if you own at least {nobleRequiredCards} workshops, representing at least {nobleRequiredGuilds} different guilds, including {nobleFocusCards} workshops of the noble's focus guild. The noble grants {noblePrestige} prestige. Each player may claim at most {nobleLimit} nobles. Claimed nobles leave the market permanently.
- **Rest.** Pass your turn when no other action is available.

### Game end

The game ends after everyone has taken their turn in the round where a player attains {targetPrestige} prestige, or after {roundLimit} rounds. Workshop and noble prestige determine the winner. <!-- if tieBreakByGuilds -->Among tied players, the player with the most represented guilds ranks higher. <!-- end -->Players still tied share their rank.

See How to Play for the interface.
