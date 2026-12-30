package games.railwayrivals;

import core.AbstractForwardModel;
import core.CoreConstants.GameResult;
import core.Game;
import core.actions.AbstractAction;
import games.railwayrivals.actions.AcceptJointRun;
import games.railwayrivals.actions.BuildTrack;
import games.railwayrivals.actions.BuyFerry;
import games.railwayrivals.actions.ChooseStart;
import games.railwayrivals.actions.EnterRace;
import games.railwayrivals.actions.OfferExchange;
import games.railwayrivals.actions.OfferJointRun;
import games.railwayrivals.actions.RefuseOffer;
import games.railwayrivals.actions.StayOut;
import games.railwayrivals.actions.StopBuilding;
import games.railwayrivals.components.Ferry;
import games.railwayrivals.components.Route;
import games.railwayrivals.components.Run;
import games.railwayrivals.components.Side;
import games.railwayrivals.components.Town;
import org.junit.Test;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static games.railwayrivals.RailwayRivalsTestUtils.*;
import static org.junit.Assert.*;

/**
 * Whole games, one with chosen actions and the others played at random.
 */
public class RailwayRivalsRacingFlowTest {

    @Test
    public void gameWithRacesExtraBuildingAndASpecialRun() {
        // every roll is a 5, and the stage ends when 5 towns have a railway
        Game game = newGame(3, 21, params("averageDie", "5", "townsLeftOut", 25, "nRaces", 1, "specialRaces", "1"));
        RailwayRivalsGameState state = stateOf(game);
        AbstractForwardModel fm = game.getForwardModel();

        // Round 1. Player 0 goes from Preston to Bolton, for a bonus of 6
        play(fm, state, new ChooseStart(hex(state, "D3")));
        playBuilds(fm, state, "D3-D4", "D4-D5", "D5-D6", "D6-E7", "E7-F6");
        // Player 1 goes from Preston to Burnley, for a bonus of 6, and pays 1 to player 0 for the junction in D4
        play(fm, state, new ChooseStart(hex(state, "D3")));
        playBuilds(fm, state, "D3-E4", "E4-F3", "F3-G4", "G4-H3", "E4-D4");
        play(fm, state, new ChooseStart(hex(state, "M47")));
        playBuilds(fm, state, "M47-L47");
        play(fm, state, new StopBuilding());
        assertArrayEquals(new int[]{27, 25, 20}, state.money);

        // Round 2. Player 0 goes on to Manchester, the fifth town, for a bonus of 6
        play(fm, state, new StopBuilding());
        play(fm, state, new StopBuilding());
        playBuilds(fm, state, "F6-G7");
        // The first races are to be Burnley to Preston and Preston to Manchester. Bolton to Liverpool is not joined yet, and
        // Preston to Grimsby never will be.
        Run prestonToGrimsby = new Run(31, 11);
        state.heldOver.addAll(List.of(new Run(23, 31), prestonToGrimsby, new Run(24, 34), new Run(31, 25)));
        assertBuildingStageGoesOn(state);
        playBuilds(fm, state, "G7-H7");
        assertBuildingStageOver(state);
        assertArrayEquals(new int[]{33, 25, 20}, state.money);

        // Burnley to Preston: player 1 has 4 steps, and player 0 has 5, the first 4 on the track of player 1
        assertRace(state, new Run(23, 31), 1, 0, 1);
        play(fm, state, new EnterRace(route(state, "H3 G4 F3 E4 D4 D3", 1, 1, 1, 1, 0)));
        play(fm, state, new EnterRace(route(state, "H3 G4 F3 E4 D3", 1, 1, 1, 1)));
        assertArrayEquals(new int[]{39, 49, 20}, state.money);          // 33 - 4 + 10, 25 + 4 + 20

        // Preston to Manchester: 7 steps for player 0, who is alone
        assertRace(state, new Run(31, 25), 2, 1, 0);
        play(fm, state, new StayOut());
        play(fm, state, new EnterRace(route(state, "D3 D4 D5 D6 E7 F6 G7 H7", 0, 0, 0, 0, 0, 0, 0)));
        assertArrayEquals(new int[]{59, 49, 20}, state.money);

        // Extra building after two races, the poorest first
        assertExtraBuilding(state, 2, 1, 0);
        playBuilds(fm, state, "L47-K47");
        play(fm, state, new StopBuilding());
        assertArrayEquals(new int[]{59, 49, 19}, state.money);
        // player 1 pays 1 for the build, and 5 to player 0 for the junction in D5 and going beside their track
        playBuilds(fm, state, "D4-D5");
        play(fm, state, new StopBuilding());
        assertArrayEquals(new int[]{64, 43, 19}, state.money);
        // player 0 is the first to Liverpool, and leaves 7 points
        playBuilds(fm, state, "E7-D7", "D7-C8", "C8-B8");
        assertEquals(7, state.getBuildingPoints());
        assertArrayEquals(new int[]{67, 43, 19}, state.money);          // 64 - 3 + 6
        // the draw is to be special, and can only be from Manchester to any seaport
        leaveNumbers(state, 26);
        leaveSpecials(state, 6);
        play(fm, state, new StopBuilding());

        // Bolton to Liverpool, now that it is joined. Only player 0 has a route
        assertRace(state, new Run(24, 34), 3, 0);
        assertEquals(0, state.getRunsDrawn());
        play(fm, state, new EnterRace(route(state, "F6 E7 D7 C8 B8", 0, 0, 0, 0)));
        assertArrayEquals(new int[]{87, 43, 19}, state.money);

        // Manchester to any seaport. For player 0 Liverpool is nearer than Preston. Player 1 has track only on the way to
        // Preston: 7 steps for 6, or 8 for 5.
        assertRace(state, new Run(26, 6), 4, 0, 1);
        assertEquals(1, state.getRunsDrawn());
        assertEquals(List.of(prestonToGrimsby), state.getHeldOver());
        assertActions(Set.of(new EnterRace(route(state, "H7 G7 F6 E7 D7 C8 B8", 0, 0, 0, 0, 0, 0)), new StayOut()), state);
        enter(fm, state);
        EnterRace cheaper = new EnterRace(route(state, "H7 G7 F6 E7 D6 D5 D4 E4 D3", 0, 0, 0, 0, 0, 1, 1, 1));
        assertActions(Set.of(new EnterRace(route(state, "H7 G7 F6 E7 D6 D5 D4 D3", 0, 0, 0, 0, 0, 1, 0)), cheaper,
                new StayOut()), state);
        play(fm, state, cheaper);
        // both finish in the second turn, 4 and 2 past the post
        assertArrayEquals(new int[]{112, 48, 19}, state.money);         // 87 + 5 + 20, 43 - 5 + 10

        // Preston to Grimsby could still be joined, so there is building once more
        assertExtraBuilding(state, 2, 1, 0);
        everyoneStops(fm, state);
        assertGameOver(state);
        assertArrayEquals(new int[]{112, 48, 19}, state.money);
        assertArrayEquals(new GameResult[]{GameResult.WIN_GAME, GameResult.LOSE_GAME, GameResult.LOSE_GAME},
                state.getPlayerResults());
    }

