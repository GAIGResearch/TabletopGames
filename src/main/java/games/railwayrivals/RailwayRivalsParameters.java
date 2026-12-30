package games.railwayrivals;

import evaluation.optimisation.TunableParameters;
import games.railwayrivals.components.Ferry;
import games.railwayrivals.components.Route;
import games.railwayrivals.components.Side;

import java.util.Arrays;
import java.util.List;

/**
 * Rules of Railway Rivals, sixth edition (1990, reprinted with changes in 1994). The map comes from mapFile (see
 * RailwayRivalsMap).
 */
public class RailwayRivalsParameters extends TunableParameters<RailwayRivalsParameters> {

    // the map, loaded from mapFile; derived from that parameter, so not part of equals
    private RailwayRivalsMap map;

    public String mapFile = "data/railwayrivals/uk.json";
    // which of the map's sets of starting points to use
    public int startOption = 0;
    // the faces of the average die (the parameter is a comma-separated list)
    public List<Integer> averageDie = List.of(2, 3, 3, 4, 4, 5);
    public int startingMoney = 20;

    // the cost of building into the next hex, and what is added for each of the two hexes that is a hill, and for a river
    public int openCost = 1;
    public int hillCost = 2;
    public int riverCost = 2;
    // building points saved from earlier rounds can only be used for builds that cost at least this much
    public int minCostForSavings = 5;
    // paid by the bank to the first player to reach a town
    public int townBonus = 6;
    // payments to a rival with track in the same hex, for each half hex beside their track, and for building beside their
    // track between two adjacent towns
    public int junctionFee = 1;
    public int alongsideFee = 2;
    public int adjacentTownsFee = 3;
    // the Building Stage ends when only this many towns have no railway
    public int townsLeftOut = 3;
    // or after this many rounds of building
    public int maxBuildingRounds = 50;

    public int nRaces = 21;
    // the races that go to a special destination (the parameter is a comma-separated list)
    public List<Integer> specialRaces = List.of(4, 7, 11, 14, 18, 21);
    public int minRunLength = 3;
    // paid for each hex on a rival's track, and the most that can be paid to one rival in a race
    public int trackFee = 1;
    public int maxFeesPerRival = 10;
    // whether a player can be paid more than that by one who they also pay
    public boolean exchangeOfRunningPowers = true;
    // whether two players can run one train together
    public boolean jointRuns = true;
    // what entering a hill takes off the roll of a train
    public int hillDelay = 1;
    public int ferryCost = 6;
    // paid to the owner of a ferry by others who use it
    public int ferryFee = 5;
    // taken off the roll of a train to reach the port of a ferry, for a turn that starts at sea, and to reach the other port
    public int ferryDelay = 1;
    public int firstPrize = 20;
    public int secondPrize = 10;
    // players can build after every so many races, each spending up to extraBuildingPoints
    public int racesBetweenBuilding = 2;
    public int extraBuildingPoints = 10;

    public RailwayRivalsParameters() {
        addTunableParameter("mapFile", "data/railwayrivals/uk.json");
        addTunableParameter("startOption", 0);
        addTunableParameter("averageDie", "2,3,3,4,4,5");
        addTunableParameter("startingMoney", 20, Arrays.asList(0, 10, 20, 30, 40));
        addTunableParameter("openCost", 1);
        addTunableParameter("hillCost", 2, Arrays.asList(1, 2, 3));
        addTunableParameter("riverCost", 2, Arrays.asList(1, 2, 3));
        addTunableParameter("minCostForSavings", 5);
        addTunableParameter("townBonus", 6, Arrays.asList(0, 3, 6, 9, 12));
        addTunableParameter("junctionFee", 1, Arrays.asList(0, 1, 2, 3));
        addTunableParameter("alongsideFee", 2, Arrays.asList(0, 1, 2, 3, 4));
        addTunableParameter("adjacentTownsFee", 3, Arrays.asList(0, 1, 2, 3, 4, 5));
        addTunableParameter("townsLeftOut", 3, Arrays.asList(0, 1, 2, 3, 4, 5));
        addTunableParameter("maxBuildingRounds", 50, Arrays.asList(25, 50, 75, 100));
        addTunableParameter("nRaces", 21, Arrays.asList(12, 15, 21));
        addTunableParameter("specialRaces", "4,7,11,14,18,21");
        addTunableParameter("minRunLength", 3, Arrays.asList(1, 2, 3, 4, 5, 6));
        addTunableParameter("trackFee", 1, Arrays.asList(0, 1, 2));
        addTunableParameter("maxFeesPerRival", 10, Arrays.asList(5, 10, 15, 20));
        addTunableParameter("exchangeOfRunningPowers", true);
        addTunableParameter("jointRuns", true);
        addTunableParameter("hillDelay", 1, Arrays.asList(0, 1, 2));
        addTunableParameter("ferryCost", 6, Arrays.asList(3, 6, 9, 12));
        addTunableParameter("ferryFee", 5, Arrays.asList(0, 2, 5, 8));
        addTunableParameter("ferryDelay", 1, Arrays.asList(0, 1));
        addTunableParameter("firstPrize", 20, Arrays.asList(10, 15, 20, 25, 30));
        addTunableParameter("secondPrize", 10, Arrays.asList(0, 5, 10, 15));
        addTunableParameter("racesBetweenBuilding", 2, Arrays.asList(1, 2, 3, 4));
        addTunableParameter("extraBuildingPoints", 10, Arrays.asList(0, 5, 10, 15, 20));
        _reset();
    }

