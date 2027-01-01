package players.jsonBagPlayers;

import core.AbstractForwardModel;
import core.AbstractGameState;
import core.Game;
import core.actions.AbstractAction;
import core.components.Component;
import core.components.Token;
import evaluation.records.GameStateRecordFactory;
import games.GameType;
import org.apache.commons.lang3.NotImplementedException;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.file.Files;
import java.util.*;

import static org.junit.Assert.*;

/**
 * Unit tests for {@link Tokenizer}: the JSON-Bag representation of a game trajectory.
 * <p>
 * The defaults of the convenience overloads differ between the String and Object entry points
 * ({@code tokenize(Object)} tokenizes with ordered=true, {@code tokenize(String)} with ordered=false),
 * so most tests call the explicit overload to pin down the behaviour under test.
 */
public class JSONBagTokenizerTest {

    private static Map<String, Integer> tokenize(String json, boolean ordered, boolean numSuffixFrequency,
                                                 boolean filterPlayer, Set<String> filterSet, boolean whitelist) {
        return Tokenizer.tokenize(json, "", ordered, "both", numSuffixFrequency, filterPlayer,
                false, false, filterSet, whitelist);
    }

    @Test
    public void flatObjectProducesKeyValueTokenAndNumericFrequency() {
        Map<String, Integer> bag = Tokenizer.tokenize("{\"a\":1}");
        assertEquals(1, bag.get(".a.1").intValue());
        // the numeric value also contributes its base prefix, counted with the value as frequency
        assertEquals(1, bag.get(".a").intValue());
    }

    @Test
    public void numericFrequencyUsesTheNumericValueAsCount() {
        Map<String, Integer> bag = Tokenizer.tokenize("{\"a\":3}");
        assertEquals(3, bag.get(".a").intValue());
        assertEquals(1, bag.get(".a.3").intValue());
    }

    @Test
    public void numericFrequencyAccumulatesAcrossArrayItems() {
        Map<String, Integer> bag = Tokenizer.tokenize("{\"xs\":[1,2]}");
        assertEquals(3, bag.get(".xs").intValue());
        assertEquals(1, bag.get(".xs.1").intValue());
        assertEquals(1, bag.get(".xs.2").intValue());
    }

    @Test
    public void numericFrequencyIsNotAppliedToNonIntegers() {
        Map<String, Integer> bag = Tokenizer.tokenize("{\"a\":1.5}");
        assertTrue("value token expected", bag.containsKey(".a.1.5"));
        assertFalse("non-integer values must not contribute a base-prefix frequency", bag.containsKey(".a"));
    }

    @Test
    public void numericFrequencyIsNotAppliedToZeroOrNegativeValues() {
        assertFalse(Tokenizer.tokenize("{\"a\":0}").containsKey(".a"));
        assertFalse(Tokenizer.tokenize("{\"a\":-2}").containsKey(".a"));
        assertTrue(Tokenizer.tokenize("{\"a\":-2}").containsKey(".a.-2"));
    }

    @Test
    public void numericFrequencyCanBeDisabled() {
        Map<String, Integer> bag = tokenize("{\"a\":3}", false, false, false, null, false);
        assertEquals(1, bag.get(".a.3").intValue());
        assertFalse(bag.containsKey(".a"));
    }

    @Test
    public void orderedModeAddsBothIndexedAndUnindexedArrayTokens() {
        Map<String, Integer> bag = tokenize("{\"xs\":[7,8]}", true, false, false, null, false);
        assertTrue(bag.containsKey(".xs[0].7"));
        assertTrue(bag.containsKey(".xs[1].8"));
        assertTrue(bag.containsKey(".xs.7"));
        assertTrue(bag.containsKey(".xs.8"));
    }

    @Test
    public void unorderedModeIgnoresArrayPositions() {
        Map<String, Integer> bag = tokenize("{\"xs\":[7,8]}", false, false, false, null, false);
        assertFalse(bag.keySet().stream().anyMatch(k -> k.contains("[")));
        assertEquals(1, bag.get(".xs.7").intValue());
        assertEquals(1, bag.get(".xs.8").intValue());
    }

    @Test
    public void orderedModeEmitsOnlyIndexedArrayTokens() {
        Map<String, Integer> bag = Tokenizer.tokenize("{\"xs\":[7,8]}", "", true, "ordered",
                false, false, false, false, null, false);
        assertTrue(bag.containsKey(".xs[0].7"));
        assertTrue(bag.containsKey(".xs[1].8"));
        assertFalse(bag.containsKey(".xs.7"));
    }

