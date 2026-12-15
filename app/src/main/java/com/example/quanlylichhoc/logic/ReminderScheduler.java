package com.example.quanlylichhoc.logic;

import android.app.PendingIntent;
import android.app.AlarmManager;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

import com.example.quanlylichhoc.data.dao.ScheduleDao;
import com.example.quanlylichhoc.data.model.Schedule;
import com.example.quanlylichhoc.receiver.AlarmReceiver;
import com.example.quanlylichhoc.util.DateTimeUtils;

import java.util.Calendar;
import java.util.List;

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
 * <p>Khi sửa buổi học: gọi scheduleReminder sau khi cập nhật CSDL thành công (báo thức cũ
 * được thay bằng báo thức mới). Khi xóa buổi học: chỉ gọi cancelReminder sau khi xóa CSDL
 * thành công để không mất nhắc nếu thao tác xóa thất bại.</p>
 *
 * Phụ trách: Nguyễn Thanh Tùng
 */
public final class ReminderScheduler {

    private static final String TAG = "ReminderScheduler";

    /** Kết quả đặt một lịch nhắc; DISABLED có nghĩa là báo thức cũ đã được hủy. */
    public enum ScheduleResult {
        SCHEDULED,
        DISABLED,
        PERMISSION_REQUIRED,
        FAILED
    }

    /** Thống kê kết quả khi đặt lại lịch nhắc cho toàn bộ các buổi học. */
    public static final class RescheduleSummary {
        private int scheduled;
        private int disabled;
        private int permissionRequired;
        private int failed;

        private void add(ScheduleResult result) {
            switch (result) {
                case SCHEDULED:
                    scheduled++;
                    break;
                case DISABLED:
                    disabled++;
                    break;
                case PERMISSION_REQUIRED:
                    permissionRequired++;
                    break;
                case FAILED:
                    failed++;
                    break;
            }
        }

        public int getScheduled() { return scheduled; }
        public int getDisabled() { return disabled; }
        public int getPermissionRequired() { return permissionRequired; }
        public int getFailed() { return failed; }
    }

    private ReminderScheduler() {
    }

    /**
     * Đặt hoặc cập nhật báo thức cho một buổi học (lần gần nhất sắp tới).
     * Cùng một ID luôn dùng cùng PendingIntent, nên lịch cũ sẽ được thay thế.
     * Nếu nhắc bị tắt, báo thức cũ sẽ bị hủy.
     */
    public static ScheduleResult scheduleReminder(Context context, Schedule schedule) {
        if (context == null || schedule == null || schedule.getId() <= 0) {
            Log.e(TAG, "Cannot schedule reminder without a context and a persisted schedule ID.");
            return ScheduleResult.FAILED;
        }

        AlarmManager alarmManager = context.getSystemService(AlarmManager.class);
        if (alarmManager == null) {
            Log.e(TAG, "AlarmManager service is unavailable.");
            return ScheduleResult.FAILED;
        }

        try {
            PendingIntent pendingIntent = buildPendingIntent(context, schedule.getId());
            if (!schedule.isReminderEnabled()) {
                alarmManager.cancel(pendingIntent);
                pendingIntent.cancel();
                return ScheduleResult.DISABLED;
            }

            // Xóa lịch cũ trước khi tạo lịch mới để khi dữ liệu thay đổi hoặc đặt lịch lỗi,
            // báo thức cũ không tiếp tục nhắc theo giờ/thông tin đã lỗi thời.
            alarmManager.cancel(pendingIntent);
            if (!canScheduleExactAlarms(context)) {
                Log.w(TAG, "Exact-alarm permission is required for schedule " + schedule.getId());
                return ScheduleResult.PERMISSION_REQUIRED;
            }

            long triggerAt = computeNextTriggerTime(schedule, System.currentTimeMillis());
            alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent);
            return ScheduleResult.SCHEDULED;
        } catch (SecurityException exception) {
            Log.w(TAG, "Exact-alarm permission was denied while scheduling.", exception);
            return ScheduleResult.PERMISSION_REQUIRED;
        } catch (RuntimeException exception) {
            Log.e(TAG, "Failed to schedule reminder for schedule " + schedule.getId(), exception);
            return ScheduleResult.FAILED;
        }
    }

    /** Hủy báo thức của một buổi học. */
    public static void cancelReminder(Context context, long scheduleId) {
        if (context == null || scheduleId <= 0) {
            Log.e(TAG, "Cannot cancel reminder without a context and a valid schedule ID.");
            return;
        }

        AlarmManager alarmManager = context.getSystemService(AlarmManager.class);
        if (alarmManager == null) {
            Log.e(TAG, "AlarmManager service is unavailable; reminder was not cancelled.");
            return;
        }
        PendingIntent pendingIntent = buildPendingIntent(context, scheduleId);
        alarmManager.cancel(pendingIntent);
        pendingIntent.cancel();
    }

    /**
     * Đặt lại báo thức cho TẤT CẢ buổi học. Lịch của cùng một ID được thay thế
     * bởi PendingIntent ổn định, nên gọi nhiều lần không tạo ra báo thức trùng.
     */
    public static RescheduleSummary rescheduleAll(Context context) {
        RescheduleSummary summary = new RescheduleSummary();
        if (context == null) {
            Log.e(TAG, "Cannot reschedule reminders without a context.");
            summary.add(ScheduleResult.FAILED);
            return summary;
        }

        final List<Schedule> schedules;
        try {
            schedules = new ScheduleDao(context).getAll();
        } catch (RuntimeException exception) {
            Log.e(TAG, "Failed to load schedules while rescheduling reminders.", exception);
            summary.add(ScheduleResult.FAILED);
            return summary;
        }

        for (Schedule schedule : schedules) {
            summary.add(scheduleReminder(context, schedule));
        }
        return summary;
    }

    /** Android 12+ yêu cầu người dùng cho phép app đặt exact alarm. */
    public static boolean canScheduleExactAlarms(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return true;
        }
        AlarmManager alarmManager = context.getSystemService(AlarmManager.class);
        return alarmManager != null && alarmManager.canScheduleExactAlarms();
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
        if (schedule == null || schedule.getDayOfWeek() < Calendar.SUNDAY
                || schedule.getDayOfWeek() > Calendar.SATURDAY
                || schedule.getRemindBefore() < 0) {
            throw new IllegalArgumentException("Schedule day or reminder interval is invalid.");
        }

        int startTimeMinutes = DateTimeUtils.timeToMinutes(schedule.getStartTime());
        if (startTimeMinutes < 0) {
            throw new IllegalArgumentException("Schedule start time must use HH:mm format.");
        }

        Calendar trigger = Calendar.getInstance();
        trigger.setTimeInMillis(nowMillis);
        trigger.set(Calendar.DAY_OF_WEEK, schedule.getDayOfWeek());
        trigger.set(Calendar.HOUR_OF_DAY, startTimeMinutes / 60);
        trigger.set(Calendar.MINUTE, startTimeMinutes % 60);
        trigger.set(Calendar.SECOND, 0);
        trigger.set(Calendar.MILLISECOND, 0);
        trigger.add(Calendar.MINUTE, -schedule.getRemindBefore());

        // Bao gồm đúng thời điểm hiện tại ở nhánh "đã trôi qua", tránh đặt
        // alarm ngay lập tức và gửi thông báo muộn trong cùng một buổi.
        if (trigger.getTimeInMillis() <= nowMillis) {
            trigger.add(Calendar.WEEK_OF_YEAR, 1);
        }
        return trigger.getTimeInMillis();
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
