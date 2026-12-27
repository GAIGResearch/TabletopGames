package games.renaissance;

import evaluation.optimisation.TunableParameters;
import games.renaissance.components.Material;
import games.renaissance.components.RenaissanceTheme;

import java.util.List;

public class RenaissanceParameters extends TunableParameters<RenaissanceParameters> {

    /**
     * MAXIMUM - a player gathers as many materials as they can, up to gatherLimit
     * UP_TO_LIMIT - a player gathers any number of materials from 1 to gatherLimit
     * EXACT_LIMIT - a player gathers exactly gatherLimit materials, or cannot gather if that is not possible
     */
    public enum Gathering {MAXIMUM, UP_TO_LIMIT, EXACT_LIMIT}

    /**
     * PETITION - attracting a patron is an action
     * AUTOMATIC_ONE - at the end of their turn a player attracts the first patron that they are eligible for
     * AUTOMATIC_ALL - at the end of their turn a player attracts every patron that they are eligible for
     */
    public enum PatronAcquisition {PETITION, AUTOMATIC_ONE, AUTOMATIC_ALL}

    public enum ReservationSource {MARKET, DRAW_DECK, BOTH}

    /**
     * CLASSIC - each cost is a random mixture of materials
     * BALANCED - each cost is spread as evenly as possible over the materials
     * SPECIALISED - about two thirds of each cost is the material of the card's own guild
     */
    public enum RecipeStyle {CLASSIC, BALANCED, SPECIALISED}

    public static final int N_TIERS = 3;
    // The limits on the number of actions and cards that the GUI has room for
    public static final int MAX_MARKET_SIZE = 5, MAX_GATHER_LIMIT = 4, MAX_RESERVATION_LIMIT = 3;
    // A block of this many catalogue ids is kept for each guild in each tier
    public static final int MAX_CARDS_PER_GUILD = 10000;

    public int baseSupply = 2;
    public int supplyPerPlayer = 2;
    public int startingMaterials = 0;
    // the most materials and credits that a player may hold in total
    public int materialCapacity = 8;

    public Gathering gathering = Gathering.MAXIMUM;
    public int gatherLimit = 2;
    public int maxSameMaterial = 2;
    // a player may gather only one of a material if the bank holds fewer than this
    public int repeatBankMinimum = 0;

    public boolean exchangeEnabled = true;
    public int exchangeCost = 2;
    public int exchangeGain = 1;

    // the number of cards of each guild
    public int apprenticeCards = 6;
    public int artisanCards = 4;
    public int masterCards = 3;
    public int marketSize = 3;
    // baseCost is the total cost of a card in tier 1, and some cards cost up to costVariation more.
    // basePrestige and prestigeVariation are the same for its prestige.
    public int baseCost = 3;
    public int tierCostStep = 3;
    public int costVariation = 1;
    public int basePrestige = 1;
    public int tierPrestigeStep = 2;
    public int prestigeVariation = 1;
    public int apprenticeDiscount = 1;
    public int artisanDiscount = 1;
    public int masterDiscount = 2;
    public RecipeStyle recipeStyle = RecipeStyle.CLASSIC;
    public int catalogueSeed = 0;

    public ReservationSource reservationSource = ReservationSource.MARKET;
    public int reservationLimit = 2;
    public int reservationFee = 1;
    public int creditSupply = 0;
    public int startingCredits = 0;
    public int reservationCredit = 0;

    public PatronAcquisition patronAcquisition = PatronAcquisition.PETITION;
    public int patronCount = 4;
    public int patronRequiredWorkshops = 5;
    public int patronRequiredGuilds = 3;
    // the number of workshops required from the guild that is the patron's focus
    public int patronFocusWorkshops = 2;
    public int patronPrestige = 5;
    // the most patrons that one player may attract
    public int patronLimit = 2;

    public int targetPrestige = 20;
    public int roundLimit = 35;
    public boolean tieBreakByGuilds = true;
    public RenaissanceTheme theme = RenaissanceTheme.RENAISSANCE;

