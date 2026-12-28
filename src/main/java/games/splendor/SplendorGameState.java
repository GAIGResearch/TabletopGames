package games.splendor;

import core.AbstractGameState;
import core.AbstractParameters;
import core.components.Component;
import core.components.Deck;
import games.GameType;
import games.splendor.SplendorParameters.GemTaking;
import games.splendor.SplendorParameters.NobleAcquisition;
import games.splendor.components.Gem;
import games.splendor.components.NobleCard;
import games.splendor.components.DevelopmentCard;
import utilities.DeterminisationUtilities;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import static games.splendor.SplendorParameters.N_LEVELS;

/**
 * supply - the gems not held by any player, indexed by Gem
 * gems - the gems held by each player, indexed by player and then Gem
 * goldSupply - the gold not held by any player
 * gold - the gold held by each player
 * drawDecks, markets - the face-down and face-up cards that no player has taken, one deck for each level
 * developments - the development cards each player has bought
 * reservations - the cards each player has reserved from a market
 * privateReservations - the cards each player has reserved from a draw deck
 * availableNobles - the nobles that no player has attracted
 * nobles - the nobles each player has attracted
 */
public class SplendorGameState extends AbstractGameState {

    int[] supply;
    int[][] gems;
    int goldSupply;
    int[] gold;
    List<Deck<DevelopmentCard>> drawDecks, markets;
    List<Deck<DevelopmentCard>> developments, reservations, privateReservations;
    Deck<NobleCard> availableNobles;
    List<Deck<NobleCard>> nobles;

    public SplendorGameState(AbstractParameters parameters, int nPlayers) {
        super(parameters, nPlayers);
    }

    @Override
    protected GameType _getGameType() {
        return GameType.Splendor;
    }

    @Override
    protected List<Component> _getAllComponents() {
        List<Component> components = new ArrayList<>();
        components.addAll(drawDecks);
        components.addAll(markets);
        components.addAll(developments);
        components.addAll(reservations);
        components.addAll(privateReservations);
        components.add(availableNobles);
        components.addAll(nobles);
        return components;
    }

    public SplendorParameters getParams() {
        return (SplendorParameters) gameParameters;
    }

    public int getSupply(Gem gem) {
        return supply[gem.ordinal()];
    }

    public int getGems(int player, Gem gem) {
        return gems[player][gem.ordinal()];
    }

    public int getGoldSupply() {
        return goldSupply;
    }

    public int getGold(int player) {
        return gold[player];
    }

    /**
     * The number of gems and gold held by the player
     */
    public int getTokenCount(int player) {
        return Arrays.stream(gems[player]).sum() + gold[player];
    }

    /**
     * The number of tokens that the player must return at the end of their turn.
     */
    public int getExcessTokens(int player) {
        return getParams().returnExcess ? Math.max(0, getTokenCount(player) - getParams().tokenLimit) : 0;
    }

    // the number of tokens that the player may take
    private int getTokenSpace(int player) {
        return getParams().returnExcess ? Integer.MAX_VALUE : getParams().tokenLimit - getTokenCount(player);
    }

    public Deck<DevelopmentCard> getDrawDeck(int level) {
        return drawDecks.get(level - 1);
    }

    public Deck<DevelopmentCard> getMarket(int level) {
        return markets.get(level - 1);
    }

    public Deck<DevelopmentCard> getDevelopments(int player) {
        return developments.get(player);
    }

    public Deck<DevelopmentCard> getReservations(int player) {
        return reservations.get(player);
    }

    public Deck<DevelopmentCard> getPrivateReservations(int player) {
        return privateReservations.get(player);
    }

    public Deck<NobleCard> getAvailableNobles() {
        return availableNobles;
    }

    public Deck<NobleCard> getNobles(int player) {
        return nobles.get(player);
    }

    /**
     * The number of cards the player has bought of each colour, indexed by Gem.
     */
    public int[] getColourCounts(int player) {
        int[] counts = new int[Gem.values().length];
        for (DevelopmentCard card : getDevelopments(player).getComponents()) counts[card.colour.ordinal()]++;
        return counts;
    }

    public int getDistinctColours(int player) {
        int distinct = 0;
        for (int count : getColourCounts(player))
            if (count > 0) distinct++;
        return distinct;
    }

    /**
     * The reduction in the cost of a card for the player, indexed by Gem.
     */
    public int[] getBonuses(int player) {
        int[] bonuses = new int[Gem.values().length];
        for (DevelopmentCard card : getDevelopments(player).getComponents()) bonuses[card.colour.ordinal()] += card.bonus;
        return bonuses;
    }

