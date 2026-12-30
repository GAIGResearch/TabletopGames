package games.rummikub;

import games.rummikub.components.RummikubSet;
import games.rummikub.components.RummikubTile;
import games.rummikub.components.TileColour;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static games.rummikub.RummikubTestUtils.*;

/**
 * The joker rules by exhaustive search, for small cases. It shares nothing with RummikubSolver.
 */
class RummikubJokerOracle {

    /** The rules, or the rules with one of them changed, to find the cases that depend on it. */
    enum Rules {FULL, NO_RETRIEVAL, NO_NEW_SET_RULE}

    /**
     * One choice of what the table's jokers represent, and of whether each is bound or retrieved for the turn. A bound
     * joker is just another copy of the tile it represents. A retrieved joker may be any tile, like one from the rack.
     *
     * @param oldSets   the table's sets, with real tiles in place of the jokers
     * @param bound     the tiles that the bound jokers represent
     * @param retrieved the number of jokers retrieved
     */
    private record Labels(List<List<RummikubTile>> oldSets, List<RummikubTile> bound, int retrieved) {
    }

    // ---- questions

    /** Can the table's tiles and those played all be formed into sets? */
    static boolean canRearrange(List<RummikubSet> table, Collection<RummikubTile> played, Rules rules) {
        for (Labels labels : labels(table, played, rules)) {
            List<RummikubTile> tiles = numbered(table, played);
            tiles.addAll(labels.bound);
            Search search = new Search(rules == Rules.NO_NEW_SET_RULE ? List.of() : labels.oldSets);
            if (search.bestTotal(sorted(tiles), labels.retrieved, nJokers(played)) >= 0) return true;
        }
        return false;
    }

    /** The best total for all these tiles in sets of their own, each joker counting as its tile; -1 if impossible. */
    static int bestTotal(Collection<RummikubTile> tiles) {
        return new Search(List.of()).bestTotal(sorted(numbered(List.of(), tiles)), 0, nJokers(tiles));
    }

    /** Are these valid sets of the table's tiles and those played, with every joker used according to the rules? */
    static boolean isLegalResult(List<RummikubSet> table, Collection<RummikubTile> played, List<RummikubSet> result) {
        List<RummikubTile> tiles = new ArrayList<>(played);
        table.forEach(set -> tiles.addAll(set.getComponents()));
        assertDivides(tiles, result);
        for (Labels labels : labels(table, played, Rules.FULL))
            for (List<List<RummikubTile>> resultRead : readings(result)) {
                List<List<RummikubTile>> known = new ArrayList<>();
                result.forEach(set -> known.add(numbered(List.of(), set.getComponents())));
                if (canLabel(labels, nJokers(played), result, resultRead, 0, labels.bound, labels.retrieved, known, List.of()))
                    return true;
            }
        return false;
    }

    // ---- the labels of the table's jokers

    private static List<Labels> labels(List<RummikubSet> table, Collection<RummikubTile> played, Rules rules) {
        List<RummikubTile> realTiles = numbered(table, played);
        List<Labels> all = new ArrayList<>();
        for (List<List<RummikubTile>> oldSets : readings(table)) {
            List<RummikubTile> represented = new ArrayList<>();
            for (int i = 0; i < table.size(); i++)
                represented.addAll(jokerTiles(table.get(i), oldSets.get(i)));
            for (List<RummikubTile> retrieved : subsets(represented)) {
                // a joker can be retrieved only if there is a real copy of the tile it represents
                if (!realTiles.containsAll(retrieved) || rules == Rules.NO_RETRIEVAL && !retrieved.isEmpty()) continue;
                List<RummikubTile> bound = new ArrayList<>(represented);
                retrieved.forEach(bound::remove);
                all.add(new Labels(oldSets, bound, retrieved.size()));
            }
        }
        return all;
    }

    /** Every way to read these sets with real tiles for the jokers. */
    private static List<List<List<RummikubTile>>> readings(List<RummikubSet> sets) {
        List<List<List<RummikubTile>>> readings = List.of(List.of());
        for (RummikubSet set : sets) {
            List<List<List<RummikubTile>>> longer = new ArrayList<>();
            for (List<List<RummikubTile>> reading : readings)
                // several match a group of three with a joker, which may be either missing colour
                for (List<RummikubTile> tiles : fullSets())
                    if (matches(set, tiles)) {
                        List<List<RummikubTile>> next = new ArrayList<>(reading);
                        next.add(tiles);
                        longer.add(next);
                    }
            readings = longer;
        }
        return readings;
    }

