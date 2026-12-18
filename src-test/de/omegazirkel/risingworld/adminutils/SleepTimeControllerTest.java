package de.omegazirkel.risingworld.adminutils;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import net.risingworld.api.utils.GameDate;

public class SleepTimeControllerTest {
    @Test
    public void requiresAtLeastTwoOnlineAndHalfAsleep() {
        GameDate night = GameDate.of(1, 2, 22, 0);
        assertEquals(0, SleepTimeController.minutesToWakeUp(night, 1, 1));
        assertEquals(0, SleepTimeController.minutesToWakeUp(night, 3, 1));
        assertEquals(570, SleepTimeController.minutesToWakeUp(night, 2, 1));
    }

    @Test
    public void usesTheSeasonOfTheMorningAcrossMidnight() {
        assertWakeUp(GameDate.of(1, 93, 23, 58), GameDate.of(1, 94, 9, 0));
        assertWakeUp(GameDate.of(1, 94, 0, 0), GameDate.of(1, 94, 9, 0));
        assertWakeUp(GameDate.of(1, 124, 22, 0), GameDate.of(2, 1, 7, 30));
        assertWakeUp(GameDate.of(1, 31, 23, 59), GameDate.of(1, 32, 7, 15));
    }

    @Test
    public void subsequentSleepCallbacksAtDawnDoNotSkipAnotherNight() {
        GameDate dawn = GameDate.of(1, 2, 7, 30);
        assertEquals(0, SleepTimeController.minutesToWakeUp(dawn, 2, 2));
        assertEquals(0, SleepTimeController.minutesToWakeUp(dawn.plusMinutes(1), 2, 2));
    }

    @Test
    public void startsTheNightAtTheNativeSeasonalBoundary() {
        for (int day : new int[] {2, 34, 65, 96}) {
            GameDate midnight = GameDate.of(1, day, 0, 0);
            GameDate nightfall = midnight.plusMinutes(midnight.getSeason().getNightfallTime());
            assertEquals(0, SleepTimeController.minutesUntilWakeUp(nightfall.plusMinutes(-1)));
            GameDate nextDay = midnight.plusMinutes(GameDate.MINUTES_PER_DAY);
            assertWakeUp(nightfall, nextDay.plusMinutes(nextDay.getSeason().getWakeUpTime()));
        }
    }

    private static void assertWakeUp(GameDate night, GameDate wakeUp) {
        int minutes = SleepTimeController.minutesToWakeUp(night, 4, 2);
        assertEquals(wakeUp, night.plusMinutes(minutes));
    }
}
