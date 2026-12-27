package com.example.quanlylichhoc.ui.activity;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.example.quanlylichhoc.R;
import com.example.quanlylichhoc.data.dao.AssignmentDao;
import com.example.quanlylichhoc.data.dao.ExamDao;
import com.example.quanlylichhoc.data.dao.ScheduleDao;
import com.example.quanlylichhoc.ui.fragment.DeadlineFragment;
import com.example.quanlylichhoc.ui.fragment.SettingsFragment;
import com.example.quanlylichhoc.ui.fragment.TodayFragment;
import com.example.quanlylichhoc.ui.fragment.WeekFragment;
import com.example.quanlylichhoc.util.DateTimeUtils;
import com.example.quanlylichhoc.util.NotificationHelper;
import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.snackbar.Snackbar;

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

    private static final String TAG = "MainActivity";

    private MaterialToolbar toolbar;
    private BottomNavigationView bottomNav;
    private View selectionActionsView;
    private MaterialCheckBox selectAllCheckbox;
    private MaterialButton deleteSelectedButton;
    private SelectionActionsListener selectionActionsListener;
    private OnBackPressedCallback selectionBackCallback;

    public interface SelectionActionsListener {
        void onSelectAll(boolean selected);
        void onDeleteSelected();
        void onCancelSelection();
    }

    /** Xin quyền thông báo (Android 13+); nếu bị từ chối sẽ giải thích và hướng tới Cài đặt. */
    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (!granted) {
                    Snackbar.make(findViewById(R.id.main),
                                    R.string.notification_permission_denied,
                                    Snackbar.LENGTH_LONG)
                            .setAction(R.string.notification_permission_settings_action,
                                    view -> openNotificationSettings())
                            .show();
                }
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
        selectionBackCallback = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                cancelSelectionMode();
            }
        };
        getOnBackPressedDispatcher().addCallback(this, selectionBackCallback);
        setupWindowInsets();

        bottomNav.setOnItemSelectedListener(item -> {
            showTab(item.getItemId());
            return true;
        });
        refreshTabBadges();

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
        cancelSelectionMode();
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, createFragmentFor(itemId))
                .commit();
        toolbar.setTitle(getTitleFor(itemId));
    }

    public void showSelectionActions(int selectedCount, int totalCount, boolean allSelected,
                                     SelectionActionsListener listener) {
        if (selectionActionsView == null) {
            selectionActionsView = getLayoutInflater().inflate(
                    R.layout.view_selection_toolbar_actions, toolbar, false);
            selectAllCheckbox = selectionActionsView.findViewById(R.id.cb_select_all);
            deleteSelectedButton = selectionActionsView.findViewById(R.id.btn_delete_selected);
            toolbar.addView(selectionActionsView,
                    new MaterialToolbar.LayoutParams(
                            MaterialToolbar.LayoutParams.WRAP_CONTENT,
                            MaterialToolbar.LayoutParams.MATCH_PARENT,
                            Gravity.END | Gravity.CENTER_VERTICAL));
        }

        selectionActionsListener = listener;
        toolbar.setTitle(getString(R.string.selection_count, selectedCount));
        toolbar.setNavigationIcon(R.drawable.ic_close);
        toolbar.setNavigationContentDescription(R.string.selection_close_description);
        toolbar.setNavigationOnClickListener(view -> cancelSelectionMode());
        selectAllCheckbox.setOnCheckedChangeListener(null);
        selectAllCheckbox.setChecked(allSelected);
        selectAllCheckbox.setEnabled(totalCount > 0);
        selectAllCheckbox.setOnCheckedChangeListener(
                (buttonView, checked) -> {
                    if (selectionActionsListener != null) {
                        selectionActionsListener.onSelectAll(checked);
                    }
                });
        deleteSelectedButton.setEnabled(selectedCount > 0);
        deleteSelectedButton.setOnClickListener(view -> {
            if (selectionActionsListener != null && selectedCount > 0) {
                selectionActionsListener.onDeleteSelected();
            }
        });
        selectionBackCallback.setEnabled(true);
    }

    public void hideSelectionActions() {
        if (selectionActionsView != null) {
            toolbar.removeView(selectionActionsView);
            selectionActionsView = null;
            selectAllCheckbox = null;
            deleteSelectedButton = null;
        }
        selectionActionsListener = null;
        toolbar.setNavigationIcon(null);
        toolbar.setNavigationOnClickListener(null);
        selectionBackCallback.setEnabled(false);
    }

    private void cancelSelectionMode() {
        SelectionActionsListener listener = selectionActionsListener;
        selectionActionsListener = null;
        if (listener != null) {
            listener.onCancelSelection();
        }
        hideSelectionActions();
        if (bottomNav != null) {
            toolbar.setTitle(getTitleFor(bottomNav.getSelectedItemId()));
        }
    }

    public void setTabHasContent(int itemId, boolean hasContent) {
        BadgeDrawable badge = bottomNav.getOrCreateBadge(itemId);
        badge.setBackgroundColor(getColor(R.color.notification_dot));
        badge.setVisible(hasContent);
    }

    private void refreshTabBadges() {
        ScheduleDao scheduleDao = new ScheduleDao(this);
        AssignmentDao assignmentDao = new AssignmentDao(this);
        ExamDao examDao = new ExamDao(this);

        boolean hasTodaySchedule =
                !scheduleDao.getByDay(DateTimeUtils.getTodayDayOfWeek()).isEmpty();
        boolean hasTodayExam = !examDao.getByDate(DateTimeUtils.today()).isEmpty();
        boolean hasDeadline = !assignmentDao.getAll().isEmpty()
                || !examDao.getUpcoming(DateTimeUtils.today()).isEmpty();

        setTabHasContent(R.id.nav_today, hasTodaySchedule || hasTodayExam);
        setTabHasContent(R.id.nav_deadline, hasDeadline);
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

    private void openNotificationSettings() {
        Intent appSettings = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                .setData(Uri.parse("package:" + getPackageName()));
        Intent notificationSettings = appSettings;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            notificationSettings = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
        }
        try {
            startActivity(notificationSettings);
        } catch (ActivityNotFoundException exception) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                try {
                    startActivity(appSettings);
                    return;
                } catch (ActivityNotFoundException fallbackException) {
                    fallbackException.addSuppressed(exception);
                    Log.e(TAG, "Unable to open notification settings.", fallbackException);
                }
            } else {
                Log.e(TAG, "Unable to open application settings.", exception);
            }
            Toast.makeText(this, R.string.settings_open_failed, Toast.LENGTH_SHORT).show();
        }
    }
}