    public RenaissanceParameters() {
        addTunableParameter("baseSupply", 2, List.of(1, 2, 3));
        addTunableParameter("supplyPerPlayer", 2, List.of(1, 2, 3));
        addTunableParameter("startingMaterials", 0, List.of(0, 1));
        addTunableParameter("materialCapacity", 8, List.of(6, 8, 10, 12));
        addTunableParameter("gathering", Gathering.MAXIMUM, List.of(Gathering.values()));
        addTunableParameter("gatherLimit", 2, List.of(1, 2, 3, 4));
        addTunableParameter("maxSameMaterial", 2, List.of(1, 2, 3, 4));
        addTunableParameter("repeatBankMinimum", 0, List.of(0, 3, 4, 5));
        addTunableParameter("exchangeEnabled", true, List.of(true, false));
        addTunableParameter("exchangeCost", 2, List.of(1, 2, 3));
        addTunableParameter("exchangeGain", 1, List.of(1, 2));
        addTunableParameter("apprenticeCards", 6, List.of(4, 6, 8));
        addTunableParameter("artisanCards", 4, List.of(3, 4, 6));
        addTunableParameter("masterCards", 3, List.of(2, 3, 4));
        addTunableParameter("marketSize", 3, List.of(2, 3, 4, 5));
        addTunableParameter("baseCost", 3, List.of(2, 3, 4));
        addTunableParameter("tierCostStep", 3, List.of(2, 3, 4));
        addTunableParameter("costVariation", 1, List.of(0, 1, 2));
        addTunableParameter("basePrestige", 1, List.of(0, 1, 2));
        addTunableParameter("tierPrestigeStep", 2, List.of(1, 2, 3));
        addTunableParameter("prestigeVariation", 1, List.of(0, 1, 2));
        addTunableParameter("apprenticeDiscount", 1, List.of(1, 2));
        addTunableParameter("artisanDiscount", 1, List.of(1, 2));
        addTunableParameter("masterDiscount", 2, List.of(1, 2, 3));
        addTunableParameter("recipeStyle", RecipeStyle.CLASSIC, List.of(RecipeStyle.values()));
        addTunableParameter("catalogueSeed", 0, List.of(0, 1, 2, 3));
        addTunableParameter("reservationSource", ReservationSource.MARKET, List.of(ReservationSource.values()));
        addTunableParameter("reservationLimit", 2, List.of(0, 1, 2, 3));
        addTunableParameter("reservationFee", 1, List.of(0, 1, 2));
        addTunableParameter("creditSupply", 0, List.of(0, 4, 6, 8, 12));
        addTunableParameter("startingCredits", 0, List.of(0, 1));
        addTunableParameter("reservationCredit", 0, List.of(0, 1, 2));
        addTunableParameter("patronAcquisition", PatronAcquisition.PETITION, List.of(PatronAcquisition.values()));
        addTunableParameter("patronCount", 4, List.of(0, 2, 3, 4, 5));
        addTunableParameter("patronRequiredWorkshops", 5, List.of(3, 4, 5, 6, 7));
        addTunableParameter("patronRequiredGuilds", 3, List.of(1, 2, 3, 4, 5));
        addTunableParameter("patronFocusWorkshops", 2, List.of(1, 2, 3, 4));
        addTunableParameter("patronPrestige", 5, List.of(3, 4, 5, 6, 7));
        addTunableParameter("patronLimit", 2, List.of(1, 2, 3, 5));
        addTunableParameter("targetPrestige", 20, List.of(12, 16, 20, 24, 30));
        addTunableParameter("roundLimit", 35, List.of(20, 25, 35, 45, 60));
        addTunableParameter("tieBreakByGuilds", true, List.of(true, false));
        addTunableParameter("theme", RenaissanceTheme.RENAISSANCE, List.of(RenaissanceTheme.values()));
        _reset();
    }

    @Override
    public void _reset() {
        baseSupply = (int) getParameterValue("baseSupply");
        supplyPerPlayer = (int) getParameterValue("supplyPerPlayer");
        startingMaterials = (int) getParameterValue("startingMaterials");
        materialCapacity = (int) getParameterValue("materialCapacity");
        gathering = (Gathering) getParameterValue("gathering");
        gatherLimit = (int) getParameterValue("gatherLimit");
        maxSameMaterial = (int) getParameterValue("maxSameMaterial");
        repeatBankMinimum = (int) getParameterValue("repeatBankMinimum");
        exchangeEnabled = (boolean) getParameterValue("exchangeEnabled");
        exchangeCost = (int) getParameterValue("exchangeCost");
        exchangeGain = (int) getParameterValue("exchangeGain");
        apprenticeCards = (int) getParameterValue("apprenticeCards");
        artisanCards = (int) getParameterValue("artisanCards");
        masterCards = (int) getParameterValue("masterCards");
        marketSize = (int) getParameterValue("marketSize");
        baseCost = (int) getParameterValue("baseCost");
        tierCostStep = (int) getParameterValue("tierCostStep");
        costVariation = (int) getParameterValue("costVariation");
        basePrestige = (int) getParameterValue("basePrestige");
        tierPrestigeStep = (int) getParameterValue("tierPrestigeStep");
        prestigeVariation = (int) getParameterValue("prestigeVariation");
        apprenticeDiscount = (int) getParameterValue("apprenticeDiscount");
        artisanDiscount = (int) getParameterValue("artisanDiscount");
        masterDiscount = (int) getParameterValue("masterDiscount");
        recipeStyle = (RecipeStyle) getParameterValue("recipeStyle");
        catalogueSeed = (int) getParameterValue("catalogueSeed");
        reservationSource = (ReservationSource) getParameterValue("reservationSource");
        reservationLimit = (int) getParameterValue("reservationLimit");
        reservationFee = (int) getParameterValue("reservationFee");
        creditSupply = (int) getParameterValue("creditSupply");
        startingCredits = (int) getParameterValue("startingCredits");
        reservationCredit = (int) getParameterValue("reservationCredit");
        patronAcquisition = (PatronAcquisition) getParameterValue("patronAcquisition");
        patronCount = (int) getParameterValue("patronCount");
        patronRequiredWorkshops = (int) getParameterValue("patronRequiredWorkshops");
        patronRequiredGuilds = (int) getParameterValue("patronRequiredGuilds");
        patronFocusWorkshops = (int) getParameterValue("patronFocusWorkshops");
        patronPrestige = (int) getParameterValue("patronPrestige");
        patronLimit = (int) getParameterValue("patronLimit");
        targetPrestige = (int) getParameterValue("targetPrestige");
        roundLimit = (int) getParameterValue("roundLimit");
        tieBreakByGuilds = (boolean) getParameterValue("tieBreakByGuilds");
        theme = (RenaissanceTheme) getParameterValue("theme");
        setMaxRounds(roundLimit);
    }

