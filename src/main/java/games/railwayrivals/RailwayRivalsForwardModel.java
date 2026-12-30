package games.railwayrivals;

import core.AbstractGameState;
import core.StandardForwardModel;
import core.actions.AbstractAction;
import evaluation.metrics.Event;
import games.railwayrivals.actions.*;
import games.railwayrivals.components.Ferry;
import games.railwayrivals.components.Route;
import games.railwayrivals.components.Run;
import games.railwayrivals.components.Side;

import java.util.*;
import java.util.stream.Stream;

public class RailwayRivalsForwardModel extends StandardForwardModel {

    private static final int NOBODY = -1;

    @Override
    protected void _setup(AbstractGameState firstState) {
        RailwayRivalsGameState state = (RailwayRivalsGameState) firstState;
        RailwayRivalsParameters params = state.getParams();
        int nPlayers = state.getNPlayers();
        state.money = new int[nPlayers];
        Arrays.fill(state.money, params.startingMoney);
        state.startHex = new int[nPlayers];
        Arrays.fill(state.startHex, RailwayRivalsGameState.NOT_STARTED);
        state.track = new BitSet[nPlayers];
        for (int p = 0; p < nPlayers; p++)
            state.track[p] = new BitSet(params.getMap().sides().size());
        state.ferryOwner = new int[params.getMap().ferries().size()];
        Arrays.fill(state.ferryOwner, RailwayRivalsGameState.NOT_OWNED);
        state.savedPoints = new int[nPlayers];
        state.numbersUsed = new BitSet();
        state.currentRun = null;
        state.heldOver = new ArrayList<>();
        state.runsDrawn = 0;
        state.racesRun = 0;
        state.routeOptions = new ArrayList<>();
        for (int p = 0; p < nPlayers; p++)
            state.routeOptions.add(List.of());
        state.entries = new Route[nPlayers];
        state.partners = new int[nPlayers];
        Arrays.fill(state.partners, RailwayRivalsGameState.NO_PARTNER);
        state.refusals = new BitSet();
        state.offer = null;

        state.setGamePhase(RailwayRivalsPhase.BUILDING);
        state.setFirstPlayer(0);
        startBuildingRound(state);
    }

    /**
     * Rolls the building points for the round, which are the same for every player.
     */
    private void startBuildingRound(RailwayRivalsGameState state) {
        state.buildingRoll = rollAverageDie(state);
        state.buildingPoints = state.buildingRoll;
        state.builtThisRound = false;
        state.toAct = new ArrayList<>();
        for (int i = 1; i < state.getNPlayers(); i++)
            state.toAct.add((state.getFirstPlayer() + i) % state.getNPlayers());
    }

    private int rollAverageDie(RailwayRivalsGameState state) {
        List<Integer> faces = state.getParams().averageDie;
        return faces.get(state.getRnd().nextInt(faces.size()));
    }

    @Override
    protected List<AbstractAction> _computeAvailableActions(AbstractGameState gameState) {
        RailwayRivalsGameState state = (RailwayRivalsGameState) gameState;
        List<AbstractAction> actions = new ArrayList<>();
        if (state.getGamePhase() == RailwayRivalsPhase.ENTER_RACE) {
            for (Route route : state.getRouteOptions(state.getCurrentPlayer()))
                actions.add(new EnterRace(route));
            actions.addAll(state.getExchangeOffers(state.getCurrentPlayer()));
            actions.addAll(state.getJointRunOffers(state.getCurrentPlayer()));
            actions.add(new StayOut());
        } else if (state.getStartHex(state.getCurrentPlayer()) == RailwayRivalsGameState.NOT_STARTED) {
            for (int hex : state.getParams().getStartHexes())
                actions.add(new ChooseStart(hex));
        } else {
            actions.addAll(getBuilds(state));
            for (Ferry ferry : state.getFerriesForSale(state.getCurrentPlayer()))
                actions.add(new BuyFerry(ferry.index()));
            actions.add(new StopBuilding());
        }
        return actions;
    }

