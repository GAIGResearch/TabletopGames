package games.rummikub;

import games.rummikub.components.RummikubTile;
import games.rummikub.components.TileColour;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Divides tiles into sets: some that must all be used, and others that may be.
 * <p>
 * It takes the numbers in ascending order, deciding at each how many tiles of each colour go into runs and how many
 * into groups. All that matters for the higher numbers is how many runs of each colour are open and whether they still
 * need tiles, and how many jokers have been used. So the partial solutions that agree on this are merged, keeping the
 * one with the highest total.
 */
class SetFormer {

    /**
     * One tile in a set.
     *
     * @param colour    the colour it has, or that a joker represents
     * @param freeJoker a joker that may represent any tile, as opposed to one bound to the tile it represents
     */
    record Place(RummikubTile tile, TileColour colour, int number, boolean freeJoker) {
    }

    /**
     * The tiles up to one number, all in sets or in open runs.
     *
     * @param key      the open runs and the jokers used: see addColour
     * @param total    the numbers on the tiles used, a joker counting as the tile it represents
     * @param choice   for each colour, the tiles of this number in runs, those in groups, and how many of them all are
     *                 free jokers
     * @param previous the same for the number below, or null before the first number
     */
    private record Partial(long key, int total, int[] choice, Partial previous) {
    }

    private interface Visitor {
        void visit(long key, int[] choice);
    }

    static final int N_COLOURS = TileColour.values().length;
    private static final int MAX_NUMBER = RummikubParameters.MAX_NUMBER;
    // the bits that hold each count of open runs in a colour's part of the key
    private static final int BITS = 3;
    private static final int MASK = (1 << BITS) - 1;
    private static final int COLOUR_BITS = 3 * BITS;
    private static final int COLOUR_MASK = (1 << COLOUR_BITS) - 1;
    private static final int JOKER_SHIFT = N_COLOURS * COLOUR_BITS;

    // by colour and number, the tiles that must and those that may be used, including bound jokers
    final int[][] required = new int[N_COLOURS][MAX_NUMBER + 1];
    final int[][] available = new int[N_COLOURS][MAX_NUMBER + 1];
    // how many of these are jokers bound to the tile they represent
    final int[][] boundJokers = new int[N_COLOURS][MAX_NUMBER + 1];
    int requiredJokers, availableJokers;
    // the partial solutions up to each number so far, by key; the tiles must not change once there are any
    private List<Map<Long, Partial>> layers;
    // for each number, whether the partial solutions up to it can be completed, for those looked at so far
    private List<Map<Long, Boolean>> completable;
    // the same tiles with fewer free jokers, by how many fewer
    private final SetFormer[] withFewerJokers = new SetFormer[N_COLOURS + 1];

    SetFormer() {
    }

    SetFormer(SetFormer other) {
        for (int c = 0; c < N_COLOURS; c++) {
            System.arraycopy(other.required[c], 0, required[c], 0, MAX_NUMBER + 1);
            System.arraycopy(other.available[c], 0, available[c], 0, MAX_NUMBER + 1);
            System.arraycopy(other.boundJokers[c], 0, boundJokers[c], 0, MAX_NUMBER + 1);
        }
        requiredJokers = other.requiredJokers;
        availableJokers = other.availableJokers;
    }

    void require(RummikubTile tile) {
        allow(tile);
        requireAllowed(tile);
    }

    void allow(RummikubTile tile) {
        if (tile.isJoker())
            availableJokers++;
        else
            available[tile.colour.ordinal()][tile.number]++;
    }

    /**
     * One of the tiles already allowed must now be used.
     */
    void requireAllowed(RummikubTile tile) {
        if (tile.isJoker())
            requiredJokers++;
        else
            required[tile.colour.ordinal()][tile.number]++;
    }

    void requireBoundJoker(RummikubTile represented) {
        require(represented);
        boundJokers[represented.colour.ordinal()][represented.number]++;
    }

    /**
     * @param set a set formed separately
     * @return the problem that is left without its tiles, taking those that must be used if there is a choice
     */
    SetFormer without(List<Place> set) {
        SetFormer rest = new SetFormer(this);
        for (Place place : set)
            if (place.freeJoker) {
                rest.availableJokers--;
                rest.requiredJokers = Math.max(0, rest.requiredJokers - 1);
            } else {
                int c = place.colour.ordinal();
                rest.available[c][place.number]--;
                rest.required[c][place.number] = Math.max(0, rest.required[c][place.number] - 1);
                if (place.tile.isJoker()) rest.boundJokers[c][place.number]--;
            }
        return rest;
    }

