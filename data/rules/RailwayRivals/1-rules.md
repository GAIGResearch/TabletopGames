## Railway Rivals

You build railways between towns, and then race trains on them. The player with the most points in their account at the end wins. Everyone starts with {startingMoney}. An account may go below zero.

[Building](#building) · [Paying rivals](#paying-rivals) · [Racing](#racing) · [Ferries](#ferries)
<!-- if extraBuildingPoints > 0 -->
 · [Extra building](#extra-building)
<!-- end -->

### Building

In each round one die is rolled for everyone, and each player has that many building points. Its faces are {averageDie}. In the first round you also choose where to start. You build from any hex that your railway has reached into the next one.

| Build | Points |
| --- | --- |
| From one hex to the next | {openCost} |
| For each of the two hexes that is a hill | {hillCost} more |
| Across a river | {riverCost} more |
<!-- if mapFile == "data/railwayrivals/uk.json" -->
| Between Liverpool and Birkenhead | 5 in all |
<!-- end -->

- **Saving:** points you do not use are saved. They can only be used for a build that costs {minCostForSavings} or more.
- **Reaching a town:** the first player to reach a town gets {townBonus} from the bank, unless somebody started there.
- **The end of building:** racing starts when only {townsLeftOut} towns have no railway, when nobody builds in a round, or after {maxBuildingRounds} rounds.

### Paying rivals

You pay a rival, from your account, when you build:

- **a junction:** {junctionFee} when you first enter a hex with their track in it, unless it is a town or abroad;
- **beside their track:** {alongsideFee} for each of the two hexes that is not a town;
- **between two towns next to each other:** {adjacentTownsFee}, if they have already joined them.

### Racing

There are {nRaces} runs. Dice choose the two towns of each. The special runs end at a region at the edge of the map instead of a second town. No town number is used twice. A run whose ends are not joined by track waits until they are.

The richest player declares first. You enter with a route or stay out. Part of your route must be on your own track. You pay {trackFee} to a rival for each step on their track, and at most {maxFeesPerRival} to any one rival.

Each train then moves by rolls of the same die. A hill hex counts as {hillDelay + 1}. The first train to finish wins {firstPrize} and the second {secondPrize}. If trains finish on the same turn, the one that would have gone furthest is ahead. Trains that are still level share the prizes.

<!-- if exchangeOfRunningPowers -->
**Exchange of running powers:** you may pay a rival more than {maxFeesPerRival} if they pay you as well, and the difference is no more than {maxFeesPerRival}. If they have not yet declared, you make them an offer. They accept by entering with a route that pays you enough.

<!-- end -->
<!-- if jointRuns -->
**Joint run:** you may offer to run one train together with a player who has not yet declared. It uses the track of both without payment. You share its payments to others and its prize equally, and the poorer player gains from an odd point.

<!-- end -->
<!-- if exchangeOfRunningPowers or jointRuns -->
A player who refuses your offer cannot be made another in the same race.

<!-- end -->
### Ferries

Only the map of France has ferries and foreign countries.

- **Buying:** if your railway reaches a ferry's port, you may buy the ferry for {ferryCost} from your account during a building turn. Each ferry has one owner.
- **Using:** a ferry is the last step of a route to England. Other players pay its owner {ferryFee}.
- **Racing:** a ferry counts as its length in hexes, and {ferryDelay} more at each port. A turn that starts at sea is {ferryDelay} shorter.
- **Abroad:** track stops in the first foreign hex.

<!-- if extraBuildingPoints > 0 -->
### Extra building

After every {racesBetweenBuilding} races each player may use up to {extraBuildingPoints} building points, the poorest first. These are paid for from your account, and cannot be saved.
<!-- end -->