    /**
     * The most gems that the player can pay for the card, indexed by Gem.
     */
    public int[] getPayment(int player, DevelopmentCard card, int[] bonuses) {
        int[] payment = new int[Gem.values().length];
        for (Gem gem : Gem.values())
            payment[gem.ordinal()] = Math.min(costAfterBonuses(card, gem, bonuses), getGems(player, gem));
        return payment;
    }

    /**
     * The least gold that the player can pay for the card.
     */
    public int getGoldRequired(int player, DevelopmentCard card, int[] bonuses) {
        int required = 0;
        for (Gem gem : Gem.values())
            required += Math.max(0, costAfterBonuses(card, gem, bonuses) - getGems(player, gem));
        return required;
    }

    private int costAfterBonuses(DevelopmentCard card, Gem gem, int[] bonuses) {
        return Math.max(0, card.getCost(gem) - bonuses[gem.ordinal()]);
    }

    public boolean canPayFor(int player, DevelopmentCard card, int[] bonuses) {
        return getGoldRequired(player, card, bonuses) <= gold[player];
    }

    /**
     * The most gems that the player may take in a turn as a mixture.
     */
    public int getTakeCount(int player) {
        SplendorParameters params = getParams();
        int available = 0;
        for (Gem gem : Gem.values()) available += getTakeMaximum(gem);
        int count = Math.min(Math.min(available, params.takeLimit), getTokenSpace(player));
        return params.gemTaking == GemTaking.EXACT_LIMIT && count < params.takeLimit ? 0 : count;
    }

    /**
     * The most of the gem that a player may take in a turn as part of a mixture.
     */
    public int getTakeMaximum(Gem gem) {
        SplendorParameters params = getParams();
        int limit = params.gemTaking == GemTaking.DIFFERENT_OR_SAME || getSupply(gem) < params.sameColourMinimumSupply
                ? 1 : params.sameColourLimit;
        return Math.min(getSupply(gem), limit);
    }

    /**
     * Whether the player may take SplendorParameters.sameColourLimit of the gem and nothing else.
     */
    public boolean canTakeSame(int player, Gem gem) {
        SplendorParameters params = getParams();
        return params.gemTaking == GemTaking.DIFFERENT_OR_SAME && params.sameColourLimit > 1
                && getSupply(gem) >= Math.max(params.sameColourLimit, params.sameColourMinimumSupply)
                && getTokenSpace(player) >= params.sameColourLimit;
    }

    public boolean canExchange(int player, Gem give, Gem receive) {
        SplendorParameters params = getParams();
        return params.exchangeEnabled && give != receive
                && getGems(player, give) >= params.exchangeCost
                && getSupply(receive) >= params.exchangeGain
                && getTokenSpace(player) >= params.exchangeGain - params.exchangeCost;
    }

    public int getReservationCount(int player) {
        return getReservations(player).getSize() + getPrivateReservations(player).getSize();
    }

    public boolean canReserve(int player, DevelopmentCard card) {
        return getParams().marketReservations() && getMarket(card.level).contains(card)
                && canReserveWithFee(player, card.colour);
    }

    /**
     * @param feeGem the gem used to pay the fee (or null if there is no fee)
     */
    public boolean canReserveFromDeck(int player, int level, Gem feeGem) {
        return getParams().privateReservations() && getDrawDeck(level).getSize() > 0
                && (feeGem == null) == (getParams().reservationFee == 0)
                && canReserveWithFee(player, feeGem);
    }

    private boolean canReserveWithFee(int player, Gem feeGem) {
        int fee = getParams().reservationFee;
        return getReservationCount(player) < getParams().reservationLimit
                && (fee == 0 || getGems(player, feeGem) >= fee);
    }

    /**
     * Also gives the player their gold for making a reservation.
     */
    public void payReservationFee(int player, Gem feeGem) {
        SplendorParameters params = getParams();
        if (params.reservationFee > 0) gainGems(player, feeGem, -params.reservationFee);
        gainGold(player, Math.min(Math.min(params.reservationGold, goldSupply), getTokenSpace(player)));
    }

    /**
     * The available nobles that the player meets the requirements of.
     */
    public List<NobleCard> getEligibleNobles(int player) {
        if (getNobles(player).getSize() >= getParams().nobleLimit) return List.of();
        int[] counts = getColourCounts(player);
        return availableNobles.stream().filter(noble -> noble.isSatisfiedBy(counts)).toList();
    }

    public boolean canAttractNoble(int player, NobleCard noble) {
        return (getParams().nobleAcquisition == NobleAcquisition.AS_ACTION || getGamePhase() == SplendorPhase.CHOOSE_NOBLE)
                && getEligibleNobles(player).contains(noble);
    }

    public void attractNoble(int player, NobleCard noble) {
        availableNobles.remove(noble);
        getNobles(player).add(noble);
    }

