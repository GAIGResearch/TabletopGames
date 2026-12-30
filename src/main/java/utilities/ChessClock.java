package utilities;

/**
 * A player's thinking time, which only runs down between start() and stop().
 * These must be called on the same thread (see ElapsedCpuTimer).
 */
public class ChessClock {

    private final ElapsedCpuTimer timer = new ElapsedCpuTimer();
    // in nanoseconds; while the clock is running this does not include the time since start()
    private long remaining;
    private boolean running;

    public ChessClock(long millis) {
        remaining = millis * 1_000_000;
    }

    public void start() {
        timer.reset();
        running = true;
    }

    public void stop() {
        remaining = remainingNanos();
        running = false;
    }

    public void addSeconds(double seconds) {
        remaining += (long) (seconds * 1_000_000_000);
    }

    private long remainingNanos() {
        return running ? remaining - timer.elapsed() : remaining;
    }

    /**
     * @return the time left, which is up to date even if the clock is running
     */
    public long remainingMillis() {
        return remainingNanos() / 1_000_000;
    }

    /**
     * @return the time since start() was last called, if the clock is running (otherwise 0)
     */
    public long elapsedMillis() {
        return running ? timer.elapsedMillis() : 0;
    }

    public boolean isOutOfTime() {
        return remainingNanos() <= 0;
    }

    @Override
    public String toString() {
        return remainingMillis() + " ms remaining";
    }
}
