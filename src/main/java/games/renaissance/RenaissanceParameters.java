package games.renaissance;

import evaluation.optimisation.TunableParameters;
import games.renaissance.components.Material;

import java.util.List;

public class RenaissanceParameters extends TunableParameters<RenaissanceParameters> {
    public enum Gathering { MAXIMUM, UP_TO_LIMIT, EXACT_LIMIT }
    public enum PatronAcquisition { PETITION, AUTOMATIC_ONE, AUTOMATIC_ALL }
    public enum ReservationSource { MARKET, PRIVATE_STOCK, BOTH }
    public enum RecipeStyle { CLASSIC, BALANCED, SPECIALISED }

    public Gathering gathering;
    public PatronAcquisition patronAcquisition;
    public ReservationSource reservationSource;
    public RecipeStyle recipeStyle;
    public RenaissanceTheme theme;
    public int repeatStockMinimum, creditSupply, startingCredits, reservationCredit, catalogueSeed;
    public boolean exchangeEnabled;
    public int baseSupply, supplyPerPlayer, startingMaterials, materialCapacity;
    public int gatherLimit, maxSameMaterial, exchangeCost, exchangeGain;
    public int apprenticeCards, artisanCards, masterCards, marketSize;
    public int baseCost, tierCostStep, costVariation, basePrestige, tierPrestigeStep, prestigeVariation;
    public int apprenticeDiscount, artisanDiscount, masterDiscount;
    public int reservationLimit, reservationFee;
    public int nobleCount, nobleRequiredCards, nobleRequiredGuilds, nobleFocusCards, noblePrestige, nobleLimit;
    public int targetPrestige, roundLimit;
    public boolean tieBreakByGuilds;

    public RenaissanceParameters() {
        addTunableParameter("baseSupply", 2, List.of(1, 2, 3));
        addTunableParameter("supplyPerPlayer", 2, List.of(1, 2, 3));
        addTunableParameter("startingMaterials", 0, List.of(0, 1));
        addTunableParameter("materialCapacity", 8, List.of(6, 8, 10, 12));
        addTunableParameter("gatherLimit", 2, List.of(1, 2, 3, 4));
        addTunableParameter("maxSameMaterial", 2, List.of(1, 2, 3, 4));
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
        addTunableParameter("reservationLimit", 2, List.of(0, 1, 2, 3));
        addTunableParameter("reservationFee", 1, List.of(0, 1, 2));
        addTunableParameter("nobleCount", 4, List.of(0, 2, 3, 4, 5));
        addTunableParameter("nobleRequiredCards", 5, List.of(3, 4, 5, 6, 7));
        addTunableParameter("nobleRequiredGuilds", 3, List.of(1, 2, 3, 4, 5));
        addTunableParameter("nobleFocusCards", 2, List.of(1, 2, 3, 4));
        addTunableParameter("noblePrestige", 5, List.of(3, 4, 5, 6, 7));
        addTunableParameter("nobleLimit", 2, List.of(1, 2, 3, 5));
        addTunableParameter("targetPrestige", 20, List.of(12, 16, 20, 24, 30));
        addTunableParameter("roundLimit", 35, List.of(20, 25, 35, 45, 60));
        addTunableParameter("tieBreakByGuilds", true, List.of(true, false));
        addTunableParameter("gathering", Gathering.MAXIMUM, List.of(Gathering.values()));
        addTunableParameter("repeatStockMinimum", 0, List.of(0, 3, 4, 5));
        addTunableParameter("patronAcquisition", PatronAcquisition.PETITION, List.of(PatronAcquisition.values()));
        addTunableParameter("reservationSource", ReservationSource.MARKET, List.of(ReservationSource.values()));
        addTunableParameter("creditSupply", 0, List.of(0, 4, 6, 8, 12));
        addTunableParameter("startingCredits", 0, List.of(0, 1));
        addTunableParameter("reservationCredit", 0, List.of(0, 1, 2));
        addTunableParameter("exchangeEnabled", true, List.of(true, false));
        addTunableParameter("recipeStyle", RecipeStyle.CLASSIC, List.of(RecipeStyle.values()));
        addTunableParameter("catalogueSeed", 0, List.of(0, 1, 2, 3));
        addTunableParameter("theme", RenaissanceTheme.RENAISSANCE, List.of(RenaissanceTheme.values()));
        _reset();
    }

    @Override
    public void _reset() {
        baseSupply = (int) getParameterValue("baseSupply");
        supplyPerPlayer = (int) getParameterValue("supplyPerPlayer");
        startingMaterials = (int) getParameterValue("startingMaterials");
        materialCapacity = (int) getParameterValue("materialCapacity");
        gatherLimit = (int) getParameterValue("gatherLimit");
        maxSameMaterial = (int) getParameterValue("maxSameMaterial");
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
        reservationLimit = (int) getParameterValue("reservationLimit");
        reservationFee = (int) getParameterValue("reservationFee");
        nobleCount = (int) getParameterValue("nobleCount");
        nobleRequiredCards = (int) getParameterValue("nobleRequiredCards");
        nobleRequiredGuilds = (int) getParameterValue("nobleRequiredGuilds");
        nobleFocusCards = (int) getParameterValue("nobleFocusCards");
        noblePrestige = (int) getParameterValue("noblePrestige");
        nobleLimit = (int) getParameterValue("nobleLimit");
        targetPrestige = (int) getParameterValue("targetPrestige");
        roundLimit = (int) getParameterValue("roundLimit");
        tieBreakByGuilds = (boolean) getParameterValue("tieBreakByGuilds");
        gathering = (Gathering) getParameterValue("gathering");
        repeatStockMinimum = (int) getParameterValue("repeatStockMinimum");
        patronAcquisition = (PatronAcquisition) getParameterValue("patronAcquisition");
        reservationSource = (ReservationSource) getParameterValue("reservationSource");
        creditSupply = (int) getParameterValue("creditSupply");
        startingCredits = (int) getParameterValue("startingCredits");
        reservationCredit = (int) getParameterValue("reservationCredit");
        exchangeEnabled = (boolean) getParameterValue("exchangeEnabled");
        recipeStyle = (RecipeStyle) getParameterValue("recipeStyle");
        catalogueSeed = (int) getParameterValue("catalogueSeed");
        theme = (RenaissanceTheme) getParameterValue("theme");
        setMaxRounds(roundLimit);
    }

