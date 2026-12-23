package players.mcs;

import core.interfaces.IActionHeuristic;
import core.interfaces.IStateHeuristic;
import players.PlayerParameters;
import players.heuristics.GameDefaultHeuristic;
import players.heuristics.NullActionHeuristic;

import java.util.Arrays;
import java.util.List;

public class MCSParams extends PlayerParameters {
    public enum Policy { RANDOM, ONE_STEP, ACTION_HEURISTIC }

    private int[] rolloutsPerLevel = {100};
    public int rolloutLength = 1000;
    public int fallbackBatches = 1;
    public boolean commonRandomNumbers = true;
    public boolean randomTieBreak = false;
    public boolean nestOpponents = false;
    public Policy rolloutPolicy = Policy.RANDOM;
    public Policy opponentPolicy = Policy.RANDOM;
    public IStateHeuristic heuristic = new GameDefaultHeuristic();
    public IActionHeuristic rolloutActionHeuristic = new NullActionHeuristic();
    public IActionHeuristic opponentActionHeuristic = new NullActionHeuristic();

    public MCSParams() {
        // JSON arrays denote parameter search spaces in TAG, so a comma-separated string is used.
        addTunableParameter("rolloutsPerLevel", "100", List.of("10", "100", "100,1", "50,10", "100,2"));
        addTunableParameter("rolloutLength", 1000, List.of(10, 30, 100, 1000));
        addTunableParameter("fallbackBatches", 1, List.of(0, 1, 5, 10));
        addTunableParameter("commonRandomNumbers", true, List.of(true, false));
        addTunableParameter("randomTieBreak", false, List.of(false, true));
        addTunableParameter("nestOpponents", false, List.of(false, true));
        addTunableParameter("rolloutPolicy", Policy.RANDOM, Arrays.asList(Policy.values()));
        addTunableParameter("opponentPolicy", Policy.RANDOM, Arrays.asList(Policy.values()));
        addTunableParameter("heuristic", IStateHeuristic.class, heuristic);
        addTunableParameter("rolloutActionHeuristic", IActionHeuristic.class, rolloutActionHeuristic);
        addTunableParameter("opponentActionHeuristic", IActionHeuristic.class, opponentActionHeuristic);
        _reset();
    }

    @Override
    public void _reset() {
        super._reset();
        String schedule = (String) getParameterValue("rolloutsPerLevel");
        try {
            rolloutsPerLevel = Arrays.stream(schedule.split(",", -1)).map(String::trim)
                    .mapToInt(Integer::parseInt).toArray();
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("rolloutsPerLevel must be a comma-separated list of positive integers", e);
        }
        if (rolloutsPerLevel.length == 0 || Arrays.stream(rolloutsPerLevel).anyMatch(n -> n < 1))
            throw new IllegalArgumentException("rolloutsPerLevel must contain positive sample counts");
        rolloutLength = (int) getParameterValue("rolloutLength");
        fallbackBatches = (int) getParameterValue("fallbackBatches");
        if (rolloutLength < 1 || budget < 0 || breakMS < 0 || fallbackBatches < 0)
            throw new IllegalArgumentException("rolloutLength must be positive, and budgets and fallbackBatches non-negative");
        commonRandomNumbers = (boolean) getParameterValue("commonRandomNumbers");
        randomTieBreak = (boolean) getParameterValue("randomTieBreak");
        nestOpponents = (boolean) getParameterValue("nestOpponents");
        rolloutPolicy = (Policy) getParameterValue("rolloutPolicy");
        opponentPolicy = (Policy) getParameterValue("opponentPolicy");
        heuristic = (IStateHeuristic) getParameterValue("heuristic");
        rolloutActionHeuristic = (IActionHeuristic) getParameterValue("rolloutActionHeuristic");
        opponentActionHeuristic = (IActionHeuristic) getParameterValue("opponentActionHeuristic");
    }

    public int[] getRolloutsPerLevel() { return rolloutsPerLevel.clone(); }

    @Override
    protected MCSParams _copy() { return new MCSParams(); }

    @Override
    public MCSPlayer instantiate() { return new MCSPlayer((MCSParams) copy()); }

    @Override
    public IStateHeuristic getStateHeuristic() { return heuristic; }
}
