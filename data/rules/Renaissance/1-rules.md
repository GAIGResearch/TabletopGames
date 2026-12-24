## Renaissance

Build an economic engine, earn prestige and gain the favour of patrons. The player with the highest prestige at the end of the game wins. The selected theme is {theme}. The market cards represent workshops, recipes, designs or plantings according to the commercial sector.

### Materials and the market

The five material types depend on the theme. The bank starts with {baseSupply} plus {supplyPerPlayer} per player of each material, including any materials given to players during setup. Each player initially receives {startingMaterials} of each. Holding capacity is {materialCapacity}, including purchasing credits. There are {creditSupply} credits in the game, with up to {startingCredits} initially allocated equally to each player within supply and space.

The market has three card tiers with up to {marketSize} cards in each. Future cards are hidden in shuffled tier decks. The market refills from the matching tier when a market card is purchased or reserved.

### Each turn

Choose one available action.

- **Gather.** Collect up to {gatherLimit} materials, with at most {maxSameMaterial} of one material. A bank stock of at least {repeatStockMinimum} is required to collect a repeated material. The collection policy is {gathering}. MAXIMUM collects as many as possible, UP_TO_LIMIT allows any positive quantity within the limit, and EXACT_LIMIT requires the configured quantity.
- **Exchange.** If enabled ({exchangeEnabled}), return {exchangeCost} of one material and take {exchangeGain} of a different material from the bank, within holding capacity.
- **Buy.** Pay a card's cost reduced by the permanent discounts in your portfolio. Discounts cannot reduce a cost below zero. Matching materials are paid first and purchasing credits cover any shortage. Gain the card's prestige and discount. Buy from the market or your own reservations.
- **Reserve.** The reservation source is {reservationSource}. MARKET allows taking a public market card, PRIVATE_STOCK allows drawing a private card from a chosen tier, and BOTH allows either. Pay {reservationFee} of a material (the card's guild for a market reservation, or a material of your choice for private stock). Receive up to {reservationCredit} purchasing credits, limited by bank stock and holding space. Hold up to {reservationLimit} reservations in total. Other players know the tier and count of private reservations.
- **Patrons.** Qualify for a patron by owning at least {nobleRequiredCards} cards in at least {nobleRequiredGuilds} guilds or specialisms, including {nobleFocusCards} in the patron's focus. Each grants {noblePrestige} prestige, up to {nobleLimit} patrons per player. The acquisition policy is {patronAcquisition}. PETITION requires a turn action, AUTOMATIC_ONE awards the first eligible patron at the end of the turn, and AUTOMATIC_ALL awards all eligible patrons up to the limit. Claimed patrons leave the market permanently.
- **Rest.** Pass when no other action is available.

### Game end

The game ends after everyone has taken their turn in the round where a player attains {targetPrestige} prestige, or after {roundLimit} rounds. Card and patron prestige determine the winner. <!-- if tieBreakByGuilds -->Among tied players, the player with the most represented guilds or specialisms ranks higher. <!-- end -->Players still tied share their rank.
