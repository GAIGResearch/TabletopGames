package games.railwayrivals;

import core.AbstractGameState;
import core.AbstractParameters;
import core.actions.AbstractAction;
import core.actions.OneShotExtendedAction;
import core.components.Component;
import games.GameType;
import games.railwayrivals.actions.*;
import games.railwayrivals.components.Ferry;
import games.railwayrivals.components.Offer;
import games.railwayrivals.components.Route;
import games.railwayrivals.components.Run;
import games.railwayrivals.components.Side;
import games.railwayrivals.components.Town;

import java.util.*;
import java.util.stream.IntStream;

/**
 * There is no hidden information. The numbers of the hexes and sides are those of the map.
 */
public class RailwayRivalsGameState extends AbstractGameState {

    // the value of startHex before the player has chosen
    public static final int NOT_STARTED = -1;
    // the partner of a player who is not in a joint run
    public static final int NO_PARTNER = -1;
    // the owner of a ferry that nobody has bought
    public static final int NOT_OWNED = -1;
    // the dice that are rolled for a destination are ordinary ones
    static final int DIE_SIDES = 6;
    private static final int NOT_JOINED = -1;

    // what each player has in the bank, which can be negative
    int[] money;
    // the hex where each player starts building
    int[] startHex;
    // the sides across which each player has track, by Side.index
    BitSet[] track;
    // the owner of each ferry, by Ferry.index
    int[] ferryOwner;
    // the building points each player has saved from earlier rounds of the Building Stage
    int[] savedPoints;
    // the last roll of the die that sets the building points of each round
    int buildingRoll;
    // what the current player can still spend on building this turn
    int buildingPoints;
    // the players still to act after the current one, in order, in this round of building or before this race
    List<Integer> toAct;
    // whether anyone has built track this round
    boolean builtThisRound;

    // the numbers of the destinations that have already had a run
    BitSet numbersUsed;
    // the race that players are entering, or null if there is none
    Run currentRun;
    // runs that could not be made when they were drawn
    List<Run> heldOver;
    int runsDrawn, racesRun;
    // the routes each player could enter the current race with
    List<List<Route>> routeOptions;
    // the route of each player in the current race, or null if they have not entered; that of a joint run is with the
    // player who offered it
    Route[] entries;
    // the partner of each player in a joint run, or NO_PARTNER
    int[] partners;
    // the players who have refused an offer from the player now declaring
    BitSet refusals;
    // the offer that is waiting for a reply, or null
    Offer offer;

    public RailwayRivalsGameState(AbstractParameters gameParameters, int nPlayers) {
        super(gameParameters, nPlayers);
    }

    @Override
    protected GameType _getGameType() {
        return GameType.RailwayRivals;
    }

    @Override
    protected List<Component> _getAllComponents() {
        // the map never changes, and is shared by all states
        return List.of();
    }

    public RailwayRivalsParameters getParams() {
        return (RailwayRivalsParameters) gameParameters;
    }

    public RailwayRivalsMap getMap() {
        return getParams().getMap();
    }

    public int getMoney(int player) {
        return money[player];
    }

    public int getStartHex(int player) {
        return startHex[player];
    }

    public int getSavedPoints(int player) {
        return savedPoints[player];
    }

    public int getBuildingRoll() {
        return buildingRoll;
    }

    public int getBuildingPoints() {
        return buildingPoints;
    }

    public List<Integer> getToAct() {
        return Collections.unmodifiableList(toAct);
    }

    public Run getCurrentRun() {
        return currentRun;
    }

    public List<Run> getHeldOver() {
        return Collections.unmodifiableList(heldOver);
    }

    public boolean isNumberUsed(int number) {
        return numbersUsed.get(number);
    }

    public int getRunsDrawn() {
        return runsDrawn;
    }

    public int getRacesRun() {
        return racesRun;
    }

    public Route getEntry(int player) {
        return entries[player];
    }

    public boolean hasTrack(int player, Side side) {
        return track[player].get(side.index());
    }

    /**
     * The player who owns the ferry, or NOT_OWNED.
     */
    public int getFerryOwner(Ferry ferry) {
        return ferryOwner[ferry.index()];
    }

    /**
     * Whether the player's railway reaches the hex.
     */
    public boolean isServedBy(int hex, int player) {
        if (startHex[player] == hex) return true;
        for (Side side : getMap().sidesOf(hex))
            if (hasTrack(player, side)) return true;
        return false;
    }

