package games.splendor;

import core.interfaces.IGamePhase;

/**
 * The decisions that a player may have to make at the end of their turn.
 * RETURN_TOKENS - the player returns the tokens that they hold above the limit
 * CHOOSE_NOBLE - the player chooses one of several nobles
 */
public enum SplendorPhase implements IGamePhase {
    RETURN_TOKENS, CHOOSE_NOBLE
}
