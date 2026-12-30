package games.rummikub;

import core.AbstractPlayer;
import core.Game;
import core.actions.AbstractAction;
import core.components.Deck;
import games.GameType;
import games.rummikub.actions.EndTurn;
import games.rummikub.actions.Pass;
import games.rummikub.actions.PlayTile;
import games.rummikub.components.RummikubSet;
import games.rummikub.components.RummikubTile;
import games.rummikub.components.TileColour;
import players.simple.RandomPlayer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static games.rummikub.components.TileColour.*;
import static org.junit.Assert.*;

/**
 * Factories, arrange helpers and rule oracles for the Rummikub tests. Tiles are written as codes: a colour (K black,
 * R red, B blue, O orange) and a number, so "K1 K2 K3" is a black run; J is a joker.
 * The arrange helpers take tiles from the pool and put unwanted ones at its bottom, so all the tiles are conserved
 * (except by emptyPool).
 */
class RummikubTestUtils {

    // two tiles for each player that are in no set together, so nobody has an empty rack by accident
    private static final String[] FILLERS = {"K4 O13", "R4 K12", "B4 R13", "O4 B12"};

    private RummikubTestUtils() {
    }

    // ---- factories

    /** One game, without jokers. */
    static RummikubParameters params() {
        RummikubParameters params = new RummikubParameters();
        params.setParameterValue("nJokers", 0);
        params.setParameterValue("gamesPerRound", 1);
        return params;
    }

    /** One game, with the two jokers. */
    static RummikubParameters jokerParams() {
        RummikubParameters params = params();
        params.setParameterValue("nJokers", 2);
        return params;
    }

    /** One full round, a game for each player, without jokers. */
    static RummikubParameters roundParams() {
        RummikubParameters params = params();
        params.setParameterValue("gamesPerRound", 0);
        return params;
    }

    /** A state as dealt by the forward model. */
    static RummikubGameState dealtState(RummikubParameters params, int nPlayers, long seed) {
        params.setRandomSeed(seed);
        RummikubGameState state = new RummikubGameState(params, nPlayers);
        new RummikubForwardModel().setup(state);
        return state;
    }

    /** Player 0 to play, with an empty table and a filler rack of two tiles for each player. */
    static RummikubGameState arrangedState(RummikubParameters params, int nPlayers) {
        RummikubGameState state = dealtState(params, nPlayers, 42);
        giveFillers(state);
        return state;
    }

    static RummikubGameState arrangedState(int nPlayers) {
        return arrangedState(params(), nPlayers);
    }

    /** A factory game of RandomPlayers, as dealt. */
    static Game newGame(RummikubParameters params, int nPlayers, long seed) {
        Game game = GameType.Rummikub.createGameInstance(nPlayers, seed, params);
        game.reset(randomPlayers(nPlayers, seed));
        return game;
    }

    static List<AbstractPlayer> randomPlayers(int nPlayers, long seed) {
        return IntStream.range(0, nPlayers)
                .mapToObj(p -> (AbstractPlayer) new RandomPlayer(new Random(seed + p))).toList();
    }

    // ---- tiles

    static RummikubTile tile(TileColour colour, int number) {
        return new RummikubTile(colour, number);
    }

    static RummikubTile tile(String code) {
        if (code.equals("J")) return RummikubTile.joker();
        TileColour colour = switch (code.charAt(0)) {
            case 'K' -> BLACK;
            case 'R' -> RED;
            case 'B' -> BLUE;
            case 'O' -> ORANGE;
            default -> throw new IllegalArgumentException(code);
        };
        return tile(colour, Integer.parseInt(code.substring(1)));
    }

    /** The tiles for codes separated by spaces, in that order; "" gives none. The list is immutable. */
    static List<RummikubTile> tiles(String codes) {
        return codes.isBlank() ? List.of() : Arrays.stream(codes.split(" ")).map(RummikubTestUtils::tile).toList();
    }

    static List<RummikubTile> sorted(Collection<RummikubTile> tiles) {
        return tiles.stream().sorted().toList();
    }

    /** The sum of the numbers; a joker adds nothing. */
    static int total(Collection<RummikubTile> tiles) {
        return tiles.stream().mapToInt(t -> t.number).sum();
    }

