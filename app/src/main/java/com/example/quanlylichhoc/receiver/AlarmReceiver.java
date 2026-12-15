package com.example.quanlylichhoc.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.example.quanlylichhoc.R;
import com.example.quanlylichhoc.data.dao.ScheduleDao;
import com.example.quanlylichhoc.data.model.Schedule;
import com.example.quanlylichhoc.logic.ReminderScheduler;
import com.example.quanlylichhoc.util.NotificationHelper;

/**
 * Nhận sự kiện báo thức từ AlarmManager khi đến giờ nhắc (bước 3 - 4 trong luồng nhắc lịch, slide 7).
 * Đã khai báo trong AndroidManifest.xml.
 *
 * Phụ trách: Nguyễn Thanh Tùng
 */
public class AlarmReceiver extends BroadcastReceiver {

    private static final String TAG = "AlarmReceiver";

    /** Action của báo thức nhắc buổi học. */
    public static final String ACTION_CLASS_REMINDER = "com.example.quanlylichhoc.ACTION_CLASS_REMINDER";

    /** Key truyền id buổi học trong Intent. */
    public static final String EXTRA_SCHEDULE_ID = "extra_schedule_id";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !ACTION_CLASS_REMINDER.equals(intent.getAction())) {
            return;
        }
        long scheduleId = intent.getLongExtra(EXTRA_SCHEDULE_ID, -1);
        if (scheduleId <= 0) {
            return;
        }

        try {
            Schedule schedule = new ScheduleDao(context).getById(scheduleId);
            if (schedule == null) {
                // Lịch có thể đã bị xóa sau khi báo thức được phát đi.
                ReminderScheduler.cancelReminder(context, scheduleId);
                return;
            }

            String message = schedule.getSubjectName() + " · " + schedule.getStartTime()
                    + " · Phòng " + schedule.getRoom();
            NotificationHelper.showReminder(
                    context, (int) scheduleId, context.getString(R.string.reminder_title), message);

            // Mỗi báo thức chỉ cho lần học kế tiếp; phát xong thì hẹn lại cho tuần sau.
            ReminderScheduler.scheduleReminder(context, schedule);
        } catch (RuntimeException exception) {
            Log.e(TAG, "Failed to process reminder for schedule " + scheduleId, exception);
        }
    }
}