    @Test
    public void nestedObjectsCarryTheParentKeyAsPrefix() {
        Map<String, Integer> bag = tokenize("{\"a\":{\"b\":2}}", false, false, false, null, false);
        assertEquals(1, bag.get(".a.b.2").intValue());
    }

    @Test
    public void nullAndMissingValuesAreTokenizedAsNull() {
        Map<String, Integer> bag = tokenize("{\"a\":null}", false, false, false, null, false);
        assertEquals(1, bag.get(".a.null").intValue());
    }

    @Test
    public void filterPlayerSkipsObjectsOwnedByOtherPlayers() {
        String json = "{\"player\":1,\"v\":5}";
        assertTrue(tokenize(json, false, false, true, null, false).isEmpty());
        assertFalse(tokenize(json, false, false, false, null, false).isEmpty());

        // player 0 is the tokenizing player, so its objects are kept
        String playerZero = "{\"player\":0,\"v\":5}";
        assertFalse(tokenize(playerZero, false, false, true, null, false).isEmpty());
    }

    @Test
    public void whitelistFilterKeepsOnlyListedTokens() {
        Map<String, Integer> bag = tokenize("{\"a\":1,\"b\":2}", false, false, false,
                new HashSet<>(Collections.singletonList(".a.1")), true);
        assertEquals(Collections.singleton(".a.1"), bag.keySet());
    }

    @Test
    public void blacklistFilterRemovesListedTokens() {
        Set<String> blacklist = new HashSet<>(Arrays.asList(".a.1", ".a"));
        Map<String, Integer> bag = tokenize("{\"a\":1,\"b\":2}", false, true, false, blacklist, false);
        assertFalse(bag.containsKey(".a.1"));
        assertFalse(bag.containsKey(".a"));
        assertTrue(bag.containsKey(".b.2"));
    }

    @Test(expected = NotImplementedException.class)
    public void charModeIsExplicitlyUnsupported() {
        Tokenizer.tokenize("{\"a\":1}", "", false, "char", false, false, false, false, null, false);
    }

    @Test
    public void invalidJsonIsTokenizedAsAPrimitiveString() {
        Map<String, Integer> bag = Tokenizer.tokenize("not json at all");
        assertEquals(1, bag.get(".not json at all").intValue());
    }

    @Test
    public void mergeSumsFrequenciesOfSharedKeys() {
        Map<String, Integer> dest = new HashMap<>();
        dest.put("a", 2);
        dest.put("b", 1);
        Map<String, Integer> src = new HashMap<>();
        src.put("a", 3);
        src.put("c", 4);

        Tokenizer.merge(dest, src);

        assertEquals(5, dest.get("a").intValue());
        assertEquals(1, dest.get("b").intValue());
        assertEquals(4, dest.get("c").intValue());
    }

    @Test
    public void filterRetainsWhitelistAndRemovesBlacklistEntries() {
        Map<String, Integer> bag = new HashMap<>();
        bag.put("a", 1);
        bag.put("b", 2);

        Map<String, Integer> whitelisted = new HashMap<>(bag);
        Tokenizer.filter(whitelisted, new HashSet<>(Collections.singletonList("a")), true);
        assertEquals(Collections.singleton("a"), whitelisted.keySet());

        Map<String, Integer> blacklisted = new HashMap<>(bag);
        Tokenizer.filter(blacklisted, new HashSet<>(Collections.singletonList("a")), false);
        assertEquals(Collections.singleton("b"), blacklisted.keySet());
    }

    @Test
    public void filterIsANoOpForAnEmptyFilterSet() {
        Map<String, Integer> bag = new HashMap<>();
        bag.put("a", 1);
        Tokenizer.filter(bag, Collections.emptySet(), true);
        assertEquals(1, bag.size());
    }

    @Test
    public void gameStateIsTokenizedThroughItsRecord() {
        // exercises GameStateRecordFactory + serialisation of the record's fields
        AbstractGameState gs = GameType.DotsAndBoxes.createGameInstance(2, 1234L).getGameState();
        Map<String, Integer> bag = Tokenizer.tokenize(gs);

        assertFalse("a game state must produce tokens", bag.isEmpty());
        assertTrue("record fields must be serialised", bag.keySet().stream().anyMatch(k -> k.contains("gameType")));
    }

