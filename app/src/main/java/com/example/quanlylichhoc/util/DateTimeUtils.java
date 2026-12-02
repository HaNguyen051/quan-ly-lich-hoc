package com.example.quanlylichhoc.util;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

/**
 * Các hàm xử lý ngày giờ dùng chung cho cả nhóm.
 *
 * <p><b>Quy ước định dạng lưu trong CSDL (bắt buộc dùng đúng):</b></p>
 * <ul>
 *     <li>Giờ: "HH:mm" (vd "07:00", "13:30")</li>
 *     <li>Ngày: "yyyy-MM-dd" (vd "2026-11-08")</li>
 *     <li>Ngày giờ: "yyyy-MM-dd HH:mm"</li>
 * </ul>
 * Lưu đúng định dạng này thì so sánh / ORDER BY chuỗi trong SQLite sẽ ra đúng thứ tự thời gian.
 *
 * <p><b>Quy ước thứ trong tuần</b> (giống java.util.Calendar):
 * 2 = Thứ 2, 3 = Thứ 3, ..., 7 = Thứ 7, 1 = Chủ nhật.</p>
 *
 * <p>Lưu ý: app hỗ trợ từ Android 7.0 (API 24) nên KHÔNG dùng java.time (LocalDate, LocalTime...)
 * vì cần API 26. Dùng Calendar và các hàm trong lớp này.</p>
 */
public final class DateTimeUtils {

    public static final String PATTERN_TIME = "HH:mm";
    public static final String PATTERN_DATE = "yyyy-MM-dd";
    public static final String PATTERN_DATE_TIME = "yyyy-MM-dd HH:mm";

    /** Thứ tự hiển thị các ngày trên thanh chọn thứ: T2 -> CN. */
    public static final int[] WEEK_DAYS = {
            Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY, Calendar.THURSDAY,
            Calendar.FRIDAY, Calendar.SATURDAY, Calendar.SUNDAY
    };

    private DateTimeUtils() {
        // Lớp tiện ích, không tạo đối tượng
    }

    /** Ngày hôm nay dạng "yyyy-MM-dd". */
    public static String today() {
        return format(Calendar.getInstance(), PATTERN_DATE);
    }

    /** Thời điểm hiện tại dạng "yyyy-MM-dd HH:mm". */
    public static String now() {
        return format(Calendar.getInstance(), PATTERN_DATE_TIME);
    }

    /** Thứ của hôm nay theo quy ước 2..7, 1 = CN. */
    public static int getTodayDayOfWeek() {
        return Calendar.getInstance().get(Calendar.DAY_OF_WEEK);
    }

    /** Nhãn ngắn: "T2" ... "T7", "CN" (dùng cho thanh chọn thứ). */
    public static String getShortDayLabel(int dayOfWeek) {
        return dayOfWeek == Calendar.SUNDAY ? "CN" : "T" + dayOfWeek;
    }

    /** Nhãn vừa: "Thứ 2" ... "Thứ 7", "Chủ nhật". */
    public static String getDayLabel(int dayOfWeek) {
        return dayOfWeek == Calendar.SUNDAY ? "Chủ nhật" : "Thứ " + dayOfWeek;
    }

    /** Tiêu đề màn Hôm nay, vd "Thứ 3, 03/11". */
    public static String getTodayHeader() {
        Calendar now = Calendar.getInstance();
        return getDayLabel(now.get(Calendar.DAY_OF_WEEK)) + ", " + format(now, "dd/MM");
    }

    /** Đổi "HH:mm" sang số phút tính từ 00:00, vd "07:30" -> 450. Trả về -1 nếu sai định dạng. */
    public static int timeToMinutes(String time) {
        if (time == null) return -1;
        String[] parts = time.trim().split(":");
        if (parts.length != 2) return -1;
        try {
            int hour = Integer.parseInt(parts[0]);
            int minute = Integer.parseInt(parts[1]);
            if (hour < 0 || hour > 23 || minute < 0 || minute > 59) return -1;
            return hour * 60 + minute;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** Đổi giờ, phút sang chuỗi "HH:mm" (dùng sau khi chọn ở TimePickerDialog). */
    public static String formatTime(int hour, int minute) {
        return String.format(Locale.US, "%02d:%02d", hour, minute);
    }

    /** Đổi năm, tháng (0-11, như DatePickerDialog trả về), ngày sang "yyyy-MM-dd". */
    public static String formatDate(int year, int month0, int day) {
        return String.format(Locale.US, "%04d-%02d-%02d", year, month0 + 1, day);
    }

    /** Đọc chuỗi theo pattern thành Calendar, trả về null nếu sai định dạng. */
    public static Calendar parse(String value, String pattern) {
        if (value == null) return null;
        SimpleDateFormat sdf = new SimpleDateFormat(pattern, Locale.US);
        sdf.setLenient(false);
        try {
            Calendar c = Calendar.getInstance();
            c.setTime(sdf.parse(value));
            return c;
        } catch (ParseException e) {
            return null;
        }
    }

    /** Định dạng Calendar theo pattern. */
    public static String format(Calendar calendar, String pattern) {
        return new SimpleDateFormat(pattern, Locale.US).format(calendar.getTime());
    }
}