    private static void assertRace(RailwayRivalsGameState state, Run run, int racesRun, Integer... declarers) {
        assertEquals(RailwayRivalsPhase.ENTER_RACE, state.getGamePhase());
        assertEquals(run, state.getCurrentRun());
        assertEquals(racesRun, state.getRacesRun());
        assertOrder(state, List.of(declarers));
    }

    private static void assertExtraBuilding(RailwayRivalsGameState state, Integer... builders) {
        assertEquals(RailwayRivalsPhase.EXTRA_BUILDING, state.getGamePhase());
        assertNull(state.getCurrentRun());
        assertEquals(10, state.getBuildingPoints());
        assertOrder(state, List.of(builders));
    }

    /**
     * Checks that these players are to act in a round that has just begun.
     */
    private static void assertOrder(RailwayRivalsGameState state, List<Integer> order) {
        List<Integer> players = new ArrayList<>(List.of(state.getCurrentPlayer()));
        players.addAll(state.getToAct());
        assertEquals(order, players);
        assertEquals(state.getCurrentPlayer(), state.getFirstPlayer());
    }

    @Test(timeout = 30000)
    public void randomGameRunsToItsEnd() {
        // these random players are still far from 27 towns after 50 rounds
        for (int nPlayers : new int[]{3, 6})
            playToTheEnd(newGame(nPlayers, 200 + nPlayers, params()), 200 + nPlayers);
    }

