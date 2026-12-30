package games.scotlandyard;

import core.AbstractParameters;
import core.AbstractPlayer;
import core.Game;
import core.actions.AbstractAction;
import games.GameType;
import games.scotlandyard.actions.MoveDetective;
import games.scotlandyard.actions.MoveMrX;
import games.scotlandyard.actions.PlayDoubleMove;
import games.scotlandyard.actions.StayHidden;
import games.scotlandyard.actions.Surface;
import games.scotlandyard.actions.TakeTicket;
import games.scotlandyard.components.LogEntry;
import games.scotlandyard.components.Ticket;
import games.scotlandyard.components.Transport;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import players.simple.RandomPlayer;
import utilities.JSONUtils;

import java.util.*;
import java.util.stream.IntStream;

import static core.CoreConstants.GameResult.*;
import static games.scotlandyard.components.Ticket.*;
import static org.junit.Assert.*;

class ScotlandYardTestUtils {

    static final AbstractAction DOUBLE_MOVE = new PlayDoubleMove();
    static final AbstractAction SURFACE = new Surface();
    static final AbstractAction STAY_HIDDEN = new StayHidden();

    // the tickets that pay for one kind of transport only
    private static final List<Ticket> ORDINARY = List.of(TAXI, BUS, UNDERGROUND);

    // The stations passed on each route, by transport, start and end ("bus 1-46"). They are read from the file here, so that
    // the tests do not rely on ScotlandYardMap.stationsPassed.
    private static final Map<String, List<Integer>> PASSED = new HashMap<>();

    static {
        JSONObject json = JSONUtils.loadJSONFile("data/scotlandyard/london.json");
        for (Object o : (JSONArray) json.get("routes")) {
            JSONObject route = (JSONObject) o;
            List<Integer> line = new ArrayList<>();
            for (Object station : (JSONArray) route.get("stations"))
                line.add(Integer.valueOf((String) station));
            int from = line.get(0), to = line.get(line.size() - 1);
            List<Integer> passed = line.subList(1, line.size() - 1);
            PASSED.put(route.get("by") + " " + from + "-" + to, passed);
            PASSED.put(route.get("by") + " " + to + "-" + from, passed);
        }
    }

    private ScotlandYardTestUtils() {
    }

    static Game newGame(int nPlayers, long seed) {
        return newGame(nPlayers, seed, new ScotlandYardParameters());
    }

    static Game newGame(int nPlayers, long seed, ScotlandYardParameters params) {
        Game game = GameType.ScotlandYard.createGameInstance(nPlayers, seed, params);
        game.reset(randomPlayers(nPlayers, seed));
        return game;
    }

    static List<AbstractPlayer> randomPlayers(int nPlayers, long seed) {
        return IntStream.range(0, nPlayers)
                .mapToObj(p -> (AbstractPlayer) new RandomPlayer(new Random(seed + p))).toList();
    }

    /** The default parameters, changed by alternating names and values. */
    static ScotlandYardParameters params(Object... namesAndValues) {
        ScotlandYardParameters params = new ScotlandYardParameters();
        for (int i = 0; i < namesAndValues.length; i += 2)
            params.setParameterValue((String) namesAndValues[i], namesAndValues[i + 1]);
        return params;
    }

    /** As params, with no black tickets or double moves. */
    static ScotlandYardParameters ordinaryParams(Object... namesAndValues) {
        ScotlandYardParameters params = params(namesAndValues);
        params.setParameterValue("blackTickets", 0);
        params.setParameterValue("doubleMoves", 0);
        return params;
    }

    static ScotlandYardParameters ravensburger2013() {
        return (ScotlandYardParameters) AbstractParameters.createFromFile(GameType.ScotlandYard,
                "data/scotlandyard/Ravensburger2013.json");
    }

    /**
     * The start of a game with Mr X and the detectives at these stations, and Mr X to act. There are as many detectives
     * as stations given. Everyone has their usual tickets, but Mr X has no black tickets or double moves.
     */
    static ScotlandYardGameState position(int nPlayers, int mrX, int... detectives) {
        return position(ordinaryParams(), nPlayers, mrX, detectives);
    }

    static ScotlandYardGameState position(ScotlandYardParameters params, int nPlayers, int mrX, int... detectives) {
        params.setParameterValue("nDetectives", detectives.length);
        ScotlandYardGameState state = new ScotlandYardGameState(params, nPlayers);
        new ScotlandYardForwardModel().setup(state);
        placePawns(state, mrX, detectives);
        return state;
    }

