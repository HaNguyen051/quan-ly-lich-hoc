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
    public void reminderOnAnotherWeekdayUsesTheUpcomingDayThisWeek() {
        Calendar now = calendar(2026, Calendar.MARCH, 4, 8, 0);
        Schedule schedule = new Schedule(
                1, Calendar.FRIDAY, "09:00", "10:00", "A1.101", 15);

        long triggerAt = ReminderScheduler.computeNextTriggerTime(
                schedule, now.getTimeInMillis());

        Calendar expected = calendar(2026, Calendar.MARCH, 6, 8, 45);
        assertEquals(expected.getTimeInMillis(), triggerAt);
    }

    @Test
    public void reminderForShortlyAfterMidnightCanFallOnPreviousDate() {
        Calendar now = calendar(2026, Calendar.MARCH, 7, 23, 0);
        Schedule schedule = new Schedule(
                1, Calendar.SUNDAY, "00:10", "01:00", "A1.101", 30);

        long triggerAt = ReminderScheduler.computeNextTriggerTime(
                schedule, now.getTimeInMillis());

        Calendar expected = calendar(2026, Calendar.MARCH, 7, 23, 40);
        assertEquals(expected.getTimeInMillis(), triggerAt);
    }

    @Test
    public void passedSundayReminderMovesToTheFollowingSunday() {
        Calendar now = calendar(2026, Calendar.MARCH, 8, 9, 0);
        Schedule schedule = new Schedule(
                1, Calendar.SUNDAY, "08:00", "09:00", "A1.101", 15);

        long triggerAt = ReminderScheduler.computeNextTriggerTime(
                schedule, now.getTimeInMillis());

        Calendar expected = calendar(2026, Calendar.MARCH, 15, 7, 45);
        assertEquals(expected.getTimeInMillis(), triggerAt);
    }

    @Test
    public void passedSaturdayReminderMovesToTheFollowingSaturday() {
        Calendar now = calendar(2026, Calendar.MARCH, 7, 10, 0);
        Schedule schedule = new Schedule(
                1, Calendar.SATURDAY, "09:00", "10:00", "A1.101", 15);

        long triggerAt = ReminderScheduler.computeNextTriggerTime(
                schedule, now.getTimeInMillis());

        Calendar expected = calendar(2026, Calendar.MARCH, 14, 8, 45);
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

    @Test
    public void oneTimeReminderPlanUsesTwentyFourHourMarkWhenItIsStillAvailable() {
        Calendar now = calendar(2026, Calendar.MARCH, 5, 8, 0);
        Calendar expectedTrigger = calendar(2026, Calendar.MARCH, 5, 10, 0);

        ReminderScheduler.OneTimeReminderPlan plan =
                ReminderScheduler.computeOneTimeReminderPlan(
                        "2026-03-06 10:00", now.getTimeInMillis());

        assertEquals(ReminderScheduler.OneTimeReminderStatus.SCHEDULE_24_HOURS,
                plan.getStatus());
        assertEquals(expectedTrigger.getTimeInMillis(), plan.getTriggerAtMillis());
    }

    @Test
    public void oneTimeReminderPlanFallsBackToOneHourMarkWhenDayMarkPassed() {
        Calendar now = calendar(2026, Calendar.MARCH, 5, 8, 0);
        Calendar expectedTrigger = calendar(2026, Calendar.MARCH, 5, 9, 0);

        ReminderScheduler.OneTimeReminderPlan plan =
                ReminderScheduler.computeOneTimeReminderPlan(
                        "2026-03-05 10:00", now.getTimeInMillis());

        assertEquals(ReminderScheduler.OneTimeReminderStatus.SCHEDULE_1_HOUR,
                plan.getStatus());
        assertEquals(expectedTrigger.getTimeInMillis(), plan.getTriggerAtMillis());
    }

    @Test
    public void oneTimeReminderPlanAllowsOneHourMarkExactlyAtNow() {
        Calendar now = calendar(2026, Calendar.MARCH, 5, 9, 0);

        ReminderScheduler.OneTimeReminderPlan plan =
                ReminderScheduler.computeOneTimeReminderPlan(
                        "2026-03-05 10:00", now.getTimeInMillis());

        assertEquals(ReminderScheduler.OneTimeReminderStatus.SCHEDULE_1_HOUR,
                plan.getStatus());
        assertEquals(now.getTimeInMillis(), plan.getTriggerAtMillis());
    }

    @Test
    public void oneTimeReminderPlanDoesNotScheduleWhenDueInLessThanOneHour() {
        Calendar now = calendar(2026, Calendar.MARCH, 5, 8, 0);

        ReminderScheduler.OneTimeReminderPlan plan =
                ReminderScheduler.computeOneTimeReminderPlan(
                        "2026-03-05 08:30", now.getTimeInMillis());

        assertEquals(ReminderScheduler.OneTimeReminderStatus.TOO_SOON, plan.getStatus());
        assertEquals(-1L, plan.getTriggerAtMillis());
    }

    @Test
    public void oneTimeReminderPlanDoesNotScheduleWhenItemIsAlreadyDue() {
        Calendar now = calendar(2026, Calendar.MARCH, 5, 8, 0);

        ReminderScheduler.OneTimeReminderPlan plan =
                ReminderScheduler.computeOneTimeReminderPlan(
                        "2026-03-05 07:59", now.getTimeInMillis());

        assertEquals(ReminderScheduler.OneTimeReminderStatus.ALREADY_PASSED,
                plan.getStatus());
        assertEquals(-1L, plan.getTriggerAtMillis());
    }

    private static Calendar calendar(int year, int month, int day, int hour, int minute) {
        Calendar value = Calendar.getInstance();
        value.clear();
        value.set(year, month, day, hour, minute, 0);
        return value;
    }
}
