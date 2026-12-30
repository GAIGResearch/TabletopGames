package utilities;

import org.junit.Test;

import static org.junit.Assert.*;
import static utilities.ElapsedCpuTimerTest.spin;

public class ChessClockTest {

    @Test
    public void clockOnlyRunsBetweenStartAndStop() {
        ChessClock clock = new ChessClock(20_000);
        spin(30);
        assertEquals("not yet started", 20_000, clock.remainingMillis());

        clock.start();
        spin(50);
        clock.stop();
        long remaining = clock.remainingMillis();
        assertTrue("remaining " + remaining, remaining <= 20_000 - 40 && remaining > 19_000);
        spin(50);
        assertEquals("stopped", remaining, clock.remainingMillis());
    }

    @Test
    public void remainingTimeIncludesTheDecisionInProgress() {
        ChessClock clock = new ChessClock(20_000);
        clock.start();
        spin(50);
        assertTrue(clock.elapsedMillis() >= 40);
        assertTrue(clock.remainingMillis() <= 20_000 - 40);
        clock.stop();
        assertEquals(0, clock.elapsedMillis());
    }

    @Test
    public void stoppingAStoppedClockDoesNothing() {
        ChessClock clock = new ChessClock(1_000);
        clock.stop();
        assertEquals(1_000, clock.remainingMillis());
        clock.start();
        spin(20);
        clock.stop();
        long remaining = clock.remainingMillis();
        spin(20);
        clock.stop();
        assertEquals(remaining, clock.remainingMillis());
    }

    @Test
    public void timeAsleepCountsOnlyOnWindows() throws InterruptedException {
        ChessClock clock = new ChessClock(20_000);
        clock.start();
        Thread.sleep(50);
        clock.stop();
        long used = 20_000 - clock.remainingMillis();
        if (ElapsedCpuTimer.CPU_TIME)
            assertTrue("used " + used, used < 20);
        else
            assertTrue("used " + used, used >= 45);
    }

    @Test
    public void timeCanBeAdded() {
        ChessClock clock = new ChessClock(1_000);
        clock.addSeconds(1.5);
        assertEquals(2_500, clock.remainingMillis());
        clock.addSeconds(2);
        assertEquals(4_500, clock.remainingMillis());
    }

    @Test
    public void outOfTimeOnlyWhenTheClockHasRunOut() {
        ChessClock clock = new ChessClock(30);
        clock.start();
        clock.stop();
        assertFalse(clock.isOutOfTime());

        clock.start();
        spin(50);
        assertTrue("while running", clock.isOutOfTime());
        clock.stop();
        assertTrue(clock.isOutOfTime());

        clock.addSeconds(1);
        assertFalse(clock.isOutOfTime());
    }
}
