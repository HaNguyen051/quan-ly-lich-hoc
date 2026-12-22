package com.example.quanlylichhoc.ui.fragment;

import android.content.Context;
import android.content.Intent;
import android.util.Log;
import android.widget.Toast;

import androidx.fragment.app.Fragment;

import com.example.quanlylichhoc.R;
import com.example.quanlylichhoc.data.dao.ScheduleDao;
import com.example.quanlylichhoc.data.model.Schedule;
import com.example.quanlylichhoc.logic.ReminderScheduler;
import com.example.quanlylichhoc.ui.activity.AddEditSubjectActivity;
import com.example.quanlylichhoc.util.DateTimeUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;

/**
 * Mở form sửa và xác nhận xóa buổi học dùng chung cho các tab lịch.
 * Phụ trách: Đào Trung Hiếu
 */
final class ScheduleActionHelper {

    private static final String TAG = "ScheduleActionHelper";

    private ScheduleActionHelper() {
    }

    static void openEditor(Fragment fragment, Schedule schedule) {
        Intent intent = new Intent(fragment.requireContext(), AddEditSubjectActivity.class);
        intent.putExtra(AddEditSubjectActivity.EXTRA_SCHEDULE_ID, schedule.getId());
        fragment.startActivity(intent);
    }

    static void showDeleteConfirmation(Fragment fragment, Schedule schedule,
                                       ScheduleDao scheduleDao, Runnable onDeleted) {
        Context context = fragment.requireContext();
        String message = context.getString(
                R.string.message_delete_schedule_confirmation,
                schedule.getSubjectName(),
                DateTimeUtils.getDayLabel(schedule.getDayOfWeek()),
                schedule.getStartTime(),
                schedule.getEndTime());

        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.title_delete_schedule_confirmation)
                .setMessage(message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete_schedule,
                        (dialog, which) -> deleteSchedule(
                                context, schedule, scheduleDao, onDeleted))
                .show();
    }

    static void showBulkDeleteConfirmation(Fragment fragment, List<Schedule> schedules,
                                           ScheduleDao scheduleDao, Runnable onDeleted) {
        if (schedules == null || schedules.isEmpty()) {
            return;
        }
        Context context = fragment.requireContext();
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.title_delete_selected_confirmation)
                .setMessage(context.getString(
                        R.string.message_delete_selected_schedules, schedules.size()))
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete_selected,
                        (dialog, which) -> deleteSchedules(
                                context, schedules, scheduleDao, onDeleted))
                .show();
    }

    private static void deleteSchedules(Context context, List<Schedule> schedules,
                                        ScheduleDao scheduleDao, Runnable onDeleted) {
        int deletedCount = 0;
        int failedCount = 0;
        int reminderFailureCount = 0;
        for (Schedule schedule : schedules) {
            final int deletedRows;
            try {
                deletedRows = scheduleDao.delete(schedule.getId());
            } catch (RuntimeException exception) {
                Log.e(TAG, "Failed to delete schedule " + schedule.getId(), exception);
                failedCount++;
                continue;
            }
            if (deletedRows <= 0) {
                failedCount++;
                continue;
            }
            deletedCount++;
            try {
                ReminderScheduler.cancelReminder(context, schedule.getId());
            } catch (RuntimeException exception) {
                Log.e(TAG, "Schedule was deleted but its reminder could not be cancelled.",
                        exception);
                reminderFailureCount++;
            }
        }

        onDeleted.run();
        if (failedCount > 0) {
            Toast.makeText(context,
                    context.getString(R.string.error_selected_items_delete_partial,
                            deletedCount, failedCount),
                    Toast.LENGTH_LONG).show();
        } else if (reminderFailureCount > 0) {
            Toast.makeText(context,
                    context.getString(R.string.error_selected_reminders_cancel_partial,
                            deletedCount, reminderFailureCount),
                    Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(context,
                    context.getString(R.string.info_selected_schedules_deleted, deletedCount),
                    Toast.LENGTH_SHORT).show();
        }
    }

    private static void deleteSchedule(Context context, Schedule schedule,
                                      ScheduleDao scheduleDao, Runnable onDeleted) {
        final int deletedRows;
        try {
            deletedRows = scheduleDao.delete(schedule.getId());
        } catch (RuntimeException exception) {
            Log.e(TAG, "Failed to delete schedule " + schedule.getId(), exception);
            showMessage(context, R.string.error_schedule_delete_failed, Toast.LENGTH_LONG);
            return;
        }

        if (deletedRows <= 0) {
            showMessage(context, R.string.error_schedule_delete_failed, Toast.LENGTH_LONG);
            return;
        }

        try {
            ReminderScheduler.cancelReminder(context, schedule.getId());
        } catch (RuntimeException exception) {
            Log.e(TAG, "Schedule was deleted but its reminder could not be cancelled.",
                    exception);
            onDeleted.run();
            showMessage(context, R.string.error_schedule_delete_reminder_failed,
                    Toast.LENGTH_LONG);
            return;
        }

        onDeleted.run();
        showMessage(context, R.string.info_schedule_deleted, Toast.LENGTH_SHORT);
    }

    private static void showMessage(Context context, int message, int duration) {
        Toast.makeText(context, message, duration).show();
    }
}