    /**
     * The builds that the current player can afford.
     */
    private List<BuildTrack> getBuilds(RailwayRivalsGameState state) {
        int player = state.getCurrentPlayer();
        RailwayRivalsMap map = state.getMap();
        BitSet reached = state.getHexesServedBy(player);
        List<BuildTrack> builds = new ArrayList<>();
        for (int from = reached.nextSetBit(0); from >= 0; from = reached.nextSetBit(from + 1)) {
            // track stops in the first hex across the border
            if (map.isForeign(from)) continue;
            for (Side side : map.sidesOf(from)) {
                int to = side.other(from);
                // track between two hexes already reached is the same whichever end it is built from
                if (state.hasTrack(player, side) || reached.get(to) && to < from && !map.isForeign(to)) continue;
                int cost = state.getParams().buildCost(side);
                if (cost <= state.getPointsFor(cost)) builds.add(new BuildTrack(from, to));
            }
        }
        return builds;
    }

    @Override
    protected void _afterAction(AbstractGameState currentState, AbstractAction actionTaken) {
        RailwayRivalsGameState state = (RailwayRivalsGameState) currentState;
        if (state.getGamePhase() == RailwayRivalsPhase.ENTER_RACE) {
            // it is still the turn of a player whose offer has been refused
            if (actionTaken instanceof RefuseOffer) return;
            int next = findNextToDeclare(state);
            if (next != NOBODY) {
                endPlayerTurn(state, next);
            } else {
                runRace(state);
                if (isExtraBuildingDue(state))
                    startExtraBuilding(state);
                else
                    startNextRace(state);
            }
        } else if (state.getGamePhase() == RailwayRivalsPhase.BUILDING
                && state.getTownsNotServed() <= state.getParams().townsLeftOut) {
            startOperatingStage(state);
        } else if (actionTaken instanceof StopBuilding
                || getBuilds(state).isEmpty() && state.getFerriesForSale(state.getCurrentPlayer()).isEmpty()) {
            if (state.getGamePhase() == RailwayRivalsPhase.BUILDING)
                endBuildingTurn(state);
            else
                endExtraBuildingTurn(state);
        }
    }

    /**
     * Takes the next player to declare from those waiting, or returns NOBODY if none of them can.
     */
    private int findNextToDeclare(RailwayRivalsGameState state) {
        state.refusals = new BitSet();
        state.toAct.removeIf(state::hasDeclared);
        // a player who is to be paid may pay more in return
        for (int p : state.toAct)
            state.routeOptions.set(p, state.findRoutes(state.currentRun, p));
        while (!state.toAct.isEmpty()) {
            int next = state.toAct.remove(0);
            if (state.canDeclare(next)) return next;
        }
        return NOBODY;
    }

    private void endBuildingTurn(RailwayRivalsGameState state) {
        state.savedPoints[state.getCurrentPlayer()] += state.buildingPoints;
        if (!state.toAct.isEmpty()) {
            state.buildingPoints = state.buildingRoll;
            endPlayerTurn(state, state.toAct.remove(0));
        } else if (state.builtThisRound && state.getRoundCounter() + 1 < state.getParams().maxBuildingRounds) {
            endRound(state, (state.getFirstPlayer() + 1) % state.getNPlayers());
            startBuildingRound(state);
        } else {
            startOperatingStage(state);
        }
    }

    private void startOperatingStage(RailwayRivalsGameState state) {
        Arrays.fill(state.savedPoints, 0);
        startNextRace(state);
    }

    private boolean isExtraBuildingDue(RailwayRivalsGameState state) {
        RailwayRivalsParameters params = state.getParams();
        boolean anotherRunMayFollow = state.runsDrawn < params.nRaces || !state.heldOver.isEmpty();
        return state.racesRun % params.racesBetweenBuilding == 0 && anotherRunMayFollow && params.extraBuildingPoints > 0;
    }