    /** Moves Mr X and the detectives to these stations. The detectives know where Mr X is. */
    static void placePawns(ScotlandYardGameState state, int mrX, int... detectives) {
        assertEquals(state.detectiveStations.length, detectives.length);
        state.mrXStation = mrX;
        state.detectiveStations = detectives.clone();
        setPossibleStations(state, mrX);
    }

    /** Replaces the stations where Mr X could be, which must include the one he is at. */
    static void setPossibleStations(ScotlandYardGameState state, int... stations) {
        BitSet possible = new BitSet();
        for (int station : stations)
            possible.set(station);
        assertTrue("Mr X is at " + state.mrXStation, possible.get(state.mrXStation));
        state.possibleStations = possible;
    }

    /** Makes it this detective's turn, with those before them having had theirs. The detective must be able to move. */
    static void detectiveToAct(ScotlandYardGameState state, int detective) {
        Arrays.fill(state.toMove, 0, detective, false);
        state.setTurnOwner(state.getPlayerOf(detective));
    }

    static void setDetectiveTickets(ScotlandYardGameState state, int detective, int taxi, int bus, int underground) {
        state.detectiveTickets[detective] = new int[]{taxi, bus, underground, 0};
    }

    /** Leaves Mr X no black tickets. */
    static void setMrXTickets(ScotlandYardGameState state, int taxi, int bus, int underground) {
        setMrXTickets(state, taxi, bus, underground, 0);
    }

    static void setMrXTickets(ScotlandYardGameState state, int taxi, int bus, int underground, int black) {
        state.mrXTickets = new int[]{taxi, bus, underground, black};
    }

    static MoveMrX mrX(int to, Ticket ticket) {
        return new MoveMrX(to, ticket);
    }

    static MoveDetective detective(int detective, int to, Ticket ticket) {
        return new MoveDetective(detective, to, ticket);
    }

    static TakeTicket take(int detective, Ticket ticket) {
        return new TakeTicket(detective, ticket);
    }

    static List<AbstractAction> mrXMoves(Ticket ticket, Integer... stations) {
        return Arrays.stream(stations).map(to -> (AbstractAction) mrX(to, ticket)).toList();
    }

    static List<AbstractAction> detectiveMoves(int detective, Ticket ticket, Integer... stations) {
        return Arrays.stream(stations).map(to -> (AbstractAction) detective(detective, to, ticket)).toList();
    }

    static List<AbstractAction> actions(ScotlandYardGameState state) {
        return new ScotlandYardForwardModel().computeAvailableActions(state);
    }

    /** Takes each action in turn, checking that it is offered. */
    static void play(ScotlandYardGameState state, AbstractAction... actions) {
        for (AbstractAction action : actions) {
            assertTrue(action + " is not offered", actions(state).contains(action));
            new ScotlandYardForwardModel().next(state, action);
        }
    }

    /** The current player has exactly these actions, each offered once. */
    @SafeVarargs
    static void assertActions(ScotlandYardGameState state, List<AbstractAction>... expected) {
        List<AbstractAction> all = Arrays.stream(expected).flatMap(List::stream).toList();
        List<AbstractAction> actual = actions(state);
        assertEquals(new HashSet<>(all), new HashSet<>(actual));
        assertEquals("an action is offered twice", all.size(), actual.size());
    }

    /** The action is refused with an IllegalStateException, and changes nothing. */
    static void assertIllegal(ScotlandYardGameState state, AbstractAction action) {
        ScotlandYardGameState before = (ScotlandYardGameState) state.copy();
        assertThrows(action.toString(), IllegalStateException.class, () -> action.execute(state));
        assertEquals("the state has changed", before, state);
    }

    /** The game goes on, with this player to act. */
    static void assertToAct(ScotlandYardGameState state, int player) {
        assertTrue("the game is over", state.isNotTerminal());
        assertEquals("player to act", player, state.getCurrentPlayer());
    }

    /** The game goes on, with this detective to act, who belongs to this player. */
    static void assertDetectiveToAct(ScotlandYardGameState state, int player, int detective) {
        assertToAct(state, player);
        List<AbstractAction> actions = actions(state);
        assertFalse("no actions", actions.isEmpty());
        for (AbstractAction action : actions)
            assertEquals(action.toString(), detective, ((MoveDetective) action).detective);
    }

