package games.railwayrivals;

import games.railwayrivals.components.Ferry;
import games.railwayrivals.components.Route;
import games.railwayrivals.components.Run;
import games.railwayrivals.components.Side;

import java.util.*;
import java.util.stream.IntStream;

/**
 * Finds the routes that a player, or two partners in a joint run, could use for a run.
 */
class RailwayRivalsRouteFinder {

    // the paths that a search can keep before it is too long
    private static final int MAX_PATHS = 1000;
    private static final int NO_WAY = -1;

    private final RailwayRivalsGameState state;
    private final RailwayRivalsParameters params;
    // the players whose track is free, of which the second may be NO_PARTNER, and the most that each player can be paid
    private final int player, partner;
    private final int[] limits;
    // the sum of the marks of those whose track the route must use
    private final int allUsed;

    /**
     * A path from the start, as its last step and the path before that.
     *
     * @param used the marks of the player and the partner, if their track is used
     */
    private record Path(int hex, int owner, int length, int[] fees, int totalFees, int used, Path before) {

        boolean visits(int visited) {
            for (Path path = this; path != null; path = path.before)
                if (path.hex == visited) return true;
            return false;
        }

        /**
         * Whether the other path is no better than this one, given that it is no shorter.
         */
        boolean beats(Path other, boolean totalOnly) {
            if ((other.used & ~used) != 0 || totalFees > other.totalFees) return false;
            if (totalOnly) return true;
            for (int p = 0; p < fees.length; p++)
                if (fees[p] > other.fees[p]) return false;
            return true;
        }

        Route toRoute() {
            LinkedList<Integer> hexes = new LinkedList<>(), owners = new LinkedList<>();
            for (Path path = this; path != null; path = path.before) {
                hexes.addFirst(path.hex);
                if (path.before != null) owners.addFirst(path.owner);
            }
            return new Route(hexes, owners);
        }
    }

    /**
     * @param partner the other player in a joint run, or NO_PARTNER
     * @param limits  the most that each player can be paid
     */
    RailwayRivalsRouteFinder(RailwayRivalsGameState state, int player, int partner, int[] limits) {
        this.state = state;
        this.params = state.getParams();
        this.player = player;
        this.partner = partner;
        this.limits = limits;
        this.allUsed = getMark(player) | getMark(partner);
    }

    private int getMark(int owner) {
        return owner == player ? 1 : owner == partner && partner != RailwayRivalsGameState.NO_PARTNER ? 2 : 0;
    }

    /**
     * Finds the routes for the run that no other beats: one that is no longer, and costs no more in payments to any of
     * the rivals.
     */
    List<Route> find(Run run) {
        int from = state.getMap().destinationHexes(run.from()).get(0);
        List<Integer> destinations = state.getMap().destinationHexes(run.to());
        List<Path> found = search(from, destinations, false);
        // The number of paths grows very fast where the railways of several players run side by side. If there are too many,
        // only the total payment is counted.
        if (found == null) found = search(from, destinations, true);
        return found.stream().map(Path::toRoute).toList();
    }

    /**
     * Finds the paths to the destinations that no other beats, or returns null if the search is too long. It is never
     * too long if only the total payment is counted.
     */
    private List<Path> search(int from, List<Integer> destinations, boolean totalOnly) {
        List<Path> found = new ArrayList<>();
        // several paths to each hex, as one that is longer may cost less, or pay a different rival
        Map<Integer, List<Path>> bestTo = new HashMap<>();
        int[] lengthLeft = findLengthLeft(destinations);
        // hexes with no line to a destination are never put in the queue
        PriorityQueue<Path> queue = new PriorityQueue<>(Comparator.comparingInt((Path path) -> path.length + lengthLeft[path.hex])
                .thenComparingInt(Path::totalFees).thenComparingInt(path -> -Integer.bitCount(path.used)));
        queue.add(new Path(from, player, 0, new int[state.getNPlayers()], 0, 0, null));
        int kept = 0;
        while (!queue.isEmpty()) {
            Path path = queue.poll();
            // Paths come off the queue in order of the least length they could finish with, so none found earlier is longer
            // than this one will be. No path can become cheaper, so it is of no use if a finished route beats it.
            List<Path> best = bestTo.computeIfAbsent(path.hex, h -> new ArrayList<>());
            if (isBeaten(path, found, totalOnly) || isBeaten(path, best, totalOnly)) continue;
            if (++kept > MAX_PATHS && !totalOnly) return null;
            best.add(path);
            if (path.used == allUsed && destinations.contains(path.hex))
                found.add(path);
            else
                extend(path, lengthLeft, queue);
        }
        return found;
    }

