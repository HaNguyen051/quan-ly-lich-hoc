package com.example.quanlylichhoc.logic;

import com.example.quanlylichhoc.data.model.Schedule;
import com.example.quanlylichhoc.data.model.Subject;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class ScheduleValidatorTest {

    @Test
    public void validateSubjectRejectsNullAndBlankNames() {
        assertNotNull(ScheduleValidator.validateSubject(null));
        assertNotNull(ScheduleValidator.validateSubject(new Subject(null, null, null, null)));
        assertNotNull(ScheduleValidator.validateSubject(new Subject(" \t ", null, null, null)));
    }

    @Test
    public void validateSubjectAcceptsTrimmedNameWithinLimitAndRejectsLongName() {
        assertNull(ScheduleValidator.validateSubject(new Subject("  Lập trình  ", null, null, null)));
        assertNull(ScheduleValidator.validateSubject(
                new Subject(repeat('M', 100), null, null, null)));
        assertNotNull(ScheduleValidator.validateSubject(
                new Subject(repeat('M', 101), null, null, null)));
    }

    @Test
    public void isValidSubjectColorAcceptsSixDigitHexAndRejectsInvalidValues() {
        assertTrue(ScheduleValidator.isValidSubjectColor("#1F7A6C"));
        assertTrue(ScheduleValidator.isValidSubjectColor(" #abcdef "));
        assertFalse(ScheduleValidator.isValidSubjectColor(null));
        assertFalse(ScheduleValidator.isValidSubjectColor(""));
        assertFalse(ScheduleValidator.isValidSubjectColor("#1F7A6"));
        assertFalse(ScheduleValidator.isValidSubjectColor("#GG7A6C"));
    }

    @Test
    public void validateScheduleRejectsNullAndInvalidDays() {
        assertNotNull(ScheduleValidator.validateSchedule(null));
        assertNotNull(ScheduleValidator.validateSchedule(schedule(0, "07:00", "08:00", 0)));
        assertNotNull(ScheduleValidator.validateSchedule(schedule(8, "07:00", "08:00", 0)));
        assertNull(ScheduleValidator.validateSchedule(schedule(1, "07:00", "08:00", 0)));
        assertNull(ScheduleValidator.validateSchedule(schedule(7, "07:00", "08:00", 0)));
    }

    @Test
    public void validateScheduleRequiresStrictValidTimesAndIncreasingRange() {
        assertNotNull(ScheduleValidator.validateSchedule(schedule(2, "7:00", "08:00", 0)));
        assertNotNull(ScheduleValidator.validateSchedule(schedule(2, "24:00", "25:00", 0)));
        assertNotNull(ScheduleValidator.validateSchedule(schedule(2, "07:00", "07:00", 0)));
        assertNotNull(ScheduleValidator.validateSchedule(schedule(2, "08:00", "07:00", 0)));
        assertNull(ScheduleValidator.validateSchedule(schedule(2, "00:00", "23:59", 0)));
    }

    @Test
    public void validateScheduleAllowsOnlySupportedReminderIntervals() {
        for (int reminder : new int[]{0, 5, 15, 30}) {
            assertNull(ScheduleValidator.validateSchedule(
                    schedule(2, "07:00", "08:00", reminder)));
        }
        assertNotNull(ScheduleValidator.validateSchedule(schedule(2, "07:00", "08:00", 1)));
        assertNotNull(ScheduleValidator.validateSchedule(schedule(2, "07:00", "08:00", -5)));
    }

    @Test
    public void findConflictDetectsFullPartialAndContainedOverlaps() {
        Schedule newSchedule = schedule(2, "09:00", "10:00", 0);

        Schedule fullOverlap = schedule(2, "09:00", "10:00", 0);
        assertSame(fullOverlap, ScheduleValidator.findConflict(
                newSchedule, Collections.singletonList(fullOverlap)));

        Schedule partialOverlap = schedule(2, "09:30", "10:30", 0);
        assertSame(partialOverlap, ScheduleValidator.findConflict(
                newSchedule, Collections.singletonList(partialOverlap)));

        Schedule contained = schedule(2, "09:15", "09:45", 0);
        assertSame(contained, ScheduleValidator.findConflict(
                newSchedule, Collections.singletonList(contained)));
    }

    @Test
    public void findConflictAllowsAdjacentAndDifferentDaySchedules() {
        Schedule newSchedule = schedule(2, "09:00", "10:00", 0);
        Schedule adjacent = schedule(2, "10:00", "11:00", 0);
        Schedule anotherDay = schedule(3, "09:30", "09:45", 0);

        assertNull(ScheduleValidator.findConflict(
                newSchedule, Arrays.asList(adjacent, anotherDay)));
    }

    @Test
    public void findConflictAllowsSchedulesTouchingAtEndTime() {
        Schedule newSchedule = schedule(2, "08:00", "09:30", 0);
        Schedule nextSchedule = schedule(2, "09:30", "10:30", 0);

        assertNull(ScheduleValidator.findConflict(
                newSchedule, Collections.singletonList(nextSchedule)));
    }

    @Test
    public void findConflictIgnoresOverlappingScheduleOnAnotherDay() {
        Schedule newSchedule = schedule(2, "09:00", "10:00", 0);
        Schedule anotherDay = schedule(3, "09:15", "09:45", 0);

        assertNull(ScheduleValidator.findConflict(
                newSchedule, Collections.singletonList(anotherDay)));
    }

    @Test
    public void findConflictSkipsSamePersistedScheduleBeingEdited() {
        Schedule newSchedule = schedule(2, "09:30", "10:30", 0);
        newSchedule.setId(42);
        Schedule existingCopy = schedule(2, "09:00", "11:00", 0);
        existingCopy.setId(42);

        assertNull(ScheduleValidator.findConflict(
                newSchedule, Collections.singletonList(existingCopy)));
    }

    @Test
    public void findConflictDoesNotReportTheScheduleBeingEdited() {
        Schedule editedSchedule = schedule(2, "09:00", "10:00", 0);
        editedSchedule.setId(24);
        Schedule sameStoredSchedule = schedule(2, "09:00", "10:00", 0);
        sameStoredSchedule.setId(24);

        assertNull(ScheduleValidator.findConflict(
                editedSchedule, Collections.singletonList(sameStoredSchedule)));
    }

    @Test
    public void validateScheduleRejectsEndTimeEarlierThanStartTime() {
        assertNotNull(ScheduleValidator.validateSchedule(
                schedule(2, "09:30", "09:29", 0)));
    }

    @Test
    public void validateScheduleRejectsEndTimeEqualToStartTime() {
        assertNotNull(ScheduleValidator.validateSchedule(
                schedule(2, "09:30", "09:30", 0)));
    }

    @Test
    public void validateSubjectRejectsEmptyName() {
        assertNotNull(ScheduleValidator.validateSubject(
                new Subject("", null, null, null)));
    }

    @Test
    public void validateSubjectRejectsWhitespaceOnlyName() {
        assertNotNull(ScheduleValidator.validateSubject(
                new Subject(" \t\n ", null, null, null)));
    }

    @Test
    public void validateScheduleRejectsMalformedTimeFormat() {
        assertNotNull(ScheduleValidator.validateSchedule(
                schedule(2, "9:30", "10:30", 0)));
    }

    @Test
    public void findConflictDoesNotSkipMatchingInvalidIds() {
        Schedule newSchedule = schedule(2, "09:30", "10:30", 0);
        Schedule overlapping = schedule(2, "09:00", "11:00", 0);

        assertSame(overlapping, ScheduleValidator.findConflict(
                newSchedule, Collections.singletonList(overlapping)));
    }

    @Test
    public void findConflictReturnsFirstOverlapAndHandlesNullInputs() {
        Schedule newSchedule = schedule(2, "09:00", "10:00", 0);
        Schedule first = schedule(2, "09:30", "10:30", 0);
        Schedule second = schedule(2, "08:30", "09:30", 0);

        assertSame(first, ScheduleValidator.findConflict(newSchedule, Arrays.asList(first, second)));
        assertNull(ScheduleValidator.findConflict(null, Collections.singletonList(first)));
        assertNull(ScheduleValidator.findConflict(newSchedule, null));
    }

    private static Schedule schedule(int day, String start, String end, int remindBefore) {
        return new Schedule(1, day, start, end, "A1.101", remindBefore);
    }

    private static String repeat(char value, int count) {
        char[] chars = new char[count];
        Arrays.fill(chars, value);
        return new String(chars);
    }
}