    private static boolean matches(RummikubSet set, List<RummikubTile> tiles) {
        boolean run = tiles.get(0).number != tiles.get(1).number;
        return run == set.isRun() && tiles.size() == set.getComponents().size() && tiles.get(0).number == set.number
                && tiles.containsAll(numbered(List.of(), set.getComponents()));
    }

    /** The tiles that the set's jokers represent in this reading. */
    private static List<RummikubTile> jokerTiles(RummikubSet set, List<RummikubTile> reading) {
        return reading.stream().filter(tile -> !set.getComponents().contains(tile)).toList();
    }

    // ---- the search

    private static class Search {

        private record Position(List<RummikubTile> tiles, int retrieved, int fromRack) {
        }

        private final List<List<RummikubTile>> oldSets;
        private final Map<Position, Integer> results = new HashMap<>();

        Search(List<List<RummikubTile>> oldSets) {
            this.oldSets = oldSets;
        }

        /**
         * @param tiles the numbered tiles and bound jokers left, by colour and number
         */
        int bestTotal(List<RummikubTile> tiles, int retrieved, int fromRack) {
            // there are only two jokers, so every set has a numbered tile
            if (tiles.isEmpty()) return retrieved + fromRack == 0 ? 0 : -1;
            Position position = new Position(tiles, retrieved, fromRack);
            Integer known = results.get(position);
            if (known != null) return known;
            int best = -1;
            // the lowest tile left has to be in some set, so try each that has it
            for (List<RummikubTile> set : fullSets())
                if (set.contains(tiles.get(0))) {
                    int rest = fill(set, 0, List.of(), false, tiles, retrieved, fromRack);
                    if (rest >= 0) best = Math.max(best, total(set) + rest);
                }
            results.put(position, best);
            return best;
        }

        /**
         * Fills the places of a set, in turn, with a tile or either kind of joker.
         *
         * @param known the tiles and bound jokers put in it so far
         * @return the best total of the other sets
         */
        private int fill(List<RummikubTile> set, int place, List<RummikubTile> known, boolean anyRetrieved,
                         List<RummikubTile> tiles, int retrieved, int fromRack) {
            // a set with a retrieved joker has to be new
            if (place == set.size())
                return anyRetrieved && !isNew(known, oldSets) ? -1 : bestTotal(tiles, retrieved, fromRack);
            int best = -1;
            RummikubTile tile = set.get(place);
            if (tiles.contains(tile)) {
                List<RummikubTile> tilesLeft = new ArrayList<>(tiles), nowKnown = new ArrayList<>(known);
                tilesLeft.remove(tile);
                nowKnown.add(tile);
                best = fill(set, place + 1, nowKnown, anyRetrieved, tilesLeft, retrieved, fromRack);
            }
            if (retrieved > 0)
                best = Math.max(best, fill(set, place + 1, known, true, tiles, retrieved - 1, fromRack));
            if (fromRack > 0)
                best = Math.max(best, fill(set, place + 1, known, anyRetrieved, tiles, retrieved, fromRack - 1));
            return best;
        }
    }

    private static boolean isNew(List<RummikubTile> known, List<List<RummikubTile>> oldSets) {
        // a set is not new if its tiles and bound jokers include every tile of a set from the start of the turn
        return oldSets.stream().noneMatch(known::containsAll);
    }

