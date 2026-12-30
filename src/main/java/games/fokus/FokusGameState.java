package games.fokus;

import core.AbstractGameState;
import core.AbstractParameters;
import core.components.Component;
import core.components.grid.SparseGrid;
import core.components.grid.SquareCoord;
import games.GameType;
import games.fokus.components.FokusStack;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Fokus: players move stacks as far as the number of pieces moved, and control the stacks topped by their own piece.
 */
public class FokusGameState extends AbstractGameState {

    // the stacks by square, for the squares that are not empty
    SparseGrid<SquareCoord, FokusStack> board;
    // the pieces each player holds off the board and may place
    int[] reserves;
    // [player][owner] the pieces each player has taken from the bottom of stacks that grew too high, including
    // their own
    int[][] captures;

    public FokusGameState(AbstractParameters gameParameters, int nPlayers) {
        super(gameParameters, nPlayers);
        if (getParams().partners && nPlayers == 4) nTeams = 2;
    }

    @Override
    protected GameType _getGameType() {
        return GameType.Fokus;
    }

    @Override
    protected List<Component> _getAllComponents() {
        return List.of(board);
    }

    public FokusParameters getParams() {
        return (FokusParameters) gameParameters;
    }

    /**
     * The board and starting position for this number of players.
     */
    public FokusSetup getSetup() {
        return getParams().getBoard().getSetup(nPlayers);
    }

    public SparseGrid<SquareCoord, FokusStack> getBoard() {
        return board;
    }

    public int getReserves(int player) {
        return reserves[player];
    }

    public int getCaptures(int player, int owner) {
        return captures[player][owner];
    }

    public int getStacksControlled(int player) {
        int n = 0;
        for (FokusStack stack : board.asMap().values())
            if (stack.controller() == player) n++;
        return n;
    }

    /**
     * The number of pieces, of any colour, in the stacks the player controls.
     */
    public int getPiecesControlled(int player) {
        int n = 0;
        for (FokusStack stack : board.asMap().values())
            if (stack.controller() == player) n += stack.size();
        return n;
    }

    /**
     * Whether the player has a stack to move or a reserve piece to place.
     */
    public boolean canAct(int player) {
        return reserves[player] > 0 || getStacksControlled(player) > 0;
    }

    /**
     * Four players may form two teams, with partners opposite each other. Otherwise each player is a team.
     */
    @Override
    public int getTeam(int player) {
        return player % nTeams;
    }

    /**
     * Whether the player has taken enough pieces to win the fast game. It is not played with partners.
     */
    public boolean hasFastWin(int player) {
        FokusParameters params = getParams();
        if (!params.fastGame || nTeams < nPlayers) return false;
        int total = 0;
        boolean enoughFromEach = true;
        for (int owner = 0; owner < nPlayers; owner++) {
            total += captures[player][owner];
            if (owner != player && captures[player][owner] < params.fastCapturesFromEach(nPlayers))
                enoughFromEach = false;
        }
        return enoughFromEach || nPlayers > 2 && total >= params.fastTotalCaptures;
    }

    /**
     * The team with a fast win, or else the only team with a player able to act. It is -1 if there is neither.
     */
    public int getWinningTeam() {
        for (int p = 0; p < nPlayers; p++)
            if (hasFastWin(p)) return getTeam(p);
        int winner = -1;
        for (int p = 0; p < nPlayers; p++) {
            if (!canAct(p)) continue;
            if (winner != -1 && winner != getTeam(p)) return -1;
            winner = getTeam(p);
        }
        return winner;
    }

    /**
     * Whether this is a round in which each player must place one of the pieces they started with in reserve.
     */
    public boolean isPlacingStartingReserves() {
        return roundCounter < getSetup().startingReserves();
    }

    /**
     * Puts the pieces on top of any stack on the square, for the current player. Pieces over
     * FokusParameters.maxStackSize are taken from the bottom. Those of the current player's team go to their owner's
     * reserve.
     */
    public void addToSquare(SquareCoord square, FokusStack pieces) {
        if (!getSetup().squares().contains(square))
            throw new IllegalArgumentException(square + " is not on the board");
        int player = getCurrentPlayer();
        FokusStack below = board.get(square);
        FokusStack stack = below == null ? pieces : below.withOnTop(pieces);
        int excess = stack.size() - getParams().maxStackSize;
        if (excess > 0) {
            for (int owner : stack.bottom(excess).pieces()) {
                captures[player][owner]++;
                if (getTeam(owner) == getTeam(player)) reserves[owner]++;
            }
            stack = stack.top(getParams().maxStackSize);
        }
        board.set(square, stack);
    }

    /**
     * Takes the top n pieces of the stack on the square, which the current player must control.
     */
    public FokusStack takeFromSquare(SquareCoord square, int n) {
        FokusStack stack = board.get(square);
        if (stack == null || stack.controller() != getCurrentPlayer() || n > stack.size())
            throw new IllegalStateException("Player " + getCurrentPlayer() + " cannot move " + n + " pieces from " + square);
        board.set(square, n == stack.size() ? null : stack.bottom(stack.size() - n));
        return stack.top(n);
    }

    /**
     * Takes a piece from the current player's reserve.
     */
    public FokusStack takeFromReserve() {
        int player = getCurrentPlayer();
        if (reserves[player] == 0)
            throw new IllegalStateException("Player " + player + " has no reserve piece");
        reserves[player]--;
        return FokusStack.of(player);
    }

    @Override
    protected FokusGameState _copy(int playerId) {
        FokusGameState copy = new FokusGameState(gameParameters, nPlayers);
        copy.board = board.copy();
        copy.reserves = reserves.clone();
        copy.captures = new int[nPlayers][];
        for (int p = 0; p < nPlayers; p++)
            copy.captures[p] = captures[p].clone();
        return copy;
    }

    /**
     * The pieces in the stacks the player controls and in their reserve.
     */
    @Override
    public double getGameScore(int playerId) {
        return getPiecesControlled(playerId) + reserves[playerId];
    }

    @Override
    public int getOrdinalPosition(int playerId) {
        // by result once the game is over, as a draw may leave the players with different scores
        return isNotTerminal() ? super.getOrdinalPosition(playerId)
                : getOrdinalPosition(playerId, p -> getPlayerResults()[p].value, null);
    }

    @Override
    protected double _getHeuristicScore(int playerId) {
        if (!isNotTerminal())
            return getPlayerResults()[playerId].value;
        double own = 0, total = 0;
        for (int p = 0; p < nPlayers; p++) {
            double score = getGameScore(p);
            total += score;
            if (getTeam(p) == getTeam(playerId)) own += score;
        }
        return own / total;
    }

    @Override
    protected boolean _equals(Object o) {
        return o instanceof FokusGameState other && board.equals(other.board)
                && Arrays.equals(reserves, other.reserves) && Arrays.deepEquals(captures, other.captures);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), board, Arrays.hashCode(reserves), Arrays.deepHashCode(captures));
    }

    @Override
    public String toString() {
        StringBuilder out = new StringBuilder();
        for (int p = 0; p < nPlayers; p++)
            out.append(getSetup().colours().get(p)).append(" (player ").append(p).append("): ")
                    .append(getStacksControlled(p)).append(" stacks, ").append(reserves[p]).append(" in reserve\n");
        out.append(board);
        return out.toString();
    }
}