    // ---- arranging a state

    /** Clears the racks, table and played tiles into the pool, then gives each player a filler rack; player 0 to play. */
    static void giveFillers(RummikubGameState state) {
        for (RummikubSet set : state.table)
            set.getComponents().forEach(state.pool::addToBottom);
        state.table.clear();
        moveToPool(state, state.playedTiles);
        state.racks.forEach(rack -> moveToPool(state, rack));
        for (int p = 0; p < state.getNPlayers(); p++)
            rack(state, p, FILLERS[p]);
        state.setFirstPlayer(0);
    }

    private static void moveToPool(RummikubGameState state, Deck<RummikubTile> deck) {
        List<RummikubTile> tiles = new ArrayList<>(deck.getComponents());
        deck.clear();
        tiles.forEach(state.pool::addToBottom);
    }

    private static RummikubTile takeFromPool(RummikubGameState state, RummikubTile tile) {
        assertTrue("arrangement: no " + tile + " left in the pool", state.pool.contains(tile));
        state.pool.remove(tile);
        return tile;
    }

    /** The player's rack becomes exactly these tiles. */
    static void rack(RummikubGameState state, int player, String codes) {
        moveToPool(state, state.racks.get(player));
        for (RummikubTile tile : tiles(codes))
            state.racks.get(player).addToBottom(takeFromPool(state, tile));
    }

    /** Adds a set to the table: a run, listed in ascending order, or a group. */
    static RummikubSet putOnTable(RummikubGameState state, String codes) {
        RummikubSet set = set(codes);
        set.getComponents().forEach(tile -> takeFromPool(state, tile));
        state.table.add(set);
        return set;
    }

    /** Puts these on top of the pool, the first listed on top. Call it after the other arrange helpers. */
    static void topOfPool(RummikubGameState state, String codes) {
        List<RummikubTile> wanted = new ArrayList<>(tiles(codes));
        wanted.forEach(tile -> takeFromPool(state, tile));
        Collections.reverse(wanted);
        wanted.forEach(state.pool::add);
    }

    /** Takes the pool's tiles out of the game, so not for tests that check conservation. */
    static void emptyPool(RummikubGameState state) {
        state.pool.clear();
    }

    // ---- playing

    /** Plays each tile through the forward model, checking that it is legal. */
    static void play(RummikubGameState state, RummikubForwardModel fm, String codes) {
        for (RummikubTile tile : tiles(codes))
            act(state, fm, new PlayTile(tile));
    }

    static void playAndEndTurn(RummikubGameState state, RummikubForwardModel fm, String codes) {
        play(state, fm, codes);
        act(state, fm, new EndTurn());
    }

    /**
     * Ends the current game: the winner goes out with a black run, while the others, in seat order, hold these racks
     * (if none are given, the fillers).
     */
    static void goOut(RummikubGameState state, RummikubForwardModel fm, int winner, String... otherRacks) {
        giveFillers(state);
        for (int i = 0; i < otherRacks.length; i++)
            rack(state, i < winner ? i : i + 1, otherRacks[i]);
        rack(state, winner, "K1 K2 K3");
        Arrays.fill(state.initialMeldMade, true);
        state.setTurnOwner(winner);
        playAndEndTurn(state, fm, "K1 K2 K3");
    }

    /** Ends the current game: the pool is empty, and every player passes with these racks. */
    static void everyonePasses(RummikubGameState state, RummikubForwardModel fm, String... racks) {
        giveFillers(state);
        for (int p = 0; p < racks.length; p++)
            rack(state, p, racks[p]);
        emptyPool(state);
        for (int p = 0; p < racks.length; p++)
            act(state, fm, new Pass());
    }

    /** Takes one action through the forward model, checking that it is legal. */
    static void act(RummikubGameState state, RummikubForwardModel fm, AbstractAction action) {
        List<AbstractAction> legal = fm.computeAvailableActions(state);
        assertTrue(action + " should be legal, but only " + legal + " are", legal.contains(action));
        fm.next(state, action);
    }

