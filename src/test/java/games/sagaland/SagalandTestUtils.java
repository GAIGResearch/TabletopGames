package games.sagaland;

import core.AbstractPlayer;
import core.Game;
import core.actions.AbstractAction;
import games.GameType;
import games.sagaland.actions.ChangeCard;
import games.sagaland.actions.MagicMove;
import games.sagaland.actions.MovePiece;
import games.sagaland.actions.NameTree;
import games.sagaland.components.Treasure;
import games.sagaland.components.TreasureCard;
import players.simple.RandomPlayer;

import java.util.*;
import java.util.stream.IntStream;

import static core.CoreConstants.GameResult.*;
import static org.junit.Assert.*;

/**
 * Factories, arrange helpers and assertions for the Sagaland tests. A space is given by its name on the board, and the
 * village is "Village".
 */
class SagalandTestUtils {

    static final String VILLAGE = "Village";
    static final String[] ALL_TREES = {"Tree A", "Tree B", "Tree C", "Tree D", "Tree E", "Tree F", "Tree G", "Tree H",
            "Tree I", "Tree J", "Tree K", "Tree L", "Tree M"};
    // the trees used with fewTreasures
    static final String[] FEW_TREES = {"Tree A", "Tree F", "Tree G", "Tree J", "Tree M"};
    static final List<ChangeCard> CHANGE = List.of(new ChangeCard());
    static final SagalandForwardModel FM = new SagalandForwardModel();

    private static final SagalandBoard BOARD = new SagalandParameters().getBoard();

    private SagalandTestUtils() {
    }

    static Game newGame(int nPlayers, long seed) {
        return newGame(nPlayers, seed, new SagalandParameters());
    }

    static Game newGame(int nPlayers, long seed, SagalandParameters params) {
        Game game = GameType.Sagaland.createGameInstance(nPlayers, seed, params);
        game.reset(randomPlayers(nPlayers, seed));
        return game;
    }

    static List<AbstractPlayer> randomPlayers(int nPlayers, long seed) {
        return IntStream.range(0, nPlayers)
                .mapToObj(p -> (AbstractPlayer) new RandomPlayer(new Random(seed + p))).toList();
    }

    /** Parameters with these names and values in turn. */
    static SagalandParameters params(Object... namesAndValues) {
        SagalandParameters params = new SagalandParameters();
        for (int i = 0; i < namesAndValues.length; i += 2)
            params.setParameterValue((String) namesAndValues[i], namesAndValues[i + 1]);
        return params;
    }

    /**
     * Player 0 is at the start of their turn, with the pieces on these spaces (the village for any players left out).
     * No dice are rolled yet: use {@link #roll}. The treasures are in the order of Treasure under Tree A to Tree M, and
     * so are the cards from the top, so the king asks for the SPINDLE, which is under Tree A. Nobody knows any tree.
     * With fewTreasures it is the same, without the other eight trees' treasures and cards.
     */
    static SagalandGameState position(SagalandParameters params, int nPlayers, String... spaces) {
        SagalandGameState state = new SagalandGameState(params, nPlayers);
        FM.setup(state);
        arrange(state, spaces);
        return state;
    }

    static SagalandGameState position(int nPlayers, String... spaces) {
        return position(new SagalandParameters(), nPlayers, spaces);
    }

    /** As {@link #position}, for a state that has been set up. */
    static void arrange(SagalandGameState state, String... spaces) {
        for (int p = 0; p < state.getNPlayers(); p++)
            state.positions[p] = p < spaces.length ? space(spaces[p]) : null;
        state.treasures = Treasure.values().clone();
        if (state.getParams().fewTreasures)
            for (String tree : treesBut(FEW_TREES))
                state.treasures[space(tree).tree()] = null;
        List<Treasure> fromBottom = new ArrayList<>(Arrays.stream(state.treasures).filter(Objects::nonNull).toList());
        Collections.reverse(fromBottom);
        state.drawDeck.clear();
        for (Treasure treasure : fromBottom)
            state.drawDeck.add(new TreasureCard(treasure));
        state.dice = new ArrayList<>();
        state.setGamePhase(state.positions[0] == space("Key") ? SagalandPhase.AT_KEY : SagalandPhase.MOVING);
    }

    /** The current player has these numbers to use, whatever was rolled. */
    static void roll(SagalandGameState state, Integer... dice) {
        state.dice = new ArrayList<>(List.of(dice));
        state.setGamePhase(SagalandPhase.MOVING);
    }

    /** The player knows the treasures of these trees, as well as any known before. */
    static void look(SagalandGameState state, int player, String... trees) {
        for (String tree : trees)
            state.seen[player][space(tree).tree()] = true;
    }

    static void ruleOut(SagalandGameState state, String tree, Treasure treasure) {
        state.ruledOut[space(tree).tree()][treasure.ordinal()] = true;
    }

    /** The player has won these cards, which come out of the draw deck, and everybody knows their trees. */
    static void giveCards(SagalandGameState state, int player, Treasure... treasures) {
        for (Treasure treasure : treasures) {
            TreasureCard card = new TreasureCard(treasure);
            assertTrue(state.drawDeck.contains(card));
            state.drawDeck.remove(card);
            state.wonCards.get(player).add(card);
            int tree = Arrays.asList(state.treasures).indexOf(treasure);
            for (int p = 0; p < state.getNPlayers(); p++)
                state.seen[p][tree] = true;
        }
    }