    @Test
    public void tokenisingIsSensitiveToTheStateAndNotJustTheGameType() {
        // two DotsAndBoxes instances start from the same empty board, so compare one before and after a move
        core.Game game = GameType.DotsAndBoxes.createGameInstance(2, 1234L);
        AbstractGameState state = game.getGameState();
        Map<String, Integer> before = Tokenizer.tokenize(state);

        List<core.actions.AbstractAction> actions = game.getForwardModel().computeAvailableActions(state);
        game.getForwardModel().next(state, actions.get(0).copy());

        assertNotEquals("a played move must change the token bag", before, Tokenizer.tokenize(state));
    }

    @Test
    public void mergingABagWithItselfDoublesEveryCount() {
        AbstractGameState gs = GameType.DotsAndBoxes.createGameInstance(2, 1234L).getGameState();
        Map<String, Integer> bag = Tokenizer.tokenize(gs);
        Map<String, Integer> merged = new HashMap<>(bag);
        Tokenizer.merge(merged, bag);

        assertEquals(bag.size(), merged.size());
        bag.forEach((token, count) -> assertEquals(2 * count, merged.get(token).intValue()));
    }

    @Test
    public void binningRoundsCoordinatesDownToMultiplesOfTwo() {
        Map<String, Integer> bag = Tokenizer.tokenize("{\"x\":5,\"y\":3}", "", false, "both",
                false, false, true, false, null, false);

        assertTrue("x should be binned to 4 but got " + bag, bag.containsKey(".x.4"));
        assertTrue("y should be binned to 2 but got " + bag, bag.containsKey(".y.2"));
        assertFalse(bag.containsKey(".x.5"));
        assertFalse(bag.containsKey(".y.3"));
    }

    @Test
    public void pairXYEmitsASingleCombinedTokenInsteadOfTheCoordinates() {
        Map<String, Integer> paired = Tokenizer.tokenize("{\"x\":5,\"y\":3}", "", false, "both",
                false, false, false, true, null, false);
        Map<String, Integer> unpaired = Tokenizer.tokenize("{\"x\":5,\"y\":3}", "", false, "both",
                false, false, false, false, null, false);

        assertTrue("combined token expected but got " + paired, paired.containsKey(".x.5.y.3"));
        assertFalse(paired.containsKey(".x.5"));
        assertFalse(paired.containsKey(".y.3"));
        assertTrue(unpaired.containsKey(".x.5"));
        assertTrue(unpaired.containsKey(".y.3"));
    }

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void identityKeysAreNeverTokenized() {
        Map<String, Integer> bag = Tokenizer.tokenize(
                "{\"deck\":[{\"componentID\":41,\"ownerId\":1,\"@id\":3,\"name\":\"Copper\"}],\"componentID\":7}");
        assertEquals(Set.of(".deck.name.Copper"), bag.keySet());
    }

    @Test
    public void identityTokensAreRecognisedByPathSegment() {
        assertTrue(Tokenizer.isIdentityToken(".deck[0].componentID.41"));
        assertTrue(Tokenizer.isIdentityToken(".hand.ownerId"));
        assertFalse(Tokenizer.isIdentityToken(".deck.componentName.Copper"));
        // keys holding component IDs end in ID or IDs, by convention
        assertTrue(Tokenizer.isIdentityToken(".board.verticesBoardNodeIDs.391"));
        assertTrue(Tokenizer.isIdentityToken(".catanGraph.nodes.links.neighbourID.417"));
        assertFalse(Tokenizer.isIdentityToken(".catanGraph.nodes.links.owner.1"));
        assertFalse(Tokenizer.isIdentityToken(".valueIdx.3"));
        // or in Id or Ids
        assertTrue(Tokenizer.isIdentityToken(".actionsInProgress[0].drawnCardsId[1].1000012"));
        assertTrue(Tokenizer.isIdentityToken(".actionsInProgress.cardIds.12"));
        assertTrue(Tokenizer.isIdentityToken(".actionsInProgress.playerId.1"));
        // but words that happen to end in those letters are not IDs
        assertFalse(Tokenizer.isIdentityToken(".grid.3"));
        assertFalse(Tokenizer.isIdentityToken(".paid.true"));
        assertFalse(Tokenizer.isIdentityToken(".bids.3"));
    }

