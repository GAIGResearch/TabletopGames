package games.splendor;

import evaluation.optimisation.TunableParameters;
import games.splendor.components.CardCatalogue;
import games.splendor.components.Gem;
import games.splendor.components.SplendorTheme;

import java.util.List;

/**
 * The defaults are the rules of the published game (2024 edition), with its cards and nobles in cardFile.
 */
public class SplendorParameters extends TunableParameters<SplendorParameters> {

    /**
     * DIFFERENT_OR_SAME - a player takes one each of takeLimit different gems (or as many as they can if that is fewer),
     * or sameColourLimit of one gem
     * MAXIMUM - a player takes any mixture of takeLimit gems, or as many as they can if that is fewer
     * UP_TO_LIMIT - a player takes any mixture of 1 to takeLimit gems
     * EXACT_LIMIT - a player takes any mixture of exactly takeLimit gems, or none if that is not possible
     */
    public enum GemTaking {DIFFERENT_OR_SAME, MAXIMUM, UP_TO_LIMIT, EXACT_LIMIT}

    /**
     * FROM_FILE - the cards in cardFile
     * RANDOM - generated cards, where each cost is a random mixture of gems
     * BALANCED - generated cards, where each cost is spread as evenly as possible over the gems
     * SPECIALISED - generated cards, where about two thirds of each cost is the gem of the card's own colour
     */
    public enum CardSet {FROM_FILE, RANDOM, BALANCED, SPECIALISED}

    /**
     * FROM_FILE - the nobles in cardFile
     * FOCUS - one noble for each colour, which requires cards of that colour and a number of others
     */
    public enum NobleSet {FROM_FILE, FOCUS}

    /**
     * CHOOSE_ONE - at the end of their turn a player attracts one noble that they satisfy, of their choice
     * AS_ACTION - attracting a noble is an action
     * AUTOMATIC_ONE - at the end of their turn a player attracts the first noble that they satisfy
     * AUTOMATIC_ALL - at the end of their turn a player attracts every noble that they satisfy
     */
    public enum NobleAcquisition {CHOOSE_ONE, AS_ACTION, AUTOMATIC_ONE, AUTOMATIC_ALL}

    public enum ReservationSource {MARKET, DRAW_DECK, BOTH}

    /**
     * How players with the same prestige are ranked.
     */
    public enum TieBreak {FEWEST_CARDS, MOST_COLOURS, NONE}

    public static final int N_LEVELS = 3;
    public static final int NO_LIMIT = -1;
    // the game is abandoned without a winner after this many rounds, as agents could otherwise play for ever
    public static final int TIMEOUT_ROUNDS = 500;
    // the highest values for which the GUI has room
    public static final int MAX_MARKET_SIZE = 5, MAX_TAKE_LIMIT = 4, MAX_RESERVATION_LIMIT = 3;
    // the number of catalogue ids set aside for each colour in each level
    public static final int MAX_CARDS_PER_COLOUR = 10000;

    // the contents of cardFile, or null before they are needed. They depend only on that parameter, so are not in equals.
    private CardCatalogue cardCatalogue;

    // the number of tokens of each gem in the game, for 2, 3 and 4 players
    public int gemSupply2P = 4;
    public int gemSupply3P = 5;
    public int gemSupply4P = 7;
    // the number of gold tokens in the game
    public int goldSupply = 5;
    // the number of each gem that a player starts with
    public int startingGems = 0;
    // the gold that a player starts with
    public int startingGold = 0;
    // the most gems and gold that a player may hold in total at the end of their turn
    public int tokenLimit = 10;
    // whether a player may exceed tokenLimit during their turn, and then choose what to return.
    // If false, they may only take what they have room for.
    public boolean returnExcess = true;

    public GemTaking gemTaking = GemTaking.DIFFERENT_OR_SAME;
    public int takeLimit = 3;
    // the most of one gem that may be taken in a turn
    public int sameColourLimit = 2;
    // the number of a gem that the supply must have for a player to take more than one of it
    public int sameColourMinimumSupply = 4;

    // whether a player may exchange exchangeCost of one gem for exchangeGain of another
    public boolean exchangeEnabled = false;
    public int exchangeCost = 2;
    public int exchangeGain = 1;

    // a JSON file, used by CardSet.FROM_FILE and NobleSet.FROM_FILE
    public String cardFile = "data/splendor/cards.json";
    public CardSet cardSet = CardSet.FROM_FILE;
    public int marketSize = 4;
    // whether a player may pay gold in place of gems that they have. If false, gold only replaces missing gems.
    public boolean freeGoldPayment = true;
    // The parameters from here to catalogueSeed are used by every CardSet except FROM_FILE, to generate the cards.
    // the number of cards of each colour
    public int level1Cards = 8;
    public int level2Cards = 6;
    public int level3Cards = 4;
    // baseCost is the total cost of a card of level 1, and some cards cost up to costVariation more.
    // basePrestige is the prestige of a card of level 1, and some cards have up to prestigeVariation more.
    public int baseCost = 3;
    public int levelCostStep = 3;
    public int costVariation = 1;
    public int basePrestige = 1;
    public int levelPrestigeStep = 2;
    public int prestigeVariation = 1;
    public int level1Bonus = 1;
    public int level2Bonus = 1;
    public int level3Bonus = 1;
    public int catalogueSeed = 0;

