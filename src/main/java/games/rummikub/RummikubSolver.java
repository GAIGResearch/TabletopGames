package games.rummikub;

import games.rummikub.SetFormer.Place;
import games.rummikub.components.RummikubSet;
import games.rummikub.components.RummikubTile;
import games.rummikub.components.TileColour;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static games.rummikub.RummikubParameters.MAX_NUMBER;
import static games.rummikub.RummikubParameters.MIN_SET_SIZE;
import static games.rummikub.SetFormer.N_COLOURS;

/**
 * Finds ways to form tiles into sets, with or without the sets already on the table.
 * <p>
 * A joker on the table is bound to the tile it represents, unless it is retrieved: that tile is among those used, and
 * the joker goes into a new set, which may not hold every tile of a set that was on the table. SetFormer knows nothing
 * of the table's sets, so if the division it finds puts a retrieved joker in an old set, each possible new set is tried.
 */
public class RummikubSolver {

    // a longer run that holds a joker can be split into two sets, one of them with the joker and no longer than this
    private static final int LONGEST_RUN_NEEDED = 2 * MIN_SET_SIZE - 1;

    /**
     * One decision on which jokers are retrieved, and which tiles the others represent.
     *
     * @param former  the tiles to form into sets
     * @param must    by colour and number, the tiles on the table or already played; with the jokers in an extra row
     * @param nFreed  the jokers retrieved
     * @param oldSets the tiles in each set on the table, with the tiles that its jokers represent
     */
    private record Case(SetFormer former, int[][] must, int nFreed, List<List<RummikubTile>> oldSets) {
    }

    private RummikubSolver() {
    }

    // ---------------------------------------------------------------- from the rack alone

    /**
     * @param required tiles that must all be used
     * @param optional tiles that may be used
     * @return the highest total of the tiles used in any division into sets, or -1 if there is none
     */
    public static int bestTotal(Collection<RummikubTile> required, Collection<RummikubTile> optional) {
        return former(required, optional).bestTotal();
    }

    /**
     * @return the tiles formed into the sets with the highest total, or null if they cannot all be used
     */
    public static List<RummikubSet> arrange(Collection<RummikubTile> tiles) {
        return rearrange(List.of(), tiles);
    }

    /**
     * @param required tiles that must all be used
     * @param optional tiles that may be used
     * @param minTotal the least that the tiles used must total
     * @return the distinct optional tiles that are used in some division into sets, in tile order
     */
    public static List<RummikubTile> playableTiles(Collection<RummikubTile> required, Collection<RummikubTile> optional,
                                                   int minTotal) {
        SetFormer former = former(required, optional);
        Set<RummikubTile> playable = new TreeSet<>();
        if (former.bestTotal() < minTotal) return List.of();
        for (RummikubTile tile : new TreeSet<>(optional)) {
            SetFormer withTile = new SetFormer(former);
            withTile.requireAllowed(tile);
            // no division gives -1
            if (withTile.bestTotal() >= Math.max(0, minTotal))
                playable.add(tile);
        }
        return new ArrayList<>(playable);
    }

    private static SetFormer former(Collection<RummikubTile> required, Collection<RummikubTile> optional) {
        SetFormer former = new SetFormer();
        required.forEach(former::require);
        optional.forEach(former::allow);
        return former;
    }

    // ---------------------------------------------------------------- with the sets on the table

    /**
     * @param played tiles that must be used, with all those on the table
     * @param rack   tiles that may be used
     * @return the distinct tiles from the rack that are used in some rearrangement of the table, in tile order
     */
    public static List<RummikubTile> playableTiles(List<RummikubSet> table, Collection<RummikubTile> played,
                                                   Collection<RummikubTile> rack) {
        Set<RummikubTile> playable = new TreeSet<>();
        Set<RummikubTile> onRack = new TreeSet<>(rack);
        for (Case c : cases(table, List.of(), played, rack)) {
            if (playable.size() == onRack.size()) break;
            List<RummikubTile> tiles = beyond(c.must, c.former.mostUsed());
            tiles.removeAll(playable);
            if (c.nFreed > 0 && !tiles.isEmpty()) {
                // a retrieved joker may have been put in an old set
                List<List<Place>> newSets = newSets(c);
                tiles.removeIf(tile -> !canDivide(using(c, tile), newSets));
            }
            playable.addAll(tiles);
        }
        return new ArrayList<>(playable);
    }

