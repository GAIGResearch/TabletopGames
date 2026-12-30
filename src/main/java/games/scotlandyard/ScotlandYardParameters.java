package games.scotlandyard;

import evaluation.optimisation.TunableParameters;
import games.scotlandyard.components.Ticket;

import java.util.Arrays;
import java.util.List;

/**
 * Rules of Scotland Yard, with the Milton Bradley rulebook of 1985 as the defaults. The board and the start cards come
 * from mapFile (see ScotlandYardMap). data/scotlandyard/Ravensburger2013.json has the rules of that edition.
 */
public class ScotlandYardParameters extends TunableParameters<ScotlandYardParameters> {

    // the board, loaded from mapFile; derived from that parameter, so not part of equals
    private ScotlandYardMap map;

    public String mapFile = "data/scotlandyard/london.json";
    // the name of a set of start cards in the map file
    public String startCards = "MiltonBradley1985";
    public int nDetectives = 5;
    // the tickets each detective starts with
    public int taxiTickets = 10;
    public int busTickets = 8;
    public int undergroundTickets = 4;
    // the tickets Mr X starts with; he also gets those the detectives use
    public int mrXTaxiTickets = 4;
    public int mrXBusTickets = 3;
    public int mrXUndergroundTickets = 3;
    public int blackTickets = 5;
    public int doubleMoves = 2;
    // the numbers of Mr X's moves after which he surfaces (the parameter is a comma-separated list)
    public List<Integer> surfacingMoves = List.of(3, 8, 13, 18, 24);
    // whether a player with several detectives may move them in any order
    public boolean freeDetectiveOrder = false;
    // whether Mr X may also surface on other moves, to take a ticket from each detective
    public boolean voluntarySurfacing = false;
    // whether a detective on a bus or underground line stops Mr X from passing
    public boolean cutOff = false;

    public ScotlandYardParameters() {
        addTunableParameter("mapFile", "data/scotlandyard/london.json");
        addTunableParameter("startCards", "MiltonBradley1985");
        addTunableParameter("nDetectives", 5, Arrays.asList(3, 4, 5, 6));
        addTunableParameter("taxiTickets", 10, Arrays.asList(8, 9, 10, 11, 12));
        addTunableParameter("busTickets", 8, Arrays.asList(6, 7, 8, 9, 10));
        addTunableParameter("undergroundTickets", 4, Arrays.asList(2, 3, 4, 5, 6));
        addTunableParameter("mrXTaxiTickets", 4, Arrays.asList(2, 4, 6));
        addTunableParameter("mrXBusTickets", 3, Arrays.asList(1, 3, 5));
        addTunableParameter("mrXUndergroundTickets", 3, Arrays.asList(1, 3, 5));
        addTunableParameter("blackTickets", 5, Arrays.asList(2, 3, 4, 5, 6, 7));
        addTunableParameter("doubleMoves", 2, Arrays.asList(0, 1, 2, 3));
        addTunableParameter("surfacingMoves", "3,8,13,18,24");
        addTunableParameter("freeDetectiveOrder", false);
        addTunableParameter("voluntarySurfacing", false);
        addTunableParameter("cutOff", false);
        addTunableParameter("maxRounds", 22, Arrays.asList(18, 20, 22, 24));
        _reset();
    }

    @Override
    public void _reset() {
        mapFile = (String) getParameterValue("mapFile");
        if (map == null || !map.fileName.equals(mapFile))
            map = new ScotlandYardMap(mapFile);
        startCards = (String) getParameterValue("startCards");
        nDetectives = (int) getParameterValue("nDetectives");
        taxiTickets = (int) getParameterValue("taxiTickets");
        busTickets = (int) getParameterValue("busTickets");
        undergroundTickets = (int) getParameterValue("undergroundTickets");
        mrXTaxiTickets = (int) getParameterValue("mrXTaxiTickets");
        mrXBusTickets = (int) getParameterValue("mrXBusTickets");
        mrXUndergroundTickets = (int) getParameterValue("mrXUndergroundTickets");
        blackTickets = (int) getParameterValue("blackTickets");
        doubleMoves = (int) getParameterValue("doubleMoves");
        surfacingMoves = Arrays.stream(((String) getParameterValue("surfacingMoves")).split(","))
                .map(v -> Integer.valueOf(v.trim())).toList();
        freeDetectiveOrder = (boolean) getParameterValue("freeDetectiveOrder");
        voluntarySurfacing = (boolean) getParameterValue("voluntarySurfacing");
        cutOff = (boolean) getParameterValue("cutOff");
        // the framework's round limit, which StandardForwardModel.endRound applies
        setMaxRounds((int) getParameterValue("maxRounds"));
    }

    /**
     * The tickets of this type that each detective starts with.
     */
    public int detectiveTickets(Ticket ticket) {
        return switch (ticket) {
            case TAXI -> taxiTickets;
            case BUS -> busTickets;
            case UNDERGROUND -> undergroundTickets;
            case BLACK -> 0;
        };
    }

    /**
     * The tickets of this type that Mr X starts with.
     */
    public int mrXTickets(Ticket ticket) {
        return switch (ticket) {
            case TAXI -> mrXTaxiTickets;
            case BUS -> mrXBusTickets;
            case UNDERGROUND -> mrXUndergroundTickets;
            case BLACK -> blackTickets;
        };
    }

    public ScotlandYardMap getMap() {
        return map;
    }

    public ScotlandYardStartCards getStartCards() {
        return map.startCards(startCards);
    }

    @Override
    protected ScotlandYardParameters _copy() {
        return new ScotlandYardParameters();
    }

    @Override
    protected boolean _equals(Object o) {
        return o instanceof ScotlandYardParameters;
    }

    @Override
    public ScotlandYardParameters instantiate() {
        return this;
    }
}
