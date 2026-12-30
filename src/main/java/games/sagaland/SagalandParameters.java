package games.sagaland;

import evaluation.optimisation.TunableParameters;

import java.util.Arrays;
import java.util.List;

/**
 * Rules of Sagaland (also Enchanted Forest) from the Ravensburger rulebook of 1985.
 */
public class SagalandParameters extends TunableParameters<SagalandParameters> {

    public static final int N_DICE = 2;
    // the most players for fewTreasures
    public static final int FEW_TREASURES_MAX_PLAYERS = 3;

    // the board, loaded from boardFile; derived from that parameter, so not part of equals
    private SagalandBoard board;

    public String boardFile = "data/sagaland/standard.json";
    public int diceSides = 6;
    public int cardsToWin = 3;
    // play until every card has been won, when the most cards wins
    public boolean marathon = false;
    // the children's game for up to three players, with treasures under only SagalandBoard.fewTrees(). It is played
    // until every card has been won, when the most cards wins
    public boolean fewTreasures = false;

    public SagalandParameters() {
        addTunableParameter("boardFile", "data/sagaland/standard.json");
        addTunableParameter("diceSides", 6, Arrays.asList(4, 6, 8));
        addTunableParameter("cardsToWin", 3, Arrays.asList(1, 2, 3, 4, 5));
        addTunableParameter("marathon", false);
        addTunableParameter("fewTreasures", false);
        addTunableParameter("maxRounds", 500, Arrays.asList(100, 200, 500, 1000));
        _reset();
    }

    @Override
    public void _reset() {
        boardFile = (String) getParameterValue("boardFile");
        if (board == null || !board.fileName.equals(boardFile))
            board = new SagalandBoard(boardFile);
        diceSides = (int) getParameterValue("diceSides");
        cardsToWin = (int) getParameterValue("cardsToWin");
        marathon = (boolean) getParameterValue("marathon");
        fewTreasures = (boolean) getParameterValue("fewTreasures");
        // the framework's round limit, which StandardForwardModel.endRound applies
        setMaxRounds((int) getParameterValue("maxRounds"));
    }

    /**
     * Whether every card must be won, rather than cardsToWin by one player.
     */
    public boolean isPlayedToLastCard() {
        return marathon || fewTreasures;
    }

    /**
     * The spaces with a treasure hidden under their tree.
     */
    public List<SagalandSpace> getTreesInUse() {
        return fewTreasures ? board.fewTrees() : board.trees();
    }

    public SagalandBoard getBoard() {
        return board;
    }

    @Override
    protected SagalandParameters _copy() {
        return new SagalandParameters();
    }

    @Override
    protected boolean _equals(Object o) {
        return o instanceof SagalandParameters;
    }

    @Override
    public SagalandParameters instantiate() {
        return this;
    }
}
