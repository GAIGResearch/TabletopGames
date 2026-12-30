package games.sagaland;

import core.CoreConstants.GameResult;
import core.actions.AbstractAction;
import games.sagaland.actions.ChangeCard;
import games.sagaland.actions.MagicMove;
import games.sagaland.actions.MovePiece;
import games.sagaland.actions.NameTree;
import games.sagaland.actions.RollDice;
import games.sagaland.actions.StayAtKey;
import games.sagaland.components.SpaceType;
import games.sagaland.components.Treasure;

import java.util.*;

import static games.sagaland.SagalandTestUtils.*;
import static org.junit.Assert.*;

/**
 * Follows a game by the rules, using only the links of the board, where the treasures and cards were at the start, the
 * actions taken and the dice rolled. It says what the legal actions are, and compares the state with what it expects.
 */
class SagalandOracle {

    final SagalandGameState state;
    int nRight, nWrong, nSentHome, nMagicToTree, nMagicPastBridge, nMagicToKey, nChanged;

    private final SagalandBoard board;
    // whether the game goes on until every card is won
    private final boolean allCards;
    private final int nPlayers, nCards, cardsToWin, maxRounds;
    // the trees with a treasure
    private final Set<SagalandSpace> trees = new HashSet<>();
    private final Treasure[] treasures;
    private final List<Treasure> deck;
    private final SagalandSpace[] positions;
    private final List<Set<SagalandSpace>> known = new ArrayList<>();
    private final List<List<Treasure>> cards = new ArrayList<>();
    // the trees wrongly named for each treasure
    private final Map<Treasure, Set<SagalandSpace>> wrong = new EnumMap<>(Treasure.class);
    private int player, round;
    private boolean over, wonOnCards;
    private List<Integer> dice;
    // whether the current player's piece came to the key this turn
    private boolean landedOnKey;

    /** For a game that has just been set up. */
    SagalandOracle(SagalandGameState state) {
        this.state = state;
        board = state.getBoard();
        nPlayers = state.getNPlayers();
        boolean few = state.getParams().fewTreasures;
        allCards = few || state.getParams().marathon;
        nCards = few ? 5 : 13;
        cardsToWin = state.getParams().cardsToWin;
        for (String tree : few ? FEW_TREES : ALL_TREES)
            trees.add(space(tree));
        maxRounds = (int) state.getParams().getParameterValue("maxRounds");
        treasures = state.treasures.clone();
        deck = new ArrayList<>(deck(state));
        assertEquals(nCards, deck.size());
        assertEquals(new HashSet<>(deck), treasuresUnderTrees(state));
        positions = new SagalandSpace[nPlayers];
        for (int p = 0; p < nPlayers; p++) {
            known.add(new HashSet<>());
            cards.add(new ArrayList<>());
        }
        for (Treasure treasure : Treasure.values())
            wrong.put(treasure, new HashSet<>());
        readDice();
        check();
    }

    // checks that each of the trees has a treasure and the others have none
    private Set<Treasure> treasuresUnderTrees(SagalandGameState state) {
        Set<Treasure> found = new HashSet<>();
        for (SagalandSpace tree : board.trees())
            if (trees.contains(tree)) found.add(state.treasures[tree.tree()]);
            else assertNull(tree.name(), state.treasures[tree.tree()]);
        assertFalse(found.contains(null));
        return found;
    }

    boolean isOver() {
        return over;
    }

    private boolean onKey() {
        return positions[player] == board.key();
    }

    // the numbers rolled can only come from the state
    private void readDice() {
        assertRolled(state);
        dice = new ArrayList<>(state.dice);
    }

    Set<AbstractAction> legalActions() {
        Set<AbstractAction> legal = new HashSet<>();
        for (int die : dice)
            for (SagalandSpace to : reached(die))
                legal.add(new MovePiece(die, to));
        // two numbers left means that neither die has been used
        if (dice.size() == 2 && dice.get(0).equals(dice.get(1))) {
            for (SagalandSpace tree : trees)
                if (!Arrays.asList(positions).contains(tree)) legal.add(new MagicMove(tree));
            if (!onKey())
                legal.add(new MagicMove(space(onCastleRoad() ? "Key" : "Castle 1")));
            if (deck.size() > 1) legal.add(new ChangeCard());
        }
        if (onKey() && (landedOnKey || dice.isEmpty())) {
            legal.add(landedOnKey ? new StayAtKey() : new RollDice());
            Treasure wanted = deck.get(0);
            for (SagalandSpace tree : board.trees())
                if (canBeUnder(player, tree, wanted))
                    legal.add(new NameTree(wanted, tree));
        }
        return legal;
    }

    private boolean onCastleRoad() {
        return positions[player] != null && positions[player].type() == SpaceType.CASTLE;
    }

    private boolean canBeUnder(int p, SagalandSpace tree, Treasure treasure) {
        if (!trees.contains(tree)) return false;
        for (SagalandSpace seen : known.get(p))
            if (treasures[seen.tree()] == treasure) return seen == tree;
        return !known.get(p).contains(tree) && !wrong.get(treasure).contains(tree);
    }

    private Set<SagalandSpace> reached(int n) {
        Set<SagalandSpace> ends = new HashSet<>();
        if (positions[player] == null) walk(null, board.start(), n - 1, ends);
        else walk(null, positions[player], n, ends);
        return ends;
    }

