package com.example.quanlylichhoc.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Nhận sự kiện báo thức từ AlarmManager khi đến giờ nhắc (bước 3 - 4 trong luồng nhắc lịch, slide 7).
 * Đã khai báo trong AndroidManifest.xml.
 *
 * Phụ trách: Nguyễn Thanh Tùng
 */
public class AlarmReceiver extends BroadcastReceiver {

    /** Action của báo thức nhắc buổi học. */
    public static final String ACTION_CLASS_REMINDER = "com.example.quanlylichhoc.ACTION_CLASS_REMINDER";

    /** Key truyền id buổi học trong Intent. */
    public static final String EXTRA_SCHEDULE_ID = "extra_schedule_id";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!ACTION_CLASS_REMINDER.equals(intent.getAction())) {
            return;
        }
        long scheduleId = intent.getLongExtra(EXTRA_SCHEDULE_ID, -1);
        if (scheduleId == -1) {
            return;
        }

        // TODO (Tùng):
        //  1. Schedule s = new ScheduleDao(context).getById(scheduleId); nếu null (đã bị xóa) -> return
        //  2. NotificationHelper.showReminder(context, (int) scheduleId,
        //         context.getString(R.string.reminder_title),
        //         s.getSubjectName() + " · " + s.getStartTime() + " · Phòng " + s.getRoom());
        //  3. ReminderScheduler.scheduleReminder(context, s);  // hẹn tiếp cho tuần sau
    }
}
