package de.omegazirkel.risingworld.adminutils;

import net.risingworld.api.utils.GameDate;

/** Resolves the wake-up time for the morning that follows the current night. */
public final class SleepTimeController {
    private SleepTimeController() {
    }

    public static int minutesToWakeUp(GameDate now, int onlinePlayers, int sleepingPlayers) {
        if (onlinePlayers < 2 || sleepingPlayers < (onlinePlayers + 1) / 2) {
            return 0;
        }
        return minutesUntilWakeUp(now);
    }

    public static int minutesUntilWakeUp(GameDate now) {
        int minutes = now.getTimeOfDay();
        if (minutes >= now.getSeason().getNightfallTime()) {
            int untilMidnight = GameDate.MINUTES_PER_DAY - minutes;
            return untilMidnight + now.plusMinutes(untilMidnight).getSeason().getWakeUpTime();
        }
        return Math.max(0, now.getSeason().getWakeUpTime() - minutes);
    }
}