    @Test(timeout = 30000)
    public void randomGameInFranceRunsToItsEnd() {
        playToTheEnd(newGame(3, 223, params("mapFile", FRANCE)), 223);
        playToTheEnd(newGame(5, 225, params("mapFile", FRANCE, "startOption", 1)), 225);
    }

    @Test(timeout = 30000)
    public void racesBetweenAllTheTownsAreAccountedFor() {
        Tally tally = playWithEveryTownJoined("data/railwayrivals/uk.json", 3, 6);
        assertTrue("nobody entered a race", tally.entered > 0);
        assertTrue("no race was to a special destination", tally.special > 0);
        assertTrue("there was no extra building", tally.extraBuildings > 0);
        assertOffersOfEachKind(tally);
    }

    @Test(timeout = 30000)
    public void racesInFranceWithForeignCountriesAndFerriesAreAccountedFor() {
        Tally tally = playWithEveryTownJoined(FRANCE, 3, 5);
        assertTrue("nobody entered a race", tally.entered > 0);
        assertTrue("there was no extra building", tally.extraBuildings > 0);
        assertTrue("no ferry was bought", tally.ferriesBought > 0);
        assertTrue("no route used a ferry", tally.byFerry > 0);
        assertTrue("no route ended across a border", tally.overTheBorder > 0);
        assertOffersOfEachKind(tally);
    }

    private static void assertOffersOfEachKind(Tally tally) {
        assertTrue("there was no exchange of running powers", tally.exchanges > 0);
        assertTrue("there was no joint run", tally.jointRuns > 0);
        assertTrue("no offer was refused", tally.refusals > 0);
    }

    /**
     * Plays games at random, one for each number of players, where the lines between the towns, and to the border of each
     * country, are built at the start.
     */
    private static Tally playWithEveryTownJoined(String mapFile, int fewestPlayers, int mostPlayers) {
        Tally total = new Tally();
        for (int nPlayers = fewestPlayers; nPlayers <= mostPlayers; nPlayers++) {
            Game game = newGame(nPlayers, 210 + nPlayers, params("mapFile", mapFile, "townsLeftOut", 30));
            RailwayRivalsGameState state = stateOf(game);
            // the lines between one town and the next in the list belong to each player in turn
            List<Town> towns = state.getMap().towns();
            for (int i = 1; i < towns.size(); i++)
                layShortestLine(state, i % nPlayers, towns.get(i - 1).hex(), towns.get(i).hex());
            Arrays.fill(state.startHex, state.getMap().startHexes(0).get(0));
            if (mapFile.equals(FRANCE)) {
                // Dunkerque to Belgium, Strasbourg to Germany, Mulhouse to Switzerland, Nice to Italy, Lourdes to Spain
                String[][] lines = {{"B17", "B18"}, {"M31", "M32"}, {"P30", "R30"}, {"AI31", "AI32"}, {"AL10", "AN13"}};
                for (int i = 0; i < lines.length; i++)
                    layShortestLine(state, i % nPlayers, hex(state, lines[i][0]), hex(state, lines[i][1]));
                // two of the ferries to England are owned, and the others are for sale
                state.ferryOwner[LE_HAVRE] = 0;
                state.ferryOwner[DUNKERQUE] = 1;
            }
            total.add(playToTheEnd(game, 210 + nPlayers));
        }
        return total;
    }