    /** The game goes on, with this player to act, who has moves for exactly these of their detectives. */
    static void assertDetectivesToAct(ScotlandYardGameState state, int player, Integer... detectives) {
        assertToAct(state, player);
        Set<Integer> offered = new HashSet<>();
        for (AbstractAction action : actions(state))
            offered.add(((MoveDetective) action).detective);
        assertEquals(Set.of(detectives), offered);
    }

    /** The detectives know that Mr X is at one of these stations, given in ascending order. */
    static void assertPossible(ScotlandYardGameState state, Integer... stations) {
        assertEquals(List.of(stations), state.getPossibleStations());
    }

    static void assertTickets(int[] actual, int taxi, int bus, int underground, int black) {
        assertArrayEquals(new int[]{taxi, bus, underground, black}, actual);
    }

    static void assertMrXWon(ScotlandYardGameState state) {
        assertWonBy(state, true);
    }

    static void assertDetectivesWon(ScotlandYardGameState state) {
        assertWonBy(state, false);
    }

    private static void assertWonBy(ScotlandYardGameState state, boolean mrX) {
        assertFalse("the game is not over", state.isNotTerminal());
        for (int p = 0; p < state.getNPlayers(); p++) {
            boolean won = (p == 0) == mrX;
            assertEquals("player " + p, won ? WIN_GAME : LOSE_GAME, state.getPlayerResults()[p]);
            // the losers come after all the winners
            assertEquals("player " + p, won ? 1 : mrX ? 2 : state.getNPlayers(), state.getOrdinalPosition(p));
        }
    }

    /** A log of this many moves by taxi, none of them surfacing. */
    static List<LogEntry> hiddenLog(int nMoves) {
        return new ArrayList<>(Collections.nCopies(nMoves, new LogEntry(TAXI, LogEntry.HIDDEN)));
    }

    static int ticketsHeld(ScotlandYardGameState state) {
        int total = Arrays.stream(state.mrXTickets).sum();
        for (int[] tickets : state.detectiveTickets)
            total += Arrays.stream(tickets).sum();
        return total;
    }

    // whether a detective other than this one (or any detective, for -1) is at the station
    private static boolean isHeld(ScotlandYardGameState state, int station, int exceptDetective) {
        for (int d = 0; d < state.detectiveStations.length; d++)
            if (d != exceptDetective && state.detectiveStations[d] == station) return true;
        return false;
    }

    // whether a detective cuts Mr X off from this connection
    private static boolean isCutOff(ScotlandYardGameState state, int from, int to, Transport transport) {
        List<Integer> passed = PASSED.getOrDefault(transport.key() + " " + from + "-" + to, List.of());
        return state.getParams().cutOff && passed.stream().anyMatch(station -> isHeld(state, station, -1));
    }

    // where the transport takes this detective, or Mr X for -1, from the station, whoever is there
    private static List<Integer> connections(ScotlandYardGameState state, int detective, int from, Transport transport) {
        return state.getMap().connections(from, transport).stream()
                .filter(to -> detective != -1 || !isCutOff(state, from, to, transport)).toList();
    }

    // the moves the rules allow this detective, or Mr X for -1
    private static List<AbstractAction> legalMoves(ScotlandYardGameState state, int detective) {
        return legalMoves(state, detective, detective == -1 ? state.mrXStation : state.detectiveStations[detective]);
    }

    // as above, if they were at the station
    private static List<AbstractAction> legalMoves(ScotlandYardGameState state, int detective, int from) {
        int[] tickets = detective == -1 ? state.mrXTickets : state.detectiveTickets[detective];
        List<AbstractAction> moves = new ArrayList<>();
        // a black ticket pays for every transport, and a station is offered once however many of them go there
        Set<Integer> anyTransport = new TreeSet<>(connections(state, detective, from, Transport.FERRY));
        for (Ticket ticket : ORDINARY)
            for (int to : connections(state, detective, from, ticket.transports().get(0))) {
                anyTransport.add(to);
                if (tickets[ticket.ordinal()] > 0 && !isHeld(state, to, detective))
                    moves.add(detective == -1 ? mrX(to, ticket) : detective(detective, to, ticket));
            }
        if (detective == -1 && tickets[BLACK.ordinal()] > 0)
            for (int to : anyTransport)
                if (!isHeld(state, to, -1))
                    moves.add(mrX(to, BLACK));
        return moves;
    }

