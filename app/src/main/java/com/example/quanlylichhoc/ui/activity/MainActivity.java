package com.example.quanlylichhoc.ui.activity;

import android.Manifest;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.example.quanlylichhoc.R;
import com.example.quanlylichhoc.ui.fragment.DeadlineFragment;
import com.example.quanlylichhoc.ui.fragment.SettingsFragment;
import com.example.quanlylichhoc.ui.fragment.TodayFragment;
import com.example.quanlylichhoc.ui.fragment.WeekFragment;
import com.example.quanlylichhoc.util.NotificationHelper;
import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/**
 * Màn hình chính: thanh tiêu đề ở trên, vùng chứa Fragment ở giữa,
 * thanh điều hướng 4 tab ở dưới (Hôm nay · Tuần · Deadline · Cài đặt).
 *
 * <p>Mỗi tab là một Fragment trong package ui.fragment. Muốn thêm tab mới:</p>
 * <ol>
 *     <li>Thêm item vào res/menu/bottom_nav_menu.xml (tối đa 5 tab)</li>
 *     <li>Tạo Fragment mới trong ui.fragment</li>
 *     <li>Thêm nhánh if trong {@link #createFragmentFor(int)} và {@link #getTitleFor(int)}</li>
 * </ol>
 *
 * <p>Lưu ý: dùng if/else chứ không dùng switch với R.id vì từ AGP 8 các id không còn là hằng số.</p>
 */
public class MainActivity extends AppCompatActivity {

    private MaterialToolbar toolbar;
    private BottomNavigationView bottomNav;

    /** Xin quyền thông báo (Android 13+). Kết quả không bắt buộc, từ chối thì chỉ là không có nhắc. */
    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                // TODO (Tùng): nếu bị từ chối có thể hiện Snackbar giải thích lý do cần quyền
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Vẽ tràn màn hình; thanh trạng thái chữ trắng vì header màu tối
        EdgeToEdge.enable(this,
                SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT));
        setContentView(R.layout.activity_main);

        toolbar = findViewById(R.id.toolbar);
        bottomNav = findViewById(R.id.bottom_nav);
        setupWindowInsets();

        bottomNav.setOnItemSelectedListener(item -> {
            showTab(item.getItemId());
            return true;
        });

        if (savedInstanceState == null) {
            // Lần đầu mở app: vào tab Hôm nay (sẽ gọi listener ở trên)
            bottomNav.setSelectedItemId(R.id.nav_today);
            requestNotificationPermissionIfNeeded();
        } else {
            // Xoay màn hình: Fragment được hệ thống tự khôi phục, chỉ cần đặt lại tiêu đề
            toolbar.setTitle(getTitleFor(bottomNav.getSelectedItemId()));
        }
    }

    /** Hiện Fragment ứng với tab được chọn. */
    private void showTab(int itemId) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, createFragmentFor(itemId))
                .commit();
        toolbar.setTitle(getTitleFor(itemId));
    }

    private Fragment createFragmentFor(int itemId) {
        if (itemId == R.id.nav_week) return new WeekFragment();
        if (itemId == R.id.nav_deadline) return new DeadlineFragment();
        if (itemId == R.id.nav_settings) return new SettingsFragment();
        return new TodayFragment();
    }

    private int getTitleFor(int itemId) {
        if (itemId == R.id.nav_week) return R.string.title_week;
        if (itemId == R.id.nav_deadline) return R.string.title_deadline;
        if (itemId == R.id.nav_settings) return R.string.title_settings;
        return R.string.title_today;
    }

    /** Chừa khoảng trống cho thanh trạng thái (trên) và thanh điều hướng hệ thống (dưới). */
    private void setupWindowInsets() {
        AppBarLayout appBar = findViewById(R.id.app_bar);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, 0, bars.right, 0);
            appBar.setPadding(0, bars.top, 0, 0);
            // BottomNavigationView của Material tự chừa khoảng dưới, không cần xử lý
            return insets;
        });
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && !NotificationHelper.canPostNotifications(this)) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }
}