    private static void layShortestLine(RailwayRivalsGameState state, int player, int from, int to) {
        // a search from the far end, so that each hex leads on towards it
        Map<Integer, Side> next = new HashMap<>();
        Deque<Integer> queue = new ArrayDeque<>(List.of(to));
        while (!next.containsKey(from)) {
            int hex = queue.remove();
            for (Side side : state.getMap().sidesOf(hex)) {
                int other = side.other(hex);
                // no line goes through a foreign hex, though it may end in one
                if (other == to || next.containsKey(other) || state.getMap().isForeign(other)) continue;
                next.put(other, side);
                queue.add(other);
            }
        }
        for (int hex = from; hex != to; hex = next.get(hex).other(hex))
            state.track[player].set(next.get(hex).index());
    }

    /**
     * The races that anyone entered, the races to a special destination, the times there was extra building, the ferries
     * bought, the routes offered that used a ferry or that ended across a border by land, and the offers that were accepted
     * (of each kind) or refused.
     */
    private static class Tally {
        int entered, special, extraBuildings, ferriesBought, byFerry, overTheBorder, exchanges, jointRuns, refusals;

        void add(Tally other) {
            entered += other.entered;
            special += other.special;
            extraBuildings += other.extraBuildings;
            ferriesBought += other.ferriesBought;
            byFerry += other.byFerry;
            overTheBorder += other.overTheBorder;
            exchanges += other.exchanges;
            jointRuns += other.jointRuns;
            refusals += other.refusals;
        }
    }

    /**
     * Plays random actions until the game ends, checking each race, each extra building and the money they move.
     */
    private static Tally playToTheEnd(Game game, long seed) {
        RailwayRivalsGameState state = stateOf(game);
        AbstractForwardModel fm = game.getForwardModel();
        Random rnd = new Random(seed);
        int nPlayers = state.getNPlayers();
        int races = 0, steps = 0;
        Tally tally = new Tally();
        // those still to build in the extra building, with the current player first
        List<Integer> builders = new ArrayList<>();
        Set<Run> runs = new HashSet<>();
        Set<Integer> numbers = new HashSet<>();
        Declaring race = null;
        while (state.isNotTerminal()) {
            assertTrue("the game did not end within 20000 actions", steps++ < 20000);
            assertDrawsUseNumbers(state);
            List<AbstractAction> actions = fm.computeAvailableActions(state);
            AbstractAction action = actions.get(rnd.nextInt(actions.size()));
            boolean building = state.getGamePhase() != RailwayRivalsPhase.ENTER_RACE
                    && state.getStartHex(state.getCurrentPlayer()) != RailwayRivalsGameState.NOT_STARTED;
            assertEquals(building ? ferriesForSale(state) : Set.of(),
                    actions.stream().filter(a -> a instanceof BuyFerry).collect(Collectors.toSet()));
            if (action instanceof BuyFerry) tally.ferriesBought++;
            if (action instanceof BuildTrack b) assertFalse("built from abroad", state.getMap().isForeign(b.from));
            if (state.getGamePhase() == RailwayRivalsPhase.BUILDING) {
                assertTrue("more than 50 rounds of building", state.getRoundCounter() < 50);
                fm.next(state, action);
                continue;
            }
            assertArrayEquals(new int[nPlayers], state.savedPoints);

            if (state.getGamePhase() == RailwayRivalsPhase.EXTRA_BUILDING) {
                if (builders.isEmpty()) {
                    tally.extraBuildings++;
                    assertEquals(2 * tally.extraBuildings, state.getRacesRun());
                    assertTrue(state.getRunsDrawn() < 21 || !state.getHeldOver().isEmpty());
                    for (int p = 0; p < nPlayers; p++)
                        builders.add(p);
                    // a stable sort, so equal players stay in seat order
                    builders.sort(Comparator.comparing(p -> state.money[p]));
                    assertOrder(state, builders);
                    assertEquals(10, state.getBuildingPoints());
                }
                buildInTurn(fm, state, action, builders);
                continue;
            }

            if (state.getRacesRun() > races) {
                races = state.getRacesRun();
                // of the races before this one, every second was followed by building
                assertEquals((races - 1) / 2, tally.extraBuildings);
                assertTrue(builders.isEmpty());
                race = new Declaring(state);
                if (state.getCurrentRun().to() <= 6) tally.special++;
                // no number is ever used for a second run
                List<Run> inPlay = new ArrayList<>(state.getHeldOver());
                inPlay.add(state.getCurrentRun());
                for (Run run : inPlay)
                    if (runs.add(run)) {
                        assertTrue(run + " uses a number again", numbers.add(run.from()) && numbers.add(run.to()));
                        assertTrue(state.isNumberUsed(run.from()) && state.isNumberUsed(run.to()));
                        assertTrue(run + " is not from a town", state.getMap().isTown(state.getMap().destinationHexes(run.from()).get(0))
                                && run.from() > 6);
                    }
                assertTrue(state.getRacesRun() + state.getHeldOver().size() <= state.getRunsDrawn());
            }

            race.play(fm, state, actions, action, tally);
        }
        assertGameOver(state);
        assertDrawsUseNumbers(state);
        assertTrue("the game ended before everyone had built", builders.isEmpty());
        assertEquals(21, state.getRunsDrawn());
        int most = Arrays.stream(state.money).max().orElseThrow();
        long nWinners = Arrays.stream(state.money).filter(m -> m == most).count();
        for (int p = 0; p < nPlayers; p++)
            assertEquals(state.money[p] < most ? GameResult.LOSE_GAME
                    : nWinners > 1 ? GameResult.DRAW_GAME : GameResult.WIN_GAME, state.getPlayerResults()[p]);
        return tally;
    }

