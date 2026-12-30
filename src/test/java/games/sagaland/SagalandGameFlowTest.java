package games.sagaland;

import core.actions.AbstractAction;
import games.sagaland.actions.ChangeCard;
import games.sagaland.actions.MagicMove;
import games.sagaland.actions.MovePiece;
import games.sagaland.actions.NameTree;
import games.sagaland.actions.RollDice;
import games.sagaland.actions.StayAtKey;
import games.sagaland.components.SpaceType;
import games.sagaland.components.Treasure;
import org.junit.Test;

import java.util.*;

import static games.sagaland.SagalandTestUtils.*;
import static games.sagaland.components.Treasure.*;
import static org.junit.Assert.*;

/**
 * A scripted game, and random games compared with {@link SagalandOracle}.
 */
public class SagalandGameFlowTest {

    @Test
    public void scriptedGameIsWonWithThreeCards() {
        SagalandGameState state = (SagalandGameState) newGame(2, 1).getGameState();
        arrange(state, "Forest 4", "Castle 6");

        // round 1: Forest 5, Tree A. Then Forest 6, 7, Tree C, Forest 8, 10, 11
        playMoves(state, move(2, "Tree A"), move(6, "Forest 11"));
        assertStartOfTurn(state, 1);
        // Castle 7 to 11. Then Castle Gate, Key
        playMoves(state, move(5, "Castle 11"), move(2, "Key"));
        assertStillTurnOf(state, 1);
        play(state, name(SPINDLE, "Tree B"));
        assertPositions(state, "Forest 11", VILLAGE);
        assertStartOfTurn(state, 0);
        assertEquals(1, state.getRoundCounter());

        // round 2: Road 8 to 13. Then Road 14, Castle 1 to 4
        playMoves(state, move(6, "Road 13"), move(5, "Castle 4"));
        playMoves(state, move(1, "Road 1"), move(3, "Road 4"));
        assertStartOfTurn(state, 0);
        assertEquals(2, state.getRoundCounter());

        // round 3: Castle 5 to 8. Then Castle 9, 10, 11, Castle Gate, Key
        playMoves(state, move(4, "Castle 8"), move(5, "Key"));
        // player 0 has seen the spindle
        assertActions(state, namings(SPINDLE, "Tree A"), List.of(new StayAtKey()));
        play(state, name(SPINDLE, "Tree A"));
        assertStartOfTurn(state, 1);
        playMoves(state, move(2, "Road 6"), move(3, "Road 9"));
        assertEquals(3, state.getRoundCounter());

        // round 4: Tree B was ruled out for the spindle, but may hide the mirror
        assertStillTurnOf(state, 0);
        assertEquals(SagalandPhase.AT_KEY, state.getGamePhase());
        assertActions(state, namings(MIRROR, treesBut("Tree A")), List.of(new RollDice()));
        play(state, name(MIRROR, "Tree B"));
        assertStartOfTurn(state, 1);
        playMoves(state, move(1, "Road 10"), move(2, "Road 12"));

        // round 5
        assertActions(state, namings(SLIPPERS, treesBut("Tree A", "Tree B")), List.of(new RollDice()));
        play(state, name(SLIPPERS, "Tree C"));
        assertWon(state, 0);
        assertCards(state, 0, SPINDLE, MIRROR, SLIPPERS);
        assertEquals(DOVES, state.getWantedTreasure());
        assertPositions(state, "Key", "Road 12");
    }

    // the current player rolls this number twice, and uses the magic
    private static void playMagic(SagalandGameState state, int number, AbstractAction magic) {
        roll(state, number, number);
        play(state, magic);
    }

    // the tree with the treasure of the top card
    private static NameTree nameRightTree(SagalandGameState state) {
        Treasure wanted = state.getWantedTreasure();
        return name(wanted, ALL_TREES[wanted.ordinal()]);
    }