    public boolean marketReservations() {
        return reservationSource != ReservationSource.DRAW_DECK;
    }

    public boolean privateReservations() {
        return reservationSource != ReservationSource.MARKET;
    }

    public boolean petitions() {
        return patronAcquisition == PatronAcquisition.PETITION;
    }

    /**
     * The number of each material in the game.
     */
    public int materialSupply(int nPlayers) {
        return baseSupply + supplyPerPlayer * nPlayers;
    }

    /**
     * The credits that each player starts with.
     */
    public int initialCredits(int nPlayers) {
        // fewer than startingCredits if there are not enough for everybody, or a player has no room for them
        int space = materialCapacity - startingMaterials * Material.values().length;
        return Math.min(startingCredits, Math.min(creditSupply / nPlayers, space));
    }

    public int cardsPerGuild(int tier) {
        return switch (tier) {
            case 1 -> apprenticeCards;
            case 2 -> artisanCards;
            case 3 -> masterCards;
            default -> throw new IllegalArgumentException("There is no tier " + tier);
        };
    }

    public int discount(int tier) {
        return switch (tier) {
            case 1 -> apprenticeDiscount;
            case 2 -> artisanDiscount;
            case 3 -> masterDiscount;
            default -> throw new IllegalArgumentException("There is no tier " + tier);
        };
    }

    /**
     * Throws an IllegalArgumentException if the game cannot be played with these values.
     */
    void validate(int nPlayers) {
        // These are not checked in _reset, as it is called when only some of a set of new values have been set
        checkRange("gatherLimit", gatherLimit, 1, MAX_GATHER_LIMIT);
        checkRange("maxSameMaterial", maxSameMaterial, 1, MAX_GATHER_LIMIT);
        checkRange("marketSize", marketSize, 1, MAX_MARKET_SIZE);
        checkRange("reservationLimit", reservationLimit, 0, MAX_RESERVATION_LIMIT);
        checkRange("apprenticeCards", apprenticeCards, 1, MAX_CARDS_PER_GUILD);
        checkRange("artisanCards", artisanCards, 1, MAX_CARDS_PER_GUILD);
        checkRange("masterCards", masterCards, 1, MAX_CARDS_PER_GUILD);
        checkRange("patronCount", patronCount, 0, Material.values().length);
        checkRange("startingMaterials", startingMaterials, 0,
                Math.min(materialCapacity / Material.values().length, materialSupply(nPlayers) / nPlayers));
        for (String name : List.of("exchangeCost", "exchangeGain", "targetPrestige", "roundLimit"))
            checkRange(name, (int) getParameterValue(name), 1, Integer.MAX_VALUE);
        for (String name : List.of("baseSupply", "supplyPerPlayer", "baseCost", "tierCostStep", "costVariation",
                "prestigeVariation", "apprenticeDiscount", "artisanDiscount", "masterDiscount", "reservationFee",
                "creditSupply", "startingCredits", "reservationCredit"))
            checkRange(name, (int) getParameterValue(name), 0, Integer.MAX_VALUE);
    }

    private void checkRange(String name, int value, int min, int max) {
        if (value < min || value > max)
            throw new IllegalArgumentException(name + " must be from " + min + " to " + max + ", not " + value);
    }

    @Override
    protected RenaissanceParameters _copy() {
        return new RenaissanceParameters();
    }

    @Override
    protected boolean _equals(Object o) {
        return o instanceof RenaissanceParameters;
    }

    @Override
    public RenaissanceParameters instantiate() {
        return this;
    }
}
