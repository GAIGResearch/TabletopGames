package games.railwayrivals.components;

/**
 * An offer that one player has made to another, who has yet to reply.
 *
 * @param player  the player who made the offer
 * @param route   the route that player would use
 * @param isJoint whether it is for a joint run, rather than an exchange of running powers
 */
public record Offer(int player, int partner, Route route, boolean isJoint) {
}
