package utilities;

/**
 * A player's thinking time, which only runs down between start() and stop().
 * These must be called on the same thread (see ElapsedCpuTimer).
 */
public class GameClock {

    private final ElapsedCpuTimer timer = new ElapsedCpuTimer();
    // in nanoseconds; while the clock is running this does not include the time since start()
    private long remaining;
    private boolean running;

    public GameClock(long millis) {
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

    public long remainingMillis() {
        return remainingNanos() / 1_000_000;
    }

    /**
     * @return the time since start(), or 0 if the clock is not running
     */
    public long elapsedMillis() {
        return running ? timer.elapsedMillis() : 0;
    }

    public boolean isRunning() {
        return running;
    }

    public boolean isOutOfTime() {
        return remainingNanos() <= 0;
    }

    @Override
    public String toString() {
        return remainingMillis() + " ms remaining";
    }
}