    /**
     * @return true if the table's tiles and those played can all be formed into sets
     */
    public static boolean canRearrange(List<RummikubSet> table, Collection<RummikubTile> played) {
        return divide(table, List.of(), played) != null;
    }

    /**
     * Forms the table's tiles and those played into sets, leaving the table's sets as they are where possible.
     *
     * @return the sets kept, in their order on the table, followed by the new ones; or null if there is no way to use
     * all the tiles
     */
    public static List<RummikubSet> rearrange(List<RummikubSet> table, Collection<RummikubTile> played) {
        List<RummikubSet> kept = new ArrayList<>(table);
        List<List<Place>> division = divide(List.of(), table, played);
        if (division == null) {
            List<RummikubSet> changed = new ArrayList<>(table);
            kept.clear();
            division = divide(changed, kept, played);
            if (division == null) return null;
            for (RummikubSet set : table) {
                changed.remove(set);
                kept.add(set);
                List<List<Place>> withoutSet = divide(changed, kept, played);
                if (withoutSet != null) {
                    division = withoutSet;
                } else {
                    kept.remove(kept.size() - 1);
                    changed.add(set);
                }
            }
        }
        for (List<Place> places : division)
            kept.add(toSet(places));
        return kept;
    }

    /**
     * @param changed the sets on the table to divide again, with the tiles played
     * @param kept    the other sets on the table
     */
    private static List<List<Place>> divide(List<RummikubSet> changed, List<RummikubSet> kept,
                                            Collection<RummikubTile> played) {
        for (Case c : cases(changed, kept, played, List.of())) {
            List<List<Place>> division = divide(c);
            if (division != null) return division;
        }
        return null;
    }

    private static RummikubSet toSet(List<Place> places) {
        Place first = places.get(0);
        if (first.number() != places.get(1).number())
            return RummikubSet.run(first.colour(), first.number(), places.stream().map(Place::tile).toList());
        // a joker in a group has no colour of its own, so it always goes last
        return RummikubSet.group(first.number(), places.stream().map(Place::tile).sorted().toList());
    }

    // ---------------------------------------------------------------- the jokers on the table

    /**
     * @param kept the sets on the table that stay as they are, with their jokers bound
     * @return every way to bind or retrieve the jokers in the sets that may change, those that retrieve none first
     */
    private static List<Case> cases(List<RummikubSet> changed, List<RummikubSet> kept, Collection<RummikubTile> played,
                                    Collection<RummikubTile> rack) {
        SetFormer former = former(played, rack);
        for (RummikubSet set : changed)
            for (RummikubTile tile : set.getComponents())
                if (!tile.isJoker()) former.require(tile);
        Set<RummikubTile> tilesKept = new TreeSet<>();
        for (RummikubSet set : kept)
            tilesKept.addAll(set.getComponents());
        List<Case> cases = List.of(new Case(former, must(former), 0, List.of()));
        for (int i = 0; i < changed.size() + kept.size(); i++) {
            boolean keep = i >= changed.size();
            RummikubSet set = keep ? kept.get(i - changed.size()) : changed.get(i);
            List<Case> extended = new ArrayList<>();
            for (Case c : cases)
                addCases(c, set, keep, tilesKept, 0, new ArrayList<>(), extended);
            cases = extended;
        }
        List<Case> ordered = new ArrayList<>(cases);
        ordered.sort((a, b) -> Integer.compare(a.nFreed, b.nFreed));
        return ordered;
    }

    private static int[][] must(SetFormer former) {
        int[][] must = new int[N_COLOURS + 1][MAX_NUMBER + 1];
        for (int c = 0; c < N_COLOURS; c++)
            must[c] = former.required[c].clone();
        must[N_COLOURS][0] = former.requiredJokers;
        return must;
    }

