package com.example.quanlylichhoc.logic;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import com.example.quanlylichhoc.data.model.Schedule;
import com.example.quanlylichhoc.receiver.AlarmReceiver;

/**
 * LỚP XỬ LÝ: tính giờ nhắc và đặt / hủy báo thức bằng AlarmManager (slide 7, luồng nhắc lịch).
 *
 * <p>Luồng hoạt động:</p>
 * <ol>
 *     <li>Người dùng lưu buổi học -> màn hình gọi {@link #scheduleReminder(Context, Schedule)}</li>
 *     <li>Đến giờ -> hệ thống gọi {@link AlarmReceiver#onReceive}</li>
 *     <li>AlarmReceiver hiện thông báo rồi gọi lại scheduleReminder để hẹn tuần sau</li>
 *     <li>Máy khởi động lại -> BootReceiver gọi {@link #rescheduleAll(Context)}</li>
 * </ol>
 *
 * <p>Khi sửa buổi học: gọi scheduleReminder (đặt lại sẽ ghi đè báo thức cũ vì cùng requestCode).
 * Khi xóa buổi học / xóa môn: gọi {@link #cancelReminder(Context, long)} TRƯỚC khi xóa trong CSDL.</p>
 *
 * Phụ trách: Nguyễn Thanh Tùng
 */
public final class ReminderScheduler {

    private ReminderScheduler() {
    }

    /**
     * Đặt báo thức nhắc cho một buổi học (lần gần nhất sắp tới).
     * Nếu schedule.isReminderEnabled() == false thì hủy báo thức cũ (nếu có).
     */
    public static void scheduleReminder(Context context, Schedule schedule) {
        // TODO (Tùng):
        //  1. Nếu !schedule.isReminderEnabled() -> cancelReminder(...) rồi return
        //  2. long triggerAt = computeNextTriggerTime(schedule, System.currentTimeMillis());
        //  3. AlarmManager am = context.getSystemService(AlarmManager.class);
        //  4. Android 12+ (API 31): kiểm tra am.canScheduleExactAlarms()
        //       - true  -> am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, buildPendingIntent(...))
        //       - false -> dùng am.setAndAllowWhileIdle(...) (không chính xác bằng) và nhắc người dùng
        //                  vào Cài đặt bật quyền (Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
    }

    /** Hủy báo thức của một buổi học. */
    public static void cancelReminder(Context context, long scheduleId) {
        // TODO (Tùng): am.cancel(buildPendingIntent(context, scheduleId, ...)) với cùng requestCode
    }

    /** Đặt lại báo thức cho TẤT CẢ buổi học (gọi khi khởi động lại máy hoặc đổi cài đặt nhắc). */
    public static void rescheduleAll(Context context) {
        // TODO (Tùng): duyệt new ScheduleDao(context).getAll() và gọi scheduleReminder cho từng buổi
    }

    /**
     * Tính thời điểm (millis) cần nhắc lần tới cho buổi học.
     *
     * <p>Ví dụ: buổi học Thứ 3 lúc 07:00, nhắc trước 15 phút -> Thứ 3 gần nhất lúc 06:45.
     * Nếu thời điểm đó đã qua trong tuần này thì cộng thêm 7 ngày.</p>
     *
     * @param nowMillis thời điểm hiện tại (truyền vào để dễ viết Unit Test)
     */
    public static long computeNextTriggerTime(Schedule schedule, long nowMillis) {
        // TODO (Tùng): dùng Calendar:
        //  - set DAY_OF_WEEK = schedule.getDayOfWeek(), HOUR_OF_DAY/MINUTE theo startTime, SECOND = 0
        //  - trừ schedule.getRemindBefore() phút
        //  - nếu <= nowMillis thì add(Calendar.WEEK_OF_YEAR, 1)
        return nowMillis;
    }

    /**
     * Tạo PendingIntent gửi tới AlarmReceiver. Dùng id buổi học làm requestCode
     * để mỗi buổi học có một báo thức riêng, đặt lại sẽ ghi đè, hủy sẽ đúng cái.
     */
    static PendingIntent buildPendingIntent(Context context, long scheduleId) {
        Intent intent = new Intent(context, AlarmReceiver.class);
        intent.setAction(AlarmReceiver.ACTION_CLASS_REMINDER);
        intent.putExtra(AlarmReceiver.EXTRA_SCHEDULE_ID, scheduleId);
        return PendingIntent.getBroadcast(context, (int) scheduleId, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