    private void startExtraBuilding(RailwayRivalsGameState state) {
        state.setGamePhase(RailwayRivalsPhase.EXTRA_BUILDING);
        state.buildingPoints = state.getParams().extraBuildingPoints;
        state.toAct = state.getPlayersByMoney(false);
        endRound(state, state.toAct.remove(0));
    }

    private void endExtraBuildingTurn(RailwayRivalsGameState state) {
        if (state.toAct.isEmpty()) {
            startNextRace(state);
        } else {
            state.buildingPoints = state.getParams().extraBuildingPoints;
            endPlayerTurn(state, state.toAct.remove(0));
        }
    }

    /**
     * Goes on to the next run that any player can enter, or ends the game if there is none. Runs that nobody can enter may
     * bring on extra building first.
     */
    private void startNextRace(RailwayRivalsGameState state) {
        state.setGamePhase(RailwayRivalsPhase.ENTER_RACE);
        while (true) {
            Run run = state.heldOver.stream().filter(state::isJoined).findFirst().orElse(null);
            if (run == null) {
                if (state.runsDrawn >= state.getParams().nRaces) {
                    endGame(state);
                    return;
                }
                state.runsDrawn++;
                Run drawn = drawRun(state);
                // if it can be made, it is the first that can, as none of the others could
                if (drawn != null) state.heldOver.add(drawn);
                continue;
            }
            state.heldOver.remove(run);
            state.racesRun++;
            for (int p = 0; p < state.getNPlayers(); p++)
                state.routeOptions.set(p, state.findRoutes(run, p));
            state.currentRun = run;
            state.toAct = state.getPlayersByMoney(true);
            state.toAct = new ArrayList<>(state.toAct.stream().filter(state::canDeclare).toList());
            if (!state.toAct.isEmpty()) {
                endRound(state, state.toAct.remove(0));
                return;
            }
            state.currentRun = null;
            if (isExtraBuildingDue(state)) {
                startExtraBuilding(state);
                return;
            }
        }
    }

    /**
     * Finds the two ends of the run that state.runsDrawn has just counted, or returns null if the numbers left cannot make
     * one that is long enough.
     */
    private Run drawRun(RailwayRivalsGameState state) {
        boolean special = state.getParams().specialRaces.contains(state.runsDrawn);
        int first = state.getFreeTownNumber(rollTown(state), List.of());
        if (first == 0) return null;
        Set<Integer> rejected = new HashSet<>();
        rejected.add(first);
        while (true) {
            int second = special ? state.getFreeSpecialNumber(rollDie(state), rejected)
                    : state.getFreeTownNumber(rollTown(state), rejected);
            if (second == 0) return null;
            Run run = new Run(first, second);
            if (state.getRunLength(run) >= state.getParams().minRunLength) {
                state.numbersUsed.set(first);
                state.numbersUsed.set(second);
                return run;
            }
            rejected.add(second);
        }
    }

    private int rollTown(RailwayRivalsGameState state) {
        return 10 * rollDie(state) + rollDie(state);
    }

    private int rollDie(RailwayRivalsGameState state) {
        return 1 + state.getRnd().nextInt(RailwayRivalsGameState.DIE_SIDES);
    }

