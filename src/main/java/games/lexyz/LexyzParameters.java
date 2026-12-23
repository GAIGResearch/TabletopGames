package games.lexyz;

import core.AbstractParameters;
import core.Game;
import evaluation.optimisation.TunableParameters;
import games.GameType;

import java.util.List;

public class LexyzParameters extends TunableParameters<Game> {
    public int boardSize = 5;

    public LexyzParameters() {
        addTunableParameter("boardSize", 5, List.of(2, 3, 4, 5, 6));
        _reset();
    }

    @Override
    public void _reset() {
        boardSize = (int) getParameterValue("boardSize");
        if (boardSize < 2 || boardSize > 6) throw new IllegalArgumentException("Board size must be 2–6");
    }

    @Override
    protected AbstractParameters _copy() {
        LexyzParameters copy = new LexyzParameters();
        copy.setMaxRounds(getMaxRounds());
        copy.setTimeoutRounds(getTimeoutRounds());
        copy.setThinkingTimeMins(getThinkingTimeMins());
        return copy;
    }

    @Override
    protected boolean _equals(Object o) {
        return o instanceof LexyzParameters other && boardSize == other.boardSize
                && getMaxRounds() == other.getMaxRounds() && getTimeoutRounds() == other.getTimeoutRounds()
                && getThinkingTimeMins() == other.getThinkingTimeMins();
    }

    @Override
    public Game instantiate() { return GameType.Lexyz.createGameInstance(1, this); }
}
