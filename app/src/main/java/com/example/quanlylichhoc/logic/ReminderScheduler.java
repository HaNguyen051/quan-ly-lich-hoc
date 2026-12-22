package com.example.quanlylichhoc.logic;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

import com.example.quanlylichhoc.data.dao.AssignmentDao;
import com.example.quanlylichhoc.data.dao.ExamDao;
import com.example.quanlylichhoc.data.dao.ScheduleDao;
import com.example.quanlylichhoc.data.model.Assignment;
import com.example.quanlylichhoc.data.model.Exam;
import com.example.quanlylichhoc.data.model.Schedule;
import com.example.quanlylichhoc.receiver.AlarmReceiver;
import com.example.quanlylichhoc.util.DateTimeUtils;

import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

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

    /** Khoảng nhắc một lần cho lịch thi và bài tập: 24 giờ trước thời điểm đã lưu. */
    public static final int ONE_TIME_REMINDER_MINUTES_BEFORE = 24 * 60;
    /** Mốc nhắc dự phòng khi mốc 24 giờ đã qua. */
    public static final int FALLBACK_REMINDER_MINUTES_BEFORE = 60;

    private static final String DATE_TIME_PATTERN = "yyyy-MM-dd HH:mm";
    private static final Pattern DATE_TIME_FORMAT_PATTERN =
            Pattern.compile("[0-9]{4}-[0-9]{2}-[0-9]{2} [0-9]{2}:[0-9]{2}");

    /** Kết quả đặt một lịch nhắc; DISABLED có nghĩa là báo thức cũ đã được hủy. */
    public enum ScheduleResult {
        SCHEDULED,
        SCHEDULED_INEXACT,
        TOO_SOON,
        DISABLED,
        PERMISSION_REQUIRED,
        FAILED
    }

    /** Kết quả thuần khi chọn thời điểm nhắc một lần. */
    public enum OneTimeReminderStatus {
        SCHEDULE_24_HOURS,
        SCHEDULE_1_HOUR,
        TOO_SOON,
        ALREADY_PASSED,
        INVALID
    }

    /** Kết quả chọn mốc nhắc, có thể kiểm thử mà không cần Android framework. */
    public static final class OneTimeReminderPlan {
        private final OneTimeReminderStatus status;
        private final long triggerAtMillis;

        private OneTimeReminderPlan(OneTimeReminderStatus status, long triggerAtMillis) {
            this.status = status;
            this.triggerAtMillis = triggerAtMillis;
        }

        public OneTimeReminderStatus getStatus() {
            return status;
        }

        public long getTriggerAtMillis() {
            return triggerAtMillis;
        }
    }

    /** Thống kê kết quả khi đặt lại mọi loại lịch nhắc. */
    public static final class RescheduleSummary {
        private int scheduled;
        private int scheduledInexact;
        private int disabled;
        private int permissionRequired;
        private int failed;

        private void add(ScheduleResult result) {
            switch (result) {
                case SCHEDULED:
                    scheduled++;
                    break;
                case SCHEDULED_INEXACT:
                    scheduledInexact++;
                    break;
                case TOO_SOON:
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
        public int getScheduledInexact() { return scheduledInexact; }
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
            long triggerAt = computeNextTriggerTime(schedule, System.currentTimeMillis());
            if (!canScheduleExactAlarms(context)) {
                Log.w(TAG, "Exact-alarm permission is missing for schedule "
                        + schedule.getId() + "; scheduling an inexact reminder.");
                return setInexactAlarm(alarmManager, triggerAt, pendingIntent,
                        "schedule " + schedule.getId());
            }

            try {
                alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent);
                return ScheduleResult.SCHEDULED;
            } catch (SecurityException exception) {
                Log.w(TAG, "Exact-alarm permission was denied; attempting an inexact reminder.",
                        exception);
                return setInexactAlarm(alarmManager, triggerAt, pendingIntent,
                        "schedule " + schedule.getId());
            }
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

    /** Đặt báo thức một lần cho lịch thi, trước giờ thi 24 giờ. */
    public static ScheduleResult scheduleExamReminder(Context context, Exam exam) {
        if (context == null || exam == null || exam.getId() <= 0) {
            Log.e(TAG, "Cannot schedule exam reminder without a context and persisted exam ID.");
            return ScheduleResult.FAILED;
        }
        String dateTime = combineDateTime(exam.getExamDate(), exam.getExamTime());
        return scheduleOneTimeReminder(context, exam.getId(), dateTime,
                AlarmReceiver.ACTION_EXAM_REMINDER, AlarmReceiver.EXTRA_EXAM_ID);
    }

    /** Hủy báo thức của một lịch thi. */
    public static ScheduleResult cancelExamReminder(Context context, long examId) {
        return cancelOneTimeReminder(context, examId,
                AlarmReceiver.ACTION_EXAM_REMINDER, AlarmReceiver.EXTRA_EXAM_ID);
    }

    /** Đặt báo thức một lần cho bài tập chưa hoàn thành, trước hạn nộp 24 giờ. */
    public static ScheduleResult scheduleAssignmentReminder(Context context,
                                                            Assignment assignment) {
        if (context == null || assignment == null || assignment.getId() <= 0) {
            Log.e(TAG, "Cannot schedule assignment reminder without a context and persisted ID.");
            return ScheduleResult.FAILED;
        }
        if (assignment.isDone()) {
            return cancelAssignmentReminder(context, assignment.getId());
        }
        return scheduleOneTimeReminder(context, assignment.getId(), assignment.getDeadline(),
                AlarmReceiver.ACTION_ASSIGNMENT_REMINDER, AlarmReceiver.EXTRA_ASSIGNMENT_ID);
    }

    /** Hủy báo thức của một bài tập. */
    public static ScheduleResult cancelAssignmentReminder(Context context, long assignmentId) {
        return cancelOneTimeReminder(context, assignmentId,
                AlarmReceiver.ACTION_ASSIGNMENT_REMINDER, AlarmReceiver.EXTRA_ASSIGNMENT_ID);
    }

    private static ScheduleResult scheduleOneTimeReminder(Context context, long id,
                                                          String dateTime, String action,
                                                          String extraName) {
        AlarmManager alarmManager = context.getSystemService(AlarmManager.class);
        if (alarmManager == null) {
            Log.e(TAG, "AlarmManager service is unavailable.");
            return ScheduleResult.FAILED;
        }

        try {
            PendingIntent pendingIntent = buildOneTimePendingIntent(
                    context, id, action, extraName);
            alarmManager.cancel(pendingIntent);

            OneTimeReminderPlan plan =
                    computeOneTimeReminderPlan(dateTime, System.currentTimeMillis());
            if (plan.getStatus() == OneTimeReminderStatus.INVALID) {
                pendingIntent.cancel();
                Log.e(TAG, "Cannot schedule one-time reminder with invalid date/time for ID " + id);
                return ScheduleResult.FAILED;
            }
            if (plan.getStatus() == OneTimeReminderStatus.ALREADY_PASSED) {
                pendingIntent.cancel();
                return ScheduleResult.DISABLED;
            }
            if (plan.getStatus() == OneTimeReminderStatus.TOO_SOON) {
                pendingIntent.cancel();
                return ScheduleResult.TOO_SOON;
            }
            long triggerAt = plan.getTriggerAtMillis();
            if (!canScheduleExactAlarms(context)) {
                Log.w(TAG, "Exact-alarm permission is missing for one-time reminder " + id
                        + "; scheduling an inexact reminder.");
                return setInexactAlarm(alarmManager, triggerAt, pendingIntent,
                        "one-time reminder " + id);
            }

            try {
                alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent);
                return ScheduleResult.SCHEDULED;
            } catch (SecurityException exception) {
                Log.w(TAG, "Exact-alarm permission was denied; attempting an inexact reminder.",
                        exception);
                return setInexactAlarm(alarmManager, triggerAt, pendingIntent,
                        "one-time reminder " + id);
            }
        } catch (RuntimeException exception) {
            Log.e(TAG, "Failed to schedule one-time reminder for ID " + id, exception);
            return ScheduleResult.FAILED;
        }
    }

    private static ScheduleResult setInexactAlarm(AlarmManager alarmManager, long triggerAt,
                                                  PendingIntent pendingIntent,
                                                  String reminderDescription) {
        try {
            alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent);
            return ScheduleResult.SCHEDULED_INEXACT;
        } catch (RuntimeException exception) {
            Log.e(TAG, "Failed to schedule inexact " + reminderDescription, exception);
            return ScheduleResult.FAILED;
        }
    }

    private static ScheduleResult cancelOneTimeReminder(Context context, long id,
                                                        String action, String extraName) {
        if (context == null || id <= 0) {
            Log.e(TAG, "Cannot cancel one-time reminder without a context and valid ID.");
            return ScheduleResult.FAILED;
        }
        AlarmManager alarmManager = context.getSystemService(AlarmManager.class);
        if (alarmManager == null) {
            Log.e(TAG, "AlarmManager service is unavailable; reminder was not cancelled.");
            return ScheduleResult.FAILED;
        }
        try {
            PendingIntent pendingIntent = buildOneTimePendingIntent(
                    context, id, action, extraName);
            alarmManager.cancel(pendingIntent);
            pendingIntent.cancel();
            return ScheduleResult.DISABLED;
        } catch (RuntimeException exception) {
            Log.e(TAG, "Failed to cancel one-time reminder for ID " + id, exception);
            return ScheduleResult.FAILED;
        }
    }

    /**
     * Tính giờ nhắc một lần từ chuỗi yyyy-MM-dd HH:mm.
     *
     * @return thời điểm nhắc (millis), hoặc -1 nếu dữ liệu sai hay giờ nhắc đã qua
     */
    public static long computeOneTimeTriggerTime(String dateTime, int remindBeforeMinutes,
                                                 long nowMillis) {
        if (remindBeforeMinutes < 0) {
            return -1L;
        }
        Date scheduledTime = parseDateTime(dateTime);
        if (scheduledTime == null) {
            return -1L;
        }
        long triggerAt = scheduledTime.getTime() - remindBeforeMinutes * 60_000L;
        return triggerAt < nowMillis ? -1L : triggerAt;
    }

    /**
     * Chọn nhắc trước 24 giờ; nếu mốc đó đã qua thì chọn trước 1 giờ.
     * Nếu hạn chưa tới nhưng mốc 1 giờ cũng đã qua, không đặt nhắc.
     */
    public static OneTimeReminderPlan computeOneTimeReminderPlan(String dateTime,
                                                                 long nowMillis) {
        Date dueTime = parseDateTime(dateTime);
        if (dueTime == null) {
            return new OneTimeReminderPlan(OneTimeReminderStatus.INVALID, -1L);
        }

        long dueAt = dueTime.getTime();
        long dayBefore = dueAt
                - ONE_TIME_REMINDER_MINUTES_BEFORE * 60_000L;
        if (dayBefore >= nowMillis) {
            return new OneTimeReminderPlan(OneTimeReminderStatus.SCHEDULE_24_HOURS, dayBefore);
        }

        long hourBefore = dueAt - FALLBACK_REMINDER_MINUTES_BEFORE * 60_000L;
        if (hourBefore >= nowMillis) {
            return new OneTimeReminderPlan(OneTimeReminderStatus.SCHEDULE_1_HOUR, hourBefore);
        }

        OneTimeReminderStatus status = dueAt > nowMillis
                ? OneTimeReminderStatus.TOO_SOON
                : OneTimeReminderStatus.ALREADY_PASSED;
        return new OneTimeReminderPlan(status, -1L);
    }

    private static Date parseDateTime(String dateTime) {
        if (dateTime == null || !DATE_TIME_FORMAT_PATTERN.matcher(dateTime).matches()) {
            return null;
        }
        SimpleDateFormat format = new SimpleDateFormat(DATE_TIME_PATTERN, Locale.US);
        format.setLenient(false);
        ParsePosition position = new ParsePosition(0);
        Date parsed = format.parse(dateTime, position);
        return parsed != null && position.getIndex() == dateTime.length() ? parsed : null;
    }

    private static String combineDateTime(String date, String time) {
        if (date == null || time == null) {
            return null;
        }
        return date + " " + time;
    }

    private static PendingIntent buildOneTimePendingIntent(Context context, long id,
                                                           String action, String extraName) {
        Intent intent = new Intent(context, AlarmReceiver.class);
        intent.setAction(action);
        intent.putExtra(extraName, id);
        // Distinct actions are part of PendingIntent identity, so IDs may match class reminder IDs.
        return PendingIntent.getBroadcast(context, (int) id, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /**
     * Đặt lại báo thức cho tất cả buổi học, lịch thi và bài tập. PendingIntent ổn định
     * theo loại bản ghi và ID nên gọi nhiều lần không tạo ra báo thức trùng.
     */
    public static RescheduleSummary rescheduleAll(Context context) {
        RescheduleSummary summary = new RescheduleSummary();
        if (context == null) {
            Log.e(TAG, "Cannot reschedule reminders without a context.");
            summary.add(ScheduleResult.FAILED);
            return summary;
        }

        try {
            for (Schedule schedule : new ScheduleDao(context).getAll()) {
                summary.add(scheduleReminder(context, schedule));
            }
        } catch (RuntimeException exception) {
            Log.e(TAG, "Failed to load schedules while rescheduling reminders.", exception);
            summary.add(ScheduleResult.FAILED);
        }

        try {
            for (Exam exam : new ExamDao(context).getAll()) {
                summary.add(scheduleExamReminder(context, exam));
            }
        } catch (RuntimeException exception) {
            Log.e(TAG, "Failed to load exams while rescheduling reminders.", exception);
            summary.add(ScheduleResult.FAILED);
        }

        try {
            for (Assignment assignment : new AssignmentDao(context).getAll()) {
                summary.add(scheduleAssignmentReminder(context, assignment));
            }
        } catch (RuntimeException exception) {
            Log.e(TAG, "Failed to load assignments while rescheduling reminders.", exception);
            summary.add(ScheduleResult.FAILED);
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