    @Override
    public void _reset() {
        mapFile = (String) getParameterValue("mapFile");
        if (map == null || !map.fileName.equals(mapFile))
            map = new RailwayRivalsMap(mapFile);
        startOption = (int) getParameterValue("startOption");
        averageDie = integers("averageDie");
        startingMoney = (int) getParameterValue("startingMoney");
        openCost = (int) getParameterValue("openCost");
        hillCost = (int) getParameterValue("hillCost");
        riverCost = (int) getParameterValue("riverCost");
        minCostForSavings = (int) getParameterValue("minCostForSavings");
        townBonus = (int) getParameterValue("townBonus");
        junctionFee = (int) getParameterValue("junctionFee");
        alongsideFee = (int) getParameterValue("alongsideFee");
        adjacentTownsFee = (int) getParameterValue("adjacentTownsFee");
        townsLeftOut = (int) getParameterValue("townsLeftOut");
        maxBuildingRounds = (int) getParameterValue("maxBuildingRounds");
        nRaces = (int) getParameterValue("nRaces");
        specialRaces = integers("specialRaces");
        minRunLength = (int) getParameterValue("minRunLength");
        trackFee = (int) getParameterValue("trackFee");
        maxFeesPerRival = (int) getParameterValue("maxFeesPerRival");
        exchangeOfRunningPowers = (boolean) getParameterValue("exchangeOfRunningPowers");
        jointRuns = (boolean) getParameterValue("jointRuns");
        hillDelay = (int) getParameterValue("hillDelay");
        ferryCost = (int) getParameterValue("ferryCost");
        ferryFee = (int) getParameterValue("ferryFee");
        ferryDelay = (int) getParameterValue("ferryDelay");
        firstPrize = (int) getParameterValue("firstPrize");
        secondPrize = (int) getParameterValue("secondPrize");
        racesBetweenBuilding = (int) getParameterValue("racesBetweenBuilding");
        extraBuildingPoints = (int) getParameterValue("extraBuildingPoints");
    }

    private List<Integer> integers(String parameter) {
        String list = (String) getParameterValue(parameter);
        if (list.isBlank()) return List.of();
        return Arrays.stream(list.split(","))
                .map(v -> Integer.valueOf(v.trim())).toList();
    }

    public RailwayRivalsMap getMap() {
        return map;
    }

    public List<Integer> getStartHexes() {
        return map.startHexes(startOption);
    }

    /**
     * The building points needed to build across the side.
     */
    public int buildCost(Side side) {
        if (side.specialCost() > 0) return side.specialCost();
        int hills = (map.isHill(side.a()) ? 1 : 0) + (map.isHill(side.b()) ? 1 : 0);
        return openCost + hillCost * hills + (side.river() ? riverCost : 0);
    }

    /**
     * What a train must roll in all to finish the route.
     */
    public int getRaceLength(Route route) {
        int crossing = getCrossingLength(route);
        int stepsByRail = route.owners().size() - (crossing > 0 ? 1 : 0);
        int length = crossing;
        for (int hex : route.hexes().subList(1, stepsByRail + 1))
            length += 1 + (map.isHill(hex) ? hillDelay : 0);
        return length;
    }

    /**
     * What a train on the route still has to go after a roll, if it had toGo before it: 0 or less if it has finished.
     */
    public int getDistanceLeft(Route route, int toGo, int roll) {
        // a train that has reached the port still has the crossing and the arrival to go, and at sea it has less
        boolean atSea = toGo < getCrossingLength(route) - ferryDelay;
        int left = toGo - roll;
        return atSea ? left + ferryDelay : left;
    }

    /**
     * What a train must roll in all for the ferry at the end of the route, or 0 if there is none.
     */
    private int getCrossingLength(Route route) {
        List<Integer> hexes = route.hexes();
        Ferry ferry = map.ferry(hexes.get(hexes.size() - 2), hexes.get(hexes.size() - 1));
        return ferry == null ? 0 : getCrossingLength(ferry);
    }

    /**
     * What a train must roll in all to reach the port, cross and arrive, without the delay for turns that start at sea.
     */
    public int getCrossingLength(Ferry ferry) {
        return ferry.length() + 2 * ferryDelay;
    }

    /**
     * The prize for the place in a race, counted from 0 for the winner.
     */
    public int getPrize(int place) {
        return switch (place) {
            case 0 -> firstPrize;
            case 1 -> secondPrize;
            default -> 0;
        };
    }

    /**
     * An upper bound on what a player can receive from the bank.
     */
    public int maxFromBank() {
        return startingMoney + townBonus * map.towns().size() + firstPrize * nRaces;
    }

    @Override
    protected RailwayRivalsParameters _copy() {
        return new RailwayRivalsParameters();
    }

    @Override
    protected boolean _equals(Object o) {
        return o instanceof RailwayRivalsParameters;
    }

    @Override
    public RailwayRivalsParameters instantiate() {
        return this;
    }
}
