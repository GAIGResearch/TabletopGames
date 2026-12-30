package games.sagaland;

import core.AbstractGameState;
import core.AbstractParameters;
import core.components.Component;
import core.components.Deck;
import evaluation.metrics.Event;
import games.GameType;
import games.sagaland.components.SpaceType;
import games.sagaland.components.Treasure;
import games.sagaland.components.TreasureCard;
import utilities.DeterminisationUtilities;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Sagaland: players look for the treasures hidden under the trees of the forest, and tell the king where they are.
 */
public class SagalandGameState extends AbstractGameState {

    // the space each player's piece is on, or null in the village
    SagalandSpace[] positions;
    // the treasure under each tree, in the order of SagalandBoard.trees(), or null if the tree is not used
    Treasure[] treasures;
    // [player][tree] whether the player knows the treasure under the tree
    boolean[][] seen;
    // [tree][treasure] whether a player has wrongly named the tree for the treasure, so all know it is not there
    boolean[][] ruledOut;
    // the top card is face up, and shows the treasure the king asks for
    Deck<TreasureCard> drawDeck;
    // the cards each player has won
    List<Deck<TreasureCard>> wonCards;
    // the numbers rolled that the current player has still to use
    List<Integer> dice;

    public SagalandGameState(AbstractParameters gameParameters, int nPlayers) {
        super(gameParameters, nPlayers);
    }

    @Override
    protected GameType _getGameType() {
        return GameType.Sagaland;
    }

    @Override
    protected List<Component> _getAllComponents() {
        List<Component> components = new ArrayList<>(wonCards);
        components.add(drawDeck);
        return components;
    }

    public SagalandParameters getParams() {
        return (SagalandParameters) gameParameters;
    }

    public SagalandBoard getBoard() {
        return getParams().getBoard();
    }

    public SagalandSpace getPosition(int player) {
        return positions[player];
    }

    public Deck<TreasureCard> getDrawDeck() {
        return drawDeck;
    }

    public Deck<TreasureCard> getWonCards(int player) {
        return wonCards.get(player);
    }

    public List<Integer> getDice() {
        return Collections.unmodifiableList(dice);
    }

    /**
     * The treasure the king asks for, or null if every card has been won.
     */
    public Treasure getWantedTreasure() {
        return drawDeck.getSize() == 0 ? null : drawDeck.peek().treasure;
    }

    /**
     * The treasure under the tree, or null if the player does not know it.
     */
    public Treasure getKnownTreasure(int player, SagalandSpace tree) {
        return seen[player][tree.tree()] ? treasures[tree.tree()] : null;
    }

    /**
     * Whether the treasure may be under the tree, as far as the player knows.
     */
    public boolean mayHide(int player, SagalandSpace tree, Treasure treasure) {
        if (seen[player][tree.tree()]) return treasures[tree.tree()] == treasure;
        if (!hidesTreasure(tree) || isRuledOut(treasure, tree)) return false;
        for (int t = 0; t < treasures.length; t++)
            if (seen[player][t] && treasures[t] == treasure) return false;
        return true;
    }

    /**
     * Whether there is a tree beside the space, with a treasure under it.
     */
    public boolean hidesTreasure(SagalandSpace space) {
        return space.type() == SpaceType.TREE && treasures[space.tree()] != null;
    }

    public boolean isOnKey(int player) {
        return getBoard().key().equals(positions[player]);
    }

    public boolean mayNameTree() {
        // a player who starts their turn on the key and rolls the dice must leave before they may name a tree
        return isOnKey(getCurrentPlayer())
                && (getGamePhase() == SagalandPhase.AT_KEY || dice.size() < SagalandParameters.N_DICE);
    }

    /**
     * Whether the current player has just rolled a double, which they may use for magic.
     */
    public boolean mayUseMagic() {
        return dice.size() == SagalandParameters.N_DICE && dice.stream().distinct().count() == 1;
    }

    /**
     * The spaces the current player's piece may go to by magic.
     */
    public List<SagalandSpace> getMagicDestinations() {
        List<SagalandSpace> destinations = new ArrayList<>();
        for (SagalandSpace tree : getBoard().trees())
            if (hidesTreasure(tree) && !Arrays.asList(positions).contains(tree))
                destinations.add(tree);
        SagalandSpace position = positions[getCurrentPlayer()];
        if (position != null && position.type() == SpaceType.CASTLE)
            destinations.add(getBoard().key());
        else if (!isOnKey(getCurrentPlayer()))
            destinations.add(getBoard().pastBridge());
        return destinations;
    }

    /**
     * Whether the draw deck may be shuffled by magic to change the wanted treasure.
     */
    public boolean mayChangeCard() {
        return mayUseMagic() && drawDeck.getSize() > 1;
    }

    public void useAllDice() {
        dice.clear();
    }

    public void shuffleDrawDeck() {
        drawDeck.shuffle(rnd);
    }

    /**
     * Rolls the dice for the current player, who must then move.
     */
    public void rollDice() {
        dice = new ArrayList<>();
        for (int i = 0; i < SagalandParameters.N_DICE; i++)
            dice.add(rnd.nextInt(getParams().diceSides) + 1);
        setGamePhase(SagalandPhase.MOVING);
        logEvent(Event.GameEvent.GAME_EVENT, () -> "Player " + getCurrentPlayer() + " rolls "
                + dice.stream().map(String::valueOf).collect(Collectors.joining(" and ")));
    }

    public void useDie(int number) {
        if (!dice.remove((Integer) number))
            throw new IllegalStateException("There is no " + number + " to use in " + dice);
    }

