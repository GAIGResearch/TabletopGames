package players.heuristics;

import core.AbstractGameState;
import core.CoreConstants.GameResult;
import core.interfaces.IStateHeuristic;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.junit.Before;
import org.junit.Test;
import utilities.JSONUtils;

import java.util.List;

import static org.junit.Assert.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class ScoreAndLeaderHeuristicsTest {

    // players 0 & 2 are one team; 1 & 3 are the other
    AbstractGameState state = mock(AbstractGameState.class);
    double[] gameScores = {10, 4, 20, 6};
    double[] heuristicScores = {0.2, 0.6, 0.9, -0.4};

    @Before
    public void setup() {
        when(state.getNPlayers()).thenReturn(4);
        for (int p = 0; p < 4; p++) {
            when(state.getTeam(p)).thenReturn(p % 2);
            when(state.getGameScore(p)).thenReturn(gameScores[p]);
            when(state.getHeuristicScore(p)).thenReturn(heuristicScores[p]);
        }
    }

    private void check(IStateHeuristic heuristic, double ongoing, double win, double loss) {
        setResult(GameResult.GAME_ONGOING);
        assertEquals(ongoing, heuristic.evaluateState(state, 0), 1e-9);
        setResult(GameResult.DRAW_GAME);
        assertEquals(ongoing, heuristic.evaluateState(state, 0), 1e-9);
        setResult(GameResult.WIN_GAME);
        assertEquals(win, heuristic.evaluateState(state, 0), 1e-9);
        setResult(GameResult.LOSE_GAME);
        assertEquals(loss, heuristic.evaluateState(state, 0), 1e-9);
    }

    private void setResult(GameResult result) {
        when(state.getPlayerResults()).thenReturn(new GameResult[]{result, result, result, result});
    }

    private IStateHeuristic fromJSON(String json) throws Exception {
        return JSONUtils.loadClassFromJSON((JSONObject) new JSONParser().parse(json));
    }

    @Test
    public void scoreHeuristicUsesGameScoreByDefault() {
        check(new ScoreHeuristic(), 10, 15, 5);
    }

    @Test
    public void leaderHeuristicUsesGameScoreByDefault() {
        check(new LeaderHeuristic(), 4, 6, 6);
    }

    @Test
    public void scoreHeuristicWithInjectedHeuristicAndBonus() {
        check(new ScoreHeuristic(new GameDefaultHeuristic()), 0.2, 0.3, 0.1);
        check(new ScoreHeuristic(new GameDefaultHeuristic(), 0.25), 0.2, 0.25, 0.15);
        check(new ScoreHeuristic(1.0), 10, 20, 0);
    }

    @Test
    public void leaderHeuristicWithInjectedHeuristicAndBonus() {
        check(new LeaderHeuristic(new GameDefaultHeuristic()), -0.4, -0.6, -0.6);
        check(new LeaderHeuristic(new GameDefaultHeuristic(), 0.25), -0.4, -0.5, -0.5);
        check(new LeaderHeuristic(1.0), 4, 8, 8);
    }

    @Test
    public void loadsFromJSONWithOrWithoutArgs() throws Exception {
        assertEquals(new LeaderHeuristic(), fromJSON("{\"class\": \"players.heuristics.LeaderHeuristic\"}"));
        assertEquals(new LeaderHeuristic(new GameDefaultHeuristic(), 0.25), fromJSON(
                "{\"class\": \"players.heuristics.LeaderHeuristic\", \"args\": [{\"class\": \"players.heuristics.GameDefaultHeuristic\"}, 0.25]}"));
        assertEquals(new ScoreHeuristic(new GameDefaultHeuristic()), fromJSON(
                "{\"class\": \"players.heuristics.ScoreHeuristic\", \"args\": [{\"class\": \"players.heuristics.GameDefaultHeuristic\"}]}"));
        assertEquals(new ScoreHeuristic(1.0), fromJSON("{\"class\": \"players.heuristics.ScoreHeuristic\", \"args\": [1.0]}"));
    }

    @Test
    public void toJSONReadsBackAsAnEqualHeuristic() throws Exception {
        for (AbstractScoreHeuristic heuristic : List.of(new ScoreHeuristic(), new LeaderHeuristic(0.2),
                new ScoreHeuristic(new GameDefaultHeuristic(), 0.3), new LeaderHeuristic(new WinPlusHeuristic(50.0)))) {
            IStateHeuristic readBack = fromJSON(heuristic.toJSON().toJSONString());
            assertEquals(heuristic, readBack);
            assertEquals(heuristic.hashCode(), readBack.hashCode());
        }
    }

    @Test
    public void heuristicsDifferingInClassUnderlyingOrBonusAreNotEqual() {
        List<IStateHeuristic> all = List.of(new ScoreHeuristic(), new LeaderHeuristic(),
                new ScoreHeuristic(new GameDefaultHeuristic()), new LeaderHeuristic(new GameDefaultHeuristic()),
                new ScoreHeuristic(0.25), new LeaderHeuristic(0.25));
        for (int i = 0; i < all.size(); i++)
            for (int j = 0; j < all.size(); j++)
                assertEquals(i == j, all.get(i).equals(all.get(j)));
    }
}
