package games.sagaland;

import core.interfaces.IGamePhase;

public enum SagalandPhase implements IGamePhase {
    // the current player starts their turn on the key space, and may name a tree instead of rolling the dice
    AT_KEY,
    // the dice have been rolled
    MOVING,
    // the current player can do nothing more this turn
    TURN_OVER
}
