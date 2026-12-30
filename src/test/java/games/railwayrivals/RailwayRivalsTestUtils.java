package games.railwayrivals;

import core.AbstractForwardModel;
import core.AbstractPlayer;
import core.CoreConstants.GameResult;
import core.Game;
import core.actions.AbstractAction;
import games.GameType;
import games.railwayrivals.actions.BuildTrack;
import games.railwayrivals.actions.BuyFerry;
import games.railwayrivals.actions.EnterRace;
import games.railwayrivals.actions.StopBuilding;
import games.railwayrivals.components.Ferry;
import games.railwayrivals.components.Route;
import games.railwayrivals.components.Run;
import games.railwayrivals.components.Side;
import games.railwayrivals.components.Town;
import players.simple.RandomPlayer;

import java.util.*;

import static org.junit.Assert.*;

/**
 * Hexes are named by their printed labels, and a build by its two hexes, as in "D3-D4". The arrange helpers write the
 * state directly, without points, payments or bonuses.
 */
final class RailwayRivalsTestUtils {

    static final String FRANCE = "data/railwayrivals/france.json";
    // the ferries of the France map, by their home ports
    static final int CHERBOURG = 0, LE_HAVRE = 1, DIEPPE = 2, BOULOGNE = 3, CALAIS = 4, DUNKERQUE = 5;

    // the 16 steps from Nottingham (42) to Oxford (66), by Leicester; D64 is a hill, so the length is 17
    static final String[] TO_OXFORD = {"D54", "D55", "D56", "D57", "D58", "D59", "D60", "D61", "D62", "D63", "D64",
            "D65", "D66", "D67", "D68", "C69", "B69"};

    private RailwayRivalsTestUtils() {
    }

    static RailwayRivalsGameState newState(int nPlayers, RailwayRivalsParameters params) {
        RailwayRivalsGameState state = new RailwayRivalsGameState(params, nPlayers);
        new RailwayRivalsForwardModel().setup(state);
        return state;
    }

    /**
     * Default parameters, changed by the given names and values in turn.
     */
    static RailwayRivalsParameters params(Object... namesAndValues) {
        RailwayRivalsParameters params = new RailwayRivalsParameters();
        params.setRandomSeed(42);
        for (int i = 0; i < namesAndValues.length; i += 2)
            params.setParameterValue((String) namesAndValues[i], namesAndValues[i + 1]);
        return params;
    }

    /**
     * A game from the factory. The seed overrides any seed on the parameters.
     */
    static Game newGame(int nPlayers, long seed, RailwayRivalsParameters params) {
        Game game = GameType.RailwayRivals.createGameInstance(nPlayers, seed, params);
        game.reset(randomPlayers(nPlayers, seed));
        return game;
    }

    static List<AbstractPlayer> randomPlayers(int nPlayers, long seed) {
        List<AbstractPlayer> players = new ArrayList<>();
        for (int p = 0; p < nPlayers; p++)
            players.add(new RandomPlayer(new Random(seed + p)));
        return players;
    }

    static RailwayRivalsGameState stateOf(Game game) {
        return (RailwayRivalsGameState) game.getGameState();
    }

    static int hex(RailwayRivalsGameState state, String label) {
        return state.getMap().hex(label);
    }

    /**
     * Gives each player from 0 a start, which can be any hex.
     */
    static void startAt(RailwayRivalsGameState state, String... labels) {
        for (int p = 0; p < labels.length; p++)
            state.startHex[p] = hex(state, labels[p]);
    }

    /**
     * Gives the player track from each hex to the next.
     */
    static void layTrack(RailwayRivalsGameState state, int player, String... labels) {
        for (int i = 1; i < labels.length; i++) {
            Side side = state.getMap().side(hex(state, labels[i - 1]), hex(state, labels[i]));
            assertNotNull("arrangement: no side between " + labels[i - 1] + " and " + labels[i], side);
            state.track[player].set(side.index());
        }
    }

    /**
     * Gives the player one piece of track into every town that has no railway, except those in these hexes.
     */
    static void serveTownsExcept(RailwayRivalsGameState state, int player, String... labels) {
        RailwayRivalsMap map = state.getMap();
        List<String> leftOut = List.of(labels);
        for (Town town : map.towns()) {
            if (leftOut.contains(map.label(town.hex())) || isReached(state, town.hex())) continue;
            // through a side that does not reach a second town
            Side side = map.sidesOf(town.hex()).stream()
                    .filter(s -> !map.isTown(s.other(town.hex()))).findFirst().orElseThrow();
            state.track[player].set(side.index());
        }
        for (String label : labels)
            assertFalse("arrangement: " + label + " has a railway", isReached(state, hex(state, label)));
    }

    /**
     * Whether any railway reaches the hex, worked out here rather than by the method under test.
     */
    static boolean isReached(RailwayRivalsGameState state, int hex) {
        for (int p = 0; p < state.getNPlayers(); p++)
            if (state.isServedBy(hex, p)) return true;
        return false;
    }