    /**
     * The players in order of their money, with those who have the same in seat order.
     */
    public List<Integer> getPlayersByMoney(boolean richestFirst) {
        List<Integer> players = new ArrayList<>();
        for (int p = 0; p < nPlayers; p++)
            players.add(p);
        // the sort does not change the order of players with equal money
        players.sort(Comparator.comparingInt(p -> richestFirst ? -money[p] : money[p]));
        return players;
    }

    /**
     * Whether any railway reaches the hex.
     */
    public boolean isServed(int hex) {
        for (int p = 0; p < nPlayers; p++)
            if (isServedBy(hex, p)) return true;
        return false;
    }

    /**
     * The number of towns that no railway has reached.
     */
    public int getTownsNotServed() {
        int count = 0;
        for (Town town : getMap().towns())
            if (!isServed(town.hex())) count++;
        return count;
    }

    /**
     * What the player would pay each of the others for building from the first hex into the second.
     */
    public int[] getBuildingFees(int player, int from, int to) {
        RailwayRivalsParameters params = getParams();
        RailwayRivalsMap map = getMap();
        Side side = map.side(from, to);
        boolean newJunction = !map.isTown(to) && !map.isForeign(to) && !isServedBy(to, player);
        int alongside;
        if (map.isTown(from) && map.isTown(to))
            alongside = params.adjacentTownsFee;
        else
            // half of the track is in each hex, and the half in a town is free
            alongside = params.alongsideFee * ((map.isTown(from) ? 0 : 1) + (map.isTown(to) ? 0 : 1));
        int[] fees = new int[nPlayers];
        for (int p = 0; p < nPlayers; p++) {
            if (p == player) continue;
            if (newJunction && isServedBy(to, p)) fees[p] += params.junctionFee;
            if (hasTrack(p, side)) fees[p] += alongside;
        }
        return fees;
    }

    /**
     * The points the current player could use for a build with this cost, including any they have saved that can be
     * used for it.
     */
    public int getPointsFor(int cost) {
        return buildingPoints + (cost >= getParams().minCostForSavings ? savedPoints[getCurrentPlayer()] : 0);
    }

    /**
     * The hexes that the player's railway reaches.
     */
    public BitSet getHexesServedBy(int player) {
        BitSet hexes = new BitSet(getMap().nHexes());
        if (startHex[player] != NOT_STARTED) hexes.set(startHex[player]);
        List<Side> sides = getMap().sides();
        for (int i = track[player].nextSetBit(0); i >= 0; i = track[player].nextSetBit(i + 1)) {
            hexes.set(sides.get(i).a());
            hexes.set(sides.get(i).b());
        }
        return hexes;
    }

    public void setStartHex(int player, int hex) {
        startHex[player] = hex;
    }

    /**
     * Takes the cost of a build from the current player's points, using those they have saved first if they can be used.
     * Between races it is taken from their account as well.
     */
    public void spendPoints(int cost) {
        if (getPointsFor(cost) < cost)
            throw new IllegalStateException("A build costing " + cost + " cannot be paid for with " + getPointsFor(cost));
        int player = getCurrentPlayer();
        int fromSavings = cost >= getParams().minCostForSavings ? Math.min(cost, savedPoints[player]) : 0;
        savedPoints[player] -= fromSavings;
        buildingPoints -= cost - fromSavings;
        if (gamePhase == RailwayRivalsPhase.EXTRA_BUILDING) addMoney(player, -cost);
    }

    /**
     * Adds to the player's account, or takes from it if the amount is negative.
     */
    public void addMoney(int player, int amount) {
        money[player] += amount;
    }

    public void addTrack(int player, Side side) {
        track[player].set(side.index());
        builtThisRound = true;
    }

    /**
     * The routes the player could enter the current race with.
     */
    public List<Route> getRouteOptions(int player) {
        return routeOptions.get(player);
    }

    /**
     * The player's partner in a joint run in the current race, or NO_PARTNER.
     */
    public int getPartner(int player) {
        return partners[player];
    }

    /**
     * The most that the player can pay the rival for a route in the current race: more than usual if the rival has already
     * entered and is paying the player.
     */
    public int getMaxFee(int player, int rival) {
        int most = getParams().maxFeesPerRival;
        boolean isExchange = getParams().exchangeOfRunningPowers && entries[rival] != null && partners[rival] == NO_PARTNER;
        return isExchange ? most + getRaceFees(entries[rival], rival)[player] : most;
    }