    /**
     * Checks the numbers used against the runs drawn so far, of which the 4th, 7th, 11th, 14th, 18th and 21st are special.
     */
    private static void assertDrawsUseNumbers(RailwayRivalsGameState state) {
        int drawn = state.getRunsDrawn();
        int nSpecial = (int) Stream.of(4, 7, 11, 14, 18, 21).filter(k -> k <= drawn).count();
        int specialsUsed = state.numbersUsed.get(0, 7).cardinality();
        int townsUsed = state.numbersUsed.cardinality() - specialsUsed;
        if (drawn <= 11) {
            // there are always numbers for these: no town is too near more than 3 of the special destinations
            assertEquals(nSpecial, specialsUsed);
            assertEquals(2 * (drawn - nSpecial) + nSpecial, townsUsed);
        } else {
            assertTrue(specialsUsed >= 3 && specialsUsed <= nSpecial);
            assertTrue(townsUsed <= 2 * (drawn - nSpecial) + nSpecial);
        }
    }

    /**
     * Plays an action of the extra building, checking the points, the money and whose turn is next.
     *
     * @param builders those still to build with the current player first, who is removed when their turn ends
     */
    private static void buildInTurn(AbstractForwardModel fm, RailwayRivalsGameState state, AbstractAction action, List<Integer> builders) {
        int player = state.getCurrentPlayer(), racesRun = state.getRacesRun(), points = state.getBuildingPoints();
        assertEquals((int) builders.get(0), player);
        int[] money = state.money.clone();
        // a ferry costs money but no points
        int cost = 0, bonus = 0, ferryCost = action instanceof BuyFerry ? 6 : 0;
        if (action instanceof BuildTrack b) {
            cost = costOf(state, b);
            bonus = bonusFor(state, b);
        }
        assertTrue("a build costs more than the points left", cost <= points);
        fm.next(state, action);

        // the cost goes to the bank, which pays only the bonus, and the rivals keep what the builder pays them
        assertEquals(Arrays.stream(money).sum() - cost - ferryCost + bonus, Arrays.stream(state.money).sum());
        for (int p = 0; p < money.length; p++)
            if (p != player) assertTrue(state.money[p] >= money[p]);
        boolean sameTurn = state.isNotTerminal() && state.getGamePhase() == RailwayRivalsPhase.EXTRA_BUILDING
                && state.getRacesRun() == racesRun && state.getCurrentPlayer() == player;
        if (sameTurn) {
            assertFalse(action instanceof StopBuilding);
            assertEquals(points - cost, state.getBuildingPoints());
            return;
        }
        builders.remove(0);
        if (!builders.isEmpty()) {
            assertEquals(RailwayRivalsPhase.EXTRA_BUILDING, state.getGamePhase());
            assertEquals((int) builders.get(0), state.getCurrentPlayer());
            assertEquals(10, state.getBuildingPoints());
        }
    }