    /**
     * A component ID that reaches the bag is also counted as a frequency, and late in a long run the IDs are large
     * enough to swamp the other counts. Every field holding one must therefore have a name ending in ID, IDs, Id or Ids,
     * including those of actions in progress.
     */
    @Test
    public void noComponentIDReachesTheBagInAnyGameWithARecord() {
        // IDs this large cannot be confused with the other numbers in a state
        Component.reserveIdsUpTo(1_000_000);
        for (GameType gameType : GameType.values()) {
            if (!GameStateRecordFactory.hasRecord(gameType)) continue;
            int firstID = new Token("first").getComponentID();
            Set<String> leaked = new TreeSet<>();
            for (int seed = 0; seed < 3; seed++) {
                Game game = gameType.createGameInstance(Math.max(2, gameType.getMinPlayers()), seed);
                AbstractGameState state = game.getGameState();
                AbstractForwardModel forwardModel = game.getForwardModel();
                Random rnd = new Random(seed);
                for (int i = 0; i < 200 && state.isNotTerminal(); i++) {
                    if (i % 20 == 0 || state.isActionInProgress()) {
                        int lastID = new Token("last").getComponentID();
                        for (String token : Tokenizer.tokenize(state).keySet())
                            if (endsInNumberBetween(token, firstID, lastID)) leaked.add(token);
                    }
                    List<AbstractAction> actions = forwardModel.computeAvailableActions(state);
                    forwardModel.next(state, actions.get(rnd.nextInt(actions.size())));
                }
            }
            assertTrue(gameType.name() + " has component IDs in its bag: " + leaked, leaked.isEmpty());
        }
    }

    private static boolean endsInNumberBetween(String token, int min, int max) {
        String value = token.substring(token.lastIndexOf('.') + 1);
        if (!value.matches("\\d{1,10}")) return false;
        long number = Long.parseLong(value);
        return number >= min && number <= max;
    }

    @Test
    public void countsAreCappedRatherThanOverflowing() {
        int max = Integer.MAX_VALUE;
        int large = max - 1;
        assertEquals(max, Tokenizer.tokenize("{\"xs\":[" + large + "," + large + "]}").get(".xs").intValue());

        Map<String, Integer> bag = new HashMap<>(Map.of("t", max));
        Tokenizer.merge(bag, Map.of("t", max));
        assertEquals(max, bag.get("t").intValue());
        Tokenizer.addToken(bag, "t");
        assertEquals(max, bag.get("t").intValue());
    }

    @Test
    public void aNumberMeaningNoLimitIsNotACount() {
        for (long noLimit : new long[]{Integer.MAX_VALUE, Integer.MAX_VALUE + 1L, Long.MAX_VALUE}) {
            Map<String, Integer> bag = Tokenizer.tokenize("{\"maximum\":" + noLimit + ",\"count\":3}");
            assertEquals(Map.of(".maximum." + noLimit, 1, ".count.3", 1, ".count", 3), bag);
        }
    }

    /** Catan's resource counters have no maximum, held as Integer.MAX_VALUE, which must not swamp the other counts. */
    @Test
    public void fourPlayerCatanCanBeEvaluated() {
        AbstractGameState state = GameType.Catan.createGameInstance(4, 1L).getGameState();
        Map<String, Integer> bag = Tokenizer.tokenize(state);
        assertTrue(bag.values().stream().allMatch(count -> count > 0));
        assertTrue(bag.containsKey(".playerResources.ORE.maximum." + Integer.MAX_VALUE));
        assertFalse(bag.containsKey(".playerResources.ORE.maximum"));

        JSONBagHeuristic heuristic = new JSONBagHeuristic(Collections.nCopies(4, bag));
        heuristic.resetCurrentBag(state);
        assertEquals(0.25, heuristic.evaluateState(state, 0), 1e-9);
    }

    @Test
    public void aFeatureListWithIdentityTokensIsRefused() throws Exception {
        File clean = tmp.newFile("clean.json");
        Files.writeString(clean.toPath(), "[\".deck.name.Copper\"]");
        assertEquals(List.of(".deck.name.Copper"), Tokenizer.loadFeatureList(clean.getPath()));

        File polluted = tmp.newFile("polluted.json");
        Files.writeString(polluted.toPath(), "[\".deck.name.Copper\", \".deck.componentID.41\"]");
        try {
            Tokenizer.loadFeatureList(polluted.getPath());
            fail("a feature list ranked over component IDs must be refused");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains(".deck.componentID.41"));
        }
    }
}