    /** Counts of things that random games may not reach, so that a test which relies on them can check that they do. */
    static class RareEvents {
        // double moves that ended after one move
        int doubleMovesCutShort;
        // surfacing on moves when Mr X need not
        int surfacedByChoice;
        // tickets taken from detectives who then had none
        int lastTicketsTaken;
        // turns of Mr X in which a detective cut him off from a station that was free
        int turnsCutOff;
    }

    /**
     * Plays a game of random moves from its start to its end, and checks it against the rules throughout. The surfacing
     * moves must be the default ones. Adds to the counts of events.
     */
    static void playRandomGame(ScotlandYardGameState state, Random rnd, RareEvents events) {
        int nDetectives = state.detectiveStations.length;
        int maxRounds = (int) state.getParams().getParameterValue("maxRounds");
        int cards = state.doubleMoves;
        List<LogEntry> log = new ArrayList<>();
        // at the start, any of Mr X's cards but those the detectives have drawn
        Set<Integer> possible = new TreeSet<>(state.getParams().getStartCards().mrX());
        for (int station : state.detectiveStations)
            possible.remove(station);
        assertKnown(state, possible);
        // the detectives who take their turns together, in any order; in the fixed order, each is alone
        List<List<Integer>> groups = new ArrayList<>();
        for (int d = 0; d < nDetectives; d++) {
            if (d == 0 || !state.getParams().freeDetectiveOrder || state.getPlayerOf(d) != state.getPlayerOf(d - 1))
                groups.add(new ArrayList<>());
            groups.get(groups.size() - 1).add(d);
        }
        // this ends, as assertToAct fails if the game does not stop at maxRounds
        for (int round = 0; ; round++) {
            assertEquals("round", round, state.getRoundCounter());
            List<AbstractAction> options = legalMoves(state, -1);
            if (cards > 0) options.add(DOUBLE_MOVE);
            if (Arrays.stream(Transport.values()).anyMatch(transport ->
                    state.getMap().connections(state.mrXStation, transport).stream().anyMatch(to ->
                            !isHeld(state, to, -1) && isCutOff(state, state.mrXStation, to, transport))))
                events.turnsCutOff++;
            if (playRandomMrXMove(state, options, rnd, log, possible, events).equals(DOUBLE_MOVE)) {
                assertKnown(state, possible);
                cards--;
                playRandomMrXMove(state, legalMoves(state, -1), rnd, log, possible, events);
                if (!legalMoves(state, -1).isEmpty()) {
                    // as he goes on, he is where he has a second move
                    possible.removeIf(station -> legalMoves(state, -1, station).isEmpty());
                    assertKnown(state, possible);
                    playRandomMrXMove(state, legalMoves(state, -1), rnd, log, possible, events);
                } else {
                    // the double move is over, so he is not where he would have a second move
                    possible.removeIf(station -> !legalMoves(state, -1, station).isEmpty());
                    events.doubleMovesCutShort++;
                }
            }
            assertKnown(state, possible);
            assertEquals("double move cards", cards, state.doubleMoves);
            assertEquals("moves left in a double move", 0, state.doubleMoveLegs);

            for (List<Integer> group : groups) {
                List<Integer> left = new ArrayList<>(group);
                while (true) {
                    List<AbstractAction> moves = left.stream().flatMap(d -> legalMoves(state, d).stream()).toList();
                    // any who are left miss the round
                    if (moves.isEmpty()) break;
                    assertToAct(state, state.getPlayerOf(group.get(0)));
                    MoveDetective move = (MoveDetective) playRandomMove(state, moves, rnd);
                    if (move.to == state.mrXStation) {
                        assertDetectivesWon(state);
                        return;
                    }
                    possible.remove(move.to);
                    // once Mr X is to act, more is known (below)
                    if (state.getCurrentPlayer() != 0) assertKnown(state, possible);
                    left.remove((Integer) move.detective);
                }
            }
            boolean detectivesDone = IntStream.range(0, nDetectives).allMatch(d -> legalMoves(state, d).isEmpty());
            if (detectivesDone || round + 1 == maxRounds) {
                assertMrXWon(state);
                return;
            }
            if (legalMoves(state, -1).isEmpty()) {
                assertDetectivesWon(state);
                return;
            }
            // as the game goes on, he is where he can move
            possible.removeIf(station -> legalMoves(state, -1, station).isEmpty());
            assertKnown(state, possible);
        }
    }