    /**
     * Puts the current player's piece on the space. Another piece there goes back to the village, and the player looks
     * under a tree beside it.
     */
    public void movePieceTo(SagalandSpace space) {
        for (int p = 0; p < nPlayers; p++)
            if (space.equals(positions[p])) returnToVillage(p);
        positions[getCurrentPlayer()] = space;
        if (hidesTreasure(space)) lookUnder(getCurrentPlayer(), space);
    }

    public void returnToVillage(int player) {
        positions[player] = null;
    }

    public void lookUnder(int player, SagalandSpace tree) {
        seen[player][tree.tree()] = true;
    }

    public boolean isUnder(Treasure treasure, SagalandSpace tree) {
        return treasures[tree.tree()] == treasure;
    }

    /**
     * Makes it known to all that the treasure is not under the tree.
     */
    public void ruleOut(Treasure treasure, SagalandSpace tree) {
        ruledOut[tree.tree()][treasure.ordinal()] = true;
    }

    public boolean isRuledOut(Treasure treasure, SagalandSpace tree) {
        return ruledOut[tree.tree()][treasure.ordinal()];
    }

    /**
     * Gives the current player the card for the wanted treasure.
     */
    public void winCard() {
        wonCards.get(getCurrentPlayer()).add(drawDeck.draw());
    }

    @Override
    protected SagalandGameState _copy(int playerId) {
        SagalandGameState copy = new SagalandGameState(gameParameters, nPlayers);
        copy.positions = positions.clone();
        copy.treasures = treasures.clone();
        copy.seen = copyOf(seen);
        copy.ruledOut = copyOf(ruledOut);
        copy.drawDeck = drawDeck.copy();
        copy.wonCards = new ArrayList<>();
        for (Deck<TreasureCard> deck : wonCards)
            copy.wonCards.add(deck.copy());
        copy.dice = new ArrayList<>(dice);
        return copy;
    }

    private static boolean[][] copyOf(boolean[][] array) {
        boolean[][] copy = new boolean[array.length][];
        for (int i = 0; i < array.length; i++)
            copy[i] = array[i].clone();
        return copy;
    }

    @Override
    public void redeterminise(int playerId) {
        DeterminisationUtilities.reshuffle(playerId, List.of(drawDeck), c -> true, redeterminisationRnd);
        List<Integer> trees = new ArrayList<>();
        for (int t = 0; t < treasures.length; t++)
            if (treasures[t] != null && !seen[playerId][t]) trees.add(t);
        List<Treasure> hidden = new ArrayList<>(trees.stream().map(t -> treasures[t]).toList());
        Collections.shuffle(trees, redeterminisationRnd);
        Collections.shuffle(hidden, redeterminisationRnd);
        // those with the fewest possible trees first, so that hideTreasures seldom has to go back
        hidden.sort(Comparator.comparingLong(h -> trees.stream().filter(t -> !ruledOut[t][h.ordinal()]).count()));
        hideTreasures(hidden, trees);
    }

    /**
     * Puts each treasure under one of the trees, where it has not been ruled out. Returns false if this is impossible.
     */
    private boolean hideTreasures(List<Treasure> hidden, List<Integer> trees) {
        if (hidden.isEmpty()) return true;
        Treasure treasure = hidden.get(0);
        for (int tree : trees) {
            if (ruledOut[tree][treasure.ordinal()]) continue;
            List<Integer> otherTrees = new ArrayList<>(trees);
            otherTrees.remove((Integer) tree);
            if (hideTreasures(hidden.subList(1, hidden.size()), otherTrees)) {
                treasures[tree] = treasure;
                return true;
            }
        }
        return false;
    }

    @Override
    public double getGameScore(int playerId) {
        return wonCards.get(playerId).getSize();
    }

    @Override
    protected double _getHeuristicScore(int playerId) {
        if (!isNotTerminal())
            return getPlayerResults()[playerId].value;
        int nCards = (int) Arrays.stream(treasures).filter(Objects::nonNull).count();
        return getGameScore(playerId) / (getParams().isPlayedToLastCard() ? nCards : getParams().cardsToWin);
    }

    @Override
    protected boolean _equals(Object o) {
        return o instanceof SagalandGameState other && Arrays.equals(positions, other.positions)
                && Arrays.equals(treasures, other.treasures) && Arrays.deepEquals(seen, other.seen)
                && Arrays.deepEquals(ruledOut, other.ruledOut) && drawDeck.equals(other.drawDeck)
                && wonCards.equals(other.wonCards) && dice.equals(other.dice);
    }

    @Override
    public int hashCode() {
        // the ordinals of the treasures, as the hash of an enum differs from one run to the next
        int[] hidden = Arrays.stream(treasures).mapToInt(t -> t == null ? -1 : t.ordinal()).toArray();
        return Objects.hash(super.hashCode(), Arrays.hashCode(positions), Arrays.hashCode(hidden),
                Arrays.deepHashCode(seen), Arrays.deepHashCode(ruledOut), drawDeck, wonCards, dice);
    }

    @Override
    public String toString() {
        StringBuilder out = new StringBuilder("The king asks for: " + getWantedTreasure() + "\n");
        for (int p = 0; p < nPlayers; p++)
            out.append("Player ").append(p).append(": ").append(positions[p] == null ? "Village" : positions[p])
                    .append(", ").append(wonCards.get(p).getSize()).append(" cards\n");
        return out.append("Dice: ").append(dice).toString();
    }
}
