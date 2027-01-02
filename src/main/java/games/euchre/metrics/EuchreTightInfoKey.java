package games.euchre.metrics;

import core.AbstractGameState;
import core.components.FrenchCard;
import core.interfaces.IStateKey;
import games.euchre.EuchreGameState;
import games.tricktaking.Trick;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The information state of a Euchre player: everything they know, where a card is known if its identity is known
 * exactly. Cards are identified by suit and rank.
 */
public class EuchreTightInfoKey implements IStateKey {

    /**
     * @param upCard        the up-card, or just its suit (a code with rank 0) once it is out of view, if the player
     *                      has forgotten where it went
     * @param dealerDiscard the dealer's discard in the dealer's own key, otherwise -1
     * @param currentTrick  [player, card] for each card in the trick in progress, in the order played
     * @param playedCards   for each player, the cards they played to the completed tricks of this deal
     */
    public record Key(List<Integer> hand, int upCard, int dealerDiscard, List<List<Integer>> currentTrick,
                      List<List<Integer>> playedCards, int trumpSuit, int maker, boolean alone, int passes,
                      List<Integer> tricksTaken, List<Integer> teamPoints, List<List<Integer>> knownVoids,
                      int currentPlayer, int deal) {
    }

    @Override
    public Key getKey(AbstractGameState gameState, int playerId) {
        EuchreGameState state = (EuchreGameState) gameState;
        int nPlayers = state.getNPlayers();
        Trick<FrenchCard, FrenchCard.Suite> trick = state.getCurrentTrick();

        List<List<Integer>> currentTrick = new ArrayList<>();
        for (int i = 0; i < trick.getSize(); i++)
            currentTrick.add(List.of(trick.playerOf(i), code(trick.get(i))));

        List<List<Integer>> playedCards = new ArrayList<>();
        for (int p = 0; p < nPlayers; p++)
            playedCards.add(new ArrayList<>());
        // The discard pile holds the completed tricks of this deal, the most recent first, each in the order its
        // cards were played. The first trick was led by the player on the dealer's left, or on the maker's left if
        // they went alone, and each later one by the winner of the trick before.
        List<FrenchCard> discards = state.getDiscardPile().getComponents();
        int sittingOut = state.getSittingOut();
        int trickSize = sittingOut < 0 ? nPlayers : nPlayers - 1;
        int leader = ((state.isAlone() ? state.getMaker() : state.getDealer()) + 1) % nPlayers;
        for (int start = discards.size() - trickSize; start >= 0; start -= trickSize) {
            Trick<FrenchCard, FrenchCard.Suite> completed = new Trick<>("Completed", nPlayers, leader,
                    state.getCardOrder(), sittingOut);
            for (int i = 0; i < trickSize; i++)
                completed.play(discards.get(start + i));
            for (int i = 0; i < trickSize; i++)
                playedCards.get(completed.playerOf(i)).add(code(completed.get(i)));
            leader = completed.winner(state.getTrumpSuit());
        }
        playedCards.forEach(Collections::sort);

        FrenchCard upCard = state.getUpCard();
        boolean upCardKnown = state.isUpCardRemembered() || state.isFirstBiddingRound();
        boolean dealer = playerId == state.getDealer();

        List<Integer> tricksTaken = new ArrayList<>();
        List<List<Integer>> knownVoids = new ArrayList<>();
        for (int p = 0; p < nPlayers; p++) {
            tricksTaken.add(state.getTricksTaken(p));
            knownVoids.add(state.getKnownVoids().get(p).stream().map(Enum::ordinal).sorted().toList());
        }
        List<Integer> teamPoints = new ArrayList<>();
        for (int t = 0; t < state.getNTeams(); t++)
            teamPoints.add(state.getTeamPoints(t));

        return new Key(sortedCodes(state.getPlayerHand(playerId).getComponents()),
                upCardKnown ? code(upCard) : upCard.suite.ordinal() * 100,
                dealer && state.getDealerDiscard() != null ? code(state.getDealerDiscard()) : -1,
                currentTrick, playedCards,
                state.getTrumpSuit() == null ? -1 : state.getTrumpSuit().ordinal(),
                state.getMaker(), state.isAlone(), state.getPasses(),
                tricksTaken, teamPoints, knownVoids, state.getCurrentPlayer(), state.getRoundCounter());
    }

    static int code(FrenchCard card) {
        return card.suite.ordinal() * 100 + card.number;
    }

    static List<Integer> sortedCodes(List<FrenchCard> cards) {
        return cards.stream().map(EuchreTightInfoKey::code).sorted().toList();
    }
}
