package games.rummikub;

import core.AbstractGameState;
import core.AbstractParameters;
import core.components.Component;
import core.components.Deck;
import games.GameType;
import games.rummikub.components.RummikubSet;
import games.rummikub.components.RummikubTile;
import utilities.DeterminisationUtilities;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Rummikub: players empty their racks by laying tiles in runs and groups on a shared table, which they may rearrange.
 */
public class RummikubGameState extends AbstractGameState {

    List<Deck<RummikubTile>> racks;
    Deck<RummikubTile> pool;
    // the sets on the table, as they stood at the start of the current turn
    List<RummikubSet> table;
    // the tiles the current player has played from the rack this turn, in tile order; they join the table's sets
    // when the turn ends
    Deck<RummikubTile> playedTiles;
    // the players who have made their initial meld in this game
    boolean[] initialMeldMade;
    // the turns passed in succession since the pool ran out
    int consecutivePasses;
    // over the games finished so far
    int[] playerScores;
    int[] gamesWon;

    public RummikubGameState(AbstractParameters gameParameters, int nPlayers) {
        super(gameParameters, nPlayers);
    }

    @Override
    protected GameType _getGameType() {
        return GameType.Rummikub;
    }

    @Override
    protected List<Component> _getAllComponents() {
        List<Component> components = new ArrayList<>(racks);
        components.add(pool);
        components.addAll(table);
        components.add(playedTiles);
        return components;
    }

    public RummikubParameters getParams() {
        return (RummikubParameters) gameParameters;
    }

    public Deck<RummikubTile> getRack(int player) {
        return racks.get(player);
    }

    public Deck<RummikubTile> getPool() {
        return pool;
    }

    public List<RummikubSet> getTable() {
        return Collections.unmodifiableList(table);
    }

    public Deck<RummikubTile> getPlayedTiles() {
        return playedTiles;
    }

    public boolean hasMadeInitialMeld(int player) {
        return initialMeldMade[player];
    }

    public int getConsecutivePasses() {
        return consecutivePasses;
    }

    public int getPlayerScore(int player) {
        return playerScores[player];
    }

    public int getGamesWon(int player) {
        return gamesWon[player];
    }

    /**
     * @return the points that the tiles on the player's rack would count against them
     */
    public int rackPoints(int player) {
        return racks.get(player).sumInt(t -> t.isJoker() ? getParams().jokerPenalty : t.number);
    }

    /**
     * @return the distinct tiles on the current player's rack that can be played as part of a legal turn
     */
    public List<RummikubTile> playableTiles() {
        List<RummikubTile> played = playedTiles.getComponents(), rack = racks.get(getCurrentPlayer()).getComponents();
        return initialMeldMade[getCurrentPlayer()] ? RummikubSolver.playableTiles(table, played, rack)
                : RummikubSolver.playableTiles(played, rack, getParams().initialMeldPoints);
    }

    /**
     * @return true if the current player has played some tiles, and can end the turn without playing more
     */
    public boolean canEndTurn() {
        List<RummikubTile> played = playedTiles.getComponents();
        if (played.isEmpty()) return false;
        return initialMeldMade[getCurrentPlayer()] ? RummikubSolver.canRearrange(table, played)
                : RummikubSolver.bestTotal(played, List.of()) >= getParams().initialMeldPoints;
    }

    /**
     * Moves the tile from the current player's rack to the tiles played this turn.
     */
    public void playTile(RummikubTile tile) {
        Deck<RummikubTile> rack = racks.get(getCurrentPlayer());
        int index = rack.getComponents().indexOf(tile);
        if (index < 0)
            throw new IllegalStateException(tile + " is not on the rack of player " + getCurrentPlayer());
        rack.remove(index);
        int position = 0;
        while (position < playedTiles.getSize() && playedTiles.get(position).compareTo(tile) < 0)
            position++;
        playedTiles.add(tile, position);
    }

    /**
     * Forms the tiles played this turn into sets on the table, rearranging those already there if the current player
     * has made the initial meld.
     */
    public void layPlayedTiles() {
        List<RummikubTile> played = playedTiles.getComponents();
        boolean rearrange = initialMeldMade[getCurrentPlayer()];
        List<RummikubSet> sets = rearrange ? RummikubSolver.rearrange(table, played) : RummikubSolver.arrange(played);
        if (sets == null)
            throw new IllegalStateException("The played tiles do not form sets: " + played);
        if (rearrange) table.clear();
        table.addAll(sets);
        playedTiles.clear();
        initialMeldMade[getCurrentPlayer()] = true;
        consecutivePasses = 0;
    }

    public void recordPass() {
        consecutivePasses++;
    }

    @Override
    protected RummikubGameState _copy(int playerId) {
        RummikubGameState copy = new RummikubGameState(gameParameters, getNPlayers());
        copy.racks = new ArrayList<>();
        for (Deck<RummikubTile> rack : racks)
            copy.racks.add(rack.copy());
        copy.pool = pool.copy();
        // the sets are immutable
        copy.table = new ArrayList<>(table);
        copy.playedTiles = playedTiles.copy();
        copy.initialMeldMade = initialMeldMade.clone();
        copy.consecutivePasses = consecutivePasses;
        copy.playerScores = playerScores.clone();
        copy.gamesWon = gamesWon.clone();
        return copy;
    }

    @Override
    public void redeterminise(int playerId) {
        // the other players' racks and the pool are hidden
        List<Deck<RummikubTile>> hidden = new ArrayList<>(racks);
        hidden.add(pool);
        DeterminisationUtilities.reshuffle(playerId, hidden, t -> true, redeterminisationRnd);
    }

    @Override
    protected double _getHeuristicScore(int playerId) {
        if (!isNotTerminal())
            return getPlayerResults()[playerId].value;
        // the share of the match's games won
        return (double) gamesWon[playerId] / getParams().totalGames(getNPlayers());
    }

    @Override
    public double getGameScore(int playerId) {
        return gamesWon[playerId];
    }

    @Override
    public double getTiebreak(int playerId, int tier) {
        return playerScores[playerId];
    }

    @Override
    public int getTiebreakLevels() {
        return 1;
    }

    @Override
    protected boolean _equals(Object o) {
        return o instanceof RummikubGameState that &&
                consecutivePasses == that.consecutivePasses &&
                Objects.equals(racks, that.racks) &&
                Objects.equals(pool, that.pool) &&
                Objects.equals(table, that.table) &&
                Objects.equals(playedTiles, that.playedTiles) &&
                Arrays.equals(initialMeldMade, that.initialMeldMade) &&
                Arrays.equals(playerScores, that.playerScores) &&
                Arrays.equals(gamesWon, that.gamesWon);
    }

    @Override
    public int hashCode() {
        int result = Objects.hash(super.hashCode(), racks, pool, table, playedTiles, consecutivePasses);
        result = 31 * result + Arrays.hashCode(initialMeldMade);
        result = 31 * result + Arrays.hashCode(playerScores);
        return 31 * result + Arrays.hashCode(gamesWon);
    }
}
