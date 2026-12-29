package games.splendor;

import games.splendor.SplendorParameters.CardSet;
import games.splendor.SplendorParameters.NobleSet;
import games.splendor.components.CardCatalogue;
import games.splendor.components.DevelopmentCard;
import games.splendor.components.Gem;
import games.splendor.components.NobleCard;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.StringJoiner;
import java.util.function.Function;
import java.util.stream.Stream;

public final class SplendorUtils {

    private SplendorUtils() {
    }

    /**
     * The cards are the same in every game with the same parameters.
     */
    public static List<DevelopmentCard> createCards(SplendorParameters params, int level) {
        List<DevelopmentCard> cards = new ArrayList<>();
        for (Gem colour : Gem.values()) {
            if (params.cardSet == CardSet.FROM_FILE) {
                List<CardCatalogue.Entry> entries = params.getCardCatalogue().getCards(level, colour);
                for (int i = 0; i < entries.size(); i++)
                    cards.add(new DevelopmentCard(params.theme.cardName(colour, level, i + 1), catalogueId(level, colour, i),
                            level, colour, entries.get(i).cost(), CardCatalogue.BONUS, entries.get(i).prestige()));
            } else {
                for (int i = 0; i < params.cardsPerColour(level); i++) cards.add(generateCard(params, level, colour, i));
            }
        }
        return cards;
    }

    private static int catalogueId(int level, Gem colour, int index) {
        return (level * Gem.values().length + colour.ordinal()) * SplendorParameters.MAX_CARDS_PER_COLOUR + index;
    }

    private static DevelopmentCard generateCard(SplendorParameters params, int level, Gem colour, int index) {
        int catalogueId = catalogueId(level, colour, index);
        int totalCost = params.baseCost + (level - 1) * params.levelCostStep + index % (params.costVariation + 1);
        int prestige = params.basePrestige + (level - 1) * params.levelPrestigeStep + index % (params.prestigeVariation + 1);
        return new DevelopmentCard(params.theme.cardName(colour, level, index + 1), catalogueId, level, colour,
                generateCost(params, colour, index, totalCost, catalogueId), params.bonus(level), prestige);
    }

    private static int[] generateCost(SplendorParameters params, Gem colour, int index, int total, int catalogueId) {
        int nGems = Gem.values().length;
        Random rnd = new Random(catalogueId * 104729L + params.catalogueSeed * 1000003L);
        int[] cost = new int[nGems];
        for (int unit = 0; unit < total; unit++) {
            int gem = switch (params.cardSet) {
                case RANDOM -> {
                    int selected = rnd.nextInt(nGems);
                    // limits how much of the cost is a single gem
                    yield cost[selected] > (total + 1) / 2 ? (selected + 1) % nGems : selected;
                }
                case BALANCED -> (colour.ordinal() + index + unit) % nGems;
                case SPECIALISED -> unit % 3 != 2 ? colour.ordinal()
                        : (colour.ordinal() + 1 + rnd.nextInt(nGems - 1)) % nGems;
                case FROM_FILE -> throw new IllegalArgumentException("Cards from a file are not generated");
            };
            cost[gem]++;
        }
        return cost;
    }

    /**
     * All the nobles that may be used in a game with these parameters.
     */
    public static List<NobleCard> createNobles(SplendorParameters params) {
        List<NobleCard> nobles = new ArrayList<>();
        if (params.nobleSet == NobleSet.FROM_FILE) {
            for (int[] requirement : params.getCardCatalogue().getNobleRequirements()) {
                List<Gem> colours = Stream.of(Gem.values()).filter(gem -> requirement[gem.ordinal()] > 0).toList();
                nobles.add(new NobleCard(params.theme.nobleName(colours), requirement, 0, 0));
            }
        } else {
            for (Gem focus : Gem.values()) {
                int[] requirement = new int[Gem.values().length];
                requirement[focus.ordinal()] = params.nobleFocusCards;
                nobles.add(new NobleCard(params.theme.nobleName(List.of(focus)), requirement,
                        params.nobleRequiredCards, params.nobleRequiredColours));
            }
        }
        return nobles;
    }

    /**
     * Every way to select count tokens, with at most maximums[i] of type i.
     */
    public static List<int[]> selections(int[] maximums, int count) {
        List<int[]> selections = new ArrayList<>();
        addSelections(selections, maximums, new int[maximums.length], 0, count);
        return selections;
    }

    // chooses the amounts of the types from index onwards, which must add up to remaining
    private static void addSelections(List<int[]> selections, int[] maximums, int[] amounts, int index, int remaining) {
        if (index == amounts.length) {
            if (remaining == 0) selections.add(amounts.clone());
            return;
        }
        for (int amount = 0; amount <= Math.min(remaining, maximums[index]); amount++) {
            amounts[index] = amount;
            addSelections(selections, maximums, amounts, index + 1, remaining - amount);
        }
    }

    /**
     * Describes tokens as, for example, "2 Ruby, 1 Gold".
     *
     * @param gems indexed by Gem
     * @param name what to call each gem
     */
    public static String describe(int[] gems, int gold, Function<Gem, String> name) {
        StringJoiner text = new StringJoiner(", ");
        for (Gem gem : Gem.values())
            if (gems[gem.ordinal()] > 0) text.add(gems[gem.ordinal()] + " " + name.apply(gem));
        if (gold > 0) text.add(gold + " Gold");
        return text.toString();
    }
}