    public ReservationSource reservationSource = ReservationSource.BOTH;
    public int reservationLimit = 3;
    // the number of gems paid for a reservation
    public int reservationFee = 0;
    // the gold received for a reservation
    public int reservationGold = 1;

    public NobleSet nobleSet = NobleSet.FROM_FILE;
    public NobleAcquisition nobleAcquisition = NobleAcquisition.CHOOSE_ONE;
    // the number of nobles in the game, for 2, 3 and 4 players
    public int nobles2P = 3;
    public int nobles3P = 4;
    public int nobles4P = 5;
    public int noblePrestige = 3;
    // the most nobles that one player may attract. The default is the most that can be in the game, so has no effect.
    public int nobleLimit = 5;
    // The next three parameters are used by NobleSet.FOCUS.
    // the total number of cards required by a noble
    public int nobleRequiredCards = 5;
    // the number of different colours required among those cards
    public int nobleRequiredColours = 3;
    // the number of those cards that must be of the colour of the noble's focus
    public int nobleFocusCards = 2;

    public int targetPrestige = 15;
    // the number of rounds after which the game ends (or NO_LIMIT)
    public int roundLimit = NO_LIMIT;
    public TieBreak tieBreak = TieBreak.FEWEST_CARDS;
    public SplendorTheme theme = SplendorTheme.SPLENDOR;

    public SplendorParameters() {
        setTimeoutRounds(TIMEOUT_ROUNDS);
        addTunableParameter("gemSupply2P", 4, List.of(4, 5, 6, 7));
        addTunableParameter("gemSupply3P", 5, List.of(4, 5, 6, 7, 8));
        addTunableParameter("gemSupply4P", 7, List.of(5, 6, 7, 8, 10));
        addTunableParameter("goldSupply", 5, List.of(0, 4, 5, 6, 8, 12));
        addTunableParameter("startingGems", 0, List.of(0, 1));
        addTunableParameter("startingGold", 0, List.of(0, 1));
        addTunableParameter("tokenLimit", 10, List.of(6, 8, 10, 12));
        addTunableParameter("returnExcess", true, List.of(true, false));
        addTunableParameter("gemTaking", GemTaking.DIFFERENT_OR_SAME, List.of(GemTaking.values()));
        addTunableParameter("takeLimit", 3, List.of(1, 2, 3, 4));
        addTunableParameter("sameColourLimit", 2, List.of(1, 2, 3, 4));
        addTunableParameter("sameColourMinimumSupply", 4, List.of(0, 3, 4, 5));
        addTunableParameter("exchangeEnabled", false, List.of(true, false));
        addTunableParameter("exchangeCost", 2, List.of(1, 2, 3));
        addTunableParameter("exchangeGain", 1, List.of(1, 2));
        addTunableParameter("cardFile", "data/splendor/cards.json");
        addTunableParameter("cardSet", CardSet.FROM_FILE, List.of(CardSet.values()));
        addTunableParameter("marketSize", 4, List.of(2, 3, 4, 5));
        addTunableParameter("freeGoldPayment", true, List.of(true, false));
        addTunableParameter("level1Cards", 8, List.of(4, 6, 8));
        addTunableParameter("level2Cards", 6, List.of(3, 4, 6));
        addTunableParameter("level3Cards", 4, List.of(2, 3, 4));
        addTunableParameter("baseCost", 3, List.of(2, 3, 4));
        addTunableParameter("levelCostStep", 3, List.of(2, 3, 4));
        addTunableParameter("costVariation", 1, List.of(0, 1, 2));
        addTunableParameter("basePrestige", 1, List.of(0, 1, 2));
        addTunableParameter("levelPrestigeStep", 2, List.of(1, 2, 3));
        addTunableParameter("prestigeVariation", 1, List.of(0, 1, 2));
        addTunableParameter("level1Bonus", 1, List.of(1, 2));
        addTunableParameter("level2Bonus", 1, List.of(1, 2));
        addTunableParameter("level3Bonus", 1, List.of(1, 2, 3));
        addTunableParameter("catalogueSeed", 0, List.of(0, 1, 2, 3));
        addTunableParameter("reservationSource", ReservationSource.BOTH, List.of(ReservationSource.values()));
        addTunableParameter("reservationLimit", 3, List.of(0, 1, 2, 3));
        addTunableParameter("reservationFee", 0, List.of(0, 1, 2));
        addTunableParameter("reservationGold", 1, List.of(0, 1, 2));
        addTunableParameter("nobleSet", NobleSet.FROM_FILE, List.of(NobleSet.values()));
        addTunableParameter("nobleAcquisition", NobleAcquisition.CHOOSE_ONE, List.of(NobleAcquisition.values()));
        addTunableParameter("nobles2P", 3, List.of(0, 2, 3, 4, 5));
        addTunableParameter("nobles3P", 4, List.of(0, 2, 3, 4, 5));
        addTunableParameter("nobles4P", 5, List.of(0, 2, 3, 4, 5));
        addTunableParameter("noblePrestige", 3, List.of(3, 4, 5, 6, 7));
        addTunableParameter("nobleLimit", 5, List.of(1, 2, 3, 5));
        addTunableParameter("nobleRequiredCards", 5, List.of(3, 4, 5, 6, 7));
        addTunableParameter("nobleRequiredColours", 3, List.of(1, 2, 3, 4, 5));
        addTunableParameter("nobleFocusCards", 2, List.of(1, 2, 3, 4));
        addTunableParameter("targetPrestige", 15, List.of(12, 15, 16, 20, 24, 30));
        addTunableParameter("roundLimit", NO_LIMIT, List.of(NO_LIMIT, 20, 25, 35, 45, 60));
        addTunableParameter("tieBreak", TieBreak.FEWEST_CARDS, List.of(TieBreak.values()));
        addTunableParameter("theme", SplendorTheme.SPLENDOR, List.of(SplendorTheme.values()));
        _reset();
    }

