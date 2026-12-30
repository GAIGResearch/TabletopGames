package games.scotlandyard;

import core.AbstractGameState;
import core.AbstractParameters;
import core.components.Component;
import games.GameType;
import games.scotlandyard.components.LogEntry;
import games.scotlandyard.components.Ticket;
import games.scotlandyard.components.Transport;

import java.util.*;

/**
 * Scotland Yard: Mr X (player MR_X) moves in secret, and the other players share the detectives who hunt for him.
 * Detectives are numbered from 0 in the order they move.
 */
public class ScotlandYardGameState extends AbstractGameState {

    public static final int MR_X = 0;

    // the station Mr X is at, which only he knows
    int mrXStation;
    // the station of each detective
    int[] detectiveStations;
    // [detective][ticket type]
    int[][] detectiveTickets;
    int[] mrXTickets;
    int doubleMoves;
    // the moves Mr X has still to make in a double move, or 0 if he is not making one
    int doubleMoveLegs;
    // the detectives who have not yet had their turn this round
    boolean[] toMove;
    // one entry for each of Mr X's moves
    List<LogEntry> travelLog;
    // the stations where Mr X could be, as far as the detectives can tell
    BitSet possibleStations;

    public ScotlandYardGameState(AbstractParameters gameParameters, int nPlayers) {
        super(gameParameters, nPlayers);
        nTeams = 2;
    }

    @Override
    protected GameType _getGameType() {
        return GameType.ScotlandYard;
    }

    @Override
    protected List<Component> _getAllComponents() {
        // the board never changes, and is shared by all states
        return List.of();
    }

    public ScotlandYardParameters getParams() {
        return (ScotlandYardParameters) gameParameters;
    }

    public ScotlandYardMap getMap() {
        return getParams().getMap();
    }

    @Override
    public int getTeam(int player) {
        return player == MR_X ? 0 : 1;
    }

    /**
     * The player who moves the detective. The detectives are shared out in order as evenly as possible, with any left
     * over going to the first players.
     */
    public int getPlayerOf(int detective) {
        int controllers = nPlayers - 1;
        int each = getNDetectives() / controllers, extra = getNDetectives() % controllers;
        int withExtra = extra * (each + 1);
        return 1 + (detective < withExtra ? detective / (each + 1) : extra + (detective - withExtra) / each);
    }

    public int getNDetectives() {
        return detectiveStations.length;
    }

    /**
     * Where Mr X really is. The caller must not show this to the detectives.
     */
    public int getMrXStation() {
        return mrXStation;
    }

    public int getDetectiveStation(int detective) {
        return detectiveStations[detective];
    }

    /**
     * The detective at the station, or -1 if there is none.
     */
    public int getDetectiveAt(int station) {
        for (int d = 0; d < detectiveStations.length; d++)
            if (detectiveStations[d] == station) return d;
        return -1;
    }

    public int getDetectiveTickets(int detective, Ticket ticket) {
        return detectiveTickets[detective][ticket.ordinal()];
    }

    public boolean hasTickets(int detective) {
        return Arrays.stream(detectiveTickets[detective]).anyMatch(n -> n > 0);
    }

    public int getMrXTickets(Ticket ticket) {
        return mrXTickets[ticket.ordinal()];
    }

    public int getDoubleMoves() {
        return doubleMoves;
    }

    public int getDoubleMoveLegs() {
        return doubleMoveLegs;
    }

    public boolean isToMove(int detective) {
        return toMove[detective];
    }

    public List<LogEntry> getTravelLog() {
        return Collections.unmodifiableList(travelLog);
    }

    /**
     * Whether a detective is at Mr X's station.
     */
    public boolean isMrXCaught() {
        return getDetectiveAt(mrXStation) != -1;
    }

    /**
     * The stations that Mr X can reach with a ticket of this type, if he has one: those with no detective, and, with
     * ScotlandYardParameters.cutOff, no detective on the way.
     */
    public List<Integer> getMrXDestinations(Ticket ticket) {
        if (getMrXTickets(ticket) == 0) return List.of();
        return destinations(mrXStation, ticket, getParams().cutOff);
    }

