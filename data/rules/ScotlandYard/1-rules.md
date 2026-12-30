## Scotland Yard

Mr X moves around London in secret. The other players share {nDetectives} detectives, who work together to catch him.

### A round

Mr X moves first. Then each detective moves once<!-- if freeDetectiveOrder -->. A player with several detectives moves them in any order<!-- else -->, in the order of their numbers<!-- end -->.

Every move goes along one line on the map to the next station marked for that transport, and uses one ticket of that type.

| Ticket | Transport | Each detective | Mr X |
|---|---|---|---|
| Taxi | Yellow lines | {taxiTickets} | {mrXTaxiTickets} |
| Bus | Green lines | {busTickets} | {mrXBusTickets} |
| Underground | Red lines | {undergroundTickets} | {mrXUndergroundTickets} |
| Black | Any line, and the ferry (dashed) | - | {blackTickets} |

- Two pawns cannot stop at the same station, except when a detective catches Mr X.
- The tickets that the detectives use go to Mr X.
- A detective who cannot move misses that turn.
<!-- if cutOff -->
- **Cut-off:** Mr X cannot pass a detective. If a bus or underground line passes a station where a detective is, he cannot use that line to go beyond it. Detectives may pass any pawn.
<!-- else -->
- A bus or underground may pass a station with a pawn on it.
<!-- end -->

### Mr X

The detectives see the ticket for each of Mr X's moves, but not where he went. A black ticket hides the transport as well.

**Surfacing.** Mr X shows where he is after each move that has a purple border in the travel log.

<!-- if voluntarySurfacing -->
**Surfacing by choice.** After any other move, Mr X may also show where he is. If he does, he takes one ticket of his choice from each detective who has any.

<!-- end -->
**Double move.** Mr X may make two moves in one turn, <!-- if doubleMoves == 1 -->once<!-- else -->{doubleMoves} times<!-- end --> in the game. Both moves go in the travel log. The turn ends after the first move if he cannot make a second.

### The end of the game

The detectives win if:

- a detective moves to Mr X's station;
- Mr X cannot move at the start of his turn.

Mr X wins if he is still free after {maxRounds} rounds, or at the end of a round when none of the detectives can move.

All the players with detectives win or lose together.

### Interface

The left side shows Mr X's tickets and travel log, and then the detectives of each player with their tickets. The player to act has a gold border, and a detective who may move has a light background.

On the map, every station is yellow because taxis stop everywhere. The lower half is green if buses stop there, and the number is in a red box if the underground does.

The purple stations are where Mr X may be, from what the detectives know. The box below the travel log turns this off. Mr X's own pawn is shown only to the player who is Mr X, and to everyone at the end of the game.

The How to Play tab explains what to click.