    @Test
    public void scriptedGameWithEveryKindOfMagic() {
        SagalandGameState state = (SagalandGameState) newGame(2, 1).getGameState();
        arrange(state, "Road 3");

        // round 1
        playMagic(state, 4, magic("Tree H"));
        assertKnows(state, 0, "Tree H");
        assertStartOfTurn(state, 1);
        playMagic(state, 1, magic("Castle 1"));
        assertPositions(state, "Tree H", "Castle 1");
        assertStartOfTurn(state, 0);
        assertEquals(1, state.getRoundCounter());

        // round 2
        playMagic(state, 2, new ChangeCard());
        assertStartOfTurn(state, 1);
        playMagic(state, 5, magic("Key"));
        assertStillTurnOf(state, 1);
        Treasure first = state.getWantedTreasure();
        play(state, nameRightTree(state));
        assertCards(state, 1, first);
        assertStartOfTurn(state, 0);

        // round 3: player 1 rolls on the key, and stays there
        playMagic(state, 6, magic("Castle 1"));
        assertStillTurnOf(state, 1);
        play(state, new RollDice());
        playMagic(state, 2, new ChangeCard());
        assertPositions(state, "Castle 1", "Key");
        assertStartOfTurn(state, 0);
        assertEquals(3, state.getRoundCounter());

        // round 4
        playMagic(state, 3, magic("Key"));
        assertPositions(state, "Key", VILLAGE);
        Treasure second = state.getWantedTreasure();
        play(state, nameRightTree(state));
        assertCards(state, 0, second);
        assertCards(state, 1, first);
        assertEquals(11, state.getDrawDeck().getSize());
        assertStartOfTurn(state, 1);
    }

    @Test
    public void scriptedGameWithFewTreasures() {
        SagalandGameState state = (SagalandGameState) newGame(2, 1, params("fewTreasures", true)).getGameState();
        // the cards are the spindle (Tree A), golden ball (F), feather bed (G), goose (J) and lamp (M)
        arrange(state, "Key", "Castle 9");

        // round 1. Player 1 passes the gate: Castle 10, 11, 12, then Castle 13, 14
        play(state, name(SPINDLE, "Tree A"));
        playMoves(state, move(3, "Castle 12"), move(2, "Castle 14"));

        // round 2. Castle 13, 12, 11, Castle Gate, Key sends nobody home, as player 0 was wrong
        play(state, name(GOLDEN_BALL, "Tree G"));
        assertPositions(state, VILLAGE, "Castle 14");
        playMoves(state, move(5, "Key"));
        assertActions(state, namings(GOLDEN_BALL, "Tree F", "Tree J", "Tree M"), List.of(new StayAtKey()));
        play(state, name(GOLDEN_BALL, "Tree F"));

        // round 3. Tree G was ruled out only for the golden ball
        playMoves(state, move(1, "Road 1"), move(4, "Road 5"));
        assertActions(state, namings(FEATHER_BED, "Tree G", "Tree J", "Tree M"), List.of(new RollDice()));
        play(state, name(FEATHER_BED, "Tree G"));

        // round 4
        playMoves(state, move(1, "Road 6"), move(2, "Road 8"));
        play(state, name(GOOSE, "Tree J"));
        assertCards(state, 1, GOLDEN_BALL, FEATHER_BED, GOOSE);

        // round 5. Three cards did not end the game, and only Tree M is left
        playMoves(state, move(1, "Road 9"), move(2, "Road 11"));
        assertActions(state, namings(LAMP, "Tree M"), List.of(new RollDice()));
        play(state, name(LAMP, "Tree M"));
        assertCards(state, 0, SPINDLE);
        assertWon(state, 1);
        assertNull(state.getWantedTreasure());
    }

    // steps to the key from each space
    private static Map<SagalandSpace, Integer> distancesToKey(SagalandBoard board) {
        Map<SagalandSpace, Integer> distance = new HashMap<>(Map.of(board.key(), 0));
        Deque<SagalandSpace> queue = new ArrayDeque<>(List.of(board.key()));
        while (!queue.isEmpty()) {
            SagalandSpace at = queue.remove();
            for (SagalandSpace next : board.neighbours(at))
                if (distance.putIfAbsent(next, distance.get(at) + 1) == null)
                    queue.add(next);
        }
        return distance;
    }