    /**
     * The stations with no other detective that the detective can reach with a ticket of this type, if they have one.
     */
    public List<Integer> getDestinations(int detective, Ticket ticket) {
        if (getDetectiveTickets(detective, ticket) == 0) return List.of();
        return destinations(detectiveStations[detective], ticket, false);
    }

    /**
     * Whether Mr X, if he were at this station, would have a ticket to a station with no detective.
     */
    private boolean canMrXMoveFrom(int station) {
        for (Ticket ticket : Ticket.values())
            if (getMrXTickets(ticket) > 0 && !destinations(station, ticket, getParams().cutOff).isEmpty()) return true;
        return false;
    }

    private List<Integer> destinations(int from, Ticket ticket, boolean cutOff) {
        List<Integer> free = new ArrayList<>();
        for (Transport transport : ticket.transports())
            for (int to : getMap().connections(from, transport))
                // several transports may lead to the same station
                if (getDetectiveAt(to) == -1 && !free.contains(to) && !(cutOff && isCutOff(from, to, transport)))
                    free.add(to);
        return free;
    }

    private boolean isCutOff(int from, int to, Transport transport) {
        for (int passed : getMap().stationsPassed(from, to, transport))
            if (getDetectiveAt(passed) != -1) return true;
        return false;
    }

    /**
     * Whether Mr X has a ticket to a station with no detective.
     */
    public boolean canMrXMove() {
        return canMrXMoveFrom(mrXStation);
    }

    /**
     * Whether the detective has a ticket to a station with no other detective.
     */
    public boolean canMove(int detective) {
        for (Ticket ticket : Ticket.values())
            if (!getDestinations(detective, ticket).isEmpty()) return true;
        return false;
    }

    /**
     * The next detective to move this round, or -1 if none of those left can move.
     */
    public int getNextDetective() {
        for (int d = 0; d < detectiveStations.length; d++)
            if (toMove[d] && canMove(d)) return d;
        return -1;
    }

    public void setMrXStation(int station) {
        mrXStation = station;
    }

    /**
     * Spends one of Mr X's double move cards, for two moves this turn.
     */
    public void startDoubleMove() {
        if (doubleMoves == 0 || doubleMoveLegs > 0)
            throw new IllegalStateException("Mr X cannot play a double move, with " + doubleMoves + " cards and "
                    + doubleMoveLegs + " moves to make in one");
        doubleMoves--;
        doubleMoveLegs = 2;
    }

    /**
     * Counts a move Mr X has made towards his double move, if he is making one.
     */
    public void countDoubleMoveLeg() {
        if (doubleMoveLegs > 0) doubleMoveLegs--;
    }

    public void setDetectiveStation(int detective, int station) {
        detectiveStations[detective] = station;
    }

    /**
     * Records that the detective has had their turn this round.
     */
    public void setMoved(int detective) {
        toMove[detective] = false;
    }

    /**
     * Takes a ticket from Mr X, who must have one of this type.
     */
    public void useMrXTicket(Ticket ticket) {
        if (getMrXTickets(ticket) == 0)
            throw new IllegalStateException("Mr X has no " + ticket + " ticket");
        mrXTickets[ticket.ordinal()]--;
    }

    /**
     * Passes a ticket from the detective, who must have one of this type, to Mr X.
     */
    public void giveTicketToMrX(int detective, Ticket ticket) {
        if (getDetectiveTickets(detective, ticket) == 0)
            throw new IllegalStateException("Detective " + (detective + 1) + " has no " + ticket + " ticket");
        detectiveTickets[detective][ticket.ordinal()]--;
        mrXTickets[ticket.ordinal()]++;
    }

    public void addToTravelLog(LogEntry entry) {
        travelLog.add(entry);
    }

    /**
     * The stations where Mr X could be, as far as the detectives can tell, in ascending order.
     */
    public List<Integer> getPossibleStations() {
        return possibleStations.stream().boxed().toList();
    }

