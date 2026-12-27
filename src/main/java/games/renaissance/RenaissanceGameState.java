package games.renaissance;

import core.AbstractGameState;
import core.AbstractParameters;
import core.components.Component;
import core.components.Deck;
import games.GameType;
import games.renaissance.RenaissanceParameters.Gathering;
import games.renaissance.components.Material;
import games.renaissance.components.PatronCard;
import games.renaissance.components.WorkshopCard;
import utilities.DeterminisationUtilities;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import static games.renaissance.RenaissanceParameters.N_TIERS;

/**
 * bank - the materials not held by any player, indexed by Material
 * materials - the materials held by each player, indexed by player and then Material
 * bankCredits - the credits not held by any player
 * credits - the credits held by each player
 * drawDecks, markets - the face-down and face-up workshops that no player has taken, one deck for each tier
 * workshops - the workshops each player has bought
 * reservations - the workshops each player has reserved from a market
 * privateReservations - the workshops each player has reserved from a draw deck, which only they have seen
 * availablePatrons - the patrons that no player has attracted
 * patrons - the patrons each player has attracted
 */
public class RenaissanceGameState extends AbstractGameState {

    int[] bank;
    int[][] materials;
    int bankCredits;
    int[] credits;
    List<Deck<WorkshopCard>> drawDecks, markets;
    List<Deck<WorkshopCard>> workshops, reservations, privateReservations;
    Deck<PatronCard> availablePatrons;
    List<Deck<PatronCard>> patrons;

    public RenaissanceGameState(AbstractParameters parameters, int nPlayers) {
        super(parameters, nPlayers);
    }

    @Override
    protected GameType _getGameType() {
        return GameType.Renaissance;
    }

    @Override
    protected List<Component> _getAllComponents() {
        List<Component> components = new ArrayList<>();
        components.addAll(drawDecks);
        components.addAll(markets);
        components.addAll(workshops);
        components.addAll(reservations);
        components.addAll(privateReservations);
        components.add(availablePatrons);
        components.addAll(patrons);
        return components;
    }

    public RenaissanceParameters getParams() {
        return (RenaissanceParameters) gameParameters;
    }

    public int getBank(Material material) {
        return bank[material.ordinal()];
    }

    public int getMaterial(int player, Material material) {
        return materials[player][material.ordinal()];
    }

    public int getBankCredits() {
        return bankCredits;
    }

    public int getCredits(int player) {
        return credits[player];
    }

    /**
     * The number of materials and credits held, which both count towards RenaissanceParameters.materialCapacity.
     */
    public int getTotalHeld(int player) {
        int total = credits[player];
        for (int amount : materials[player]) total += amount;
        return total;
    }

    public Deck<WorkshopCard> getDrawDeck(int tier) {
        return drawDecks.get(tier - 1);
    }

    public Deck<WorkshopCard> getMarket(int tier) {
        return markets.get(tier - 1);
    }

    public Deck<WorkshopCard> getWorkshops(int player) {
        return workshops.get(player);
    }

    public Deck<WorkshopCard> getReservations(int player) {
        return reservations.get(player);
    }

    public Deck<WorkshopCard> getPrivateReservations(int player) {
        return privateReservations.get(player);
    }

    public Deck<PatronCard> getAvailablePatrons() {
        return availablePatrons;
    }

    public Deck<PatronCard> getPatrons(int player) {
        return patrons.get(player);
    }

    /**
     * The number of workshops the player has bought from each guild, indexed by Material.
     */
    public int[] getGuildCounts(int player) {
        int[] counts = new int[Material.values().length];
        for (WorkshopCard card : getWorkshops(player).getComponents()) counts[card.guild.ordinal()]++;
        return counts;
    }

    public int getDistinctGuilds(int player) {
        int distinct = 0;
        for (int count : getGuildCounts(player))
            if (count > 0) distinct++;
        return distinct;
    }

    /**
     * The reduction in the cost of a workshop for the player, indexed by Material.
     */
    public int[] getDiscounts(int player) {
        int[] discounts = new int[Material.values().length];
        for (WorkshopCard card : getWorkshops(player).getComponents()) discounts[card.guild.ordinal()] += card.discount;
        return discounts;
    }

