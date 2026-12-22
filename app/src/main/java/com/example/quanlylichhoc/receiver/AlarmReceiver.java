package com.example.quanlylichhoc.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.text.TextUtils;
import android.util.Log;

import com.example.quanlylichhoc.R;
import com.example.quanlylichhoc.data.dao.AssignmentDao;
import com.example.quanlylichhoc.data.dao.ExamDao;
import com.example.quanlylichhoc.data.dao.ScheduleDao;
import com.example.quanlylichhoc.data.model.Assignment;
import com.example.quanlylichhoc.data.model.Exam;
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

    /** Action riêng giúp PendingIntent lịch thi không trùng với báo thức buổi học. */
    public static final String ACTION_EXAM_REMINDER = "com.example.quanlylichhoc.ACTION_EXAM_REMINDER";

    /** Action riêng giúp PendingIntent bài tập không trùng với các loại nhắc khác. */
    public static final String ACTION_ASSIGNMENT_REMINDER =
            "com.example.quanlylichhoc.ACTION_ASSIGNMENT_REMINDER";

    /** Key truyền id buổi học trong Intent. */
    public static final String EXTRA_SCHEDULE_ID = "extra_schedule_id";
    public static final String EXTRA_EXAM_ID = "extra_exam_id";
    public static final String EXTRA_ASSIGNMENT_ID = "extra_assignment_id";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) {
            return;
        }
        String action = intent.getAction();
        if (AlarmReceiver.ACTION_EXAM_REMINDER.equals(action)) {
            handleExamReminder(context, intent);
        } else if (AlarmReceiver.ACTION_ASSIGNMENT_REMINDER.equals(action)) {
            handleAssignmentReminder(context, intent);
        } else if (ACTION_CLASS_REMINDER.equals(action)) {
            handleClassReminder(context, intent);
        }
    }

    private void handleClassReminder(Context context, Intent intent) {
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

            ReminderScheduler.ScheduleResult nextReminderResult =
                    ReminderScheduler.scheduleReminder(context, schedule);

            String room = schedule.getRoom();
            String message;
            if (TextUtils.isEmpty(room) || room.trim().isEmpty()) {
                message = context.getString(R.string.reminder_class_message,
                        schedule.getSubjectName(), schedule.getStartTime());
            } else {
                message = context.getString(R.string.reminder_class_message_with_room,
                        schedule.getSubjectName(), schedule.getStartTime(), room.trim());
            }
            if (nextReminderResult == ReminderScheduler.ScheduleResult.SCHEDULED_INEXACT) {
                message += "\n" + context.getString(R.string.reminder_inexact_warning);
            }
            NotificationHelper.showReminder(
                    context, (int) scheduleId, context.getString(R.string.reminder_title), message);

            // Mỗi báo thức chỉ cho lần học kế tiếp; phát xong thì hẹn lại cho tuần sau.
        } catch (RuntimeException exception) {
            Log.e(TAG, "Failed to process reminder for schedule " + scheduleId, exception);
        }
    }

    private void handleExamReminder(Context context, Intent intent) {
        long examId = intent.getLongExtra(EXTRA_EXAM_ID, -1);
        if (examId <= 0) {
            return;
        }
        try {
            Exam exam = new ExamDao(context).getById(examId);
            if (exam == null) {
                ReminderScheduler.cancelExamReminder(context, examId);
                return;
            }

            String room = displayValue(context, exam.getRoom());
            String examType = displayValue(context, exam.getExamType());
            String message = context.getString(
                    R.string.reminder_exam_message,
                    displayValue(context, exam.getSubjectName()),
                    context.getString(R.string.reminder_exam_datetime,
                            exam.getExamDate(), displayValue(context, exam.getExamTime())),
                    room,
                    examType);
            NotificationHelper.showReminder(context, "exam", (int) examId,
                    "exam/" + examId, context.getString(R.string.reminder_exam_title), message);
        } catch (RuntimeException exception) {
            Log.e(TAG, "Failed to process reminder for exam " + examId, exception);
        }
    }

    private void handleAssignmentReminder(Context context, Intent intent) {
        long assignmentId = intent.getLongExtra(EXTRA_ASSIGNMENT_ID, -1);
        if (assignmentId <= 0) {
            return;
        }
        try {
            Assignment assignment = new AssignmentDao(context).getById(assignmentId);
            if (assignment == null || assignment.isDone()) {
                ReminderScheduler.cancelAssignmentReminder(context, assignmentId);
                return;
            }

            String message = context.getString(
                    R.string.reminder_assignment_message,
                    displayValue(context, assignment.getTitle()),
                    displayValue(context, assignment.getSubjectName()),
                    displayValue(context, assignment.getDeadline()));
            NotificationHelper.showReminder(context, "assignment", (int) assignmentId,
                    "assignment/" + assignmentId,
                    context.getString(R.string.reminder_assignment_title), message);
        } catch (RuntimeException exception) {
            Log.e(TAG, "Failed to process reminder for assignment " + assignmentId, exception);
        }
    }

    private String displayValue(Context context, String value) {
        return TextUtils.isEmpty(value)
                ? context.getString(R.string.reminder_value_unspecified)
                : value;
    }
}