    static int countTownsNotReached(RailwayRivalsGameState state) {
        return (int) state.getMap().towns().stream().filter(t -> !isReached(state, t.hex())).count();
    }

    /**
     * Makes it the start of the player's turn in a round with this roll and first player. The players after them in the
     * round are still to act, and nobody has built yet.
     */
    static void beginTurn(RailwayRivalsGameState state, int firstPlayer, int player, int roll) {
        int n = state.getNPlayers();
        state.setFirstPlayer(firstPlayer);
        state.setTurnOwner(player);
        state.buildingRoll = roll;
        state.buildingPoints = roll;
        state.builtThisRound = false;
        state.toAct = new ArrayList<>();
        for (int p = (player + 1) % n; p != firstPlayer; p = (p + 1) % n)
            state.toAct.add(p);
    }

    /**
     * The action for a build such as "D3-D4", from the first hex to the second.
     */
    static BuildTrack build(RailwayRivalsGameState state, String fromTo) {
        String[] labels = fromTo.split("-");
        return new BuildTrack(hex(state, labels[0]), hex(state, labels[1]));
    }

    static Set<AbstractAction> stopOr(RailwayRivalsGameState state, String... builds) {
        Set<AbstractAction> set = new HashSet<>();
        set.add(new StopBuilding());
        for (String b : builds)
            set.add(build(state, b));
        assertEquals("a build is listed twice", builds.length + 1, set.size());
        return set;
    }

    /**
     * Asserts that these are the actions available to the current player, each offered once.
     */
    static void assertActions(Set<AbstractAction> expected, RailwayRivalsGameState state) {
        List<AbstractAction> actions = new RailwayRivalsForwardModel().computeAvailableActions(state);
        assertEquals(expected, new HashSet<>(actions));
        assertEquals("an action is offered twice", expected.size(), actions.size());
    }

    /**
     * Asserts that the action is available to the current player, then plays it.
     */
    static void play(AbstractForwardModel fm, RailwayRivalsGameState state, AbstractAction action) {
        List<AbstractAction> actions = fm.computeAvailableActions(state);
        assertTrue(action.getString(state) + " is not available to player " + state.getCurrentPlayer() + ", only "
                + actions.stream().map(a -> a.getString(state)).toList(), actions.contains(action));
        fm.next(state, action);
    }

    /**
     * Plays the builds in turn, all by the current player.
     */
    static void playBuilds(AbstractForwardModel fm, RailwayRivalsGameState state, String... builds) {
        int player = state.getCurrentPlayer();
        for (String b : builds) {
            assertEquals("the turn ended before " + b, player, state.getCurrentPlayer());
            play(fm, state, build(state, b));
        }
    }

    /**
     * Asserts that the Operating Stage has begun. The game may be over as well, if no race could be run.
     */
    static void assertBuildingStageOver(RailwayRivalsGameState state) {
        assertEquals(RailwayRivalsPhase.ENTER_RACE, state.getGamePhase());
    }

    static void assertBuildingStageGoesOn(RailwayRivalsGameState state) {
        assertTrue(state.isNotTerminal());
        assertEquals(RailwayRivalsPhase.BUILDING, state.getGamePhase());
    }

    static void assertGameOver(RailwayRivalsGameState state) {
        assertEquals(GameResult.GAME_END, state.getGameStatus());
        assertNull(state.getCurrentRun());
    }

    /**
     * A state for races, still in the Building Stage, which ends when player 0 plays StopBuilding. No runs are drawn, so
     * the only races are those in heldOver, unless the parameters given change that. Everyone started at Grimsby (M47),
     * or Brest (M0) in France, far from the track of these tests.
     */
    static RailwayRivalsGameState raceState(int nPlayers, Object... namesAndValues) {
        RailwayRivalsParameters params = params("nRaces", 0, "townsLeftOut", 30, "specialRaces", "");
        for (int i = 0; i < namesAndValues.length; i += 2)
            params.setParameterValue((String) namesAndValues[i], namesAndValues[i + 1]);
        return raceState(nPlayers, params);
    }

    static RailwayRivalsGameState raceState(int nPlayers, RailwayRivalsParameters params) {
        RailwayRivalsGameState state = newState(nPlayers, params);
        Arrays.fill(state.startHex, state.getMap().startHexes(0).get(0));
        return state;
    }

    /**
     * Ends the Building Stage of a raceState, so that the next race is chosen.
     */
    static void endBuilding(AbstractForwardModel fm, RailwayRivalsGameState state) {
        assertBuildingStageGoesOn(state);
        play(fm, state, new StopBuilding());
        assertBuildingStageOver(state);
    }

    /**
     * Ends the Building Stage of a raceState, with this run as the next race.
     */
    static void startRace(AbstractForwardModel fm, RailwayRivalsGameState state, int from, int to) {
        state.heldOver.add(0, new Run(from, to));
        endBuilding(fm, state);
        assertEquals(new Run(from, to), state.getCurrentRun());
    }

