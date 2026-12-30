package games.rummikub;

import core.AbstractParameters;
import evaluation.optimisation.TunableParameters;

import java.util.Arrays;

/**
 * Rules of Rummikub from the Pressman rulebook (V18, 2015).
 */
public class RummikubParameters extends TunableParameters<RummikubParameters> {

    // tiles are numbered from 1 to this, in each colour
    public static final int MAX_NUMBER = 13;
    // identical tiles of each number and colour
    public static final int COPIES_OF_TILE = 2;
    // the fewest tiles in a run or group
    public static final int MIN_SET_SIZE = 3;

    public int nJokers = 2;
    public int tilesPerPlayer = 14;
    // the least a player's first sets must total
    public int initialMeldPoints = 30;
    // the points for a joker left on a rack
    public int jokerPenalty = 30;
    public int nRounds = 1;
    // 0 = one game for each player
    public int gamesPerRound = 0;

    public RummikubParameters() {
        super();
        addTunableParameter("nJokers", 2, Arrays.asList(0, 1, 2));
        addTunableParameter("tilesPerPlayer", 14, Arrays.asList(7, 10, 14));
        addTunableParameter("initialMeldPoints", 30, Arrays.asList(0, 30, 50));
        addTunableParameter("jokerPenalty", 30, Arrays.asList(25, 30));
        addTunableParameter("nRounds", 1, Arrays.asList(1, 2, 3));
        addTunableParameter("gamesPerRound", 0, Arrays.asList(0, 1));
        _reset();
    }

    /**
     * @return the number of games in the whole match
     */
    public int totalGames(int nPlayers) {
        return nRounds * (gamesPerRound == 0 ? nPlayers : gamesPerRound);
    }

    @Override
    public void _reset() {
        nJokers = (int) getParameterValue("nJokers");
        tilesPerPlayer = (int) getParameterValue("tilesPerPlayer");
        initialMeldPoints = (int) getParameterValue("initialMeldPoints");
        jokerPenalty = (int) getParameterValue("jokerPenalty");
        nRounds = (int) getParameterValue("nRounds");
        gamesPerRound = (int) getParameterValue("gamesPerRound");
    }

    @Override
    protected AbstractParameters _copy() {
        return new RummikubParameters();
    }

    @Override
    protected boolean _equals(Object o) {
        return o instanceof RummikubParameters;
    }

    @Override
    public RummikubParameters instantiate() {
        return this;
    }
}
