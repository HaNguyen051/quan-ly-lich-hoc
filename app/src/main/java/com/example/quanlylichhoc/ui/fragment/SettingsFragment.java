package com.example.quanlylichhoc.ui.fragment;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.quanlylichhoc.R;
import com.example.quanlylichhoc.logic.ReminderScheduler;
import com.example.quanlylichhoc.util.NotificationHelper;

/**
 * Tab "Cài đặt": các tùy chọn nhắc lịch và kiểm tra quyền.
 *
 * Phụ trách: Nguyễn Thanh Tùng
 */
public class SettingsFragment extends Fragment {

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
            Toast.makeText(requireContext(), getString(
                    R.string.settings_reschedule_summary,
                    result.getScheduled(),
                    result.getDisabled(),
                    result.getPermissionRequired(),
                    result.getFailed()), Toast.LENGTH_LONG).show();
        });
        refreshPermissionStatus();
    }

    @Override
    public void onResume() {
        super.onResume();
        boolean exactAlarmAllowed = ReminderScheduler.canScheduleExactAlarms(requireContext());
        if (Boolean.FALSE.equals(lastExactAlarmPermission) && exactAlarmAllowed) {
            ReminderScheduler.rescheduleAll(requireContext());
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
                ? R.string.settings_permission_granted
                : R.string.settings_permission_missing);

        boolean exactAlarmAllowed = ReminderScheduler.canScheduleExactAlarms(requireContext());
        exactAlarmPermissionStatus.setText(exactAlarmAllowed
                ? R.string.settings_permission_granted
                : R.string.settings_permission_missing);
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
}