    /**
     * The materials that the player would pay for the card, indexed by Material.
     */
    public int[] getPayment(int player, WorkshopCard card, int[] discounts) {
        int[] payment = new int[Material.values().length];
        for (Material material : Material.values())
            payment[material.ordinal()] = Math.min(costAfterDiscount(card, material, discounts), getMaterial(player, material));
        return payment;
    }

    /**
     * The credits that the player would pay for the card.
     */
    public int getCreditsRequired(int player, WorkshopCard card, int[] discounts) {
        int required = 0;
        for (Material material : Material.values())
            required += Math.max(0, costAfterDiscount(card, material, discounts) - getMaterial(player, material));
        return required;
    }

    private int costAfterDiscount(WorkshopCard card, Material material, int[] discounts) {
        return Math.max(0, card.getCost(material) - discounts[material.ordinal()]);
    }

    /**
     * Does not check that the card is for sale to the player.
     */
    public boolean canPayFor(int player, WorkshopCard card, int[] discounts) {
        return getCreditsRequired(player, card, discounts) <= credits[player];
    }

    /**
     * The number of materials the player must gather, or the most they may gather under Gathering.UP_TO_LIMIT.
     */
    public int getGatherCount(int player) {
        RenaissanceParameters params = getParams();
        int available = 0;
        for (Material material : Material.values()) available += getGatherMaximum(material);
        int count = Math.min(Math.min(available, params.gatherLimit), params.materialCapacity - getTotalHeld(player));
        return params.gathering == Gathering.EXACT_LIMIT && count < params.gatherLimit ? 0 : count;
    }

    /**
     * The most of the material that a player may gather in one turn.
     */
    public int getGatherMaximum(Material material) {
        RenaissanceParameters params = getParams();
        int limit = getBank(material) < params.repeatBankMinimum ? 1 : params.maxSameMaterial;
        return Math.min(getBank(material), limit);
    }

    public boolean canExchange(int player, Material give, Material receive) {
        RenaissanceParameters params = getParams();
        return params.exchangeEnabled && give != receive
                && getMaterial(player, give) >= params.exchangeCost
                && getBank(receive) >= params.exchangeGain
                && getTotalHeld(player) - params.exchangeCost + params.exchangeGain <= params.materialCapacity;
    }

    public int getReservationCount(int player) {
        return getReservations(player).getSize() + getPrivateReservations(player).getSize();
    }

    public boolean canReserve(int player, WorkshopCard card) {
        return getParams().marketReservations() && getMarket(card.tier).contains(card)
                && canReserveWithFee(player, card.guild);
    }

    /**
     * @param feeMaterial the material used to pay the fee, or null if there is no fee
     */
    public boolean canReservePrivate(int player, int tier, Material feeMaterial) {
        return getParams().privateReservations() && getDrawDeck(tier).getSize() > 0
                && (feeMaterial == null) == (getParams().reservationFee == 0)
                && canReserveWithFee(player, feeMaterial);
    }

    private boolean canReserveWithFee(int player, Material feeMaterial) {
        int fee = getParams().reservationFee;
        return getReservationCount(player) < getParams().reservationLimit
                && (fee == 0 || getMaterial(player, feeMaterial) >= fee);
    }

    /**
     * Also gives the player their credits for making a reservation.
     */
    public void payReservationFee(int player, Material feeMaterial) {
        RenaissanceParameters params = getParams();
        if (params.reservationFee > 0) gainMaterial(player, feeMaterial, -params.reservationFee);
        int space = params.materialCapacity - getTotalHeld(player);
        gainCredits(player, Math.min(Math.min(params.reservationCredit, bankCredits), space));
    }

    public List<PatronCard> getEligiblePatrons(int player) {
        RenaissanceParameters params = getParams();
        if (getPatrons(player).getSize() >= params.patronLimit
                || getWorkshops(player).getSize() < params.patronRequiredWorkshops
                || getDistinctGuilds(player) < params.patronRequiredGuilds) return List.of();
        int[] counts = getGuildCounts(player);
        List<PatronCard> eligible = new ArrayList<>();
        for (PatronCard patron : availablePatrons.getComponents())
            if (counts[patron.focus.ordinal()] >= params.patronFocusWorkshops) eligible.add(patron);
        return eligible;
    }

    public void attractPatron(int player, PatronCard patron) {
        availablePatrons.remove(patron);
        getPatrons(player).add(patron);
    }

