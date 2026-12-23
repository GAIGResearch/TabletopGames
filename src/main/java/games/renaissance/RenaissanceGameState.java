package games.renaissance;

import core.AbstractGameState;
import core.AbstractParameters;
import core.components.Component;
import core.components.Deck;
import games.GameType;
import games.renaissance.components.Material;
import games.renaissance.components.NobleCard;
import games.renaissance.components.WorkshopCard;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public class RenaissanceGameState extends AbstractGameState {
    int[] bank;
    int[][] materials;
    List<Deck<WorkshopCard>> drawDecks, markets, workshops, reservations;
    Deck<NobleCard> nobles;
    List<Deck<NobleCard>> patrons;

    public RenaissanceGameState(AbstractParameters parameters, int nPlayers) { super(parameters, nPlayers); }

    public RenaissanceParameters getParams() { return (RenaissanceParameters) gameParameters; }
    public int getBank(Material material) { return bank[material.ordinal()]; }
    public int getMaterial(int player, Material material) { return materials[player][material.ordinal()]; }
    public int getMaterialTotal(int player) {
        int total = 0;
        for (int amount : materials[player]) total += amount;
        return total;
    }
    public Deck<WorkshopCard> getDrawDeck(int tier) { return drawDecks.get(tier - 1); }
    public Deck<WorkshopCard> getMarket(int tier) { return markets.get(tier - 1); }
    public Deck<WorkshopCard> getWorkshops(int player) { return workshops.get(player); }
    public Deck<WorkshopCard> getReservations(int player) { return reservations.get(player); }
    public Deck<NobleCard> getNobles() { return nobles; }
    public Deck<NobleCard> getPatrons(int player) { return patrons.get(player); }

    public int[] guildCounts(int player) {
        int[] counts = new int[Material.values().length];
        for (WorkshopCard workshop : getWorkshops(player).getComponents()) counts[workshop.getGuild().ordinal()]++;
        return counts;
    }

    public int distinctGuilds(int player) {
        return distinctGuilds(guildCounts(player));
    }

    int distinctGuilds(int[] counts) {
        int distinct = 0;
        for (int count : counts) if (count > 0) distinct++;
        return distinct;
    }

    public int[] discounts(int player) {
        int[] discounts = new int[Material.values().length];
        for (WorkshopCard workshop : getWorkshops(player).getComponents()) discounts[workshop.getGuild().ordinal()] += workshop.getDiscount();
        return discounts;
    }

    public int[] payment(int player, WorkshopCard card) {
        int[] discount = discounts(player);
        for (Material material : Material.values()) discount[material.ordinal()] = Math.max(0, card.getCost(material) - discount[material.ordinal()]);
        return discount;
    }

    public boolean canBuy(int player, WorkshopCard card, int[] discounts) {
        for (Material material : Material.values()) {
            if (getMaterial(player, material) < Math.max(0, card.getCost(material) - discounts[material.ordinal()])) return false;
        }
        return true;
    }

    public boolean canPay(int player, int[] payment) {
        for (int i = 0; i < payment.length; i++) if (materials[player][i] < payment[i]) return false;
        return true;
    }

    public boolean canReserve(int player, WorkshopCard card) {
        return getReservations(player).getSize() < getParams().reservationLimit && getMaterial(player, card.getGuild()) >= getParams().reservationFee;
    }

    public boolean canPetition(int player, NobleCard noble) {
        int[] counts = guildCounts(player);
        return canPetition(player, noble, counts, distinctGuilds(counts));
    }

    boolean canPetition(int player, NobleCard noble, int[] guildCounts, int distinctGuilds) {
        RenaissanceParameters params = getParams();
        return getPatrons(player).getSize() < params.nobleLimit && getWorkshops(player).getSize() >= params.nobleRequiredCards
                && distinctGuilds >= params.nobleRequiredGuilds && guildCounts[noble.getFocus().ordinal()] >= params.nobleFocusCards;
    }

    public int gatherCount(int player) {
        return gatherCountFromTotal(getMaterialTotal(player));
    }

    int gatherCountFromTotal(int materialTotal) {
        int available = 0;
        for (Material material : Material.values()) available += Math.min(getBank(material), getParams().maxSameMaterial);
        return Math.min(Math.min(available, getParams().gatherLimit), getParams().materialCapacity - materialTotal);
    }

    public boolean canExchange(int player, Material give, Material receive) {
        return canExchange(player, give, receive, getMaterialTotal(player));
    }

    boolean canExchange(int player, Material give, Material receive, int materialTotal) {
        RenaissanceParameters params = getParams();
        return give != receive && getMaterial(player, give) >= params.exchangeCost && getBank(receive) >= params.exchangeGain
                && materialTotal - params.exchangeCost + params.exchangeGain <= params.materialCapacity;
    }

    public WorkshopCard findMarketWorkshop(int id) {
        for (Deck<WorkshopCard> market : markets) {
            for (WorkshopCard card : market.getComponents()) if (card.getCatalogueId() == id) return card;
        }
        return null;
    }

    public WorkshopCard findReservation(int player, int id) {
        for (WorkshopCard card : getReservations(player).getComponents()) if (card.getCatalogueId() == id) return card;
        return null;
    }

    public WorkshopCard findVisibleWorkshop(int id) {
        WorkshopCard card = findMarketWorkshop(id);
        if (card != null) return card;
        for (int player = 0; player < nPlayers; player++) {
            card = findReservation(player, id);
            if (card != null) return card;
            for (WorkshopCard workshop : getWorkshops(player).getComponents()) {
                if (workshop.getCatalogueId() == id) return workshop;
            }
        }
        return null;
    }

    public NobleCard findNoble(Material guild) {
        for (NobleCard noble : nobles.getComponents()) if (noble.getFocus() == guild) return noble;
        return null;
    }

    /** Positive amounts transfer material from the bank to a player, negative amounts return it. */
    public void transferMaterial(int player, Material material, int amount) {
        int index = material.ordinal();
        if (bank[index] - amount < 0 || materials[player][index] + amount < 0) throw new IllegalArgumentException("Insufficient material");
        bank[index] -= amount;
        materials[player][index] += amount;
    }

    @Override protected GameType _getGameType() { return GameType.Renaissance; }

    @Override protected List<Component> _getAllComponents() {
        List<Component> components = new ArrayList<>();
        components.addAll(drawDecks);
        components.addAll(markets);
        components.addAll(workshops);
        components.addAll(reservations);
        components.add(nobles);
        components.addAll(patrons);
        return components;
    }

    @Override protected RenaissanceGameState _copy(int playerId) {
        // Player-perspective copies conceal the setup seed. Full simulation copies can share their parameters.
        RenaissanceGameState copy = new RenaissanceGameState(playerId < 0 ? gameParameters : gameParameters.copy(), nPlayers);
        copy.bank = bank.clone();
        copy.materials = Arrays.stream(materials).map(int[]::clone).toArray(int[][]::new);
        copy.drawDecks = drawDecks.stream().map(Deck::copy).toList();
        copy.markets = markets.stream().map(Deck::copy).toList();
        copy.workshops = workshops.stream().map(Deck::copy).toList();
        copy.reservations = reservations.stream().map(Deck::copy).toList();
        copy.nobles = nobles.copy();
        copy.patrons = patrons.stream().map(Deck::copy).toList();
        return copy;
    }

    @Override public void redeterminise(int playerId) {
        for (Deck<WorkshopCard> deck : drawDecks) deck.shuffle(redeterminisationRnd);
    }

    @Override public double getGameScore(int playerId) {
        double score = (double) getPatrons(playerId).getSize() * getParams().noblePrestige;
        for (WorkshopCard card : getWorkshops(playerId).getComponents()) score += card.getPrestige();
        return score;
    }

    @Override public double getTiebreak(int playerId, int tier) {
        return tier == 1 && getParams().tieBreakByGuilds ? distinctGuilds(playerId) : Double.MAX_VALUE;
    }

    @Override public int getTiebreakLevels() { return 1; }

    @Override protected double _getHeuristicScore(int playerId) {
        return isNotTerminal() ? Math.min(0.99, getGameScore(playerId) / getParams().targetPrestige) : getPlayerResults()[playerId].value;
    }

    @Override protected boolean _equals(Object o) {
        return o instanceof RenaissanceGameState other && Arrays.equals(bank, other.bank)
                && Arrays.deepEquals(materials, other.materials) && drawDecks.equals(other.drawDecks)
                && markets.equals(other.markets) && workshops.equals(other.workshops) && reservations.equals(other.reservations)
                && nobles.equals(other.nobles) && patrons.equals(other.patrons);
    }

    @Override public int hashCode() {
        return Objects.hash(super.hashCode(), Arrays.hashCode(bank), Arrays.deepHashCode(materials), drawDecks, markets,
                workshops, reservations, nobles, patrons);
    }
}