    /**
     * Finds the least race length from each hex to a destination on the track and ferries of all the players, or NO_WAY.
     */
    private int[] findLengthLeft(List<Integer> destinations) {
        RailwayRivalsMap map = state.getMap();
        int[] lengthLeft = new int[map.nHexes()];
        Arrays.fill(lengthLeft, NO_WAY);
        PriorityQueue<int[]> queue = new PriorityQueue<>(Comparator.comparingInt(entry -> entry[1]));
        destinations.forEach(hex -> queue.add(new int[]{hex, 0}));
        while (!queue.isEmpty()) {
            int hex = queue.peek()[0], length = queue.poll()[1];
            if (lengthLeft[hex] != NO_WAY) continue;
            lengthLeft[hex] = length;
            int step = 1 + (map.isHill(hex) ? params.hillDelay : 0);
            for (Side side : map.sidesOf(hex)) {
                int from = side.other(hex);
                boolean isBuilt = IntStream.range(0, state.getNPlayers()).anyMatch(p -> state.hasTrack(p, side));
                if (isBuilt && !map.isForeign(from) && lengthLeft[from] == NO_WAY)
                    queue.add(new int[]{from, length + step});
            }
            for (Ferry ferry : map.ferries())
                if (ferry.foreignHex() == hex && state.getFerryOwner(ferry) != RailwayRivalsGameState.NOT_OWNED)
                    queue.add(new int[]{ferry.homeHex(), length + params.getCrossingLength(ferry)});
        }
        return lengthLeft;
    }

    private boolean isBeaten(Path path, List<Path> others, boolean totalOnly) {
        for (Path other : others)
            if (other.beats(path, totalOnly)) return true;
        return false;
    }

    private void extend(Path path, int[] lengthLeft, PriorityQueue<Path> queue) {
        RailwayRivalsMap map = state.getMap();
        // no line goes on through a foreign country
        if (map.isForeign(path.hex)) return;
        for (Side side : map.sidesOf(path.hex)) {
            int to = side.other(path.hex);
            if (lengthLeft[to] == NO_WAY || path.visits(to)) continue;
            int length = path.length + 1 + (map.isHill(to) ? params.hillDelay : 0);
            boolean isFree = state.hasTrack(player, side)
                    || partner != RailwayRivalsGameState.NO_PARTNER && state.hasTrack(partner, side);
            for (int owner = 0; owner < state.getNPlayers(); owner++) {
                // there is no reason to pay a rival beside track that is free
                if (!state.hasTrack(owner, side) || isFree && getMark(owner) == 0) continue;
                extend(path, to, owner, length, isFree ? 0 : params.trackFee, path.used | getMark(owner), queue);
            }
        }
        for (Ferry ferry : map.ferries()) {
            int owner = state.getFerryOwner(ferry);
            if (ferry.homeHex() == path.hex && owner != RailwayRivalsGameState.NOT_OWNED
                    && lengthLeft[ferry.foreignHex()] != NO_WAY)
                extend(path, ferry.foreignHex(), owner, path.length + params.getCrossingLength(ferry),
                        getMark(owner) != 0 ? 0 : params.ferryFee, path.used, queue);
        }
    }

    /**
     * Adds a step to the path for which the fee is paid to the owner, if they can be paid that much.
     */
    private void extend(Path path, int to, int owner, int length, int fee, int used, PriorityQueue<Path> queue) {
        if (path.fees[owner] + fee > limits[owner]) return;
        int[] fees = path.fees.clone();
        fees[owner] += fee;
        queue.add(new Path(to, owner, length, fees, path.totalFees + fee, used, path));
    }
}