    @Override
    public void _reset() {
        gemSupply2P = (int) getParameterValue("gemSupply2P");
        gemSupply3P = (int) getParameterValue("gemSupply3P");
        gemSupply4P = (int) getParameterValue("gemSupply4P");
        goldSupply = (int) getParameterValue("goldSupply");
        startingGems = (int) getParameterValue("startingGems");
        startingGold = (int) getParameterValue("startingGold");
        tokenLimit = (int) getParameterValue("tokenLimit");
        returnExcess = (boolean) getParameterValue("returnExcess");
        gemTaking = (GemTaking) getParameterValue("gemTaking");
        takeLimit = (int) getParameterValue("takeLimit");
        sameColourLimit = (int) getParameterValue("sameColourLimit");
        sameColourMinimumSupply = (int) getParameterValue("sameColourMinimumSupply");
        exchangeEnabled = (boolean) getParameterValue("exchangeEnabled");
        exchangeCost = (int) getParameterValue("exchangeCost");
        exchangeGain = (int) getParameterValue("exchangeGain");
        cardFile = (String) getParameterValue("cardFile");
        cardSet = (CardSet) getParameterValue("cardSet");
        marketSize = (int) getParameterValue("marketSize");
        freeGoldPayment = (boolean) getParameterValue("freeGoldPayment");
        level1Cards = (int) getParameterValue("level1Cards");
        level2Cards = (int) getParameterValue("level2Cards");
        level3Cards = (int) getParameterValue("level3Cards");
        baseCost = (int) getParameterValue("baseCost");
        levelCostStep = (int) getParameterValue("levelCostStep");
        costVariation = (int) getParameterValue("costVariation");
        basePrestige = (int) getParameterValue("basePrestige");
        levelPrestigeStep = (int) getParameterValue("levelPrestigeStep");
        prestigeVariation = (int) getParameterValue("prestigeVariation");
        level1Bonus = (int) getParameterValue("level1Bonus");
        level2Bonus = (int) getParameterValue("level2Bonus");
        level3Bonus = (int) getParameterValue("level3Bonus");
        catalogueSeed = (int) getParameterValue("catalogueSeed");
        reservationSource = (ReservationSource) getParameterValue("reservationSource");
        reservationLimit = (int) getParameterValue("reservationLimit");
        reservationFee = (int) getParameterValue("reservationFee");
        reservationGold = (int) getParameterValue("reservationGold");
        nobleSet = (NobleSet) getParameterValue("nobleSet");
        nobleAcquisition = (NobleAcquisition) getParameterValue("nobleAcquisition");
        nobles2P = (int) getParameterValue("nobles2P");
        nobles3P = (int) getParameterValue("nobles3P");
        nobles4P = (int) getParameterValue("nobles4P");
        noblePrestige = (int) getParameterValue("noblePrestige");
        nobleLimit = (int) getParameterValue("nobleLimit");
        nobleRequiredCards = (int) getParameterValue("nobleRequiredCards");
        nobleRequiredColours = (int) getParameterValue("nobleRequiredColours");
        nobleFocusCards = (int) getParameterValue("nobleFocusCards");
        targetPrestige = (int) getParameterValue("targetPrestige");
        roundLimit = (int) getParameterValue("roundLimit");
        tieBreak = (TieBreak) getParameterValue("tieBreak");
        theme = (SplendorTheme) getParameterValue("theme");
        setMaxRounds(roundLimit);
    }

