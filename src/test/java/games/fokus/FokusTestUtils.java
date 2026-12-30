package games.fokus;

import core.AbstractGameState;
import core.AbstractPlayer;
import core.Game;
import core.actions.AbstractAction;
import core.components.grid.SquareCoord;
import games.GameType;
import games.fokus.actions.MoveStack;
import games.fokus.actions.PlaceReserve;
import games.fokus.components.FokusStack;
import players.simple.RandomPlayer;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static core.CoreConstants.GameResult.*;
import static org.junit.Assert.*;

/**
 * Factories, arrange helpers and assertions for the Fokus tests. A stack is written as a square and the colours of its
 * pieces from the bottom to the top, so "3,4 RRG" is a stack on (3,4) that Green controls.
 */
class FokusTestUtils {

    // the colours in player order, by the number of players
    private static final String[] LETTERS = {null, null, "GR", "GBR", "GBYR"};

    private FokusTestUtils() {
    }

    static Game newGame(int nPlayers, long seed) {
        return newGame(nPlayers, seed, new FokusParameters());
    }

    static Game newGame(int nPlayers, long seed, FokusParameters params) {
        Game game = GameType.Fokus.createGameInstance(nPlayers, seed, params);
        game.reset(randomPlayers(nPlayers, seed));
        return game;
    }

    static List<AbstractPlayer> randomPlayers(int nPlayers, long seed) {
        return IntStream.range(0, nPlayers)
                .mapToObj(p -> (AbstractPlayer) new RandomPlayer(new Random(seed + p))).toList();
    }

    /** Parameters with these names and values in turn. */
    static FokusParameters params(Object... namesAndValues) {
        FokusParameters params = new FokusParameters();
        for (int i = 0; i < namesAndValues.length; i += 2)
            params.setParameterValue((String) namesAndValues[i], namesAndValues[i + 1]);
        return params;
    }

    /**
     * A game with player 0 to move, only these stacks on the board, and nobody holding a reserve. Three players have
     * already placed their reserve pieces, so they are in the second round (round counter 1).
     */
    static FokusGameState position(FokusParameters params, int nPlayers, String... stacks) {
        FokusGameState state = new FokusGameState(params, nPlayers);
        FokusForwardModel fm = new FokusForwardModel();
        fm.setup(state);
        if (nPlayers == 3)
            for (String square : List.of("0,2", "0,3", "0,4"))
                fm.next(state, place(square));
        arrange(state, stacks);
        return state;
    }

    static FokusGameState position(int nPlayers, String... stacks) {
        return position(new FokusParameters(), nPlayers, stacks);
    }

    static FokusGameState position(FokusParameters params, String... stacks) {
        return position(params, 2, stacks);
    }

    static FokusGameState position(String... stacks) {
        return position(2, stacks);
    }

    /** Replaces everything on the board, so the pieces are not conserved. */
    static void arrange(FokusGameState state, String... stacks) {
        for (SquareCoord square : state.board.sortedPositions())
            state.board.remove(square);
        for (String s : stacks) {
            Integer[] owners = s.split(" ")[1].chars().mapToObj(LETTERS[state.getNPlayers()]::indexOf).toArray(Integer[]::new);
            state.board.set(sq(s.split(" ")[0]), FokusStack.of(owners));
        }
    }

