package players.heuristics;

import core.interfaces.IStateHeuristic;

/**
 * The player's score, increased by a bonus if they have won, and reduced if they have lost.
 */
public class ScoreHeuristic extends AbstractScoreHeuristic {

    public ScoreHeuristic() {
        this(null, DEFAULT_BONUS);
    }

    public ScoreHeuristic(double bonus) {
        this(null, bonus);
    }

    public ScoreHeuristic(IStateHeuristic underlying) {
        this(underlying, DEFAULT_BONUS);
    }

    /**
     * @param underlying the value of each player; null for the game score
     * @param bonus      the proportional adjustment for a win or loss, e.g. 0.5 for 50%
     */
    public ScoreHeuristic(IStateHeuristic underlying, double bonus) {
        super(ScoreType.SCORE, underlying, bonus);
    }
}