    private void walk(SagalandSpace from, SagalandSpace at, int n, Set<SagalandSpace> ends) {
        if (n == 0) {
            ends.add(at);
            return;
        }
        for (SagalandSpace next : board.neighbours(at))
            if (next != from) walk(at, next, n - 1, ends);
    }

    /** Takes the action in the game, and compares the outcome with the rules. */
    void play(AbstractAction action) {
        FM.next(state, action);
        boolean turnOver = true;
        if (action instanceof RollDice) {
            readDice();
            turnOver = false;
        } else if (action instanceof MovePiece m) {
            dice.remove((Integer) m.die);
            land(m.to);
            turnOver = dice.isEmpty() && !landedOnKey;
        } else if (action instanceof MagicMove m) {
            if (trees.contains(m.to)) nMagicToTree++;
            else if (m.to == board.key()) nMagicToKey++;
            else nMagicPastBridge++;
            dice.clear();
            land(m.to);
            turnOver = !landedOnKey;
        } else if (action instanceof ChangeCard) {
            nChanged++;
            dice.clear();
            // the new order can only come from the state
            List<Treasure> shuffled = deck(state);
            assertEquals(deck.size(), shuffled.size());
            assertEquals(new HashSet<>(deck), new HashSet<>(shuffled));
            deck.clear();
            deck.addAll(shuffled);
        } else if (action instanceof NameTree n) {
            known.get(player).add(n.tree);
            if (treasures[n.tree.tree()] == n.treasure) {
                nRight++;
                cards.get(player).add(deck.remove(0));
                known.forEach(k -> k.add(n.tree));
                wonOnCards = deck.isEmpty() || !allCards && cards.get(player).size() == cardsToWin;
                over = wonOnCards;
            } else {
                nWrong++;
                wrong.get(n.treasure).add(n.tree);
                positions[player] = null;
            }
        }
        if (turnOver && !over) {
            landedOnKey = false;
            player = (player + 1) % nPlayers;
            if (player == 0) round++;
            over = round == maxRounds;
            if (!over) {
                dice = new ArrayList<>();
                if (!onKey()) readDice();
            }
        }
        check();
    }

    private void land(SagalandSpace to) {
        for (int p = 0; p < nPlayers; p++)
            if (p != player && positions[p] == to) {
                positions[p] = null;
                nSentHome++;
            }
        positions[player] = to;
        if (trees.contains(to)) known.get(player).add(to);
        landedOnKey = onKey();
    }

    private void check() {
        assertArrayEquals(positions, state.positions);
        assertArrayEquals("the treasures do not move", treasures, state.treasures);
        assertEquals(deck, deck(state));
        int found = deck.size();
        for (int p = 0; p < nPlayers; p++) {
            assertEquals(new HashSet<>(cards.get(p)), new HashSet<>(cards(state, p)));
            assertEquals(cards.get(p).size(), state.getGameScore(p), 0);
            found += state.getWonCards(p).getSize();
            for (SagalandSpace tree : board.trees()) {
                assertEquals(known.get(p).contains(tree), state.seen[p][tree.tree()]);
                for (Treasure treasure : Treasure.values())
                    assertEquals(wrong.get(treasure).contains(tree), state.ruledOut[tree.tree()][treasure.ordinal()]);
            }
        }
        assertEquals("cards in the game", nCards, found);
        assertEquals(round, state.getRoundCounter());
        assertEquals("over", over, !state.isNotTerminal());
        if (over) {
            checkResults();
            return;
        }
        assertEquals(player, state.getCurrentPlayer());
        assertEquals(dice, state.dice);
        assertEquals(dice.isEmpty() && !landedOnKey ? SagalandPhase.AT_KEY : SagalandPhase.MOVING, state.getGamePhase());
        for (int p = 0; p < nPlayers; p++)
            assertEquals(cards.get(p).size() / (double) (allCards ? nCards : cardsToWin), state.getHeuristicScore(p), 1e-9);
    }

    private void checkResults() {
        int most = cards.stream().mapToInt(List::size).max().orElseThrow();
        long nMost = cards.stream().filter(c -> c.size() == most).count();
        for (int p = 0; p < nPlayers; p++) {
            GameResult expected = cards.get(p).size() < most ? GameResult.LOSE_GAME
                    : nMost > 1 ? GameResult.DRAW_GAME : GameResult.WIN_GAME;
            assertEquals("player " + p, expected, state.getPlayerResults()[p]);
        }
    }

    /** Whether the game ended with a card won, not at the round limit. */
    boolean isWonOnCards() {
        return wonOnCards;
    }

    /** A copy for the player has what they know, and nothing that they know to be wrong. */
    void checkCopy(int p) {
        SagalandGameState copy = (SagalandGameState) state.copy(p);
        assertEquals(treasuresUnderTrees(state), treasuresUnderTrees(copy));
        for (SagalandSpace tree : trees)
            assertTrue(tree + " for player " + p, known.get(p).contains(tree)
                    ? copy.treasures[tree.tree()] == treasures[tree.tree()]
                    : !wrong.get(copy.treasures[tree.tree()]).contains(tree));
        if (!deck.isEmpty()) assertEquals(deck.get(0), copy.getWantedTreasure());
        assertEquals(new HashSet<>(deck), new HashSet<>(deck(copy)));
        assertArrayEquals(positions, copy.positions);
    }
}