    /**
     * Makes the payments for track, and then moves the trains until all the prizes have been won.
     */
    private void runRace(RailwayRivalsGameState state) {
        RailwayRivalsParameters params = state.getParams();
        // each train is known by the player who entered it
        List<Integer> racing = new ArrayList<>();
        int[] toGo = new int[state.getNPlayers()];
        int[] poorer = findPoorerPartners(state);
        for (int p = 0; p < state.getNPlayers(); p++) {
            Route route = state.getEntry(p);
            if (route == null) continue;
            racing.add(p);
            toGo[p] = params.getRaceLength(route);
            int[] fees = state.getRaceFees(route, p);
            for (int rival = 0; rival < fees.length; rival++)
                state.addMoney(rival, fees[rival]);
            int total = Arrays.stream(fees).sum();
            shareBetweenPartners(state, p, poorer[p], -total);
        }
        // the poorest first, for the odd points of a shared prize
        int[] poorerNow = findPoorerPartners(state);
        racing.sort(Comparator.comparingInt(p -> state.getMoney(poorerNow[p])));

        int[] prizes = new int[state.getNPlayers()];
        int place = 0;
        while (!racing.isEmpty() && params.getPrize(place) > 0) {
            // those who finish this turn, by how far past the post they are, the furthest first
            Map<Integer, List<Integer>> finished = new TreeMap<>(Comparator.reverseOrder());
            for (int p : racing) {
                toGo[p] = params.getDistanceLeft(state.getEntry(p), toGo[p], rollAverageDie(state));
                if (toGo[p] <= 0) finished.computeIfAbsent(-toGo[p], k -> new ArrayList<>()).add(p);
            }
            for (List<Integer> tied : finished.values()) {
                racing.removeAll(tied);
                sharePrizes(params, tied, place, prizes);
                place += tied.size();
            }
        }
        for (int p = 0; p < prizes.length; p++)
            shareBetweenPartners(state, p, poorerNow[p], prizes[p]);
        Run run = state.currentRun;
        List<String> results = new ArrayList<>();
        for (int p = 0; p < prizes.length; p++)
            if (prizes[p] > 0) {
                int partner = state.getPartner(p);
                boolean isJoint = partner != RailwayRivalsGameState.NO_PARTNER;
                results.add("player " + p + (isJoint ? " and player " + partner + " share " : " wins ") + prizes[p]);
            }
        state.logEvent(Event.GameEvent.GAME_EVENT, () -> "Race from " + state.getMap().destinationName(run.from()) + " to "
                + state.getMap().destinationName(run.to()) + ": "
                + (results.isEmpty() ? "nobody entered" : String.join(", ", results)));
        state.currentRun = null;
        Arrays.fill(state.entries, null);
        Arrays.fill(state.partners, RailwayRivalsGameState.NO_PARTNER);
        Collections.fill(state.routeOptions, List.of());
    }

    /**
     * Finds the poorer of each player and their partner, which is the player if they have none.
     */
    private int[] findPoorerPartners(RailwayRivalsGameState state) {
        int[] poorer = new int[state.getNPlayers()];
        for (int p = 0; p < poorer.length; p++) {
            int partner = state.getPartner(p);
            poorer[p] = partner == RailwayRivalsGameState.NO_PARTNER ? p
                    : Stream.of(p, partner).sorted().min(Comparator.comparingInt(state::getMoney)).orElseThrow();
        }
        return poorer;
    }

    /**
     * Adds the points to the player's account, or half to that of each partner in a joint run. The poorer partner gains by
     * an odd point.
     */
    private void shareBetweenPartners(RailwayRivalsGameState state, int player, int poorer, int points) {
        int partner = state.getPartner(player);
        if (partner == RailwayRivalsGameState.NO_PARTNER) {
            state.addMoney(player, points);
            return;
        }
        int richerShare = Math.floorDiv(points, 2);
        state.addMoney(poorer, points - richerShare);
        state.addMoney(poorer == player ? partner : player, richerShare);
    }

    /**
     * Shares the prizes for as many places as there are players, who are in order with the poorest first.
     */
    private void sharePrizes(RailwayRivalsParameters params, List<Integer> players, int place, int[] prizes) {
        int total = 0;
        for (int i = 0; i < players.size(); i++)
            total += params.getPrize(place + i);
        for (int i = 0; i < players.size(); i++)
            prizes[players.get(i)] = total / players.size() + (i < total % players.size() ? 1 : 0);
    }
}