    /**
     * Plays the game to its end, checking the legal actions and the outcome of each action. The choices are random, but
     * often to name a tree, to use magic or to move towards the key, so that cards are won.
     */
    private static SagalandOracle playRandomGame(int nPlayers, long seed, SagalandParameters params) {
        SagalandOracle oracle = new SagalandOracle((SagalandGameState) newGame(nPlayers, seed, params).getGameState());
        Map<SagalandSpace, Integer> distance = distancesToKey(params.getBoard());
        Random rnd = new Random(seed);
        int maxRounds = (int) params.getParameterValue("maxRounds");
        // a turn is at most 4 actions: roll, two moves (back to the key), and name a tree or stay
        for (int i = 0; !oracle.isOver(); i++) {
            assertTrue("the game does not end", i < maxRounds * nPlayers * 4);
            List<AbstractAction> actions = FM.computeAvailableActions(oracle.state);
            assertSameActions(oracle.legalActions(), actions);
            List<AbstractAction> names = actions.stream().filter(a -> a instanceof NameTree).toList();
            Optional<AbstractAction> nearest = actions.stream().filter(a -> a instanceof MovePiece)
                    .min(Comparator.comparing(a -> distance.get(((MovePiece) a).to)));
            // towards the castle, changing the card, and one of the trees
            List<AbstractAction> magic = new ArrayList<>(actions.stream().filter(a -> a instanceof ChangeCard
                    || a instanceof MagicMove m && m.to.type() != SpaceType.TREE).toList());
            List<AbstractAction> toTrees = actions.stream()
                    .filter(a -> a instanceof MagicMove m && m.to.type() == SpaceType.TREE).toList();
            if (!toTrees.isEmpty()) magic.add(toTrees.get(rnd.nextInt(toTrees.size())));
            AbstractAction choice = actions.get(rnd.nextInt(actions.size()));
            if (!names.isEmpty() && rnd.nextInt(3) > 0)
                choice = names.get(rnd.nextInt(names.size()));
            else if (!magic.isEmpty() && rnd.nextInt(2) > 0)
                choice = magic.get(rnd.nextInt(magic.size()));
            else if (nearest.isPresent() && rnd.nextInt(3) > 0)
                choice = nearest.get();
            oracle.play(choice);
            if (i % 10 == 0)
                oracle.checkCopy(rnd.nextInt(nPlayers));
        }
        return oracle;
    }

    // games for 2 players up to this number, which between them must use every rule
    private static void playRandomGames(int maxPlayers, int gamesEach, SagalandParameters params) {
        Map<String, Integer> counts = new TreeMap<>();
        for (int nPlayers = 2; nPlayers <= maxPlayers; nPlayers++)
            for (int seed = 1; seed <= gamesEach; seed++) {
                SagalandOracle oracle = playRandomGame(nPlayers, seed, params);
                counts.merge("won on cards", oracle.isWonOnCards() ? 1 : 0, Integer::sum);
                counts.merge("right trees", oracle.nRight, Integer::sum);
                counts.merge("wrong trees", oracle.nWrong, Integer::sum);
                counts.merge("sent home", oracle.nSentHome, Integer::sum);
                counts.merge("magic to a tree", oracle.nMagicToTree, Integer::sum);
                counts.merge("magic past the bridge", oracle.nMagicPastBridge, Integer::sum);
                counts.merge("magic to the key", oracle.nMagicToKey, Integer::sum);
                counts.merge("cards changed", oracle.nChanged, Integer::sum);
            }
        assertFalse(counts.toString(), counts.containsValue(0));
    }

    @Test(timeout = 20000)
    public void randomGamesFollowTheRulesUntilSomebodyWins() {
        playRandomGames(6, 3, new SagalandParameters());
    }

    @Test(timeout = 20000)
    public void randomMarathonsFollowTheRulesUntilTheLastCard() {
        playRandomGames(6, 3, params("marathon", true));
    }

    @Test(timeout = 20000)
    public void randomGamesWithFewTreasuresFollowTheRulesUntilTheLastCard() {
        playRandomGames(3, 8, params("fewTreasures", true));
    }

    @Test(timeout = 20000)
    public void shortRandomGamesEndAtTheRoundLimit() {
        for (SagalandParameters params : List.of(params("maxRounds", 15), params("maxRounds", 15, "marathon", true),
                params("maxRounds", 15, "fewTreasures", true))) {
            int maxPlayers = params.fewTreasures ? 3 : 6, atLimit = 0;
            for (int seed = 1; seed <= 20; seed++)
                if (!playRandomGame(2 + seed % (maxPlayers - 1), seed, params).isWonOnCards()) atLimit++;
            assertTrue(atLimit > 0);
        }
    }
}