    /**
     * The exchanges of running powers that the player could offer to those waiting to declare.
     */
    public List<OfferExchange> getExchangeOffers(int player) {
        List<OfferExchange> offers = new ArrayList<>();
        if (!getParams().exchangeOfRunningPowers) return offers;
        for (int partner : getPossiblePartners(player)) {
            List<Route> dear = findRoutesPayingAnyAmountTo(partner, player).stream()
                    .filter(route -> getRaceFees(route, player)[partner] > getMaxFee(player, partner)).toList();
            if (dear.isEmpty()) continue;
            List<Route> theirs = findRoutesPayingAnyAmountTo(player, partner);
            for (Route route : dear)
                if (theirs.stream().anyMatch(reply -> isFairExchange(route, player, reply, partner)))
                    offers.add(new OfferExchange(route, partner));
        }
        return offers;
    }

    /**
     * The players who can be made an offer.
     */
    private List<Integer> getPossiblePartners(int player) {
        return toAct.stream().filter(p -> p != player && !refusals.get(p)).toList();
    }

    /**
     * The player's routes for the current run, with no limit on what is paid to one of the rivals.
     */
    private List<Route> findRoutesPayingAnyAmountTo(int rival, int player) {
        int[] limits = getMaxFees(player);
        limits[rival] = Integer.MAX_VALUE;
        return new RailwayRivalsRouteFinder(this, player, NO_PARTNER, limits).find(currentRun);
    }

    private int[] getMaxFees(int player) {
        return IntStream.range(0, nPlayers).map(rival -> getMaxFee(player, rival)).toArray();
    }

    private boolean isFairExchange(Route route, int player, Route reply, int partner) {
        int difference = getRaceFees(route, player)[partner] - getRaceFees(reply, partner)[player];
        return Math.abs(difference) <= getParams().maxFeesPerRival;
    }

    /**
     * The joint runs that the player could offer to those waiting to declare.
     */
    public List<OfferJointRun> getJointRunOffers(int player) {
        List<OfferJointRun> offers = new ArrayList<>();
        if (!getParams().jointRuns) return offers;
        for (int partner : getPossiblePartners(player))
            for (Route route : findJointRoutes(currentRun, player, partner))
                if (getRouteOptions(player).stream().noneMatch(own -> isAsGood(own, route, player, partner)))
                    offers.add(new OfferJointRun(route, partner));
        return offers;
    }

    /**
     * Whether the player's own route is no longer than the joint one, and costs no more to pay for.
     */
    private boolean isAsGood(Route own, Route joint, int player, int partner) {
        int[] ownFees = getRaceFees(own, player), jointFees = getRaceFees(joint, player);
        jointFees[partner] = 0;
        return getParams().getRaceLength(own) <= getParams().getRaceLength(joint)
                && IntStream.range(0, nPlayers).allMatch(p -> ownFees[p] <= jointFees[p]);
    }

    /**
     * Whether the player, whose turn it is to declare, has a route of their own or an offer to make.
     */
    boolean canDeclare(int player) {
        return !getRouteOptions(player).isEmpty() || !getJointRunOffers(player).isEmpty()
                || !getExchangeOffers(player).isEmpty();
    }

    /**
     * The offer that is waiting for a reply, or null.
     */
    public Offer getOffer() {
        return offer;
    }

    /**
     * The replies that can be made to the offer.
     */
    public List<AbstractAction> getReplies() {
        List<AbstractAction> replies = new ArrayList<>();
        if (offer == null) return replies;
        if (offer.isJoint()) {
            replies.add(new AcceptJointRun(offer.route(), offer.player()));
        } else {
            for (Route reply : findRoutesPayingAnyAmountTo(offer.player(), offer.partner()))
                if (isFairExchange(offer.route(), offer.player(), reply, offer.partner()))
                    replies.add(new EnterRace(reply));
        }
        replies.add(new RefuseOffer(offer.player()));
        return replies;
    }

    /**
     * Makes the offer, which the partner replies to at once.
     */
    public void makeOffer(Offer offer) {
        this.offer = offer;
        setActionInProgress(new OneShotExtendedAction("Reply to an offer", offer.partner(),
                state -> ((RailwayRivalsGameState) state).getReplies()));
    }

    /**
     * Enters the player who made the offer, with the route they offered.
     */
    public void acceptExchange() {
        setEntry(offer.player(), offer.route());
        offer = null;
    }

    public void acceptJointRun() {
        setEntry(offer.player(), offer.route());
        partners[offer.player()] = offer.partner();
        partners[offer.partner()] = offer.player();
        offer = null;
    }

