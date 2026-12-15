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

    private static Calendar calendar(int year, int month, int day, int hour, int minute) {
        Calendar value = Calendar.getInstance();
        value.clear();
        value.set(year, month, day, hour, minute, 0);
        return value;
    }
}