    public CardCatalogue getCardCatalogue() {
        // not loaded in _reset, so that copying the parameters does not read the file
        if (cardCatalogue == null || !cardCatalogue.fileName.equals(cardFile)) cardCatalogue = new CardCatalogue(cardFile);
        return cardCatalogue;
    }

    public boolean marketReservations() {
        return reservationSource != ReservationSource.DRAW_DECK;
    }

    public boolean privateReservations() {
        return reservationSource != ReservationSource.MARKET;
    }

    public int gemSupply(int nPlayers) {
        return byPlayers(nPlayers, gemSupply2P, gemSupply3P, gemSupply4P);
    }

    public int nobleCount(int nPlayers) {
        return byPlayers(nPlayers, nobles2P, nobles3P, nobles4P);
    }

    /**
     * Whether nobleLimit can have an effect with any number of players. Used by the rules pages.
     */
    public boolean limitsNobles() {
        return nobleLimit < Math.max(nobles2P, Math.max(nobles3P, nobles4P));
    }

    private static int byPlayers(int nPlayers, int two, int three, int four) {
        return switch (nPlayers) {
            case 2 -> two;
            case 3 -> three;
            case 4 -> four;
            default -> throw new IllegalArgumentException("Splendor is for 2 to 4 players, not " + nPlayers);
        };
    }

    public int initialGold(int nPlayers) {
        // less than startingGold if there is not enough for everybody, or a player has no room for it
        int space = tokenLimit - startingGems * Gem.values().length;
        return Math.min(startingGold, Math.min(goldSupply / nPlayers, space));
    }

    public int cardsPerColour(int level) {
        return byLevel(level, level1Cards, level2Cards, level3Cards);
    }

    /**
     * The bonus of a generated card.
     */
    public int bonus(int level) {
        return byLevel(level, level1Bonus, level2Bonus, level3Bonus);
    }

    private static int byLevel(int level, int one, int two, int three) {
        return switch (level) {
            case 1 -> one;
            case 2 -> two;
            case 3 -> three;
            default -> throw new IllegalArgumentException("There is no level " + level);
        };
    }

    /**
     * Throws an IllegalArgumentException if the game cannot be played with these values.
     */
    void validate(int nPlayers) {
        // These are not checked in _reset, as it is called when only some of a set of new values have been set
        checkRange("takeLimit", takeLimit, 1, MAX_TAKE_LIMIT);
        checkRange("sameColourLimit", sameColourLimit, 1, MAX_TAKE_LIMIT);
        checkRange("marketSize", marketSize, 1, MAX_MARKET_SIZE);
        checkRange("reservationLimit", reservationLimit, 0, MAX_RESERVATION_LIMIT);
        for (String name : List.of("level1Cards", "level2Cards", "level3Cards"))
            checkRange(name, (int) getParameterValue(name), 1, MAX_CARDS_PER_COLOUR);
        int availableNobles = nobleSet == NobleSet.FROM_FILE
                ? getCardCatalogue().getNobleRequirements().size() : Gem.values().length;
        for (String name : List.of("nobles2P", "nobles3P", "nobles4P"))
            checkRange(name, (int) getParameterValue(name), 0, availableNobles);
        checkRange("startingGems", startingGems, 0,
                Math.min(tokenLimit / Gem.values().length, gemSupply(nPlayers) / nPlayers));
        for (String name : List.of("exchangeCost", "exchangeGain", "nobleFocusCards", "targetPrestige"))
            checkRange(name, (int) getParameterValue(name), 1, Integer.MAX_VALUE);
        if (roundLimit != NO_LIMIT) checkRange("roundLimit", roundLimit, 1, Integer.MAX_VALUE);
        for (String name : List.of("gemSupply2P", "gemSupply3P", "gemSupply4P", "goldSupply", "startingGold", "baseCost",
                "levelCostStep", "costVariation", "prestigeVariation", "level1Bonus", "level2Bonus", "level3Bonus",
                "reservationFee", "reservationGold"))
            checkRange(name, (int) getParameterValue(name), 0, Integer.MAX_VALUE);
    }

    private void checkRange(String name, int value, int min, int max) {
        if (value < min || value > max)
            throw new IllegalArgumentException(name + " must be from " + min + " to " + max + ", not " + value);
    }

    @Override
    protected SplendorParameters _copy() {
        return new SplendorParameters();
    }

    @Override
    protected boolean _equals(Object o) {
        return o instanceof SplendorParameters;
    }

    @Override
    public SplendorParameters instantiate() {
        return this;
    }
}