    /**
     * Updates the stations where Mr X could be for a hidden move with this ticket.
     */
    public void spreadPossibleStations(Ticket ticket) {
        BitSet reached = new BitSet();
        for (int from : getPossibleStations())
            for (int to : destinations(from, ticket, getParams().cutOff))
                reached.set(to);
        possibleStations = reached;
    }

    public void setSeenAt(int station) {
        possibleStations.clear();
        possibleStations.set(station);
    }

    public void ruleOut(int station) {
        possibleStations.clear(station);
    }

    /**
     * Rules out the stations where Mr X could not be, given that he can move, or that he cannot.
     */
    void ruleOutByMobility(boolean canMove) {
        for (int station : getPossibleStations())
            if (canMrXMoveFrom(station) != canMove) possibleStations.clear(station);
    }

    /**
     * Mr X shows the station he has just moved to, though he need not.
     */
    public void surfaceByChoice() {
        LogEntry hidden = travelLog.remove(travelLog.size() - 1);
        travelLog.add(new LogEntry(hidden.ticket(), mrXStation));
        setSeenAt(mrXStation);
    }

    /**
     * Whether Mr X must surface after the next move he makes.
     */
    public boolean isNextMoveSurfacing() {
        return getParams().surfacingMoves.contains(travelLog.size() + 1);
    }

    @Override
    protected ScotlandYardGameState _copy(int playerId) {
        ScotlandYardGameState copy = new ScotlandYardGameState(gameParameters, nPlayers);
        copy.mrXStation = mrXStation;
        copy.detectiveStations = detectiveStations.clone();
        copy.detectiveTickets = new int[detectiveTickets.length][];
        for (int d = 0; d < detectiveTickets.length; d++)
            copy.detectiveTickets[d] = detectiveTickets[d].clone();
        copy.mrXTickets = mrXTickets.clone();
        copy.doubleMoves = doubleMoves;
        copy.doubleMoveLegs = doubleMoveLegs;
        copy.toMove = toMove.clone();
        copy.travelLog = new ArrayList<>(travelLog);
        copy.possibleStations = (BitSet) possibleStations.clone();
        return copy;
    }

    /**
     * Moves Mr X to one of the stations where the detectives think he could be, all equally likely.
     */
    @Override
    public void redeterminise(int playerId) {
        if (playerId == MR_X || !isNotTerminal()) return;
        List<Integer> possible = getPossibleStations();
        mrXStation = possible.get(redeterminisationRnd.nextInt(possible.size()));
    }

    /**
     * There is no score, only a winner.
     */
    @Override
    public double getGameScore(int playerId) {
        return isNotTerminal() ? 0 : getPlayerResults()[playerId].value;
    }

    @Override
    protected double _getHeuristicScore(int playerId) {
        if (!isNotTerminal())
            return getPlayerResults()[playerId].value;
        // the longer Mr X is free, the closer he is to escaping
        double survived = (double) roundCounter / gameParameters.getMaxRounds();
        return playerId == MR_X ? survived : 1 - survived;
    }

    @Override
    protected boolean _equals(Object o) {
        return o instanceof ScotlandYardGameState other && mrXStation == other.mrXStation
                && Arrays.equals(detectiveStations, other.detectiveStations)
                && Arrays.deepEquals(detectiveTickets, other.detectiveTickets)
                && Arrays.equals(mrXTickets, other.mrXTickets) && doubleMoves == other.doubleMoves
                && doubleMoveLegs == other.doubleMoveLegs && Arrays.equals(toMove, other.toMove)
                && travelLog.equals(other.travelLog) && possibleStations.equals(other.possibleStations);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), mrXStation, Arrays.hashCode(detectiveStations),
                Arrays.deepHashCode(detectiveTickets), Arrays.hashCode(mrXTickets), doubleMoves, doubleMoveLegs,
                Arrays.hashCode(toMove), travelLog, possibleStations);
    }
}
