package games.railwayrivals;

import core.interfaces.IGamePhase;

/**
 * BUILDING is the first stage of the game. In the second, the Operating Stage, players choose routes for each race
 * (ENTER_RACE), and after some races can build more track (EXTRA_BUILDING).
 */
public enum RailwayRivalsPhase implements IGamePhase {
    BUILDING, ENTER_RACE, EXTRA_BUILDING
}
