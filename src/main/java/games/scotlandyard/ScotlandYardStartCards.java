package games.scotlandyard;

import java.util.List;

/**
 * An edition's start cards: the stations Mr X and the detectives may start from. The two lists are the same if everyone
 * draws from one deck.
 */
public record ScotlandYardStartCards(String name, List<Integer> mrX, List<Integer> detectives) {
}