    public void refuseOffer() {
        refusals.set(offer.partner());
        offer = null;
    }

    boolean hasDeclared(int player) {
        return entries[player] != null || partners[player] != NO_PARTNER;
    }

    /**
     * The routes that two players could use together for the run, of which none beats another.
     */
    public List<Route> findJointRoutes(Run run, int player, int partner) {
        int[] limits = new int[nPlayers];
        Arrays.fill(limits, getParams().maxFeesPerRival);
        return new RailwayRivalsRouteFinder(this, player, partner, limits).find(run);
    }

    /**
     * The number to use for a town when this one is rolled: the first from there on that has had no run and is not one
     * of those rejected, or 0 if there is none.
     */
    public int getFreeTownNumber(int rolled, Collection<Integer> rejected) {
        int ten = rolled / 10 - 1, unit = rolled % 10 - 1;
        for (int i = 0; i < DIE_SIDES * DIE_SIDES; i++) {
            int number = 10 * (ten + 1) + unit + 1;
            if (!numbersUsed.get(number) && !rejected.contains(number)) return number;
            // round the rest of the ten in which the number was rolled, and then through the others in order
            unit = (unit + 1) % DIE_SIDES;
            if (i % DIE_SIDES == DIE_SIDES - 1) {
                ten = (ten + 1) % DIE_SIDES;
                unit = 0;
            }
        }
        return 0;
    }

    /**
     * The number to use for a special destination when this one is rolled, found as for a town.
     */
    public int getFreeSpecialNumber(int rolled, Collection<Integer> rejected) {
        for (int i = 0; i < DIE_SIDES; i++) {
            int number = (rolled - 1 + i) % DIE_SIDES + 1;
            if (!numbersUsed.get(number) && !rejected.contains(number)) return number;
        }
        return 0;
    }

    /**
     * Whether track, whoever it belongs to, joins the two ends of the run.
     */
    public boolean isJoined(Run run) {
        return getDistance(run, getAllTrack(), false) != NOT_JOINED;
    }

    /**
     * The number of hexes a train must move by the shortest route built, or if there is none by the shortest that could be.
     */
    public int getRunLength(Run run) {
        int built = getDistance(run, getAllTrack(), false);
        if (built != NOT_JOINED) return built;
        BitSet everySide = new BitSet();
        everySide.set(0, getMap().sides().size());
        return getDistance(run, everySide, true);
    }

    /**
     * What the player would pay each of the others for using the route.
     */
    public int[] getRaceFees(Route route, int player) {
        int[] fees = new int[nPlayers];
        for (int i = 0; i < route.owners().size(); i++) {
            int owner = route.owners().get(i);
            if (owner == player || owner == partners[player]) continue;
            boolean byFerry = getMap().ferry(route.hexes().get(i), route.hexes().get(i + 1)) != null;
            fees[owner] += byFerry ? getParams().ferryFee : getParams().trackFee;
        }
        return fees;
    }

    /**
     * The routes the player could use for the run. Any that another beats is left out: one that is no longer, and
     * costs no more in payments to any of the rivals.
     */
    public List<Route> findRoutes(Run run, int player) {
        return new RailwayRivalsRouteFinder(this, player, NO_PARTNER, getMaxFees(player)).find(run);
    }

    private BitSet getAllTrack() {
        BitSet all = new BitSet();
        for (BitSet sides : track)
            all.or(sides);
        return all;
    }

    /**
     * The distance in hexes between the ends of the run across these sides, and by the ferries that someone owns or by all
     * of them. It is NOT_JOINED if there is no way.
     */
    private int getDistance(Run run, BitSet sides, boolean anyFerry) {
        RailwayRivalsMap map = getMap();
        int[] distanceTo = new int[map.nHexes()];
        Arrays.fill(distanceTo, NOT_JOINED);
        Deque<Integer> queue = new ArrayDeque<>(map.destinationHexes(run.from()));
        queue.forEach(hex -> distanceTo[hex] = 0);
        while (!queue.isEmpty()) {
            int hex = queue.poll();
            // no line goes on through a foreign country
            if (map.isForeign(hex)) continue;
            for (Side side : map.sidesOf(hex)) {
                int to = side.other(hex);
                if (!sides.get(side.index()) || distanceTo[to] != NOT_JOINED) continue;
                distanceTo[to] = distanceTo[hex] + 1;
                queue.add(to);
            }
        }
        List<Integer> destinations = map.destinationHexes(run.to());
        IntStream byRail = destinations.stream().mapToInt(hex -> distanceTo[hex]).filter(d -> d != NOT_JOINED);
        // a ferry goes to a foreign port, so it is always the last part of the way
        IntStream byFerry = map.ferries().stream().filter(f -> anyFerry || getFerryOwner(f) != NOT_OWNED)
                .filter(f -> destinations.contains(f.foreignHex()) && distanceTo[f.homeHex()] != NOT_JOINED)
                .mapToInt(f -> distanceTo[f.homeHex()] + f.length());
        return IntStream.concat(byRail, byFerry).min().orElse(NOT_JOINED);
    }