    /** The legal actions are playing any one of these tiles and the others listed, each offered once. */
    static void assertActions(RummikubGameState state, RummikubForwardModel fm, String playable,
                              AbstractAction... others) {
        List<AbstractAction> expected = new ArrayList<>(List.of(others));
        tiles(playable).forEach(tile -> expected.add(new PlayTile(tile)));
        List<AbstractAction> actual = fm.computeAvailableActions(state);
        assertEquals(new HashSet<>(expected), new HashSet<>(actual));
        assertEquals("an action is offered twice in " + actual, expected.size(), actual.size());
    }

    // ---- random tables

    /**
     * Up to nSets random sets from both copies of the tiles of four adjacent numbers.
     *
     * @param tilesLeft receives the other tiles of those numbers, shuffled
     */
    static List<RummikubSet> randomTable(Random rnd, int nSets, List<RummikubTile> tilesLeft) {
        int lowest = 1 + rnd.nextInt(10);
        fullSet(0).stream().filter(t -> t.number >= lowest && t.number < lowest + 4).forEach(tilesLeft::add);
        Collections.shuffle(tilesLeft, rnd);
        List<RummikubSet> table = new ArrayList<>();
        for (int attempt = 0; attempt < 100 && table.size() < nSets; attempt++) {
            String codes;
            if (rnd.nextBoolean()) {
                String colour = "" + "KRBO".charAt(rnd.nextInt(4));
                int length = 3 + rnd.nextInt(2);
                codes = IntStream.range(lowest, lowest + length).mapToObj(n -> colour + n).collect(Collectors.joining(" "));
            } else {
                int number = lowest + rnd.nextInt(4);
                codes = List.of("KRB", "KRO", "KBO", "RBO", "KRBO").get(rnd.nextInt(5)).chars()
                        .mapToObj(c -> "" + (char) c + number).collect(Collectors.joining(" "));
            }
            if (tilesLeft.containsAll(tiles(codes))) {
                tiles(codes).forEach(tilesLeft::remove);
                table.add(set(codes));
            }
        }
        return table;
    }

    /**
     * A randomTable in which jokers have taken the place of nJokers of the tiles.
     *
     * @param tilesLeft receives the other tiles, shuffled, but first those that the jokers have replaced
     */
    static List<RummikubSet> randomTableWithJokers(Random rnd, int nSets, int nJokers, List<RummikubTile> tilesLeft) {
        List<RummikubSet> table = randomTable(rnd, nSets, tilesLeft);
        for (int i = 0; i < nJokers; ) {
            int index = rnd.nextInt(table.size());
            RummikubSet set = table.get(index);
            List<RummikubTile> tiles = new ArrayList<>(set.getComponents());
            int position = rnd.nextInt(tiles.size());
            if (tiles.get(position).isJoker()) continue;
            tilesLeft.add(0, tiles.remove(position));
            tiles.add(set.isRun() ? position : tiles.size(), RummikubTile.joker());
            table.set(index, set.isRun() ? RummikubSet.run(set.runColour, set.number, tiles)
                    : RummikubSet.group(set.number, tiles));
            i++;
        }
        table.forEach(RummikubTestUtils::assertValid);
        return table;
    }

    // ---- checks

    /** The same tiles, in any order. */
    static void assertTiles(String expected, Collection<RummikubTile> actual) {
        assertEquals(sorted(tiles(expected)), sorted(actual));
    }

    /** What a game that ends with these racks adds, by player: the games won, then the points. */
    static int[][] gameOutcome(RummikubGameState state) {
        int n = state.getNPlayers();
        int[] rackPoints = state.racks.stream()
                .mapToInt(r -> r.getComponents().stream().mapToInt(t -> t.isJoker() ? 30 : t.number).sum()).toArray();
        // the lowest rack wins, which is an empty one if a player has gone out
        int lowest = Arrays.stream(rackPoints).min().orElseThrow();
        int nWinners = (int) Arrays.stream(rackPoints).filter(r -> r == lowest).count();
        // the winners share the others' differences from the lowest rack
        int differences =Arrays.stream(rackPoints).sum() - n * lowest;
        return new int[][]{
                Arrays.stream(rackPoints).map(r -> r == lowest ? 1 : 0).toArray(),
                Arrays.stream(rackPoints).map(r -> r == lowest ? differences / nWinners : lowest - r).toArray()};
    }