    /**
     * Extends the case with every choice for the jokers in the set, from the given position on.
     *
     * @param keep      whether the set stays as it is
     * @param tilesKept the tiles in all the sets that do
     * @param tiles     the tiles in the earlier positions, or that the jokers there represent
     */
    private static void addCases(Case c, RummikubSet set, boolean keep, Set<RummikubTile> tilesKept, int position,
                                 List<RummikubTile> tiles, List<Case> extended) {
        if (position == set.getSize()) {
            List<List<RummikubTile>> oldSets = new ArrayList<>(c.oldSets);
            oldSets.add(tiles);
            extended.add(new Case(c.former, c.must, c.nFreed, oldSets));
            return;
        }
        if (!set.getComponents().get(position).isJoker()) {
            List<RummikubTile> next = new ArrayList<>(tiles);
            next.add(set.getComponents().get(position));
            addCases(c, set, keep, tilesKept, position + 1, next, extended);
            return;
        }
        for (RummikubTile represented : set.representedBy(position)) {
            // two jokers in a group represent different tiles
            if (tiles.contains(represented)) continue;
            List<RummikubTile> next = new ArrayList<>(tiles);
            next.add(represented);
            if (keep) {
                addCases(c, set, true, tilesKept, position + 1, next, extended);
                continue;
            }

            SetFormer bound = new SetFormer(c.former);
            bound.requireBoundJoker(represented);
            int[][] must = copy(c.must);
            must[represented.colour.ordinal()][represented.number]++;
            addCases(new Case(bound, must, c.nFreed, c.oldSets), set, false, tilesKept, position + 1, next, extended);

            SetFormer freed = new SetFormer(c.former);
            int colour = represented.colour.ordinal(), number = represented.number;
            // the tile it represents has to be used: from the table or the tiles played, or else from the rack
            if (!tilesKept.contains(represented) && freed.required[colour][number] == freed.boundJokers[colour][number]) {
                if (freed.available[colour][number] == freed.required[colour][number]) continue;
                freed.requireAllowed(represented);
            }
            freed.require(RummikubTile.joker());
            must = copy(c.must);
            must[N_COLOURS][0]++;
            addCases(new Case(freed, must, c.nFreed + 1, c.oldSets), set, false, tilesKept, position + 1, next, extended);
        }
    }

    private static int[][] copy(int[][] counts) {
        int[][] copy = new int[counts.length][];
        for (int i = 0; i < counts.length; i++)
            copy[i] = counts[i].clone();
        return copy;
    }

    /**
     * @return the sets, with the retrieved jokers in new ones, or null if there is no way to use all the tiles
     */
    private static List<List<Place>> divide(Case c) {
        List<List<Place>> best = c.former.bestDivision();
        if (best == null || jokersInNewSets(best, c.oldSets) >= c.nFreed) return best;
        for (List<Place> set : newSets(c)) {
            if (!c.former.canDivideWithout(set)) continue;
            List<List<Place>> rest = divide(without(c, set));
            if (rest != null) {
                rest.add(set);
                return rest;
            }
        }
        return null;
    }

    /**
     * @param newSets those to try: one that works is moved to the front, as it is likely to work for the next tile too
     * @return true if there is a way to use all the tiles that has the retrieved jokers in new sets
     */
    private static boolean canDivide(Case c, List<List<Place>> newSets) {
        for (int i = 0; i < newSets.size(); i++) {
            List<Place> set = newSets.get(i);
            if (!c.former.canDivideWithout(set)) continue;
            Case rest = without(c, set);
            if (rest.nFreed == 0 || canDivide(rest, newSets(rest))) {
                Collections.swap(newSets, 0, i);
                return true;
            }
        }
        return false;
    }

    /**
     * @return the case with one more of this tile, from the rack, that must be used
     */
    private static Case using(Case c, RummikubTile tile) {
        SetFormer former = new SetFormer(c.former);
        // the case may use the tile already, to retrieve a joker
        if (tile.isJoker() || former.required[tile.colour.ordinal()][tile.number] == c.must[tile.colour.ordinal()][tile.number])
            former.requireAllowed(tile);
        return new Case(former, c.must, c.nFreed, c.oldSets);
    }