    /** The space of this name, or null for the village. */
    static SagalandSpace space(String name) {
        return name.equals(VILLAGE) ? null : BOARD.space(name);
    }

    static MovePiece move(int die, String to) {
        return new MovePiece(die, space(to));
    }

    static List<AbstractAction> moves(int die, String... to) {
        return Arrays.stream(to).map(t -> (AbstractAction) move(die, t)).toList();
    }

    static MagicMove magic(String to) {
        return new MagicMove(space(to));
    }

    static List<AbstractAction> magics(String... to) {
        return Arrays.stream(to).map(t -> (AbstractAction) magic(t)).toList();
    }

    static NameTree name(Treasure treasure, String tree) {
        return new NameTree(treasure, space(tree));
    }

    static List<AbstractAction> namings(Treasure treasure, String... trees) {
        return Arrays.stream(trees).map(t -> (AbstractAction) name(treasure, t)).toList();
    }

    /** All the trees except these. */
    static String[] treesBut(String... trees) {
        return Arrays.stream(ALL_TREES).filter(t -> !List.of(trees).contains(t)).toArray(String[]::new);
    }

    /** Sets the dice to the numbers of these moves, checks that each is offered, and plays them in order. */
    static void playMoves(SagalandGameState state, MovePiece... moves) {
        roll(state, Arrays.stream(moves).map(m -> m.die).toArray(Integer[]::new));
        for (MovePiece move : moves)
            play(state, move);
    }

    /** Plays the action, which must be one the forward model offers. */
    static void play(SagalandGameState state, AbstractAction action) {
        List<AbstractAction> offered = FM.computeAvailableActions(state);
        assertTrue(action + " is not one of " + offered, offered.contains(action));
        FM.next(state, action);
    }

    /** The current player has exactly these actions, each offered once. */
    @SafeVarargs
    static void assertActions(SagalandGameState state, List<? extends AbstractAction>... expected) {
        assertSameActions(Arrays.stream(expected).<AbstractAction>flatMap(List::stream).toList(),
                FM.computeAvailableActions(state));
    }

    static void assertSameActions(Collection<AbstractAction> expected, Collection<AbstractAction> actual) {
        assertEquals(new HashSet<>(expected), new HashSet<>(actual));
        assertEquals("an action is offered twice", expected.size(), actual.size());
    }

    /** The action throws one of the exceptions a game uses for an illegal action, and changes nothing. */
    static void assertRefused(SagalandGameState state, AbstractAction action) {
        SagalandGameState before = (SagalandGameState) state.copy();
        RuntimeException e = assertThrows(action.toString(), RuntimeException.class, () -> action.execute(state));
        assertTrue("" + e, e instanceof IllegalArgumentException || e instanceof IllegalStateException);
        assertEquals(before, state);
    }

    static void assertPositions(SagalandGameState state, String... spaces) {
        assertEquals(List.of(spaces),
                Arrays.stream(state.positions).map(s -> s == null ? VILLAGE : s.name()).toList());
    }

    /** The player knows the treasures of exactly these trees. */
    static void assertKnows(SagalandGameState state, int player, String... trees) {
        assertEquals("trees player " + player + " knows", List.of(trees),
                Arrays.stream(ALL_TREES).filter(t -> state.seen[player][space(t).tree()]).toList());
    }

    static void assertCards(SagalandGameState state, int player, Treasure... treasures) {
        assertEquals("cards of player " + player, Set.of(treasures), new HashSet<>(cards(state, player)));
        assertEquals(treasures.length, state.getWonCards(player).getSize());
    }

    static List<Treasure> cards(SagalandGameState state, int player) {
        return state.getWonCards(player).stream().map(c -> c.treasure).toList();
    }

    /** From the top. */
    static List<Treasure> deck(SagalandGameState state) {
        return state.drawDeck.stream().map(c -> c.treasure).toList();
    }

    /** Two dice, each showing 1 to 6. */
    static void assertRolled(SagalandGameState state) {
        assertEquals(state.dice.toString(), 2, state.dice.size());
        for (int die : state.dice)
            assertTrue("die " + die, die >= 1 && die <= 6);
        assertEquals(SagalandPhase.MOVING, state.getGamePhase());
    }

    /** The game goes on at the start of this player's turn. Their piece is not on the key, so the dice are rolled. */
    static void assertStartOfTurn(SagalandGameState state, int player) {
        assertTrue("the game is over", state.isNotTerminal());
        assertEquals("player to act", player, state.getCurrentPlayer());
        assertRolled(state);
    }

    /** The game goes on, with the turn of this player not over. */
    static void assertStillTurnOf(SagalandGameState state, int player, Integer... dice) {
        assertTrue("the game is over", state.isNotTerminal());
        assertEquals("player to act", player, state.getCurrentPlayer());
        assertEquals("dice left", List.of(dice), state.dice);
    }

    static void assertWon(SagalandGameState state, int winner) {
        assertFalse("the game is not over", state.isNotTerminal());
        for (int p = 0; p < state.getNPlayers(); p++)
            assertEquals("player " + p, p == winner ? WIN_GAME : LOSE_GAME, state.getPlayerResults()[p]);
        assertEquals(1, state.getOrdinalPosition(winner));
    }
}
