package games.euchre;

import core.AbstractGameState;
import core.AbstractParameters;
import core.components.Component;
import core.components.Deck;
import core.components.FrenchCard;
import games.GameType;
import games.tricktaking.CardOrder;
import games.tricktaking.IForgettableVoids;
import games.tricktaking.ITrickTakingState;
import games.tricktaking.KnownVoids;
import games.tricktaking.Trick;
import utilities.DeterminisationUtilities;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.BiPredicate;

/**
 * <p>Game state for Euchre. Data-only: all initialisation and rule logic lives in {@link EuchreForwardModel}.</p>
 *
 * <p>Four players in two fixed partnerships: players 0 and 2 are team 0, players 1 and 3 team 1.</p>
 *
 * <p>Components tracked:</p>
 * <ul>
 *     <li>playerHands - one Deck per player, VISIBLE_TO_OWNER</li>
 *     <li>kitty - the cards not dealt, face down, HIDDEN_TO_ALL.</li>
 *     <li>upCard - the card turned up after the deal. Determines starting suit for trump bidding.</li>
 *     <li>dealerDiscard - the card the dealer put into the kitty after taking the up-card, or null</li>
 *     <li>currentTrick - the trick in progress, VISIBLE_TO_ALL</li>
 *     <li>discardPile - cards from completed tricks this deal, VISIBLE_TO_ALL</li>
 *     <li>trumpSuit - the trump suit of this deal, or null while it is being chosen</li>
 *     <li>maker - the player who chose trumps, or -1 while they are being chosen</li>
 *     <li>alone - whether the maker is playing without their partner</li>
 *     <li>passes - the passes made so far while choosing trumps this deal</li>
 *     <li>tricksTaken - the tricks each player has won this deal</li>
 *     <li>teamPoints - the points each team has scored for completed deals</li>
 *     <li>knownVoids - the suits each player is publicly known not to hold this deal</li>
 *     <li>rememberUpCard - whether this state and its copies use what is known of where the up-card went (see
 *     {@link EuchreKnowledgeDecorator})</li>
 * </ul>
 */