    /**
     * Takes the gems from the supply (or returns them if the amount is negative)
     */
    public void gainGems(int player, Gem gem, int amount) {
        int i = gem.ordinal();
        if (supply[i] < amount || gems[player][i] + amount < 0)
            throw new IllegalStateException("Player " + player + " cannot gain " + amount + " " + gem);
        supply[i] -= amount;
        gems[player][i] += amount;
    }

    /**
     * Takes the gold from the supply (or returns it if the amount is negative)
     */
    public void gainGold(int player, int amount) {
        if (goldSupply < amount || gold[player] + amount < 0)
            throw new IllegalStateException("Player " + player + " cannot gain " + amount + " gold");
        goldSupply -= amount;
        gold[player] += amount;
    }

    /**
     * @param returnedGems indexed by Gem
     */
    public void returnToSupply(int player, int[] returnedGems, int returnedGold) {
        for (Gem gem : Gem.values()) gainGems(player, gem, -returnedGems[gem.ordinal()]);
        gainGold(player, -returnedGold);
    }

    /**
     * Also replaces the card from the draw deck.
     */
    public void takeFromMarket(DevelopmentCard card) {
        Deck<DevelopmentCard> market = getMarket(card.level);
        Deck<DevelopmentCard> drawDeck = getDrawDeck(card.level);
        market.remove(card);
        if (drawDeck.getSize() > 0) market.addToBottom(drawDeck.draw());
    }

    @Override
    protected SplendorGameState _copy(int playerId) {
        SplendorGameState copy = new SplendorGameState(gameParameters, nPlayers);
        copy.supply = supply.clone();
        copy.gems = Arrays.stream(gems).map(int[]::clone).toArray(int[][]::new);
        copy.goldSupply = goldSupply;
        copy.gold = gold.clone();
        copy.drawDecks = copyOf(drawDecks);
        copy.markets = copyOf(markets);
        copy.developments = copyOf(developments);
        copy.reservations = copyOf(reservations);
        copy.privateReservations = copyOf(privateReservations);
        copy.availableNobles = availableNobles.copy();
        copy.nobles = copyOf(nobles);
        return copy;
    }

    private <C extends Component> List<Deck<C>> copyOf(List<Deck<C>> decks) {
        List<Deck<C>> copies = new ArrayList<>(decks.size());
        for (Deck<C> deck : decks) copies.add(deck.copy());
        return copies;
    }

    @Override
    public void redeterminise(int playerId) {
        // the level of a private reservation is public, so cards are only exchanged with others of the same level
        for (int level = 1; level <= N_LEVELS; level++) {
            int cardLevel = level;
            List<Deck<DevelopmentCard>> decks = new ArrayList<>(privateReservations);
            decks.add(getDrawDeck(level));
            DeterminisationUtilities.reshuffle(playerId, decks, card -> card.level == cardLevel, redeterminisationRnd);
        }
    }

    @Override
    public double getGameScore(int playerId) {
        int score = getNobles(playerId).getSize() * getParams().noblePrestige;
        for (DevelopmentCard card : getDevelopments(playerId).getComponents()) score += card.prestige;
        return score;
    }

    @Override
    public double getTiebreak(int playerId, int tier) {
        return switch (getParams().tieBreak) {
            case FEWEST_CARDS -> -getDevelopments(playerId).getSize();
            case MOST_COLOURS -> getDistinctColours(playerId);
            case NONE -> Double.MAX_VALUE;
        };
    }

    @Override
    public int getTiebreakLevels() {
        return 1;
    }

    @Override
    protected double _getHeuristicScore(int playerId) {
        // a win is 1, a draw 0.5, and a loss or a timeout 0
        if (!isNotTerminal()) return Math.max(0, (getPlayerResults()[playerId].value + 1) / 2.0);
        // reaching the target is not yet a win, as the other players may finish the round
        return Math.min(0.99, getGameScore(playerId) / getParams().targetPrestige);
    }

    @Override
    protected boolean _equals(Object o) {
        return o instanceof SplendorGameState other
                && Arrays.equals(supply, other.supply) && Arrays.deepEquals(gems, other.gems)
                && goldSupply == other.goldSupply && Arrays.equals(gold, other.gold)
                && drawDecks.equals(other.drawDecks) && markets.equals(other.markets)
                && developments.equals(other.developments) && reservations.equals(other.reservations)
                && privateReservations.equals(other.privateReservations)
                && availableNobles.equals(other.availableNobles) && nobles.equals(other.nobles);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), Arrays.hashCode(supply), Arrays.deepHashCode(gems), goldSupply,
                Arrays.hashCode(gold), drawDecks, markets, developments, reservations, privateReservations,
                availableNobles, nobles);
    }
}
