package players.heuristics;

import core.AbstractGameState;
import core.interfaces.IStateHeuristic;

/**
 * The player's lead in score over the best other team, increased in size by the bonus once they have won or lost.
 * The underlying value and the bonus may be given, e.g. in JSON:
 * {"class": "players.heuristics.LeaderHeuristic", "args": [{"class": "players.heuristics.GameDefaultHeuristic"}, 0.25]}
 */
public class LeaderHeuristic extends AbstractScoreHeuristic {

    private static final LeaderHeuristic GAME_SCORE_LEADER = new LeaderHeuristic();

    public LeaderHeuristic() {
        this(null, DEFAULT_BONUS);
    }

    public LeaderHeuristic(double bonus) {
        this(null, bonus);
    }

    public LeaderHeuristic(IStateHeuristic underlying) {
        this(underlying, DEFAULT_BONUS);
    }

    /**
     * @param underlying the value of each player; null for the game score
     * @param bonus      the proportional adjustment for a win or loss, e.g. 0.5 for 50%
     */
    public LeaderHeuristic(IStateHeuristic underlying, double bonus) {
        super(ScoreType.LEADER, underlying, bonus);
    }

    /**
     * The best game score of any player on a different team to playerId, or Double.NEGATIVE_INFINITY if there is none.
     */
    public static double bestOtherTeamScore(AbstractGameState gs, int playerId) {
        return GAME_SCORE_LEADER.bestOtherTeamValue(gs, playerId);
    }
}
