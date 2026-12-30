package games.fokus;

import core.components.grid.SquareCoord;
import games.fokus.components.FokusColour;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The board and starting position for one number of players.
 *
 * @param colours          each player's colour
 * @param startingReserves the pieces each player starts with off the board
 * @param squares          every square of the board, row by row
 * @param pieces           the owner of the piece on each square that starts with one
 */
public record FokusSetup(List<FokusColour> colours, int startingReserves, int width, int height,
                         Set<SquareCoord> squares, Map<SquareCoord, Integer> pieces) {
}