    static SquareCoord sq(String xy) {
        String[] parts = xy.split(",");
        return new SquareCoord(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]));
    }

    static MoveStack move(String from, String to) {
        return new MoveStack(sq(from), sq(to));
    }

    static PlaceReserve place(String to) {
        return new PlaceReserve(sq(to));
    }

    static List<AbstractAction> moves(String from, String... to) {
        return Arrays.stream(to).map(t -> (AbstractAction) move(from, t)).toList();
    }

    /** A placement on each of the 52 squares. */
    static List<AbstractAction> placementsEverywhere() {
        // the first and last square of each row
        int[][] rows = {{2, 5}, {1, 6}, {0, 7}, {0, 7}, {0, 7}, {0, 7}, {1, 6}, {2, 5}};
        List<AbstractAction> all = new ArrayList<>();
        for (int y = 0; y < 8; y++)
            for (int x = rows[y][0]; x <= rows[y][1]; x++)
                all.add(new PlaceReserve(new SquareCoord(x, y)));
        return all;
    }

    /** The colours of the stack from the bottom to the top, or "" for an empty square. */
    static String stackAt(FokusGameState state, String square) {
        FokusStack stack = state.board.get(sq(square));
        return stack == null ? "" : letters(state, stack);
    }

    private static String letters(FokusGameState state, FokusStack stack) {
        String colours = LETTERS[state.getNPlayers()];
        return stack.pieces().stream().map(p -> colours.substring(p, p + 1)).collect(Collectors.joining());
    }

    /** The board has these stacks and no others. */
    static void assertBoard(FokusGameState state, String... stacks) {
        Set<String> actual = new TreeSet<>();
        state.board.asMap().forEach((s, stack) -> actual.add(s.x() + "," + s.y() + " " + letters(state, stack)));
        assertEquals(new TreeSet<>(List.of(stacks)), actual);
    }

    /** The reserves of each player, then for each player the pieces they have taken from each owner. */
    static void assertOffBoard(FokusGameState state, int[] reserves, int[]... takenBy) {
        assertEquals("reserves", Arrays.toString(reserves), Arrays.toString(state.reserves));
        assertEquals("captures", Arrays.deepToString(takenBy), Arrays.deepToString(state.captures));
    }

    /** The current player has exactly these actions, each offered once. */
    @SafeVarargs
    static void assertActions(AbstractGameState state, List<AbstractAction>... expected) {
        List<AbstractAction> all = Arrays.stream(expected).flatMap(List::stream).toList();
        List<AbstractAction> actual = new FokusForwardModel().computeAvailableActions(state);
        assertEquals(new HashSet<>(all), new HashSet<>(actual));
        assertEquals("an action is offered twice", all.size(), actual.size());
    }

    /** The game is over, these players have won and are first, and the others have lost and are placed after them. */
    static void assertWon(FokusGameState state, Integer... winners) {
        assertFalse("the game is not over", state.isNotTerminal());
        for (int p = 0; p < state.getNPlayers(); p++) {
            boolean won = List.of(winners).contains(p);
            assertEquals("player " + p, won ? WIN_GAME : LOSE_GAME, state.getPlayerResults()[p]);
            assertEquals("player " + p, won ? 1 : 1 + winners.length, state.getOrdinalPosition(p));
        }
    }

    static void assertDrawn(FokusGameState state) {
        assertFalse("the game is not over", state.isNotTerminal());
        for (int p = 0; p < state.getNPlayers(); p++) {
            assertEquals("player " + p, DRAW_GAME, state.getPlayerResults()[p]);
            assertEquals("player " + p, 1, state.getOrdinalPosition(p));
        }
    }

    /** The game goes on, with this player to act. */
    static void assertToAct(FokusGameState state, int player) {
        assertTrue("the game is over", state.isNotTerminal());
        assertEquals("player to act", player, state.getCurrentPlayer());
    }

    /** All the pieces of a real game are on the board, in their owner's reserve or out of play. */
    static void assertAllPiecesPresent(FokusGameState state) {
        int[] expected = new int[state.getNPlayers()];
        Arrays.fill(expected, state.getNPlayers() == 2 ? 18 : 13);
        assertEquals(Arrays.toString(expected), Arrays.toString(pieces(state)));
    }

    // the pieces of each player that are on the board, in their reserve, or taken by a player of another team
    private static int[] pieces(FokusGameState state) {
        int[] n = state.reserves.clone();
        for (FokusStack stack : state.board.asMap().values())
            for (int owner : stack.pieces())
                n[owner]++;
        for (int p = 0; p < n.length; p++)
            for (int owner = 0; owner < n.length; owner++)
                if (team(state, p) != team(state, owner))
                    n[owner] += state.captures[p][owner];
        return n;
    }

    // four players are partners with the player opposite, unless the parameter says otherwise
    private static int team(FokusGameState state, int player) {
        return state.getNPlayers() == 4 && state.getParams().partners ? player % 2 : player;
    }

    private static boolean hasStackOrReserve(FokusGameState state, int player) {
        for (FokusStack stack : state.board.asMap().values())
            if (stack.pieces().get(stack.size() - 1) == player) return true;
        return state.reserves[player] > 0;
    }

    // whether the player has taken enough pieces to win the fast game
    private static boolean hasFastWin(FokusGameState state, int player) {
        FokusParameters params = state.getParams();
        int n = state.getNPlayers();
        if (!params.fastGame || n == 4 && params.partners) return false;
        int needed = n == 2 ? params.fastCaptures2 : n == 3 ? params.fastCaptures3 : params.fastCaptures4;
        int total = 0;
        boolean enoughFromEach = true;
        for (int owner = 0; owner < n; owner++) {
            total += state.captures[player][owner];
            if (owner != player && state.captures[player][owner] < needed)
                enoughFromEach = false;
        }
        return enoughFromEach || n > 2 && total >= params.fastTotalCaptures;
    }

    private static boolean landsOnAnothersStack(FokusGameState state, AbstractAction action) {
        FokusStack stack = state.board.get(action instanceof MoveStack m ? m.to : ((PlaceReserve) action).to);
        return stack != null && stack.controller() != state.getCurrentPlayer();
    }

    /**
     * Plays the game to its end, and checks after every turn that the pieces are all there, whose turn and which round
     * it is, and whether the game is over with the right results. Half of the turns are a random action, and the other
     * half a random one that covers another player's stack, as games of random actions alone do not finish.
     *
     * @return whether somebody won, rather than everyone drawing
     */
    static boolean playRandomGame(FokusGameState state, Random rnd) {
        FokusForwardModel fm = new FokusForwardModel();
        int nPlayers = state.getNPlayers();
        String pieces = Arrays.toString(pieces(state));
        int player = 0, round = state.getRoundCounter();
        int maxRounds = (int) state.getParams().getParameterValue("maxRounds");
        while (true) {
            assertToAct(state, player);
            assertEquals("round", round, state.getRoundCounter());
            List<AbstractAction> actions = fm.computeAvailableActions(state);
            List<AbstractAction> attacks = actions.stream().filter(a -> landsOnAnothersStack(state, a)).toList();
            if (rnd.nextBoolean() && !attacks.isEmpty())
                actions = attacks;
            fm.next(state, actions.get(rnd.nextInt(actions.size())));

            assertEquals("pieces of each player", pieces, Arrays.toString(pieces(state)));
            for (FokusStack stack : state.board.asMap().values())
                assertTrue(stack.size() <= 5);
            List<Integer> able = IntStream.range(0, nPlayers).filter(p -> hasStackOrReserve(state, p)).boxed().toList();
            if (hasFastWin(state, player) || able.stream().mapToInt(p -> team(state, p)).distinct().count() == 1) {
                int winner = team(state, player);
                assertWon(state, IntStream.range(0, nPlayers).filter(p -> team(state, p) == winner)
                        .boxed().toArray(Integer[]::new));
                return true;
            }
            // the next player round the table who can act; the round is over if that is back at or past player 0
            int next = player;
            do {
                next = (next + 1) % nPlayers;
            } while (!able.contains(next));
            if (next < player && ++round == maxRounds) {
                assertDrawn(state);
                return false;
            }
            player = next;
        }
    }

    /**
     * Random games from the starting position, and random games of at most 8 rounds from a position with few pieces.
     * Some of the games must be won and others drawn.
     */
    static void assertRandomGamesEndWithTheRightResult(int nPlayers, FokusParameters params, String... smallPosition) {
        int won = 0, drawn = 0;
        for (long seed = 1; seed <= 105; seed++) {
            FokusParameters p = (FokusParameters) params.copy();
            p.setParameterValue("maxRounds", seed <= 5 ? 40 : 8);
            FokusGameState state = seed <= 5 ? (FokusGameState) newGame(nPlayers, seed, p).getGameState()
                    : position(p, nPlayers, smallPosition);
            if (playRandomGame(state, new Random(seed))) won++;
            else drawn++;
        }
        assertTrue(won + " won, " + drawn + " drawn", won > 0 && drawn > 0);
    }
}