    /**
     * Follows the players as they declare for one race, and checks each action offered and what it does.
     */
    private static class Declaring {
        // the players still to have a turn, richest first and then by seat, and those of them who were asked at the start
        final List<Integer> waiting = new ArrayList<>();
        final Set<Integer> asked = new HashSet<>();
        final Set<Integer> declared = new HashSet<>(), refused = new HashSet<>();
        final Route[] entries;
        final int[] partners;
        // whose turn it is, also while another player replies to the offer they have made
        int declarer = -1;
        AbstractAction offer;

        Declaring(RailwayRivalsGameState state) {
            int nPlayers = state.getNPlayers();
            entries = new Route[nPlayers];
            partners = new int[nPlayers];
            Arrays.fill(partners, -1);
            assertCleared(state);
            for (int p = 0; p < nPlayers; p++)
                waiting.add(p);
            // offers are made to players in toAct, which the first to declare has left
            RailwayRivalsGameState before = (RailwayRivalsGameState) state.copy();
            before.toAct = new ArrayList<>(waiting);
            for (int p : waiting)
                if (hasAnyChoice(before, p)) asked.add(p);
            // a stable sort, so equal players stay in seat order
            waiting.sort(Comparator.comparing(p -> -state.money[p]));
            assertOrder(state, waiting.stream().filter(asked::contains).toList());
        }

        static boolean hasAnyChoice(RailwayRivalsGameState state, int player) {
            return !state.getRouteOptions(player).isEmpty() || !state.getExchangeOffers(player).isEmpty()
                    || !state.getJointRunOffers(player).isEmpty();
        }

        static void assertCleared(RailwayRivalsGameState state) {
            assertTrue(Arrays.stream(state.entries).allMatch(Objects::isNull));
            assertTrue(Arrays.stream(state.partners).allMatch(partner -> partner == -1));
            assertTrue(state.refusals.isEmpty());
        }

        void play(AbstractForwardModel fm, RailwayRivalsGameState state, List<AbstractAction> actions, AbstractAction action, Tally tally) {
            int player = state.getCurrentPlayer(), races = state.getRacesRun();
            if (offer == null)
                assertChoices(state, player, actions, tally);
            else
                assertReplies(state, player, actions);
            Set<Integer> haveARoute = new HashSet<>(waiting);
            haveARoute.removeIf(p -> state.getRouteOptions(p).isEmpty() || !asked.contains(p));
            int[] money = state.money.clone();
            fm.next(state, action);

            int next = -1;
            if (action instanceof OfferExchange || action instanceof OfferJointRun) {
                offer = action;
                next = action instanceof OfferExchange o ? o.partner : ((OfferJointRun) action).partner;
                assertEquals(state, state.copy());
                assertEquals(state.hashCode(), state.copy().hashCode());
            } else if (action instanceof RefuseOffer) {
                offer = null;
                refused.add(player);
                next = declarer;
                tally.refusals++;
            } else {
                if (action instanceof AcceptJointRun accept) {
                    entries[declarer] = accept.route;
                    partners[declarer] = player;
                    partners[player] = declarer;
                    tally.jointRuns++;
                } else if (action instanceof EnterRace enter) {
                    entries[player] = enter.route;
                    if (offer != null) {
                        entries[declarer] = ((OfferExchange) offer).route;
                        tally.exchanges++;
                    }
                }
                offer = null;
                declared.addAll(List.of(player, declarer));
                waiting.removeAll(declared);
                refused.clear();
                declarer = -1;
                assertPayments(state);
            }

            boolean raceOver = !state.isNotTerminal() || state.getGamePhase() != RailwayRivalsPhase.ENTER_RACE || state.getRacesRun() > races;
            if (!raceOver) {
                assertArrayEquals(money, state.money);
                if (next != -1) assertEquals(next, state.getCurrentPlayer());
                else assertTrue(refused.isEmpty() && state.refusals.isEmpty());
                if (offer == null) {
                    assertArrayEquals(entries, state.entries);
                    assertArrayEquals(partners, state.partners);
                }
                return;
            }
            assertEquals("the race was run before the reply, or the end of a turn", -1, next);
            haveARoute.removeAll(declared);
            assertEquals("players with a route were not asked", Set.of(), haveARoute);
            assertCleared(state);
            // payments go from one player to another, so only the prizes add to the total, and a joint train wins one
            int nTrains = (int) Arrays.stream(entries).filter(Objects::nonNull).count();
            int prizes = nTrains == 0 ? 0 : nTrains == 1 ? 20 : 30;
            assertEquals(Arrays.stream(money).sum() + prizes, Arrays.stream(state.money).sum());
            if (nTrains > 0) tally.entered++;
        }