    /**
     * The current player enters the race with the only route they have.
     */
    static void enter(AbstractForwardModel fm, RailwayRivalsGameState state) {
        List<AbstractAction> entries = fm.computeAvailableActions(state).stream().filter(a -> a instanceof EnterRace).toList();
        assertEquals("routes of player " + state.getCurrentPlayer(), 1, entries.size());
        fm.next(state, entries.get(0));
    }

    /**
     * Everyone still to declare enters the race with the only route they have.
     */
    static void everyoneEnters(AbstractForwardModel fm, RailwayRivalsGameState state) {
        int nDeclaring = 1 + state.getToAct().size();
        for (int i = 0; i < nDeclaring; i++)
            enter(fm, state);
    }

    /**
     * A route through the hexes, given as labels with spaces between them, on the track of these owners.
     */
    static Route route(RailwayRivalsGameState state, String labels, Integer... owners) {
        return new Route(Arrays.stream(labels.split(" ")).map(l -> hex(state, l)).toList(), List.of(owners));
    }

    /**
     * The owners of the steps of a route, as pairs of a player and the number of steps they own.
     */
    static Integer[] owners(int... playersAndSteps) {
        List<Integer> owners = new ArrayList<>();
        for (int i = 0; i < playersAndSteps.length; i += 2)
            owners.addAll(Collections.nCopies(playersAndSteps[i + 1], playersAndSteps[i]));
        return owners.toArray(new Integer[0]);
    }

    /**
     * Gives the player track on the line to Oxford between these two indices of TO_OXFORD.
     */
    static void layToOxford(RailwayRivalsGameState state, int player, int from, int to) {
        layTrack(state, player, Arrays.copyOfRange(TO_OXFORD, from, to + 1));
    }

    /**
     * The route by the line to Oxford, with the first steps on the track of player 0, the next on that of player 1, etc.
     */
    static Route toOxford(RailwayRivalsGameState state, int... stepsOfEachPlayer) {
        int[] playersAndSteps = new int[2 * stepsOfEachPlayer.length];
        for (int p = 0; p < stepsOfEachPlayer.length; p++) {
            playersAndSteps[2 * p] = p;
            playersAndSteps[2 * p + 1] = stepsOfEachPlayer[p];
        }
        return route(state, String.join(" ", TO_OXFORD), owners(playersAndSteps));
    }

    /**
     * Asserts that the first of these players is to declare, and the others after them.
     */
    static void assertDeclarers(RailwayRivalsGameState state, int current, Integer... others) {
        assertTrue(state.isNotTerminal());
        assertEquals(RailwayRivalsPhase.ENTER_RACE, state.getGamePhase());
        assertEquals("current player", current, state.getCurrentPlayer());
        assertEquals("players still to declare", List.of(others), state.getToAct());
    }

    /**
     * Everyone still to build in this round stops at once.
     */
    static void everyoneStops(AbstractForwardModel fm, RailwayRivalsGameState state) {
        int nBuilding = 1 + state.getToAct().size();
        for (int i = 0; i < nBuilding; i++)
            play(fm, state, new StopBuilding());
    }

    static Set<AbstractAction> ferriesForSale(RailwayRivalsGameState state) {
        Set<AbstractAction> set = new HashSet<>();
        for (Ferry ferry : state.getMap().ferries())
            if (state.ferryOwner[ferry.index()] == -1 && state.isServedBy(ferry.homeHex(), state.getCurrentPlayer()))
                set.add(new BuyFerry(ferry.index()));
        return set;
    }

    /**
     * The cost of a build, worked out here rather than by the method under test.
     */
    static int costOf(RailwayRivalsGameState state, BuildTrack b) {
        RailwayRivalsMap map = state.getMap();
        Side side = map.side(b.from, b.to);
        if (map.label(side.a()).equals("A9") && map.label(side.b()).equals("B8")) return 5;
        return 1 + (map.isHill(b.from) ? 2 : 0) + (map.isHill(b.to) ? 2 : 0) + (side.river() ? 2 : 0);
    }

    /**
     * What the bank pays for a build.
     */
    static int bonusFor(RailwayRivalsGameState state, BuildTrack b) {
        return state.getMap().isTown(b.to) && !isReached(state, b.to) ? 6 : 0;
    }

    /**
     * Marks every number of a special destination as used, except these.
     */
    static void leaveSpecials(RailwayRivalsGameState state, Integer... free) {
        for (int number = 1; number <= 6; number++)
            state.numbersUsed.set(number, !List.of(free).contains(number));
    }

    /**
     * Marks every town number as used, except these.
     */
    static void leaveNumbers(RailwayRivalsGameState state, Integer... free) {
        for (Town town : state.getMap().towns())
            for (int number : town.numbers())
                state.numbersUsed.set(number, !List.of(free).contains(number));
    }
}