    /**
     * @param most the most of each tile used in any division, or null if there is no division
     * @return the tiles of which more can be used than must be, in tile order
     */
    private static List<RummikubTile> beyond(int[][] must, int[][] most) {
        List<RummikubTile> tiles = new ArrayList<>();
        if (most == null) return tiles;
        for (TileColour colour : TileColour.values())
            for (int number = 1; number <= MAX_NUMBER; number++)
                if (most[colour.ordinal()][number] > must[colour.ordinal()][number])
                    tiles.add(new RummikubTile(colour, number));
        if (most[N_COLOURS][0] > must[N_COLOURS][0])
            tiles.add(RummikubTile.joker());
        return tiles;
    }

    // ---------------------------------------------------------------- new sets for retrieved jokers

    private static int jokersInNewSets(List<List<Place>> sets, List<List<RummikubTile>> oldSets) {
        int jokers = 0;
        for (List<Place> set : sets) {
            int free = (int) set.stream().filter(Place::freeJoker).count();
            if (free > 0 && isNew(set, oldSets))
                jokers += free;
        }
        return jokers;
    }

    private static boolean isNew(List<Place> set, List<List<RummikubTile>> oldSets) {
        List<RummikubTile> tiles = set.stream().filter(p -> !p.freeJoker())
                .map(p -> new RummikubTile(p.colour(), p.number())).toList();
        return oldSets.stream().noneMatch(tiles::containsAll);
    }

    private static Case without(Case c, List<Place> set) {
        int jokers = (int) set.stream().filter(Place::freeJoker).count();
        return new Case(c.former.without(set), c.must, Math.max(0, c.nFreed - jokers), c.oldSets);
    }

    /**
     * @return the new sets, of the sizes that matter, that hold a free joker and otherwise tiles that are available
     */
    private static List<List<Place>> newSets(Case c) {
        List<List<Place>> sets = new ArrayList<>();
        for (int number = 1; number <= MAX_NUMBER; number++) {
            for (TileColour colour : TileColour.values())
                addRuns(c, colour, number, new ArrayList<>(), 0, sets);
            addGroups(c, number, 0, new ArrayList<>(), sets);
        }
        return sets;
    }

    private static void addRuns(Case c, TileColour colour, int number, List<Place> run, int jokers, List<List<Place>> sets) {
        if (jokers > 0 && run.size() >= MIN_SET_SIZE && isNew(run, c.oldSets))
            sets.add(new ArrayList<>(run));
        if (run.size() == LONGEST_RUN_NEEDED || number > MAX_NUMBER) return;
        if (c.former.available[colour.ordinal()][number] > 0) {
            run.add(place(c, colour, number));
            addRuns(c, colour, number + 1, run, jokers, sets);
            run.remove(run.size() - 1);
        }
        if (jokers < c.former.availableJokers) {
            run.add(new Place(RummikubTile.joker(), colour, number, true));
            addRuns(c, colour, number + 1, run, jokers + 1, sets);
            run.remove(run.size() - 1);
        }
    }

    /**
     * Adds the groups with the tiles so far, any of those of the given colour and after it, and then free jokers.
     */
    private static void addGroups(Case c, int number, int colour, List<Place> group, List<List<Place>> sets) {
        if (colour < N_COLOURS) {
            addGroups(c, number, colour + 1, group, sets);
            if (c.former.available[colour][number] > 0) {
                group.add(place(c, TileColour.values()[colour], number));
                addGroups(c, number, colour + 1, group, sets);
                group.remove(group.size() - 1);
            }
            return;
        }
        if (!isNew(group, c.oldSets)) return;
        List<Place> withJokers = new ArrayList<>(group);
        for (int jokers = 1; jokers <= c.former.availableJokers && withJokers.size() < N_COLOURS; jokers++) {
            // which of the missing colours it stands for makes no difference
            withJokers.add(new Place(RummikubTile.joker(), null, number, true));
            if (withJokers.size() >= MIN_SET_SIZE)
                sets.add(new ArrayList<>(withJokers));
        }
    }

    private static Place place(Case c, TileColour colour, int number) {
        boolean bound = c.former.available[colour.ordinal()][number] == c.former.boundJokers[colour.ordinal()][number];
        return new Place(bound ? RummikubTile.joker() : new RummikubTile(colour, number), colour, number, false);
    }
}
