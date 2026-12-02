package com.example.quanlylichhoc.ui.fragment;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.quanlylichhoc.R;

/**
 * Tab "Cài đặt": các tùy chọn nhắc lịch và kiểm tra quyền.
 *
 * Phụ trách: Nguyễn Thanh Tùng
 */
public class SettingsFragment extends Fragment {

    public SettingsFragment() {
        super(R.layout.fragment_settings);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // TODO (Tùng):
        //  - Thời gian nhắc mặc định (5 / 15 / 30 phút), lưu bằng SharedPreferences
        //  - Trạng thái quyền thông báo (NotificationHelper.canPostNotifications), nút mở cài đặt
        //  - Trạng thái quyền báo thức chính xác (Android 12+), nút mở
        //    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM
        //  - Nút "Đặt lại tất cả lịch nhắc" -> ReminderScheduler.rescheduleAll(requireContext())
    }
}