    static List<RummikubTile> allTiles(RummikubGameState state) {
        List<RummikubTile> all = new ArrayList<>(state.pool.getComponents());
        state.racks.forEach(rack -> all.addAll(rack.getComponents()));
        state.table.forEach(set -> all.addAll(set.getComponents()));
        all.addAll(state.playedTiles.getComponents());
        return all;
    }

    static void assertAllTilesPresent(RummikubGameState state) {
        assertEquals(sorted(fullSet(state.getParams().nJokers)), sorted(allTiles(state)));
    }

    static List<RummikubTile> fullSet(int nJokers) {
        List<RummikubTile> all = new ArrayList<>();
        for (TileColour colour : TileColour.values())
            for (int number = 1; number <= 13; number++) {
                all.add(tile(colour, number));
                all.add(tile(colour, number));
            }
        for (int i = 0; i < nJokers; i++)
            all.add(RummikubTile.joker());
        return all;
    }

    /**
     * A run if its numbered tiles are all of one colour, otherwise a group. The place of a joker gives its number, so
     * "J B4 B5" is blue 3 to 5. A group with a single numbered tile is written "group K7 J J".
     */
    static RummikubSet set(String codes) {
        boolean group = codes.startsWith("group ");
        List<RummikubTile> tiles = tiles(group ? codes.substring(6) : codes);
        List<RummikubTile> numbered = tiles.stream().filter(t -> !t.isJoker()).toList();
        RummikubTile first = numbered.get(0);
        RummikubSet set = !group && numbered.stream().allMatch(t -> t.colour == first.colour)
                ? RummikubSet.run(first.colour, first.number - tiles.indexOf(first), tiles)
                : RummikubSet.group(first.number, tiles);
        assertValid(set);
        return set;
    }

    static List<RummikubSet> sets(String... codes) {
        return Arrays.stream(codes).map(RummikubTestUtils::set).toList();
    }

    static void assertValid(RummikubSet set) {
        List<RummikubTile> tiles = set.getComponents();
        List<RummikubTile> numbered = tiles.stream().filter(t -> !t.isJoker()).toList();
        assertTrue("too few tiles: " + set, tiles.size() >= 3);
        assertFalse("only jokers: " + set, numbered.isEmpty());
        // 1 is low only: a run counts up from its lowest number, so nothing follows 13, not even a joker
        int highest = set.isRun() ? set.number + tiles.size() - 1 : set.number;
        assertTrue("numbers in " + set + " from " + set.number, set.number >= 1 && highest <= 13);
        for (int i = 0; i < tiles.size(); i++)
            if (!tiles.get(i).isJoker())
                assertEquals("number in " + set, set.isRun() ? set.number + i : set.number, tiles.get(i).number);
        if (set.isRun()) {
            assertTrue("colours in " + set, numbered.stream().allMatch(t -> t.colour == set.runColour));
        } else {
            assertTrue("too many tiles: " + set, tiles.size() <= 4);
            assertEquals("different colours in " + set, numbered.size(), numbered.stream().map(t -> t.colour).distinct().count());
            assertEquals("jokers last in " + set, numbered, tiles.subList(0, numbered.size()));
        }
    }

    /** The sets are valid and use exactly these tiles. */
    static void assertDivides(Collection<RummikubTile> tiles, List<RummikubSet> sets) {
        assertNotNull("no division found of " + tiles, sets);
        sets.forEach(RummikubTestUtils::assertValid);
        assertEquals(sorted(tiles), sorted(sets.stream().flatMap(s -> s.getComponents().stream()).toList()));
    }

    /** The sets are valid, and are these; the order of the sets, and of the tiles in a group, is free. */
    static void assertSets(List<RummikubSet> actual, String... expected) {
        assertNotNull("no division found", actual);
        actual.forEach(RummikubTestUtils::assertValid);
        assertEquals(inAnyOrder(sets(expected)), inAnyOrder(actual));
    }

    private static List<String> inAnyOrder(List<RummikubSet> sets) {
        return sets.stream().map(set -> set.isRun() ? "Run from " + set.number + " " + set.getComponents()
                : "Group " + sorted(set.getComponents())).sorted().toList();
    }
}
