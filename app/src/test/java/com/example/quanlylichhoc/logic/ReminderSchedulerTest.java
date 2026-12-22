package com.example.quanlylichhoc.logic;

import com.example.quanlylichhoc.data.model.Schedule;

import org.junit.Test;

import java.util.Calendar;

import static org.junit.Assert.assertEquals;

public class ReminderSchedulerTest {

    @Test
    public void reminderTimeThatHasPassedTodayMovesToNextWeek() {
        Calendar now = calendar(2026, Calendar.MARCH, 5, 10, 0);
        Schedule schedule = new Schedule(
                1, Calendar.THURSDAY, "09:00", "10:00", "A1.101", 15);

        long triggerAt = ReminderScheduler.computeNextTriggerTime(
                schedule, now.getTimeInMillis());

        Calendar expected = calendar(2026, Calendar.MARCH, 12, 8, 45);
        assertEquals(expected.getTimeInMillis(), triggerAt);
    }

    @Test
    public void upcomingReminderTimeTodayStaysInCurrentWeek() {
        Calendar now = calendar(2026, Calendar.MARCH, 5, 8, 0);
        Schedule schedule = new Schedule(
                1, Calendar.THURSDAY, "09:00", "10:00", "A1.101", 15);

        long triggerAt = ReminderScheduler.computeNextTriggerTime(
                schedule, now.getTimeInMillis());

        Calendar expected = calendar(2026, Calendar.MARCH, 5, 8, 45);
        assertEquals(expected.getTimeInMillis(), triggerAt);
    }

    @Test
    public void oneTimeReminderReturnsNoTriggerWhenReminderTimeHasPassed() {
        Calendar now = calendar(2026, Calendar.MARCH, 5, 9, 1);

        assertEquals(-1L, ReminderScheduler.computeOneTimeTriggerTime(
                "2026-03-05 10:00", 60, now.getTimeInMillis()));
    }

    @Test
    public void oneTimeReminderAllowsTriggerExactlyAtNow() {
        Calendar now = calendar(2026, Calendar.MARCH, 5, 9, 30);

        assertEquals(now.getTimeInMillis(), ReminderScheduler.computeOneTimeTriggerTime(
                "2026-03-05 10:00", 30, now.getTimeInMillis()));
    }

    @Test
    public void oneTimeReminderCanCrossMidnight() {
        Calendar now = calendar(2026, Calendar.MARCH, 5, 20, 0);
        Calendar expected = calendar(2026, Calendar.MARCH, 5, 23, 30);

        assertEquals(expected.getTimeInMillis(), ReminderScheduler.computeOneTimeTriggerTime(
                "2026-03-06 00:30", 60, now.getTimeInMillis()));
    }

    @Test
    public void oneTimeReminderRejectsInvalidDateTimeAndReminderInterval() {
        Calendar now = calendar(2026, Calendar.MARCH, 5, 9, 0);

        assertEquals(-1L, ReminderScheduler.computeOneTimeTriggerTime(
                "2026-02-30 10:00", 30, now.getTimeInMillis()));
        assertEquals(-1L, ReminderScheduler.computeOneTimeTriggerTime(
                "2026-03-05", 30, now.getTimeInMillis()));
        assertEquals(-1L, ReminderScheduler.computeOneTimeTriggerTime(
                "2026-3-05 10:00", 30, now.getTimeInMillis()));
        assertEquals(-1L, ReminderScheduler.computeOneTimeTriggerTime(
                "2026-03-05 10:00", -1, now.getTimeInMillis()));
    }

    private static Calendar calendar(int year, int month, int day, int hour, int minute) {
        Calendar value = Calendar.getInstance();
        value.clear();
        value.set(year, month, day, hour, minute, 0);
        return value;
    }
}