    /**
     * Can every joker in the result, from the given one on, be bound, retrieved or from the rack?
     *
     * @param known        for each set, its numbered tiles and the bound jokers found so far
     * @param setsToBeNew  the sets given a retrieved joker so far
     */
    private static boolean canLabel(Labels labels, int fromRack, List<RummikubSet> result,
                                    List<List<RummikubTile>> resultRead, int joker, List<RummikubTile> boundLeft,
                                    int retrievedLeft, List<List<RummikubTile>> known, List<Integer> setsToBeNew) {
        List<Integer> setOfJoker = new ArrayList<>();
        List<RummikubTile> tileOfJoker = new ArrayList<>();
        for (int i = 0; i < result.size(); i++)
            for (RummikubTile tile : jokerTiles(result.get(i), resultRead.get(i))) {
                setOfJoker.add(i);
                tileOfJoker.add(tile);
            }
        if (joker == setOfJoker.size())
            return setsToBeNew.stream().allMatch(set -> isNew(known.get(set), labels.oldSets));
        int set = setOfJoker.get(joker);
        RummikubTile tile = tileOfJoker.get(joker);
        if (boundLeft.contains(tile)) {
            List<RummikubTile> left = new ArrayList<>(boundLeft);
            left.remove(tile);
            List<List<RummikubTile>> nowKnown = new ArrayList<>(known);
            nowKnown.set(set, new ArrayList<>(known.get(set)));
            nowKnown.get(set).add(tile);
            if (canLabel(labels, fromRack, result, resultRead, joker + 1, left, retrievedLeft, nowKnown, setsToBeNew))
                return true;
        }
        if (retrievedLeft > 0) {
            List<Integer> nowToBeNew = new ArrayList<>(setsToBeNew);
            nowToBeNew.add(set);
            if (canLabel(labels, fromRack, result, resultRead, joker + 1, boundLeft, retrievedLeft - 1, known, nowToBeNew))
                return true;
        }
        return fromRack > 0 && canLabel(labels, fromRack - 1, result, resultRead, joker + 1, boundLeft, retrievedLeft,
                known, setsToBeNew);
    }

    // ---- tiles

    private static List<List<RummikubTile>> fullSets;

    /** Every run and group there can be. */
    private static List<List<RummikubTile>> fullSets() {
        if (fullSets != null) return fullSets;
        fullSets = new ArrayList<>();
        for (TileColour colour : TileColour.values())
            for (int lowest = 1; lowest <= 11; lowest++)
                for (int highest = lowest + 2; highest <= 13; highest++) {
                    List<RummikubTile> run = new ArrayList<>();
                    for (int number = lowest; number <= highest; number++)
                        run.add(tile(colour, number));
                    fullSets.add(run);
                }
        for (int number = 1; number <= 13; number++)
            for (String colours : List.of("KRB", "KRO", "KBO", "RBO", "KRBO")) {
                List<RummikubTile> group = new ArrayList<>();
                for (char colour : colours.toCharArray())
                    group.add(tile("" + colour + number));
                fullSets.add(group);
            }
        return fullSets;
    }

    private static List<RummikubTile> numbered(List<RummikubSet> table, Collection<RummikubTile> played) {
        List<RummikubTile> tiles = new ArrayList<>(played);
        table.forEach(set -> tiles.addAll(set.getComponents()));
        tiles.removeIf(RummikubTile::isJoker);
        return tiles;
    }

    private static int nJokers(Collection<RummikubTile> tiles) {
        return (int) tiles.stream().filter(RummikubTile::isJoker).count();
    }

    static List<List<RummikubTile>> subsets(List<RummikubTile> tiles) {
        List<List<RummikubTile>> subsets = new ArrayList<>();
        // each subset has the tiles at the positions of the 1s in bits
        for (int bits = 0; bits < 1 << tiles.size(); bits++) {
            List<RummikubTile> subset = new ArrayList<>();
            for (int i = 0; i < tiles.size(); i++)
                if ((bits >> i & 1) == 1) subset.add(tiles.get(i));
            subsets.add(subset);
        }
        return subsets;
    }

    /** The distinct tiles of the rack that are in some subset with which the table can be rearranged. */
    static List<RummikubTile> playableTiles(List<RummikubSet> table, List<RummikubTile> played, List<RummikubTile> rack,
                                            Rules rules) {
        List<RummikubTile> playable = new ArrayList<>();
        for (List<RummikubTile> subset : subsets(rack)) {
            List<RummikubTile> inPlay = new ArrayList<>(played);
            inPlay.addAll(subset);
            if (!playable.containsAll(subset) && canRearrange(table, inPlay, rules))
                playable.addAll(subset);
        }
        return playable.stream().distinct().sorted().toList();
    }
}