    public boolean marketReservations() { return reservationSource != ReservationSource.PRIVATE_STOCK; }
    public boolean privateReservations() { return reservationSource != ReservationSource.MARKET; }
    public boolean explicitPatrons() { return patronAcquisition == PatronAcquisition.PETITION; }

    public int initialCredits(int players) {
        return Math.min(startingCredits, Math.min(creditSupply / players, materialCapacity - startingMaterials * Material.values().length));
    }

    public int supply(int players) { return baseSupply + supplyPerPlayer * players; }

    public int cardsPerGuild(int tier) {
        return switch (tier) {
            case 1 -> apprenticeCards;
            case 2 -> artisanCards;
            case 3 -> masterCards;
            default -> throw new IllegalArgumentException("Invalid workshop tier " + tier);
        };
    }

    public int discount(int tier) {
        return switch (tier) {
            case 1 -> apprenticeDiscount;
            case 2 -> artisanDiscount;
            case 3 -> masterDiscount;
            default -> throw new IllegalArgumentException("Invalid workshop tier " + tier);
        };
    }

    void validate(int players) {
        // These bounds keep the market layout and action space tractable in the GUI and searches.
        if (gatherLimit < 1 || gatherLimit > 4 || maxSameMaterial < 1 || maxSameMaterial > 4
                || marketSize < 1 || marketSize > 5 || reservationLimit < 0 || reservationLimit > 3) {
            throw new IllegalArgumentException("Gather limits must be 1–4, marketSize 1–5 and reservationLimit 0–3");
        }
        if (repeatStockMinimum < 0 || creditSupply < 0 || startingCredits < 0 || reservationCredit < 0
                || baseSupply < 0 || supplyPerPlayer < 0 || materialCapacity < 1 || startingMaterials < 0
                || (long) startingMaterials * Material.values().length > materialCapacity
                || (long) baseSupply + (long) supplyPerPlayer * players < (long) players * startingMaterials
                || (long) baseSupply + (long) supplyPerPlayer * players > Integer.MAX_VALUE
                || exchangeCost < 1 || exchangeGain < 1 || reservationFee < 0) {
            throw new IllegalArgumentException("Invalid material supply, capacity, starting materials or transaction costs");
        }
        // Each guild and tier has a separate block of 10,000 catalogue identifiers.
        if (apprenticeCards < 1 || apprenticeCards > 10000 || artisanCards < 1 || artisanCards > 10000
                || masterCards < 1 || masterCards > 10000 || baseCost < 0 || tierCostStep < 0 || costVariation < 0
                || costVariation == Integer.MAX_VALUE || (long) baseCost + 2L * tierCostStep + costVariation > Integer.MAX_VALUE
                || basePrestige < 0 || tierPrestigeStep < 0 || prestigeVariation < 0 || prestigeVariation == Integer.MAX_VALUE
                || (long) basePrestige + 2L * tierPrestigeStep + prestigeVariation > Integer.MAX_VALUE
                || apprenticeDiscount < 0 || artisanDiscount < 0 || masterDiscount < 0) {
            throw new IllegalArgumentException("Invalid workshop counts, recipes, prestige or discounts");
        }
        if (nobleCount < 0 || nobleCount > Material.values().length || nobleRequiredGuilds < 0
                || nobleRequiredGuilds > Material.values().length || nobleRequiredCards < 0 || nobleFocusCards < 0
                || noblePrestige < 0 || nobleLimit < 0 || targetPrestige < 1 || roundLimit < 1) {
            throw new IllegalArgumentException("Invalid noble requirements, prestige target or round limit");
        }
    }

    @Override protected RenaissanceParameters _copy() { return new RenaissanceParameters(); }

    @Override
    public RenaissanceParameters copy() {
        RenaissanceParameters copy = (RenaissanceParameters) super.copy();
        // Preserve framework-level limits when an experiment overrides them directly.
        copy.setMaxRounds(getMaxRounds());
        copy.setTimeoutRounds(getTimeoutRounds());
        copy.setThinkingTimeMins(getThinkingTimeMins());
        return copy;
    }

    @Override
    protected boolean _equals(Object o) {
        return o instanceof RenaissanceParameters other && getMaxRounds() == other.getMaxRounds()
                && getTimeoutRounds() == other.getTimeoutRounds() && getThinkingTimeMins() == other.getThinkingTimeMins();
    }

    @Override public RenaissanceParameters instantiate() { return this; }
}