    /**
     * As without(set).bestTotal() >= 0, but quicker when it is asked of many sets.
     */
    boolean canDivideWithout(List<Place> set) {
        // Only the numbers in the set are looked at anew. The tiles below them are the same for every set, as are those
        // above them, apart from the number of free jokers.
        SetFormer rest = without(set);
        int jokers = availableJokers - rest.availableJokers;
        int lowest = set.get(0).number, highest = set.get(set.size() - 1).number;
        Set<Long> keys = new HashSet<>();
        for (long key : layers().get(lowest - 1).keySet())
            if (key >> JOKER_SHIFT <= rest.availableJokers)
                keys.add(key);
        for (int number = lowest; number <= highest; number++) {
            Set<Long> next = new HashSet<>();
            for (long key : keys)
                rest.forEachChoice(key, number, (k, choice) -> next.add(k));
            keys = next;
        }
        if (withFewerJokers[jokers] == null) {
            SetFormer fewer = new SetFormer(this);
            fewer.availableJokers = rest.availableJokers;
            fewer.requiredJokers = rest.requiredJokers;
            fewer.completable = new ArrayList<>();
            for (int number = 0; number <= MAX_NUMBER; number++)
                fewer.completable.add(new HashMap<>());
            withFewerJokers[jokers] = fewer;
        }
        for (long key : keys)
            if (withFewerJokers[jokers].isCompletable(key, highest)) return true;
        return false;
    }

    /**
     * @return true if the partial solution up to the given number can be completed with the tiles above it
     */
    private boolean isCompletable(long key, int number) {
        if (number == MAX_NUMBER) return isComplete(key);
        Boolean known = completable.get(number).get(key);
        if (known != null) return known;
        boolean[] found = new boolean[1];
        forEachChoice(key, number + 1, (next, choice) -> found[0] = found[0] || isCompletable(next, number + 1));
        completable.get(number).put(key, found[0]);
        return found[0];
    }

    /**
     * @return the highest total of the tiles used in any division into sets, or -1 if there is none
     */
    int bestTotal() {
        Partial best = solve();
        return best == null ? -1 : best.total;
    }

    /**
     * @return the sets of the division with the highest total, or null if there is none
     */
    List<List<Place>> bestDivision() {
        Partial best = solve();
        return best == null ? null : toSets(best);
    }

    /**
     * @return for each colour and number, the most tiles that any division uses, with the most free jokers in an extra
     * row; or null if there is no division
     */
    int[][] mostUsed() {
        List<Map<Long, Partial>> layers = layers();
        int[][] most = new int[N_COLOURS + 1][MAX_NUMBER + 1];
        // the partial solutions that can be completed, from the last number down
        Map<Long, Boolean> completable = new HashMap<>();
        for (long key : layers.get(MAX_NUMBER).keySet())
            if (isComplete(key)) {
                completable.put(key, true);
                most[N_COLOURS][0] = Math.max(most[N_COLOURS][0], (int) (key >> JOKER_SHIFT));
            }
        if (completable.isEmpty()) return null;
        for (int number = MAX_NUMBER; number >= 1; number--) {
            Map<Long, Boolean> above = completable;
            Map<Long, Boolean> below = new HashMap<>();
            int n = number;
            for (long key : layers.get(number - 1).keySet())
                forEachChoice(key, number, (next, choice) -> {
                    if (!above.containsKey(next)) return;
                    below.put(key, true);
                    for (int c = 0; c < N_COLOURS; c++)
                        most[c][n] = Math.max(most[c][n], choice[3 * c] + choice[3 * c + 1] - choice[3 * c + 2]);
                });
            completable = below;
        }
        return most;
    }

    private Partial solve() {
        Partial best = null;
        for (Partial partial : layers().get(MAX_NUMBER).values())
            if (isComplete(partial.key) && (best == null || partial.total > best.total))
                best = partial;
        return best;
    }

    /**
     * @return the partial solutions up to each number, by key
     */
    private List<Map<Long, Partial>> layers() {
        if (layers == null) {
            layers = new ArrayList<>();
            layers.add(Map.of(0L, new Partial(0, 0, null, null)));
        }
        for (int number = layers.size(); number <= MAX_NUMBER; number++) {
            Map<Long, Partial> next = new LinkedHashMap<>();
            int n = number;
            for (Partial from : layers.get(number - 1).values())
                forEachChoice(from.key, number, (key, choice) -> {
                    int total = from.total;
                    for (int c = 0; c < N_COLOURS; c++)
                        total += n * (choice[3 * c] + choice[3 * c + 1]);
                    Partial existing = next.get(key);
                    if (existing == null || existing.total < total)
                        next.put(key, new Partial(key, total, choice.clone(), from));
                });
            layers.add(next);
        }
        return layers;
    }

    private boolean isComplete(long key) {
        for (int c = 0; c < N_COLOURS; c++)
            // no run may still be short of tiles
            if ((key >> c * COLOUR_BITS & ((1 << 2 * BITS) - 1)) != 0)
                return false;
        return key >> JOKER_SHIFT >= requiredJokers;
    }

    private void forEachChoice(long from, int number, Visitor visitor) {
        addColour(from, number, 0, from >> JOKER_SHIFT, 0, new int[3 * N_COLOURS], visitor);
    }

