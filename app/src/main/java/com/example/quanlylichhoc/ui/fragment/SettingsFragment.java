package com.example.quanlylichhoc.ui.fragment;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.example.quanlylichhoc.R;
import com.example.quanlylichhoc.data.SampleData;
import com.example.quanlylichhoc.data.dao.AssignmentDao;
import com.example.quanlylichhoc.data.dao.ExamDao;
import com.example.quanlylichhoc.data.dao.ScheduleDao;
import com.example.quanlylichhoc.data.model.Assignment;
import com.example.quanlylichhoc.data.model.Exam;
import com.example.quanlylichhoc.data.model.Schedule;
import com.example.quanlylichhoc.logic.ReminderScheduler;
import com.example.quanlylichhoc.util.NotificationHelper;

import java.util.List;

/**
 * Tab "Cài đặt": các tùy chọn nhắc lịch và kiểm tra quyền.
 *
 * Phụ trách: Nguyễn Thanh Tùng
 */
public class SettingsFragment extends Fragment {

    private static final String TAG = "SettingsFragment";

    private TextView notificationPermissionStatus;
    private TextView exactAlarmPermissionStatus;
    private Boolean lastExactAlarmPermission;

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(),
                    granted -> refreshPermissionStatus());

    public SettingsFragment() {
        super(R.layout.fragment_settings);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        notificationPermissionStatus = view.findViewById(R.id.tv_notification_permission_status);
        exactAlarmPermissionStatus = view.findViewById(R.id.tv_exact_alarm_permission_status);

        Button notificationButton = view.findViewById(R.id.btn_notification_permission);
        notificationButton.setOnClickListener(v -> requestNotificationPermission());
        Button exactAlarmButton = view.findViewById(R.id.btn_exact_alarm_permission);
        exactAlarmButton.setOnClickListener(v -> openExactAlarmSettings());
        Button rescheduleButton = view.findViewById(R.id.btn_reschedule_reminders);
        rescheduleButton.setOnClickListener(v -> {
            ReminderScheduler.RescheduleSummary result =
                    ReminderScheduler.rescheduleAll(requireContext());
            showRescheduleSummary(result);
        });
        Button loadSampleButton = view.findViewById(R.id.btn_load_sample_data);
        loadSampleButton.setOnClickListener(v -> showLoadSampleConfirmation());
        Button clearDataButton = view.findViewById(R.id.btn_clear_all_data);
        clearDataButton.setOnClickListener(v -> showClearAllConfirmation());
        refreshPermissionStatus();
    }

    @Override
    public void onResume() {
        super.onResume();
        boolean exactAlarmAllowed = ReminderScheduler.canScheduleExactAlarms(requireContext());
        if (lastExactAlarmPermission != null
                && lastExactAlarmPermission.booleanValue() != exactAlarmAllowed) {
            ReminderScheduler.RescheduleSummary result =
                    ReminderScheduler.rescheduleAll(requireContext());
            showInexactReminderWarningIfNeeded(result);
        }
        refreshPermissionStatus();
    }

    private void refreshPermissionStatus() {
        if (getContext() == null || notificationPermissionStatus == null
                || exactAlarmPermissionStatus == null) {
            return;
        }

        boolean notificationsAllowed = NotificationHelper.canPostNotifications(requireContext());
        notificationPermissionStatus.setText(notificationsAllowed
                ? R.string.settings_notifications_permission_granted
                : R.string.settings_notifications_permission_missing);

        boolean exactAlarmAllowed = ReminderScheduler.canScheduleExactAlarms(requireContext());
        exactAlarmPermissionStatus.setText(exactAlarmAllowed
                ? R.string.settings_exact_alarm_permission_granted
                : R.string.settings_exact_alarm_permission_missing);
        lastExactAlarmPermission = exactAlarmAllowed;
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            return;
        }

        Intent settingsIntent;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            settingsIntent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, requireContext().getPackageName());
        } else {
            settingsIntent = appDetailsSettingsIntent();
        }
        startSettingsActivity(settingsIntent);
    }

    private void openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                    .setData(Uri.parse("package:" + requireContext().getPackageName()));
            startSettingsActivity(intent);
        } else {
            refreshPermissionStatus();
        }
    }

    private Intent appDetailsSettingsIntent() {
        return new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                .setData(Uri.parse("package:" + requireContext().getPackageName()));
    }

    private void startSettingsActivity(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException exception) {
            Toast.makeText(requireContext(), R.string.settings_open_failed, Toast.LENGTH_LONG).show();
        }
    }

    private void showLoadSampleConfirmation() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.settings_sample_data_title)
                .setMessage(R.string.settings_sample_data_confirmation)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.settings_sample_data_action,
                        (dialog, which) -> loadSampleData())
                .show();
    }

    private void showClearAllConfirmation() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.settings_clear_data_title)
                .setMessage(R.string.settings_clear_data_confirmation)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.settings_clear_data_action,
                        (dialog, which) -> clearAllData())
                .show();
    }

    private void loadSampleData() {
        if (!cancelExistingReminders()) {
            return;
        }

        SampleData.Result result = SampleData.replaceWithSamples(requireContext());
        if (!result.isSuccess()) {
            Log.e(TAG, "Failed to replace database with sample data.", result.getCause());
            ReminderScheduler.rescheduleAll(requireContext());
            Toast.makeText(requireContext(), R.string.settings_sample_data_failed,
                    Toast.LENGTH_LONG).show();
            return;
        }

        showReminderRescheduleResult(ReminderScheduler.rescheduleAll(requireContext()),
                R.string.settings_sample_data_loaded);
    }

    private void clearAllData() {
        if (!cancelExistingReminders()) {
            return;
        }

        SampleData.Result result = SampleData.clearAll(requireContext());
        if (!result.isSuccess()) {
            Log.e(TAG, "Failed to clear database.", result.getCause());
            ReminderScheduler.rescheduleAll(requireContext());
            Toast.makeText(requireContext(), R.string.settings_clear_data_failed,
                    Toast.LENGTH_LONG).show();
            return;
        }

        Toast.makeText(requireContext(), R.string.settings_clear_data_done,
                Toast.LENGTH_SHORT).show();
    }

    private boolean cancelExistingReminders() {
        final List<Schedule> schedules;
        final List<Exam> exams;
        final List<Assignment> assignments;
        try {
            schedules = new ScheduleDao(requireContext()).getAll();
            exams = new ExamDao(requireContext()).getAll();
            assignments = new AssignmentDao(requireContext()).getAll();
        } catch (RuntimeException exception) {
            Log.e(TAG, "Failed to load reminder IDs before clearing data.", exception);
            Toast.makeText(requireContext(), R.string.settings_data_reminders_cancel_failed,
                    Toast.LENGTH_LONG).show();
            return false;
        }

        boolean cancelled = true;
        for (Schedule schedule : schedules) {
            try {
                ReminderScheduler.cancelReminder(requireContext(), schedule.getId());
            } catch (RuntimeException exception) {
                cancelled = false;
                Log.e(TAG, "Failed to cancel schedule reminder " + schedule.getId(), exception);
            }
        }
        for (Exam exam : exams) {
            try {
                ReminderScheduler.ScheduleResult result =
                        ReminderScheduler.cancelExamReminder(requireContext(), exam.getId());
                if (result == ReminderScheduler.ScheduleResult.FAILED
                        || result == ReminderScheduler.ScheduleResult.PERMISSION_REQUIRED) {
                    cancelled = false;
                }
            } catch (RuntimeException exception) {
                cancelled = false;
                Log.e(TAG, "Failed to cancel exam reminder " + exam.getId(), exception);
            }
        }
        for (Assignment assignment : assignments) {
            try {
                ReminderScheduler.ScheduleResult result =
                        ReminderScheduler.cancelAssignmentReminder(
                                requireContext(), assignment.getId());
                if (result == ReminderScheduler.ScheduleResult.FAILED
                        || result == ReminderScheduler.ScheduleResult.PERMISSION_REQUIRED) {
                    cancelled = false;
                }
            } catch (RuntimeException exception) {
                cancelled = false;
                Log.e(TAG, "Failed to cancel assignment reminder " + assignment.getId(), exception);
            }
        }

        if (!cancelled) {
            ReminderScheduler.rescheduleAll(requireContext());
            Toast.makeText(requireContext(), R.string.settings_data_reminders_cancel_failed,
                    Toast.LENGTH_LONG).show();
        }
        return cancelled;
    }

    private void showReminderRescheduleResult(ReminderScheduler.RescheduleSummary result,
                                              int successMessage) {
        if (result.getPermissionRequired() > 0 || result.getFailed() > 0) {
            Toast.makeText(requireContext(), getString(
                    R.string.settings_sample_data_reminder_issues,
                    result.getScheduled(),
                    result.getScheduledInexact(),
                    result.getPermissionRequired(),
                    result.getFailed()), Toast.LENGTH_LONG).show();
        } else if (result.getScheduledInexact() == 0) {
            Toast.makeText(requireContext(), successMessage, Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(requireContext(), successMessage, Toast.LENGTH_SHORT).show();
        }
        showInexactReminderWarningIfNeeded(result);
    }

    private void showRescheduleSummary(ReminderScheduler.RescheduleSummary result) {
        Toast.makeText(requireContext(), getString(
                R.string.settings_reschedule_summary,
                result.getScheduled(),
                result.getScheduledInexact(),
                result.getDisabled(),
                result.getPermissionRequired(),
                result.getFailed()), Toast.LENGTH_LONG).show();
        showInexactReminderWarningIfNeeded(result);
    }

    private void showInexactReminderWarningIfNeeded(
            ReminderScheduler.RescheduleSummary result) {
        if (result.getScheduledInexact() > 0) {
            Toast.makeText(requireContext(), R.string.reminder_inexact_warning,
                    Toast.LENGTH_LONG).show();
        }
    }
}