    /**
     * Takes the material from the bank, or returns it if the amount is negative.
     */
    public void gainMaterial(int player, Material material, int amount) {
        int m = material.ordinal();
        if (bank[m] < amount || materials[player][m] + amount < 0)
            throw new IllegalStateException("Player " + player + " cannot gain " + amount + " " + material);
        bank[m] -= amount;
        materials[player][m] += amount;
    }

    /**
     * Takes the credits from the bank, or returns them if the amount is negative.
     */
    public void gainCredits(int player, int amount) {
        if (bankCredits < amount || credits[player] + amount < 0)
            throw new IllegalStateException("Player " + player + " cannot gain " + amount + " credits");
        bankCredits -= amount;
        credits[player] += amount;
    }

    /**
     * Also replaces the card from the draw deck.
     */
    public void takeFromMarket(WorkshopCard card) {
        Deck<WorkshopCard> market = getMarket(card.tier);
        Deck<WorkshopCard> drawDeck = getDrawDeck(card.tier);
        market.remove(card);
        if (drawDeck.getSize() > 0) market.addToBottom(drawDeck.draw());
    }

    @Override
    protected RenaissanceGameState _copy(int playerId) {
        RenaissanceGameState copy = new RenaissanceGameState(gameParameters, nPlayers);
        copy.bank = bank.clone();
        copy.materials = Arrays.stream(materials).map(int[]::clone).toArray(int[][]::new);
        copy.bankCredits = bankCredits;
        copy.credits = credits.clone();
        copy.drawDecks = copyOf(drawDecks);
        copy.markets = copyOf(markets);
        copy.workshops = copyOf(workshops);
        copy.reservations = copyOf(reservations);
        copy.privateReservations = copyOf(privateReservations);
        copy.availablePatrons = availablePatrons.copy();
        copy.patrons = copyOf(patrons);
        return copy;
    }

    private <C extends Component> List<Deck<C>> copyOf(List<Deck<C>> decks) {
        List<Deck<C>> copies = new ArrayList<>(decks.size());
        for (Deck<C> deck : decks) copies.add(deck.copy());
        return copies;
    }

    @Override
    public void redeterminise(int playerId) {
        // the tier of a private reservation is public, so cards are only exchanged with others of the same tier
        for (int tier = 1; tier <= N_TIERS; tier++) {
            int t = tier;
            List<Deck<WorkshopCard>> decks = new ArrayList<>(privateReservations);
            decks.add(getDrawDeck(tier));
            DeterminisationUtilities.reshuffle(playerId, decks, card -> card.tier == t, redeterminisationRnd);
        }
    }

    @Override
    public double getGameScore(int playerId) {
        int score = getPatrons(playerId).getSize() * getParams().patronPrestige;
        for (WorkshopCard card : getWorkshops(playerId).getComponents()) score += card.prestige;
        return score;
    }

    @Override
    public double getTiebreak(int playerId, int tier) {
        return getParams().tieBreakByGuilds ? getDistinctGuilds(playerId) : Double.MAX_VALUE;
    }

    @Override
    public int getTiebreakLevels() {
        return 1;
    }

    @Override
    protected double _getHeuristicScore(int playerId) {
        if (!isNotTerminal()) return getPlayerResults()[playerId].value;
        // reaching the target is not yet a win, as the other players may finish the round
        return Math.min(0.99, getGameScore(playerId) / getParams().targetPrestige);
    }

    @Override
    protected boolean _equals(Object o) {
        return o instanceof RenaissanceGameState other
                && Arrays.equals(bank, other.bank) && Arrays.deepEquals(materials, other.materials)
                && bankCredits == other.bankCredits && Arrays.equals(credits, other.credits)
                && drawDecks.equals(other.drawDecks) && markets.equals(other.markets)
                && workshops.equals(other.workshops) && reservations.equals(other.reservations)
                && privateReservations.equals(other.privateReservations)
                && availablePatrons.equals(other.availablePatrons) && patrons.equals(other.patrons);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), Arrays.hashCode(bank), Arrays.deepHashCode(materials), bankCredits,
                Arrays.hashCode(credits), drawDecks, markets, workshops, reservations, privateReservations,
                availablePatrons, patrons);
    }
}
