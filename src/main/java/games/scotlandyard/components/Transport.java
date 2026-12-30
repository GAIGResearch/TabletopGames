package games.scotlandyard.components;

/**
 * The ways of travelling between stations. Each has its own connections on the map.
 */
public enum Transport {
    TAXI, BUS, UNDERGROUND, FERRY;

    /**
     * The name of this transport in the map file.
     */
    public String key() {
        return name().toLowerCase();
    }
}