        void assertChoices(RailwayRivalsGameState state, int player, List<AbstractAction> actions, Tally tally) {
            if (player != declarer) {
                // those before them have been passed over
                while (waiting.get(0) != player) {
                    int passedOver = waiting.remove(0);
                    assertTrue(!asked.contains(passedOver) || !hasAnyChoice(state, passedOver));
                }
                declarer = player;
                assertTrue(hasAnyChoice(state, player));
            }
            assertFalse(declared.contains(player));
            Set<AbstractAction> expected = new HashSet<>(Set.of(new StayOut()));
            int[] limits = limits(state, player);
            for (Route route : state.getRouteOptions(player)) {
                assertRouteIsLegal(state, route, Set.of(player), limits);
                int last = route.hexes().size() - 1;
                if (state.getMap().ferry(route.hexes().get(last - 1), route.hexes().get(last)) != null) tally.byFerry++;
                else if (state.getMap().isForeign(route.hexes().get(last))) tally.overTheBorder++;
                expected.add(new EnterRace(route));
            }
            for (OfferExchange exchange : state.getExchangeOffers(player)) {
                assertCanBeAsked(player, exchange.partner);
                int[] higher = limits.clone();
                higher[exchange.partner] = Integer.MAX_VALUE;
                assertRouteIsLegal(state, exchange.route, Set.of(player), higher);
                assertTrue("no agreement is needed", feesTo(state, exchange.route, exchange.partner) > limits[exchange.partner]);
                expected.add(exchange);
            }
            int[] ten = new int[entries.length];
            Arrays.fill(ten, 10);
            for (OfferJointRun joint : state.getJointRunOffers(player)) {
                assertCanBeAsked(player, joint.partner);
                assertRouteIsLegal(state, joint.route, Set.of(player, joint.partner), ten);
                for (Route own : state.getRouteOptions(player)) {
                    boolean beaten = state.getParams().getRaceLength(own) <= state.getParams().getRaceLength(joint.route);
                    for (int p = 0; p < entries.length; p++)
                        if (p != player) beaten &= feesTo(state, own, p) <= (p == joint.partner ? 0 : feesTo(state, joint.route, p));
                    assertFalse("a route of the player's own is as good", beaten);
                }
                expected.add(joint);
            }
            assertEquals(expected, new HashSet<>(actions));
            assertEquals("an action is offered twice", expected.size(), actions.size());
        }

        void assertCanBeAsked(int player, int partner) {
            assertTrue(partner != player && !declared.contains(partner) && !refused.contains(partner));
        }

        void assertReplies(RailwayRivalsGameState state, int player, List<AbstractAction> actions) {
            Set<AbstractAction> replies = new HashSet<>(actions);
            assertEquals("an action is offered twice", replies.size(), actions.size());
            assertTrue(replies.remove(new RefuseOffer(declarer)));
            if (offer instanceof OfferJointRun joint) {
                assertEquals(Set.of(new AcceptJointRun(joint.route, declarer)), replies);
                return;
            }
            int paid = feesTo(state, ((OfferExchange) offer).route, player);
            int[] limits = limits(state, player);
            // what the partner can pay back is checked below
            limits[declarer] = Integer.MAX_VALUE;
            assertFalse("the partner has no route that pays enough", replies.isEmpty());
            for (AbstractAction reply : replies) {
                Route route = ((EnterRace) reply).route;
                assertRouteIsLegal(state, route, Set.of(player), limits);
                assertTrue(Math.abs(paid - feesTo(state, route, declarer)) <= 10);
            }
        }