    /**
     * Tries every way to use the tiles of this number in the given colour and those after it.
     *
     * @param from       the key of the partial solution for the number below: for each colour in turn, the number of
     *                   open runs with 1, 2, and 3 or more tiles, and above these the number of free jokers used
     * @param jokersUsed including those used for the earlier colours
     * @param key        the open runs of the earlier colours, with this number
     */
    private void addColour(long from, int number, int colour, long jokersUsed, long key, int[] choice, Visitor visitor) {
        if (colour == N_COLOURS) {
            if (nGroups(choice) >= 0)
                visitor.visit(key | jokersUsed << JOKER_SHIFT, choice);
            return;
        }
        int shift = colour * COLOUR_BITS;
        long runs = from >> shift & COLOUR_MASK;
        int shortRuns = (int) (runs & MASK) + (int) (runs >> BITS & MASK);
        for (int jokers = 0; jokers <= availableJokers - jokersUsed; jokers++) {
            choice[3 * colour + 2] = jokers;
            int most = available[colour][number] + jokers, fewest = required[colour][number] + jokers;
            // the runs that are too short must have a tile
            for (int inRuns = shortRuns; inRuns <= most; inRuns++) {
                long extended = extendRuns(runs, inRuns);
                choice[3 * colour] = inRuns;
                for (int inGroups = Math.max(0, fewest - inRuns); inGroups <= most - inRuns; inGroups++) {
                    choice[3 * colour + 1] = inGroups;
                    addColour(from, number, colour + 1, jokersUsed + jokers, key | extended << shift, choice, visitor);
                }
            }
        }
    }

    /**
     * Adds tiles of the next number to the open runs of one colour.
     *
     * @return the open runs afterwards
     */
    private static long extendRuns(long runs, int nTiles) {
        int ones = (int) runs & MASK, twos = (int) (runs >> BITS) & MASK, threes = (int) (runs >> 2 * BITS) & MASK;
        // The runs that are too short must have a tile. Any tiles left extend the other runs before they start new ones,
        // which is never worse, as a run that is long enough can stop at any time.
        int left = nTiles - ones - twos;
        int longer = Math.min(left, threes);
        return (left - longer) | (long) ones << BITS | (long) (twos + longer) << 2 * BITS;
    }

    /**
     * @return the number of groups to form with the tiles chosen for groups, or -1 if they cannot all be used
     */
    private static int nGroups(int[] choice) {
        int size = 0, most = 0;
        for (int c = 0; c < N_COLOURS; c++) {
            int n = choice[3 * c + 1];
            size += n;
            most = Math.max(most, n);
        }
        // as many groups as possible, since each can hold only one tile of a colour
        int groups = size / RummikubParameters.MIN_SET_SIZE;
        return most <= groups && size <= groups * N_COLOURS ? groups : -1;
    }

    private List<List<Place>> toSets(Partial solution) {
        List<Partial> byNumber = new ArrayList<>();
        for (Partial p = solution; p.previous != null; p = p.previous)
            byNumber.add(0, p);
        List<List<Place>> sets = new ArrayList<>();
        List<List<List<Place>>> openRuns = new ArrayList<>();
        for (int c = 0; c < N_COLOURS; c++)
            openRuns.add(new ArrayList<>());
        for (int number = 1; number <= MAX_NUMBER; number++) {
            int[] choice = byNumber.get(number - 1).choice;
            List<List<Place>> groups = new ArrayList<>();
            for (int g = 0; g < nGroups(choice); g++)
                groups.add(new ArrayList<>());
            int next = 0;
            for (TileColour colour : TileColour.values()) {
                int c = colour.ordinal();
                List<Place> places = places(colour, number, choice[3 * c] + choice[3 * c + 1], choice[3 * c + 2]);
                extendRuns(openRuns.get(c), places.subList(0, choice[3 * c]), sets);
                // tiles of one colour are dealt to the groups in succession, so no group has two of them
                for (Place place : places.subList(choice[3 * c], places.size()))
                    groups.get(next++ % groups.size()).add(place);
            }
            sets.addAll(groups);
        }
        for (List<List<Place>> runs : openRuns)
            sets.addAll(runs);
        return sets;
    }

    private List<Place> places(TileColour colour, int number, int nTiles, int freeJokers) {
        List<Place> places = new ArrayList<>();
        int bound = boundJokers[colour.ordinal()][number];
        for (int i = 0; i < nTiles; i++) {
            boolean free = i < freeJokers;
            RummikubTile tile = i < freeJokers + bound ? RummikubTile.joker() : new RummikubTile(colour, number);
            places.add(new Place(tile, colour, number, free));
        }
        return places;
    }

    /**
     * Adds tiles to the open runs of one colour as extendRuns(long, int) does, moving the runs that stop to the sets.
     */
    private static void extendRuns(List<List<Place>> runs, List<Place> tiles, List<List<Place>> sets) {
        // the shortest runs first, as they need the tiles
        runs.sort((a, b) -> Integer.compare(a.size(), b.size()));
        while (runs.size() > tiles.size())
            sets.add(runs.remove(runs.size() - 1));
        while (runs.size() < tiles.size())
            runs.add(new ArrayList<>());
        for (int i = 0; i < runs.size(); i++)
            runs.get(i).add(tiles.get(i));
    }
}