    /**
     * The ferries that the player could buy.
     */
    public List<Ferry> getFerriesForSale(int player) {
        return getMap().ferries().stream()
                .filter(f -> getFerryOwner(f) == NOT_OWNED && isServedBy(f.homeHex(), player)).toList();
    }

    public void setFerryOwner(Ferry ferry, int player) {
        ferryOwner[ferry.index()] = player;
    }

    public void setEntry(int player, Route route) {
        entries[player] = route;
    }

    @Override
    protected RailwayRivalsGameState _copy(int playerId) {
        RailwayRivalsGameState copy = new RailwayRivalsGameState(gameParameters, nPlayers);
        copy.money = money.clone();
        copy.startHex = startHex.clone();
        copy.track = new BitSet[nPlayers];
        for (int p = 0; p < nPlayers; p++)
            copy.track[p] = (BitSet) track[p].clone();
        copy.ferryOwner = ferryOwner.clone();
        copy.savedPoints = savedPoints.clone();
        copy.buildingRoll = buildingRoll;
        copy.buildingPoints = buildingPoints;
        copy.toAct = new ArrayList<>(toAct);
        copy.builtThisRound = builtThisRound;
        copy.numbersUsed = (BitSet) numbersUsed.clone();
        copy.currentRun = currentRun;
        copy.heldOver = new ArrayList<>(heldOver);
        copy.runsDrawn = runsDrawn;
        copy.racesRun = racesRun;
        copy.routeOptions = new ArrayList<>(routeOptions);
        copy.entries = entries.clone();
        copy.partners = partners.clone();
        copy.refusals = (BitSet) refusals.clone();
        copy.offer = offer;
        return copy;
    }

    @Override
    public double getGameScore(int playerId) {
        return money[playerId];
    }

    @Override
    protected double _getHeuristicScore(int playerId) {
        return Math.max(0.0, Math.min(1.0, (double) money[playerId] / getParams().maxFromBank()));
    }

    @Override
    protected boolean _equals(Object o) {
        return o instanceof RailwayRivalsGameState other && Arrays.equals(money, other.money)
                && Arrays.equals(startHex, other.startHex) && Arrays.equals(track, other.track)
                && Arrays.equals(ferryOwner, other.ferryOwner) && Arrays.equals(savedPoints, other.savedPoints)
                && buildingRoll == other.buildingRoll && buildingPoints == other.buildingPoints && toAct.equals(other.toAct)
                && builtThisRound == other.builtThisRound && numbersUsed.equals(other.numbersUsed)
                && Objects.equals(currentRun, other.currentRun) && heldOver.equals(other.heldOver)
                && runsDrawn == other.runsDrawn && racesRun == other.racesRun && routeOptions.equals(other.routeOptions)
                && Arrays.equals(entries, other.entries) && Arrays.equals(partners, other.partners)
                && refusals.equals(other.refusals) && Objects.equals(offer, other.offer);
    }

    @Override
    public int hashCode() {
        // BitSet.hashCode ignores some of the bits
        long[][] trackBits = new long[nPlayers][];
        for (int p = 0; p < nPlayers; p++)
            trackBits[p] = track[p].toLongArray();
        return Objects.hash(super.hashCode(), Arrays.hashCode(money), Arrays.hashCode(startHex), Arrays.deepHashCode(trackBits),
                Arrays.hashCode(ferryOwner), Arrays.hashCode(savedPoints), buildingRoll, buildingPoints, toAct,
                builtThisRound, Arrays.hashCode(numbersUsed.toLongArray()), currentRun, heldOver,
                runsDrawn, racesRun, routeOptions, Arrays.hashCode(entries), Arrays.hashCode(partners),
                Arrays.hashCode(refusals.toLongArray()), offer);
    }
}