        /**
         * The most the player can pay each rival.
         */
        int[] limits(RailwayRivalsGameState state, int player) {
            int[] limits = new int[entries.length];
            // what the player is paid by a rival who has entered alone is added to the 10
            for (int p = 0; p < limits.length; p++)
                limits[p] = 10 + (entries[p] != null && partners[p] == -1 ? feesTo(state, entries[p], player) : 0);
            return limits;
        }

        /**
         * Checks that no two trains have a net payment of more than 10 between them.
         */
        void assertPayments(RailwayRivalsGameState state) {
            for (int p = 0; p < entries.length; p++)
                for (int rival = 0; rival < entries.length; rival++) {
                    if (entries[p] == null || p == rival || partners[p] == rival) continue;
                    int back = partners[p] == -1 && partners[rival] == -1 && entries[rival] != null ? feesTo(state, entries[rival], p) : 0;
                    assertTrue(feesTo(state, entries[p], rival) - back <= 10);
                }
        }
    }

    /**
     * What a train on the route pays for the track and the ferry of the player, if they do not run it.
     */
    private static int feesTo(RailwayRivalsGameState state, Route route, int player) {
        int last = route.owners().size() - 1;
        boolean byFerry = state.getMap().ferry(route.hexes().get(last), route.hexes().get(last + 1)) != null;
        // a ferry is 5, where a step of track is 1
        return Collections.frequency(route.owners(), player) + (byFerry && route.owners().get(last) == player ? 4 : 0);
    }

    /**
     * @param runners the player, or the two of them, whose train it is
     * @param limits  the most that can be paid to each rival
     */
    private static void assertRouteIsLegal(RailwayRivalsGameState state, Route route, Set<Integer> runners, int[] limits) {
        RailwayRivalsMap map = state.getMap();
        List<Integer> hexes = route.hexes(), owners = route.owners();
        Run run = state.getCurrentRun();
        assertEquals(map.destinationHexes(run.from()).get(0), hexes.get(0));
        assertTrue(map.destinationHexes(run.to()).contains(hexes.get(hexes.size() - 1)));
        assertEquals("a hex is visited twice", hexes.size(), new HashSet<>(hexes).size());
        int nSteps = owners.size();
        // a ferry can only be the last step, and is no track, so what follows is about the steps before it
        Ferry ferry = map.ferry(hexes.get(nSteps - 1), hexes.get(nSteps));
        if (ferry != null) {
            assertNotEquals(-1, state.ferryOwner[ferry.index()]);
            assertEquals(state.ferryOwner[ferry.index()], (int) owners.get(nSteps - 1));
            owners = owners.subList(0, nSteps - 1);
        }
        assertTrue("a run is at least 3 steps", owners.size() + (ferry == null ? 0 : ferry.length()) >= 3);
        for (int i = 1; i < nSteps; i++)
            assertFalse("a route goes through a foreign hex", map.isForeign(hexes.get(i)));
        for (int i = 0; i < owners.size(); i++) {
            Side side = map.side(hexes.get(i), hexes.get(i + 1));
            assertTrue(state.hasTrack(owners.get(i), side));
            assertTrue(runners.contains(owners.get(i)) || runners.stream().noneMatch(p -> state.hasTrack(p, side)));
        }
        // once track of every runner has been used, the route ends at the first hex of the destination that it comes to
        int firstWithAll = 0;
        for (int p : runners) {
            assertTrue(owners.contains(p));
            firstWithAll = Math.max(firstWithAll, owners.indexOf(p) + 1);
        }
        for (int i = firstWithAll; i < hexes.size() - 1; i++)
            assertFalse(map.destinationHexes(run.to()).contains(hexes.get(i)));
        for (int p = 0; p < limits.length; p++)
            if (!runners.contains(p)) assertTrue(feesTo(state, route, p) <= limits[p]);
    }
}
