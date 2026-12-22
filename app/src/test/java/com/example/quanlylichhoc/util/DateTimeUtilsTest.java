package com.example.quanlylichhoc.util;

import org.junit.Test;

import java.util.Calendar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

public class DateTimeUtilsTest {

    @Test
    public void parseTimeReturnsExpectedHourAndMinute() {
        Calendar parsed = DateTimeUtils.parse("07:05", DateTimeUtils.PATTERN_TIME);

        assertNotNull(parsed);
        assertEquals(7, parsed.get(Calendar.HOUR_OF_DAY));
        assertEquals(5, parsed.get(Calendar.MINUTE));
    }

    @Test
    public void formatTimeZeroPadsHourAndMinute() {
        assertEquals("07:05", DateTimeUtils.formatTime(7, 5));
    }

    @Test
    public void timeToMinutesConvertsValidTime() {
        assertEquals(425, DateTimeUtils.timeToMinutes("07:05"));
    }

    @Test
    public void parseDateReturnsExpectedCalendarDate() {
        Calendar parsed = DateTimeUtils.parse("2026-03-08", DateTimeUtils.PATTERN_DATE);

        assertNotNull(parsed);
        assertEquals(2026, parsed.get(Calendar.YEAR));
        assertEquals(Calendar.MARCH, parsed.get(Calendar.MONTH));
        assertEquals(8, parsed.get(Calendar.DAY_OF_MONTH));
    }

    @Test
    public void parseDateRejectsInvalidCalendarDay() {
        assertNull(DateTimeUtils.parse("2026-02-30", DateTimeUtils.PATTERN_DATE));
    }

    @Test
    public void formatDateUsesYearMonthDayOrder() {
        assertEquals("2026-03-08", DateTimeUtils.formatDate(2026, Calendar.MARCH, 8));
    }

    @Test
    public void getDayLabelReturnsWeekdayName() {
        assertEquals("Thứ 2", DateTimeUtils.getDayLabel(Calendar.MONDAY));
    }

    @Test
    public void getDayLabelReturnsSaturdayName() {
        assertEquals("Thứ 7", DateTimeUtils.getDayLabel(Calendar.SATURDAY));
    }

    @Test
    public void getDayLabelReturnsSundayName() {
        assertEquals("Chủ nhật", DateTimeUtils.getDayLabel(Calendar.SUNDAY));
    }

    @Test
    public void getShortDayLabelReturnsWeekdayName() {
        assertEquals("T2", DateTimeUtils.getShortDayLabel(Calendar.MONDAY));
    }

    @Test
    public void getShortDayLabelReturnsSaturdayName() {
        assertEquals("T7", DateTimeUtils.getShortDayLabel(Calendar.SATURDAY));
    }

    @Test
    public void getShortDayLabelReturnsSundayName() {
        assertEquals("CN", DateTimeUtils.getShortDayLabel(Calendar.SUNDAY));
    }
}