    private static void assertKnown(ScotlandYardGameState state, Set<Integer> possible) {
        // once the game is over, the possible stations no longer matter
        if (!state.isNotTerminal()) return;
        assertTrue(state.mrXStation + " is not in " + possible, possible.contains(state.mrXStation));
        assertEquals("possible stations", List.copyOf(possible), state.getPossibleStations());
    }

    // log and possible are the expected travel log and possible stations, and are updated
    private static AbstractAction playRandomMrXMove(ScotlandYardGameState state, List<AbstractAction> legal, Random rnd,
                                                    List<LogEntry> log, Set<Integer> possible, RareEvents events) {
        assertToAct(state, 0);
        AbstractAction action = playRandomMove(state, legal, rnd);
        if (action instanceof MoveMrX move) {
            boolean surfaces = List.of(3, 8, 13, 18, 24).contains(log.size() + 1);
            log.add(new LogEntry(move.ticket, surfaces ? move.to : LogEntry.HIDDEN));
            List<Integer> before = List.copyOf(possible);
            possible.clear();
            if (surfaces)
                possible.add(move.to);
            else
                for (int from : before)
                    for (Transport transport : move.ticket.transports())
                        for (int to : connections(state, -1, from, transport))
                            if (!isHeld(state, to, -1)) possible.add(to);
            assertEquals(log, state.travelLog);
            if (!surfaces && state.getParams().voluntarySurfacing)
                chooseWhetherToSurface(state, rnd, log, possible, events);
        }
        assertEquals(log, state.travelLog);
        return action;
    }

    private static void chooseWhetherToSurface(ScotlandYardGameState state, Random rnd, List<LogEntry> log,
                                               Set<Integer> possible, RareEvents events) {
        assertToAct(state, 0);
        assertKnown(state, possible);
        if (playRandomMove(state, List.of(SURFACE, STAY_HIDDEN), rnd).equals(STAY_HIDDEN)) return;
        events.surfacedByChoice++;
        log.set(log.size() - 1, new LogEntry(log.get(log.size() - 1).ticket(), state.mrXStation));
        possible.clear();
        possible.add(state.mrXStation);
        for (int d = 0; d < state.detectiveStations.length; d++) {
            List<AbstractAction> tickets = new ArrayList<>();
            for (Ticket ticket : ORDINARY)
                if (state.detectiveTickets[d][ticket.ordinal()] > 0) tickets.add(take(d, ticket));
            // detectives without tickets are passed over
            if (tickets.isEmpty()) continue;
            assertToAct(state, 0);
            assertKnown(state, possible);
            assertEquals(log, state.travelLog);
            playRandomMove(state, tickets, rnd);
            if (Arrays.stream(state.detectiveTickets[d]).sum() == 0) events.lastTicketsTaken++;
        }
    }

    private static AbstractAction playRandomMove(ScotlandYardGameState state, List<AbstractAction> legal, Random rnd) {
        assertActions(state, legal);
        int[] mrXTickets = state.mrXTickets.clone();
        int[][] detectiveTickets = Arrays.stream(state.detectiveTickets).map(int[]::clone).toArray(int[][]::new);
        AbstractAction action = legal.get(rnd.nextInt(legal.size()));
        new ScotlandYardForwardModel().next(state, action);
        // the tickets Mr X uses are out of the game, but he gets those the detectives use, and those he takes
        if (action instanceof MoveMrX move) {
            mrXTickets[move.ticket.ordinal()]--;
        } else if (action instanceof MoveDetective move) {
            detectiveTickets[move.detective][move.ticket.ordinal()]--;
            mrXTickets[move.ticket.ordinal()]++;
        } else if (action instanceof TakeTicket taken) {
            detectiveTickets[taken.detective][taken.ticket.ordinal()]--;
            mrXTickets[taken.ticket.ordinal()]++;
        }
        assertArrayEquals(action.toString(), mrXTickets, state.mrXTickets);
        assertArrayEquals(action.toString(), detectiveTickets, state.detectiveTickets);
        return action;
    }
}
