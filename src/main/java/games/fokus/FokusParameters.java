package games.fokus;

import evaluation.optimisation.TunableParameters;

import java.util.Arrays;

/**
 * Rules of Fokus (also Focus, or Domination) from the Milton Bradley rulebook of 1982.
 */
public class FokusParameters extends TunableParameters<FokusParameters> {

    // the board, loaded from boardFile; derived from that parameter, so not part of equals
    private FokusBoard board;

    public String boardFile = "data/fokus/standard.json";
    public int maxStackSize = 5;
    // four players play as two teams, with partners opposite each other
    public boolean partners = true;
    // the short game, won by capturing pieces; it is not played with partners
    public boolean fastGame = false;
    // the pieces to capture from each opponent to win the fast game, by the number of players
    public int fastCaptures2 = 6;
    public int fastCaptures3 = 3;
    public int fastCaptures4 = 2;
    // with three or four players, capturing this many pieces of any colour also wins the fast game
    public int fastTotalCaptures = 10;

    public FokusParameters() {
        addTunableParameter("boardFile", "data/fokus/standard.json");
        addTunableParameter("maxStackSize", 5, Arrays.asList(3, 4, 5, 6, 7));
        addTunableParameter("partners", true);
        addTunableParameter("fastGame", false);
        addTunableParameter("fastCaptures2", 6, Arrays.asList(4, 6, 8));
        addTunableParameter("fastCaptures3", 3, Arrays.asList(2, 3, 4));
        addTunableParameter("fastCaptures4", 2, Arrays.asList(1, 2, 3));
        addTunableParameter("fastTotalCaptures", 10, Arrays.asList(6, 8, 10, 12));
        addTunableParameter("maxRounds", 100, Arrays.asList(50, 100, 200));
        _reset();
    }

    @Override
    public void _reset() {
        boardFile = (String) getParameterValue("boardFile");
        if (board == null || !board.fileName.equals(boardFile))
            board = new FokusBoard(boardFile);
        maxStackSize = (int) getParameterValue("maxStackSize");
        partners = (boolean) getParameterValue("partners");
        fastGame = (boolean) getParameterValue("fastGame");
        fastCaptures2 = (int) getParameterValue("fastCaptures2");
        fastCaptures3 = (int) getParameterValue("fastCaptures3");
        fastCaptures4 = (int) getParameterValue("fastCaptures4");
        fastTotalCaptures = (int) getParameterValue("fastTotalCaptures");
        // the framework's round limit, which StandardForwardModel.endRound applies
        setMaxRounds((int) getParameterValue("maxRounds"));
    }

    /**
     * The pieces to take from each opponent to win the fast game.
     */
    public int fastCapturesFromEach(int nPlayers) {
        return switch (nPlayers) {
            case 2 -> fastCaptures2;
            case 3 -> fastCaptures3;
            case 4 -> fastCaptures4;
            default -> throw new IllegalArgumentException("Fokus is for 2 to 4 players, not " + nPlayers);
        };
    }

    public FokusBoard getBoard() {
        return board;
    }

    @Override
    protected FokusParameters _copy() {
        return new FokusParameters();
    }

    @Override
    protected boolean _equals(Object o) {
        return o instanceof FokusParameters;
    }

    @Override
    public FokusParameters instantiate() {
        return this;
    }
}
