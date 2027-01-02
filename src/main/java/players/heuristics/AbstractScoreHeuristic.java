package players.heuristics;

import core.AbstractGameState;
import core.CoreConstants;
import core.interfaces.IStateHeuristic;
import core.interfaces.IToJSON;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import java.util.Objects;

/**
 * The value of a state to a player, from an underlying value for each player (the game score unless another
 * heuristic is given), adjusted by a bonus once the player has won or lost.
 */
public abstract class AbstractScoreHeuristic implements IStateHeuristic, IToJSON {

    public static final double DEFAULT_BONUS = 0.5;

    public enum ScoreType {
        /** The player's own value */
        SCORE,
        /** The player's lead over the best other team */
        LEADER
    }

    private final ScoreType scoreType;
    private final IStateHeuristic underlying;  // null for the game score
    private final double bonus;  // the proportional adjustment for a win or loss

    protected AbstractScoreHeuristic(ScoreType scoreType, IStateHeuristic underlying, double bonus) {
        this.scoreType = scoreType;
        this.underlying = underlying;
        this.bonus = bonus;
    }

    @Override
    public double evaluateState(AbstractGameState gs, int playerId) {
        double value = playerValue(gs, playerId);
        if (scoreType == ScoreType.LEADER)
            value -= bestOtherTeamValue(gs, playerId);

        CoreConstants.GameResult result = gs.getPlayerResults()[playerId];
        if (result == CoreConstants.GameResult.WIN_GAME)
            return value * (1 + bonus);
        // a loss reduces a score by the bonus, but increases the size of a lead (which is then usually negative)
        if (result == CoreConstants.GameResult.LOSE_GAME)
            return value * (scoreType == ScoreType.LEADER ? 1 + bonus : 1 - bonus);
        return value;
    }

    private double playerValue(AbstractGameState gs, int playerId) {
        return underlying == null ? gs.getGameScore(playerId) : underlying.evaluateState(gs, playerId);
    }

    /**
     * The best value of any player on a different team to playerId, or Double.NEGATIVE_INFINITY if there is none.
     */
    protected double bestOtherTeamValue(AbstractGameState gs, int playerId) {
        double bestOther = Double.NEGATIVE_INFINITY;
        int team = gs.getTeam(playerId);
        for (int p = 0; p < gs.getNPlayers(); p++) {
            if (gs.getTeam(p) != team)
                bestOther = Math.max(bestOther, playerValue(gs, p));
        }
        return bestOther;
    }

    public IStateHeuristic getUnderlying() {
        return underlying;
    }

    public double getBonus() {
        return bonus;
    }

    @Override
    public double minValue() {
        return Double.NEGATIVE_INFINITY;
    }

    @Override
    public double maxValue() {
        return Double.POSITIVE_INFINITY;
    }

    @Override
    public JSONObject toJSON() {
        JSONObject retValue = new JSONObject();
        retValue.put("class", getClass().getName());
        if (underlying != null || bonus != DEFAULT_BONUS) {
            JSONArray args = new JSONArray();
            if (underlying != null) {
                if (underlying instanceof IToJSON toJSON) {
                    args.add(toJSON.toJSON());
                } else {
                    JSONObject underlyingJSON = new JSONObject();
                    underlyingJSON.put("class", underlying.getClass().getName());
                    args.add(underlyingJSON);
                }
            }
            args.add(bonus);
            retValue.put("args", args);
        }
        return retValue;
    }

    @Override
    public String toString() {
        String name = getClass().getSimpleName();
        if (underlying == null && bonus == DEFAULT_BONUS)
            return name;
        return name + "(" + (underlying == null ? "GameScore" : underlying.toString()) + ", " + bonus + ")";
    }

    @Override
    public boolean equals(Object obj) {
        return obj != null && obj.getClass() == getClass()
                && ((AbstractScoreHeuristic) obj).bonus == bonus
                && Objects.equals(((AbstractScoreHeuristic) obj).underlying, underlying);
    }

    @Override
    public int hashCode() {
        // the class name rather than the Class hash, so that this is the same in every JVM
        return Objects.hash(getClass().getName(), underlying, bonus);
    }
}