public class EuchreGameState extends AbstractGameState implements ITrickTakingState<FrenchCard, FrenchCard.Suite>,
        IForgettableVoids<FrenchCard.Suite> {

    List<Deck<FrenchCard>> playerHands;
    Deck<FrenchCard> kitty;
    FrenchCard upCard;
    FrenchCard dealerDiscard;
    Trick<FrenchCard, FrenchCard.Suite> currentTrick;
    Deck<FrenchCard> discardPile;
    FrenchCard.Suite trumpSuit;
    int maker;
    boolean alone;
    int passes;
    int[] tricksTaken;
    int[] teamPoints;
    KnownVoids<FrenchCard.Suite> knownVoids;
    boolean rememberUpCard = true;

    public EuchreGameState(AbstractParameters gameParameters, int nPlayers) {
        super(gameParameters, nPlayers);
        nTeams = 2;
    }

    @Override
    protected GameType _getGameType() {
        return GameType.Euchre;
    }

    @Override
    protected List<Component> _getAllComponents() {
        List<Component> components = new ArrayList<>(playerHands);
        components.add(kitty);
        components.add(currentTrick);
        components.add(discardPile);
        return components;
    }

    @Override
    public int getTeam(int player) {
        return player % 2;
    }

    public int getPartner(int player) {
        return (player + 2) % getNPlayers();
    }

    public List<Deck<FrenchCard>> getPlayerHands() {
        return playerHands;
    }

    @Override
    public Deck<FrenchCard> getPlayerHand(int player) {
        return playerHands.get(player);
    }

    public Deck<FrenchCard> getKitty() {
        return kitty;
    }

    public FrenchCard getUpCard() {
        return upCard;
    }

    public FrenchCard getDealerDiscard() {
        return dealerDiscard;
    }

    @Override
    public Trick<FrenchCard, FrenchCard.Suite> getCurrentTrick() {
        return currentTrick;
    }

    public Deck<FrenchCard> getDiscardPile() {
        return discardPile;
    }

    @Override
    public KnownVoids<FrenchCard.Suite> getKnownVoids() {
        return knownVoids;
    }

    /**
     * The player who dealt this deal: the last player deals first, then the deal passes to the left.
     */
    public int getDealer() {
        return (getRoundCounter() + getNPlayers() - 1) % getNPlayers();
    }

    /**
     * The trump suit of this deal, or null while it is being chosen.
     */
    public FrenchCard.Suite getTrumpSuit() {
        return trumpSuit;
    }

    /**
     * How the cards belong to suits and rank in this deal's tricks: {@link EuchreCardOrder} for the trump suit once
     * trumps are chosen (the bowers), {@link CardOrder#STANDARD} while they are being chosen.
     */
    public CardOrder<FrenchCard, FrenchCard.Suite> getCardOrder() {
        return trumpSuit == null ? CardOrder.STANDARD : new EuchreCardOrder(trumpSuit);
    }

    /**
     * The player who chose trumps, or -1 while they are being chosen.
     */
    public int getMaker() {
        return maker;
    }

    public boolean isAlone() {
        return alone;
    }

    /**
     * The partner of a maker going alone takes no part in the play; -1 if nobody is sitting out.
     */
    public int getSittingOut() {
        return alone ? getPartner(maker) : -1;
    }

    public int getPasses() {
        return passes;
    }

    /**
     * Whether trumps are still being chosen, and players decide whether to take the up-card's suit as trumps (false
     * once all four players have passed).
     */
    public boolean isFirstBiddingRound() {
        return trumpSuit == null && passes < getNPlayers();
    }

    public void countPass() {
        passes++;
    }

    public void setTrumps(FrenchCard.Suite suit, int maker, boolean alone) {
        this.trumpSuit = suit;
        this.maker = maker;
        this.alone = alone;
    }

    public void setDealerDiscard(FrenchCard card) {
        this.dealerDiscard = card;
    }

    public int getTricksTaken(int player) {
        return tricksTaken[player];
    }

    public int getTeamTricks(int team) {
        int tricks = 0;
        for (int p = 0; p < getNPlayers(); p++) {
            if (getTeam(p) == team)
                tricks += tricksTaken[p];
        }
        return tricks;
    }

    public int getTeamPoints(int team) {
        return teamPoints[team];
    }

    @Override
    protected EuchreGameState _copy(int playerId) {
        EuchreGameState copy = new EuchreGameState(gameParameters, getNPlayers());
        copy.playerHands = new ArrayList<>();
        for (Deck<FrenchCard> hand : playerHands)
            copy.playerHands.add(hand.copy());
        copy.kitty = kitty.copy();
        copy.upCard = upCard;
        copy.dealerDiscard = dealerDiscard;
        copy.currentTrick = currentTrick.copy();
        copy.discardPile = discardPile.copy();
        copy.trumpSuit = trumpSuit;
        copy.maker = maker;
        copy.alone = alone;
        copy.passes = passes;
        copy.tricksTaken = tricksTaken.clone();
        copy.teamPoints = teamPoints.clone();
        copy.knownVoids = knownVoids.copy();
        copy.rememberUpCard = rememberUpCard;
        return copy;
    }

    public boolean isUpCardRemembered() {
        return rememberUpCard;
    }

    /**
     * Forgets the known voids unless {@code voids} is true, and where the up-card went unless {@code upCard} is true,
     * in this state and every copy made from it. Knowledge once forgotten is not regained. If anything is forgotten,
     * the state is redeterminised from the player's perspective.
     */
    public void restrictKnowledge(boolean voids, boolean upCard, int playerId) {
        boolean forgotten = !voids && knownVoids.forget();
        if (!upCard && rememberUpCard) {
            rememberUpCard = false;
            forgotten = true;
        }
        if (forgotten)
            redeterminise(playerId);
    }

    @Override
    public void redeterminise(int playerId) {
        if (playerId < 0 || !getCoreGameParameters().partialObservable) return;
        List<Deck<FrenchCard>> decks = new ArrayList<>(playerHands);
        decks.add(kitty);
        BiPredicate<Deck<FrenchCard>, FrenchCard> voidsPermit = knownVoids.permits(getCardOrder());
        boolean dealer = playerId == getDealer();
        // While players decide whether to take the up-card's suit, it is in view on top of the kitty.
        // After that a player who forgets where it went treats it as any other card they cannot see.
        boolean upCardKnown = rememberUpCard || isFirstBiddingRound();

        if (!upCardKnown) {
            // the dealer still knows their own discard
            DeterminisationUtilities.reshuffle(playerId, decks, c -> !(dealer && c.equals(dealerDiscard)),
                    redeterminisationRnd, voidsPermit);
            // for the other players any card in the kitty may be the discard
            if (!dealer && dealerDiscard != null)
                dealerDiscard = kitty.get(redeterminisationRnd.nextInt(kitty.getSize()));
            return;
        }

        if (dealer || dealerDiscard == null) {
            // Everyone knows where the up-card is until the dealer discards.
            // After that only the dealer knows where the up-card and the discard are.
            DeterminisationUtilities.reshuffle(playerId, decks, c -> !c.equals(upCard) && !c.equals(dealerDiscard),
                    redeterminisationRnd, voidsPermit);
            return;
        }

        // The other players know that an unplayed up-card is either in the dealer's hand or in the kitty.
        // We assume it is equally likely to be the discard or any one of the cards left in the dealer's hand.
        // If the known voids rule out the place picked, then it must be in the other one.
        Deck<FrenchCard> dealerHand = playerHands.get(getDealer());
        boolean discarded = redeterminisationRnd.nextInt(dealerHand.getSize() + 1) == 0;
        Deck<FrenchCard> picked = discarded ? kitty : dealerHand;
        Deck<FrenchCard> other = discarded ? dealerHand : kitty;
        if (!DeterminisationUtilities.reshuffle(playerId, decks, c -> true, redeterminisationRnd,
                voidsPermit.and((deck, c) -> !c.equals(upCard) || deck == picked)))
            DeterminisationUtilities.reshuffle(playerId, decks, c -> true, redeterminisationRnd,
                    voidsPermit.and((deck, c) -> !c.equals(upCard) || deck == other));

        // If the up-card is in the kitty then the dealer discarded it. Otherwise any card in the kitty may be the discard.
        dealerDiscard = kitty.contains(upCard) ? upCard : kitty.get(redeterminisationRnd.nextInt(kitty.getSize()));
    }

    /**
     * The final result once the game is over; otherwise the team's points as a fraction of the target score.
     */
    @Override
    protected double _getHeuristicScore(int playerId) {
        if (!isNotTerminal())
            return getPlayerResults()[playerId].value;
        int target = ((EuchreParameters) gameParameters).targetScore;
        return Math.min(1.0, teamPoints[getTeam(playerId)] / (double) target);
    }

    /**
     * The points scored by the player's team.
     */
    @Override
    public double getGameScore(int playerId) {
        return teamPoints[getTeam(playerId)];
    }

    @Override
    protected boolean _equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof EuchreGameState that)) return false;
        return maker == that.maker && alone == that.alone && passes == that.passes &&
                Objects.equals(playerHands, that.playerHands) &&
                Objects.equals(kitty, that.kitty) &&
                Objects.equals(upCard, that.upCard) &&
                Objects.equals(dealerDiscard, that.dealerDiscard) &&
                Objects.equals(currentTrick, that.currentTrick) &&
                Objects.equals(discardPile, that.discardPile) &&
                trumpSuit == that.trumpSuit &&
                Arrays.equals(tricksTaken, that.tricksTaken) &&
                Arrays.equals(teamPoints, that.teamPoints) &&
                Objects.equals(knownVoids, that.knownVoids) &&
                rememberUpCard == that.rememberUpCard;
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), playerHands, kitty, upCard, dealerDiscard, currentTrick, discardPile,
                trumpSuit == null ? -1 : trumpSuit.ordinal(), maker, alone, passes, knownVoids, rememberUpCard)
                + 31 * Arrays.hashCode(tricksTaken) + 961 * Arrays.hashCode(teamPoints);
    }
}
